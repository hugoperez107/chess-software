package software.ulpgc.chess.architecture.operations;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.infrastructure.adapters.persistence.JsonGameDeserializer;
import software.ulpgc.chess.infrastructure.adapters.persistence.JsonGameSerializer;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AddMoveOperationTest {

    @Test
    void appliesPromotionFromInput() {
        Map<String, String> memory = new HashMap<>();
        GameStore store = new GameStore() {
            @Override public void save(String id, String data) { memory.put(id, data); }
            @Override public String load(String id) { return memory.get(id); }
            @Override public void delete(String id) { memory.remove(id); }
        };

        var serializer = new JsonGameSerializer();
        var deserializer = new JsonGameDeserializer();
        Game initial = new Game(Position.fromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1"));
        store.save("g1", serializer.serialize(initial));

        AddMoveOperation op = new AddMoveOperation(store, serializer, deserializer);
        Map<String, String> params = Map.of("id", "g1", "from", "a7", "to", "a8", "promotion", "R");
        Operation.Output out = op.execute(params::get);

        assertEquals(200, out.status());
        String saved = store.load("g1");
        assertTrue(saved.contains("\"promotion\":\"R\""));
    }
}
