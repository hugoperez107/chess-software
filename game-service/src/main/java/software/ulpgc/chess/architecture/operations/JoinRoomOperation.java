package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.RoomStore;

import java.util.NoSuchElementException;

public class JoinRoomOperation {
    private final RoomStore roomStore;

    public JoinRoomOperation(RoomStore roomStore) {
        this.roomStore = roomStore;
    }

    public Room execute(String roomId, String playerName) {
        Room room = roomStore.findById(roomId)
                .orElseThrow(() -> new NoSuchElementException("Sala no encontrada: " + roomId));

        Player blackPlayer = Player.create(playerName);
        room.join(blackPlayer);
        roomStore.save(room);
        return room;
    }
}
