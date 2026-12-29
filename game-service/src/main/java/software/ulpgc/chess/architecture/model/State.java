package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.Set;

public record State(
        Color side,
        Set<CastlingRight> castlingRights,
        Square enPassantTarget,
        int halfMoveClock,
        int fullMoveNumber
) {

    public State(Color side, Set<CastlingRight> castlingRights) {
        this(side, castlingRights, null, 0, 1);
    }

    public static State starting() {
        return new State(Color.White, CastlingRight.all(), null, 0, 1);
    }
}
