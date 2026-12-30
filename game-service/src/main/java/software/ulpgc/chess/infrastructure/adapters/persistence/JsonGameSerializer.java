package software.ulpgc.chess.infrastructure.adapters.persistence;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.ports.GameSerializer;

import java.util.List;

public class JsonGameSerializer implements GameSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(Game game) {
        int fullMove = (game.moves().size() / 2) + 1;
        String fen = game.position().toFen(fullMove);
        List<StoredMove> storedMoves = game.moves().stream()
                .map(m -> new StoredMove(m.from().value(), m.to().value(), m.promotion()))
                .toList();
        return gson.toJson(new GameDto(fen, storedMoves));
    }

    public record GameDto(String fen, List<StoredMove> moves) {}
    public record StoredMove(String from, String to, String promotion) {}
}
