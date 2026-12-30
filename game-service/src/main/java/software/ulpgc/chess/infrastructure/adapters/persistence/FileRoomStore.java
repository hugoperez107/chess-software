package software.ulpgc.chess.infrastructure.adapters.persistence;

import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomStatus;
import software.ulpgc.chess.architecture.ports.RoomStore;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class FileRoomStore implements RoomStore {
    private final File root;

    public FileRoomStore(File root) {
        this.root = root;
        this.root.mkdirs();
    }

    @Override
    public void save(Room room) {
        File file = toFile(room.getId());
        file.getParentFile().mkdirs();

        Properties props = new Properties();
        props.setProperty("id", room.getId());
        props.setProperty("gameId", room.getGameId());
        props.setProperty("status", room.getStatus().name());
        props.setProperty("createdAt", room.getCreatedAt().toString());
        props.setProperty("whiteId", room.getWhitePlayer().id());
        props.setProperty("whiteName", room.getWhitePlayer().name());

        if (room.getBlackPlayer() != null) {
            props.setProperty("blackId", room.getBlackPlayer().id());
            props.setProperty("blackName", room.getBlackPlayer().name());
        }

        try (OutputStream out = Files.newOutputStream(file.toPath())) {
            props.store(out, "Room " + room.getId());
        } catch (IOException e) {
            throw new UncheckedIOException("Error al guardar la sala " + room.getId(), e);
        }
    }

    @Override
    public Optional<Room> findById(String roomId) {
        File file = toFile(roomId);
        if (!file.exists()) {
            return Optional.empty();
        }
        return Optional.of(read(file));
    }

    @Override
    public List<Room> findAll() {
        File[] files = root.listFiles((dir, name) -> name.endsWith(".properties"));
        List<Room> rooms = new ArrayList<>();
        if (files == null) {
            return rooms;
        }
        for (File file : files) {
            rooms.add(read(file));
        }
        return rooms;
    }

    @Override
    public void delete(String roomId) {
        try {
            Files.deleteIfExists(toFile(roomId).toPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Error al eliminar la sala " + roomId, e);
        }
    }

    private Room read(File file) {
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file.toPath())) {
            props.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Error al leer la sala " + file.getName(), e);
        }

        Player white = new Player(props.getProperty("whiteId"), props.getProperty("whiteName"));
        String blackId = props.getProperty("blackId");
        Player black = (blackId != null && !blackId.isBlank())
                ? new Player(blackId, props.getProperty("blackName"))
                : null;

        return new Room(
                props.getProperty("id"),
                white,
                black,
                props.getProperty("gameId"),
                RoomStatus.valueOf(props.getProperty("status")),
                Instant.parse(props.getProperty("createdAt"))
        );
    }

    private File toFile(String roomId) {
        return new File(root, roomId + ".properties");
    }
}
