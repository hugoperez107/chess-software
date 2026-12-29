package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomStatus;
import software.ulpgc.chess.architecture.ports.RoomStore;

import java.util.List;

public class ListRoomsOperation {
    private final RoomStore roomStore;

    public ListRoomsOperation(RoomStore roomStore) {
        this.roomStore = roomStore;
    }

    public List<Room> execute(boolean onlyWaiting) {
        List<Room> rooms = roomStore.findAll();
        if (!onlyWaiting) {
            return rooms;
        }
        return rooms.stream()
                .filter(room -> room.getStatus() == RoomStatus.WAITING)
                .toList();
    }
}

