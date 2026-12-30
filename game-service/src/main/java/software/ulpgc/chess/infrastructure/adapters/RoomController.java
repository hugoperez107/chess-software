package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomStatus;
import software.ulpgc.chess.architecture.operations.CreateRoomOperation;
import software.ulpgc.chess.architecture.operations.JoinRoomOperation;
import software.ulpgc.chess.architecture.operations.ListRoomsOperation;
import software.ulpgc.chess.architecture.operations.RetrieveRoomOperation;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.ports.RoomStore;
import software.ulpgc.chess.infrastructure.services.ChatService;
import software.ulpgc.chess.infrastructure.services.ClockManager;
import software.ulpgc.chess.infrastructure.services.ReactionService;
import software.ulpgc.chess.infrastructure.services.RoomStateService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RoomController {
    private final GameStore gameStore;
    private final RoomStore roomStore;
    private final CreateRoomOperation createRoom;
    private final JoinRoomOperation joinRoom;
    private final ListRoomsOperation listRooms;
    private final RetrieveRoomOperation retrieveRoom;
    private final ClockManager clockManager;
    private final ChatService chatService;
    private final ReactionService reactionService;
    private final RoomStateService roomStateService;

    public RoomController(
            GameStore gameStore,
            RoomStore roomStore,
            CreateRoomOperation createRoom,
            JoinRoomOperation joinRoom,
            ListRoomsOperation listRooms,
            RetrieveRoomOperation retrieveRoom,
            ClockManager clockManager,
            ChatService chatService,
            ReactionService reactionService,
            RoomStateService roomStateService
    ) {
        this.gameStore = gameStore;
        this.roomStore = roomStore;
        this.createRoom = createRoom;
        this.joinRoom = joinRoom;
        this.listRooms = listRooms;
        this.retrieveRoom = retrieveRoom;
        this.clockManager = clockManager;
        this.chatService = chatService;
        this.reactionService = reactionService;
        this.roomStateService = roomStateService;
    }

    public void registerRoutes(JavalinConfig config) {
        config.routes.post("/api/rooms", this::create);
        config.routes.get("/api/rooms", this::list);
        config.routes.get("/api/rooms/{roomId}", this::get);
        config.routes.delete("/api/rooms/{roomId}", this::delete);
        config.routes.post("/api/rooms/{roomId}/join", this::join);
        config.routes.post("/api/rooms/{roomId}/resign", this::resign);
    }

    private void create(Context c) {
        PlayerRequest body = c.bodyAsClass(PlayerRequest.class);
        if (body == null || body.playerName() == null || body.playerName().isBlank()) {
            c.status(400).json(Map.of("error", "playerName is required"));
            return;
        }
        int minutes = (body.minutes() != null && List.of(1, 3, 10, 30, 60).contains(body.minutes()))
                ? body.minutes()
                : 10;
        Room room = createRoom.execute(body.playerName());
        boolean isPrivate = Boolean.TRUE.equals(body.isPrivate());
        roomStateService.setPrivate(room.getId(), isPrivate);
        clockManager.create(room.getId(), minutes);
        c.status(201).json(toResponse(room));
    }

    private void list(Context c) {
        boolean onlyWaiting = Boolean.parseBoolean(c.queryParam("waiting"));
        List rooms = listRooms.execute(onlyWaiting).stream()
                .map(this::toResponse)
                .toList();
        c.status(200).json(rooms);
    }

    private void get(Context c) {
        Room room = retrieveRoom.execute(c.pathParam("roomId"));
        c.status(200).json(toResponse(room));
    }

    private void delete(Context c) {
        String roomId = c.pathParam("roomId");
        Room room = retrieveRoom.execute(roomId);
        if (room.getBlackPlayer() != null) {
            c.status(409).json(Map.of("error", "Game has already started, room cannot be deleted"));
            return;
        }
        clockManager.remove(roomId);
        chatService.remove(roomId);
        reactionService.remove(roomId);
        roomStateService.remove(roomId);
        gameStore.delete(room.getGameId());
        roomStore.delete(roomId);
        c.status(204);
    }

    private void join(Context c) {
        String roomId = c.pathParam("roomId");
        PlayerRequest body = c.bodyAsClass(PlayerRequest.class);
        if (body == null || body.playerName() == null || body.playerName().isBlank()) {
            c.status(400).json(Map.of("error", "playerName is required"));
            return;
        }
        Room existing = retrieveRoom.execute(roomId);
        if (existing.getStatus() != RoomStatus.WAITING || existing.getBlackPlayer() != null) {
            c.status(409).json(Map.of("error", "Room is full or already finished"));
            return;
        }
        Room room = joinRoom.execute(roomId, body.playerName());
        clockManager.start(roomId);
        c.status(200).json(toResponse(room));
    }

    private void resign(Context c) {
        String roomId = c.pathParam("roomId");
        PlayerRequest body = c.bodyAsClass(PlayerRequest.class);
        if (body == null || body.playerName() == null || body.playerName().isBlank()) {
            c.status(400).json(Map.of("error", "playerName is required"));
            return;
        }
        Room room = retrieveRoom.execute(roomId);
        if (room.getBlackPlayer() == null) {
            c.status(409).json(Map.of("error", "Cannot concede without an opponent"));
            return;
        }
        String winner;
        if (body.playerName().equals(room.getWhitePlayer().name())) {
            winner = room.getBlackPlayer().name();
        } else if (body.playerName().equals(room.getBlackPlayer().name())) {
            winner = room.getWhitePlayer().name();
        } else {
            c.status(403).json(Map.of("error", "You do not belong to this room"));
            return;
        }
        roomStateService.recordResignation(roomId, winner);
        if (room.getStatus() != RoomStatus.FINISHED) {
            room.finish();
            roomStore.save(room);
        }
        c.status(200).json(Map.of("status", "RESIGNED", "winner", winner));
    }

    private Map<String, Object> toResponse(Room room) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("roomId", room.getId());
        data.put("gameId", room.getGameId());
        data.put("status", room.getStatus().name());
        data.put("whitePlayer", room.getWhitePlayer().name());
        data.put("blackPlayer", room.getBlackPlayer() != null ? room.getBlackPlayer().name() : null);
        data.put("createdAt", room.getCreatedAt().toString());
        data.put("isPrivate", roomStateService.isPrivate(room.getId()));
        data.put("spectatorCount", roomStateService.countActiveSpectators(room.getId()));
        ClockManager.ClockState clock = clockManager.get(room.getId());
        if (clock != null) {
            data.put("whiteTimeMs", clock.whiteMs);
            data.put("blackTimeMs", clock.blackMs);
        }
        return data;
    }

    private record PlayerRequest(String playerName, Integer minutes, Boolean isPrivate) {}
}
