package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.RoomStore;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

public class CreateRoomOperation {
    private final RoomStore roomStore;
    private final CreateGameOperation createGameOperation;

    public CreateRoomOperation(RoomStore roomStore, CreateGameOperation createGameOperation) {
        this.roomStore = Objects.requireNonNull(roomStore);
        this.createGameOperation = Objects.requireNonNull(createGameOperation);
    }

    public Room execute(String playerName) {
        Player whitePlayer = Player.create(playerName);
        String roomId = generateRoomCode();

        Operation.Output output = createGameOperation.execute(null);
        String gameId = new String(output.result(), StandardCharsets.UTF_8);

        Room room = Room.create(roomId, whitePlayer, gameId);
        roomStore.save(room);
        return room;
    }

    private String generateRoomCode() {
        return UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
