package software.ulpgc.chess.architecture.model;

import java.time.Instant;
import java.util.Objects;

public class Room {
    private final String id;
    private final Player whitePlayer;
    private Player blackPlayer;
    private final String gameId;
    private RoomStatus status;
    private final Instant createdAt;

    public Room(String id, Player whitePlayer, Player blackPlayer, String gameId, RoomStatus status, Instant createdAt) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El código de la sala no puede estar vacío");
        }
        this.id = id;
        this.whitePlayer = Objects.requireNonNull(whitePlayer, "El jugador blanco es obligatorio");
        this.blackPlayer = blackPlayer;
        this.gameId = Objects.requireNonNull(gameId, "El gameId es obligatorio");
        this.status = Objects.requireNonNull(status, "El estado de la sala es obligatorio");
        this.createdAt = Objects.requireNonNull(createdAt, "La fecha de creación es obligatoria");
    }

    public static Room create(String id, Player whitePlayer, String gameId) {
        return new Room(id, whitePlayer, null, gameId, RoomStatus.WAITING, Instant.now());
    }

    public void join(Player blackPlayer) {
        Objects.requireNonNull(blackPlayer, "El jugador negro es obligatorio");
        if (this.status != RoomStatus.WAITING || this.blackPlayer != null) {
            throw new IllegalStateException("La sala no acepta más jugadores");
        }
        this.blackPlayer = blackPlayer;
        this.status = RoomStatus.PLAYING;
    }

    public void finish() {
        this.status = RoomStatus.FINISHED;
    }

    public boolean isFull() {
        return this.blackPlayer != null;
    }

    public String getId() {
        return id;
    }

    public Player getWhitePlayer() {
        return whitePlayer;
    }

    public Player getBlackPlayer() {
        return blackPlayer;
    }

    public String getGameId() {
        return gameId;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

