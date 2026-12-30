package software.ulpgc.chess.infrastructure.adapters.persistence;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Square;
import software.ulpgc.chess.architecture.ports.GameDeserializer;
import software.ulpgc.chess.infrastructure.adapters.persistence.JsonGameSerializer.GameDto;

import java.util.List;

public class JsonGameDeserializer implements GameDeserializer {
    private final Gson gson = new Gson();

    @Override
    public Game deserialize(String data) {
        if (data == null || data.isBlank()) {
            return new Game(Position.starting());
        }
        GameDto dto = gson.fromJson(data, GameDto.class);
        List<Move> moves = dto.moves() == null
                ? List.of()
                : dto.moves().stream()
                .map(m -> new Move(Square.at(m.from()), Square.at(m.to()), m.promotion()))
                .toList();
        return new Game(Position.fromFen(dto.fen()), moves);
    }
}
