package software.ulpgc.chess.infrastructure.services;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatService {
    private static final int MAX_LENGTH = 300;
    private final Map<String, List<ChatMessage>> chats = new ConcurrentHashMap<>();

    public List<ChatMessage> getMessages(String roomId) {
        return chats.getOrDefault(roomId, List.of());
    }

    public ChatMessage addMessage(String roomId, String sender, String text) {
        String cleanText = text.trim();
        if (cleanText.length() > MAX_LENGTH) {
            cleanText = cleanText.substring(0, MAX_LENGTH);
        }
        ChatMessage message = new ChatMessage(sender.trim(), cleanText, System.currentTimeMillis());
        chats.computeIfAbsent(roomId, k -> new CopyOnWriteArrayList<>()).add(message);
        return message;
    }

    public void remove(String roomId) {
        chats.remove(roomId);
    }

    public record ChatMessage(String sender, String text, long timestamp) {}
}
