package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Color;

import java.time.Instant;
import java.util.Objects;

public record MoveRecord(
        int moveNumber,
        Color color,
        String from,
        String to,
        String notation,
        Instant timestamp
) {
    public MoveRecord {
        if (moveNumber < 1) {
            throw new IllegalArgumentException("El número de movimiento debe ser mayor o igual a 1");
        }
        Objects.requireNonNull(color, "El color es obligatorio");
        if (from == null || from.isBlank() || to == null || to.isBlank()) {
            throw new IllegalArgumentException("Las casillas de origen y destino son obligatorias");
        }
        Objects.requireNonNull(timestamp, "La marca de tiempo es obligatoria");
    }

    public static MoveRecord of(int moveNumber, Color color, String from, String to, String notation) {
        return new MoveRecord(moveNumber, color, from, to, notation, Instant.now());
    }
}
