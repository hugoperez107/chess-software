package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.domain.rules.*;
import software.ulpgc.chess.architecture.domain.rules.piecemoves.CastlingRule;
import software.ulpgc.chess.architecture.domain.rules.piecemoves.EnPassantRule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.MoveException;
import software.ulpgc.chess.architecture.model.Observer;
import software.ulpgc.chess.architecture.model.Position;

import java.util.List;

public class MoveValidator implements Observer {
    private final Position position;
    private final List<Rule> rules;

    public MoveValidator(Position position) {
        this.position = position;
        this.rules = createRulesFor(position);
    }

    private List<Rule> createRulesFor(Position position) {
        Rule pieceMovement = new PieceMovementRule(position);
        Rule castling = new CastlingRule(position);
        Rule enPassant = new EnPassantRule(position);

        Rule allowedMovement = move ->
                pieceMovement.isLegal(move)
                        || castling.isLegal(move)
                        || enPassant.isLegal(move);

        return List.of(
                new DifferentSquareRule(),
                new MovingPieceExistsRule(position),
                new OpponentCaptureRule(position),
                allowedMovement,
                new DoesNotExposeKingRule(position)
        );
    }

    public boolean isLegal(Move move) {
        return rules.stream().allMatch(r -> r.isLegal(move));
    }

    @Override
    public void check(Move move) throws MoveException {
        if (isLegal(move)) return;
        throw new MoveException("...");
    }
}
