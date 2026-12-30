package software.ulpgc.chess.infrastructure.adapters;

import com.google.gson.Gson;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.domain.CheckDetector;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomStatus;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.operations.AddMoveOperation;
import software.ulpgc.chess.architecture.operations.RetrieveGameOperation;
import software.ulpgc.chess.architecture.operations.RetrieveRoomOperation;
import software.ulpgc.chess.architecture.ports.GameDeserializer;
import software.ulpgc.chess.architecture.ports.RoomStore;
import software.ulpgc.chess.infrastructure.services.ClockManager;
import software.ulpgc.chess.infrastructure.services.RoomStateService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GameController {
    private final Gson gson;
    private final RoomStore roomStore;
    private final GameDeserializer gameDeserializer;
    private final CheckDetector checkDetector;
    private final RetrieveGameOperation retrieveGame;
    private final AddMoveOperation addMove;
    private final RetrieveRoomOperation retrieveRoom;
    private final ClockManager clockManager;
    private final RoomStateService roomStateService;

    public GameController(
            Gson gson,
            RoomStore roomStore,
            GameDeserializer gameDeserializer,
            CheckDetector checkDetector,
            RetrieveGameOperation retrieveGame,
            AddMoveOperation addMove,
            RetrieveRoomOperation retrieveRoom,
            ClockManager clockManager,
            RoomStateService roomStateService
    ) {
        this.gson = gson;
        this.roomStore = roomStore;
        this.gameDeserializer = gameDeserializer;
        this.checkDetector = checkDetector;
        this.retrieveGame = retrieveGame;
        this.addMove = addMove;
        this.retrieveRoom = retrieveRoom;
        this.clockManager = clockManager;
        this.roomStateService = roomStateService;
    }

    public void registerRoutes(JavalinConfig config) {
        config.routes.get("/api/rooms/{roomId}/game", this::getGame);
        config.routes.post("/api/rooms/{roomId}/moves", this::addMove);
    }

    private void getGame(Context c) {
        String roomId = c.pathParam("roomId");
        Room room = retrieveRoom.execute(roomId);

        String whiteName = room.getWhitePlayer().name();
        String blackName = room.getBlackPlayer() != null ? room.getBlackPlayer().name() : null;
        boolean hasBothPlayers = blackName != null && !blackName.isBlank();

        String spectatorId = c.queryParam("spectatorId");
        if (spectatorId != null && !spectatorId.isBlank()) {
            if (!hasBothPlayers) {
                c.status(409).json(Map.of("error", "Cannot spectate until both players have joined"));
                return;
            }
            roomStateService.touchSpectator(roomId, spectatorId);
        }

        int spectators = roomStateService.countActiveSpectators(roomId);

        Operation.Output out = retrieveGame.execute(
                new JavalinContextInput(c, gson, Map.of("id", room.getGameId()))
        );

        if (out.result() == null || out.result().length == 0) {
            Map<String, Object> initialData = new LinkedHashMap<>();
            initialData.put("fen", Position.starting().toFen());
            initialData.put("moves", List.of());
            initialData.put("status", "ACTIVE");
            initialData.put("spectatorCount", spectators);
            ClockManager.ClockState clock = clockManager.tick(roomId, Color.White, whiteName, blackName);
            applyClock(room, initialData, clock);
            c.status(200).json(initialData);
            return;
        }

        String raw = new String(out.result());
        Map<String, Object> gameData = gson.fromJson(raw, Map.class);
        var game = gameDeserializer.deserialize(raw);
        gameData.put("spectatorCount", spectators);

        if (roomStateService.isResigned(roomId)) {
            gameData.put("status", "RESIGNED");
            gameData.put("winner", roomStateService.getResignationWinner(roomId));
        } else {
            String gameStatus = checkDetector.statusOf(game);
            gameData.put("status", gameStatus);
            if (isGameOverStatus(gameStatus)) {
                finishRoom(room);
            }
            ClockManager.ClockState clock = isGameOverStatus(gameStatus)
                    ? clockManager.get(roomId)
                    : clockManager.tick(roomId, game.position().state().side(), whiteName, blackName);
            applyClock(room, gameData, clock);
        }

        c.status(200).json(gameData);
    }

    private void addMove(Context c) {
        String roomId = c.pathParam("roomId");
        Room room = retrieveRoom.execute(roomId);
        MoveRequest body = c.bodyAsClass(MoveRequest.class);
        if (body == null || body.from() == null || body.to() == null || body.playerName() == null || body.playerName().isBlank()) {
            c.status(400).json(Map.of("error", "from, to and playerName are required"));
            return;
        }
        if (roomStateService.isResigned(roomId)) {
            c.status(409).json(Map.of("error", "Game over by resignation. " + roomStateService.getResignationWinner(roomId) + " wins"));
            return;
        }

        Operation.Output currentOut = retrieveGame.execute(
                new JavalinContextInput(c, gson, Map.of("id", room.getGameId()))
        );
        String rawGame = currentOut.result() != null ? new String(currentOut.result()) : "";
        var currentGame = gameDeserializer.deserialize(rawGame);

        String whiteName = room.getWhitePlayer().name();
        String blackName = room.getBlackPlayer() != null ? room.getBlackPlayer().name() : null;
        ClockManager.ClockState clock = clockManager.tick(roomId, currentGame.position().state().side(), whiteName, blackName);
        if (clock != null && clock.timeoutWinner != null) {
            finishRoom(room);
            c.status(409).json(Map.of("error", "Time out. " + clock.timeoutWinner + " wins"));
            return;
        }

        String currentStatus = checkDetector.statusOf(currentGame);
        if (isGameOverStatus(currentStatus)) {
            finishRoom(room);
            c.status(409).json(Map.of("error", "Game ended: " + formatEndStatus(currentStatus)));
            return;
        }

        String expectedPlayer = currentGame.position().state().side() == Color.White ? whiteName : blackName;
        if (expectedPlayer == null) {
            c.status(409).json(Map.of("error", "Waiting for Black player to join"));
            return;
        }
        if (!body.playerName().equals(expectedPlayer)) {
            c.status(403).json(Map.of("error", "It is " + expectedPlayer + "'s turn"));
            return;
        }

        Operation.Output out = addMove.execute(
                new JavalinContextInput(c, gson, Map.of("id", room.getGameId()))
        );

        if (out.status() >= 200 && out.status() < 300) {
            clockManager.resetTurn(roomId);
            if (out.result() != null && out.result().length > 0) {
                var updatedGame = gameDeserializer.deserialize(new String(out.result()));
                if (isGameOverStatus(checkDetector.statusOf(updatedGame))) {
                    finishRoom(room);
                }
            }
        }

        c.status(out.status()).contentType("application/json").result(out.result());
    }

    private void applyClock(Room room, Map<String, Object> data, ClockManager.ClockState clock) {
        if (clock == null) return;
        data.put("whiteTimeMs", clock.whiteMs);
        data.put("blackTimeMs", clock.blackMs);
        if (clock.timeoutWinner != null) {
            finishRoom(room);
            data.put("status", "TIMEOUT");
            data.put("winner", clock.timeoutWinner);
        }
    }

    private boolean isGameOverStatus(String status) {
        return "CHECKMATE".equals(status)
                || "STALEMATE".equals(status)
                || "DRAW_50_MOVES".equals(status)
                || "DRAW_THREEFOLD".equals(status);
    }

    private String formatEndStatus(String status) {
        return switch (status) {
            case "CHECKMATE" -> "Checkmate";
            case "STALEMATE" -> "Draw by stalemate";
            case "DRAW_50_MOVES" -> "Draw by 50-move rule";
            case "DRAW_THREEFOLD" -> "Draw by threefold repetition";
            default -> status;
        };
    }

    private void finishRoom(Room room) {
        if (room.getStatus() != RoomStatus.FINISHED) {
            room.finish();
            roomStore.save(room);
        }
    }

    private record MoveRequest(String from, String to, String playerName, String promotion) {}
}
