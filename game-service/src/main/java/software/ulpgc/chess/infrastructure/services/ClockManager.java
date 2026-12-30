package software.ulpgc.chess.infrastructure.services;

import software.ulpgc.chess.architecture.model.board.Color;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ClockManager {
    private final Map<String, ClockState> clocks = new ConcurrentHashMap<>();

    public void create(String roomId, int minutes) {
        clocks.put(roomId, new ClockState(minutes));
    }

    public void start(String roomId) {
        ClockState clock = clocks.get(roomId);
        if (clock != null) {
            clock.started = true;
            clock.lastTurnAt = System.currentTimeMillis();
        }
    }

    public void resetTurn(String roomId) {
        ClockState clock = clocks.get(roomId);
        if (clock != null) {
            clock.lastTurnAt = System.currentTimeMillis();
        }
    }

    public ClockState get(String roomId) {
        return clocks.get(roomId);
    }

    public ClockState tick(String roomId, Color sideToMove, String whiteName, String blackName) {
        ClockState clock = clocks.get(roomId);
        if (clock != null && blackName != null) {
            clock.tick(sideToMove, whiteName, blackName);
        }
        return clock;
    }

    public void remove(String roomId) {
        clocks.remove(roomId);
    }

    public static class ClockState {
        public long whiteMs;
        public long blackMs;
        public long lastTurnAt;
        public boolean started;
        public String timeoutWinner;

        ClockState(int minutes) {
            long ms = minutes * 60_000L;
            this.whiteMs = ms;
            this.blackMs = ms;
            this.lastTurnAt = System.currentTimeMillis();
            this.started = false;
            this.timeoutWinner = null;
        }

        synchronized void tick(Color sideToMove, String whiteName, String blackName) {
            if (!started || timeoutWinner != null) return;
            long now = System.currentTimeMillis();
            long elapsed = now - lastTurnAt;
            lastTurnAt = now;
            if (sideToMove == Color.White) {
                whiteMs = Math.max(0, whiteMs - elapsed);
                if (whiteMs == 0) timeoutWinner = blackName;
            } else {
                blackMs = Math.max(0, blackMs - elapsed);
                if (blackMs == 0) timeoutWinner = whiteName;
            }
        }
    }
}
