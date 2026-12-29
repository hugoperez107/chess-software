package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.model.Room;

import java.util.List;
import java.util.Optional;

public interface RoomStore {
    void save(Room room);
    Optional<Room> findById(String roomId);
    List<Room> findAll();
    void delete(String roomId);
}

