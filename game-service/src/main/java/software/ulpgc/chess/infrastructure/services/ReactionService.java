package software.ulpgc.chess.infrastructure.services;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ReactionService {
    private static final long REACTION_TTL_MS = 3200;
    private static final List<String> ALLOWED_EMOJIS = List.of("😂", "😭", "💀", "👍");

    private final Map<String, List<Reaction>> reactionsByRoom = new ConcurrentHashMap<>();

    public boolean isValidEmoji(String emoji) {
        return emoji != null && ALLOWED_EMOJIS.contains(emoji);
    }

    public Reaction addReaction(String roomId, String sender, String emoji, boolean isSpectator) {
        Reaction reaction = new Reaction(
                UUID.randomUUID().toString(),
                sender,
                emoji,
                isSpectator,
                System.currentTimeMillis()
        );
        reactionsByRoom
                .computeIfAbsent(roomId, k -> new CopyOnWriteArrayList<>())
                .add(reaction);
        return reaction;
    }

    public List<Reaction> getReactions(String roomId) {
        List<Reaction> list = reactionsByRoom.get(roomId);
        if (list == null) {
            return List.of();
        }
        long now = System.currentTimeMillis();
        list.removeIf(r -> now - r.createdAt() > REACTION_TTL_MS);
        return List.copyOf(list);
    }

    public void remove(String roomId) {
        reactionsByRoom.remove(roomId);
    }

    public record Reaction(String id, String sender, String emoji, boolean isSpectator, long createdAt) {}
}
