package software.ulpgc.chess.infrastructure.services;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RoomStateService {
    private static final long SPECTATOR_TTL_MS = 6000;

    private final Map<String, String> resignedRooms = new ConcurrentHashMap<>();
    private final Map<String, Boolean> privateRooms = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Long>> roomSpectators = new ConcurrentHashMap<>();

    public void setPrivate(String roomId, boolean isPrivate) {
        privateRooms.put(roomId, isPrivate);
    }

    public boolean isPrivate(String roomId) {
        return privateRooms.getOrDefault(roomId, false);
    }

    public void recordResignation(String roomId, String winner) {
        resignedRooms.put(roomId, winner);
    }

    public String getResignationWinner(String roomId) {
        return resignedRooms.get(roomId);
    }

    public boolean isResigned(String roomId) {
        return resignedRooms.containsKey(roomId);
    }

    public void touchSpectator(String roomId, String spectatorId) {
        roomSpectators
                .computeIfAbsent(roomId, k -> new ConcurrentHashMap<>())
                .put(spectatorId, System.currentTimeMillis());
    }

    public int countActiveSpectators(String roomId) {
        Map<String, Long> map = roomSpectators.get(roomId);
        if (map == null) return 0;
        long now = System.currentTimeMillis();
        map.entrySet().removeIf(e -> now - e.getValue() > SPECTATOR_TTL_MS);
        return map.size();
    }

    public void remove(String roomId) {
        resignedRooms.remove(roomId);
        privateRooms.remove(roomId);
        roomSpectators.remove(roomId);
    }
}
