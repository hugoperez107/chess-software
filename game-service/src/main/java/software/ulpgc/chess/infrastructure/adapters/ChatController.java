package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.operations.RetrieveRoomOperation;
import software.ulpgc.chess.infrastructure.services.ChatService;

import java.util.Map;

public class ChatController {
    private final RetrieveRoomOperation retrieveRoom;
    private final ChatService chatService;

    public ChatController(RetrieveRoomOperation retrieveRoom, ChatService chatService) {
        this.retrieveRoom = retrieveRoom;
        this.chatService = chatService;
    }

    public void registerRoutes(JavalinConfig config) {
        config.routes.get("/api/rooms/{roomId}/chat", this::getChat);
        config.routes.post("/api/rooms/{roomId}/chat", this::postChat);
    }

    private void getChat(Context c) {
        String roomId = c.pathParam("roomId");
        retrieveRoom.execute(roomId);
        c.status(200).json(chatService.getMessages(roomId));
    }

    private void postChat(Context c) {
        String roomId = c.pathParam("roomId");
        Room room = retrieveRoom.execute(roomId);
        ChatRequest body = c.bodyAsClass(ChatRequest.class);

        if (body == null || body.sender() == null || body.sender().isBlank()
                || body.text() == null || body.text().isBlank()) {
            c.status(400).json(Map.of("error", "sender and text are required"));
            return;
        }

        String sender = body.sender().trim();
        boolean isPlayer = sender.equals(room.getWhitePlayer().name())
                || (room.getBlackPlayer() != null && sender.equals(room.getBlackPlayer().name()));

        if (!isPlayer) {
            c.status(403).json(Map.of("error", "Only players in this room can send messages"));
            return;
        }

        ChatService.ChatMessage message = chatService.addMessage(roomId, sender, body.text());
        c.status(201).json(message);
    }

    private record ChatRequest(String sender, String text) {}
}
