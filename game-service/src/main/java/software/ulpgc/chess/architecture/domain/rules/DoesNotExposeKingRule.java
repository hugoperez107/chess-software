package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.CheckDetector;
import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;

public class DoesNotExposeKingRule implements Rule {
    private final Position position;
    private final CheckDetector detector = new CheckDetector();

    public DoesNotExposeKingRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        try {
            Position after = position.apply(move, null);
            return !detector.isInCheck(after, position.state().side());
        } catch (RuntimeException e) {
            return false;
        }
    }
}

