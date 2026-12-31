package software.ulpgc.chess.architecture.domain;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Square;

import static org.junit.jupiter.api.Assertions.*;

class CheckDetectorTest {
    private final CheckDetector detector = new CheckDetector();

    @Test
    void detectsStalemate() {
        Position pos = Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1");
        assertEquals("STALEMATE", detector.statusOf(pos));
    }

    @Test
    void detectsCheckmate() {
        Position pos = Position.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3");
        assertEquals("CHECKMATE", detector.statusOf(pos));
    }

    @Test
    void detectsDrawByFiftyMoves() {
        Position pos = Position.fromFen("8/8/8/8/8/4k3/8/4K2R w - - 100 60");
        assertEquals("DRAW_50_MOVES", detector.statusOf(pos));
    }

    @Test
    void detectsThreefoldRepetition() {
        Game game = new Game(Position.starting());
        // Caballos salen y vuelven dos veces para repetir la posición inicial tres veces
        game.add(new Move(Square.at("g1"), Square.at("f3")));
        game.add(new Move(Square.at("g8"), Square.at("f6")));
        game.add(new Move(Square.at("f3"), Square.at("g1")));
        game.add(new Move(Square.at("f6"), Square.at("g8")));

        game.add(new Move(Square.at("g1"), Square.at("f3")));
        game.add(new Move(Square.at("g8"), Square.at("f6")));
        game.add(new Move(Square.at("f3"), Square.at("g1")));
        game.add(new Move(Square.at("f6"), Square.at("g8")));

        assertEquals("DRAW_THREEFOLD", detector.statusOf(game));
    }
}
