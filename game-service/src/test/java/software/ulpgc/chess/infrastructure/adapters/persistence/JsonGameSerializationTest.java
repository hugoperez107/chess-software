package software.ulpgc.chess.infrastructure.adapters.persistence;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

import static org.junit.jupiter.api.Assertions.*;

class JsonGameSerializationTest {
    private final JsonGameSerializer serializer = new JsonGameSerializer();
    private final JsonGameDeserializer deserializer = new JsonGameDeserializer();

    @Test
    void preservesPromotionFieldInRoundTrip() {
        Game game = new Game(Position.fromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1"));
        game.add(new Move(Square.at("a7"), Square.at("a8"), "N"));

        String json = serializer.serialize(game);
        Game restored = deserializer.deserialize(json);

        assertEquals("N", restored.moves().get(0).promotion());
        assertEquals(Piece.WhiteKnight, restored.position().board().pieceAt(Square.at("a8")).orElseThrow());
    }

    @Test
    void deserializesLegacyMovesWithoutPromotionField() {
        String legacyJson = """
                {"fen":"rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1","moves":[{"from":"e2","to":"e4"}]}
                """;
        Game restored = deserializer.deserialize(legacyJson);

        assertEquals(1, restored.moves().size());
        assertNull(restored.moves().get(0).promotion());
    }

    @Test
    void blankInputReturnsStartingPosition() {
        Game game = deserializer.deserialize("");
        assertEquals(Position.STARTING_FEN, game.position().toFen());
        assertTrue(game.moves().isEmpty());
    }
}
