package software.ulpgc.chess.architecture.model;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

import static org.junit.jupiter.api.Assertions.*;

class PositionTest {

    @Test
    void promotesToRequestedPieceAndDefaultsToQueen() {
        Position pos = Position.fromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1");

        Position toBishop = pos.apply(new Move(Square.at("a7"), Square.at("a8"), "B"), "B");
        assertEquals(Piece.WhiteBishop, toBishop.board().pieceAt(Square.at("a8")).orElseThrow());

        Position toDefault = pos.apply(new Move(Square.at("a7"), Square.at("a8")), null);
        assertEquals(Piece.WhiteQueen, toDefault.board().pieceAt(Square.at("a8")).orElseThrow());
    }

    @Test
    void handlesEnPassantCapture() {
        Position pos = Position.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1");
        Position next = pos.apply(new Move(Square.at("e5"), Square.at("d6")), null);

        assertEquals(Piece.WhitePawn, next.board().pieceAt(Square.at("d6")).orElseThrow());
        assertTrue(next.board().pieceAt(Square.at("d5")).isEmpty());
    }

    @Test
    void handlesWhiteKingSideCastling() {
        Position pos = Position.fromFen("4k3/8/8/8/8/8/8/4K2R w K - 0 1");
        Position next = pos.apply(new Move(Square.at("e1"), Square.at("g1")), null);

        assertEquals(Piece.WhiteKing, next.board().pieceAt(Square.at("g1")).orElseThrow());
        assertEquals(Piece.WhiteRook, next.board().pieceAt(Square.at("f1")).orElseThrow());
        assertTrue(next.board().pieceAt(Square.at("h1")).isEmpty());
        assertFalse(next.state().castlingRights().contains(CastlingRight.WHITE_KING_SIDE));
    }

    @Test
    void rejectsMovingOpponentsPiece() {
        Position pos = Position.starting();
        assertThrows(IllegalStateException.class,
                () -> pos.apply(new Move(Square.at("e7"), Square.at("e5")), null));
    }
}
