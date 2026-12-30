package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.operations.RetrieveRoomOperation;
import software.ulpgc.chess.infrastructure.services.ReactionService;

import java.util.Map;

public class ReactionController {
    private final RetrieveRoomOperation retrieveRoom;
    private final ReactionService reactionService;

    public ReactionController(RetrieveRoomOperation retrieveRoom, ReactionService reactionService) {
        this.retrieveRoom = retrieveRoom;
        this.reactionService = reactionService;
    }

    public void registerRoutes(JavalinConfig config) {
        config.routes.get("/api/rooms/{roomId}/reactions", this::getReactions);
        config.routes.post("/api/rooms/{roomId}/reactions", this::postReaction);
    }

    private void getReactions(Context c) {
        String roomId = c.pathParam("roomId");
        retrieveRoom.execute(roomId);
        c.status(200).json(reactionService.getReactions(roomId));
    }

    private void postReaction(Context c) {
        String roomId = c.pathParam("roomId");
        Room room = retrieveRoom.execute(roomId);
        ReactionRequest body = c.bodyAsClass(ReactionRequest.class);

        if (body == null || !reactionService.isValidEmoji(body.emoji())) {
            c.status(400).json(Map.of("error", "Invalid emoji"));
            return;
        }

        String sender = (body.sender() == null || body.sender().isBlank()) ? "Espectador" : body.sender().trim();
        boolean isPlayer = sender.equals(room.getWhitePlayer().name())
                || (room.getBlackPlayer() != null && sender.equals(room.getBlackPlayer().name()));

        ReactionService.Reaction reaction = reactionService.addReaction(roomId, sender, body.emoji(), !isPlayer);
        c.status(201).json(reaction);
    }

    private record ReactionRequest(String sender, String emoji) {}
}
