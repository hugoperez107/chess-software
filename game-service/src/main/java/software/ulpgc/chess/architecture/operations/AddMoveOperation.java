package software.ulpgc.chess.architecture.operations;

import org.jetbrains.annotations.NotNull;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.domain.MoveValidator;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.MoveException;
import software.ulpgc.chess.architecture.model.board.Square;
import software.ulpgc.chess.architecture.ports.GameDeserializer;
import software.ulpgc.chess.architecture.ports.GameSerializer;
import software.ulpgc.chess.architecture.ports.GameStore;

public class AddMoveOperation implements Operation {
    private final GameStore store;
    private final GameSerializer serializer;
    private final GameDeserializer deserializer;

    public AddMoveOperation(GameStore store, GameSerializer serializer, GameDeserializer deserializer) {
        this.store = store;
        this.serializer = serializer;
        this.deserializer = deserializer;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id");
        Game game = deserializer.deserialize(store.load(id));
        String promotion = input.get("promotion");
        Move move = new Move(fromIn(input), toIn(input), promotion);
        game.add(new MoveValidator(game.position()));

        try {
            String json = serializer.serialize(game.add(move));
            store.save(id, json);
            return output(200, json);
        } catch (MoveException | IllegalArgumentException | IllegalStateException e) {
            return output(400, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private Output output(int status, String body) {
        return new Output() {
            @Override
            public int status() {
                return status;
            }

            @Override
            public byte[] result() {
                return body.getBytes();
            }
        };
    }

    @NotNull
    private static Square toIn(Input input) {
        return Square.at(input.get("to"));
    }

    @NotNull
    private static Square fromIn(Input input) {
        return Square.at(input.get("from"));
    }
}
