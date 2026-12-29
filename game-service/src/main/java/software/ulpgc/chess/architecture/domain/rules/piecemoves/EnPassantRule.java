package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

public class EnPassantRule implements Rule {
    private final Position position;

    public EnPassantRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        Square enPassantTarget = position.state().enPassantTarget();
        if (enPassantTarget == null || !move.to().equals(enPassantTarget)) {
            return false;
        }
        if (position.board().pieceAt(move.to()).isPresent()) {
            return false;
        }

        Piece piece = position.board().pieceAt(move.from()).orElse(null);
        if (piece == null || !piece.isPawn()) {
            return false;
        }

        int fileDiff = Math.abs(move.to().fileIndex() - move.from().fileIndex());
        int rankDiff = move.to().rankIndex() - move.from().rankIndex();
        int expectedDir = piece.color() == Color.White ? 1 : -1;

        return fileDiff == 1 && rankDiff == expectedDir;
    }
}
