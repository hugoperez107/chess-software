package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.RoomStore;

import java.util.NoSuchElementException;

public class RetrieveRoomOperation {
    private final RoomStore roomStore;

    public RetrieveRoomOperation(RoomStore roomStore) {
        this.roomStore = roomStore;
    }

    public Room execute(String roomId) {
        return roomStore.findById(roomId)
                .orElseThrow(() -> new NoSuchElementException("Sala no encontrada: " + roomId));
    }
}

