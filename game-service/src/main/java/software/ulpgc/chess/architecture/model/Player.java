package software.ulpgc.chess.architecture.model;

import java.util.Objects;
import java.util.UUID;

public record Player(String id, String name) {
    public Player {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El id del jugador no puede estar vacío");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre del jugador no puede estar vacío");
        }
        name = name.trim();
    }

    public static Player create(String name) {
        return new Player(UUID.randomUUID().toString(), name);
    }
}

