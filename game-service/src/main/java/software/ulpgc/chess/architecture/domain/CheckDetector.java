package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.domain.rules.PieceMovementRule;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.State;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.HashMap;
import java.util.Map;

public class CheckDetector {

    public boolean isInCheck(Position position, Color side) {
        Piece king = side == Color.White ? Piece.WhiteKing : Piece.BlackKing;
        Square kingSquare = position.board().find(king).orElse(null);
        if (kingSquare == null) return false;

        Color opponent = side == Color.White ? Color.Black : Color.White;
        // Simulamos que es el turno del rival para poder reutilizar PieceMovementRule tal cual
        Position opponentTurnPosition = new Position(
                position.board(),
                new State(opponent, position.state().castlingRights())
        );
        Rule movementRule = new PieceMovementRule(opponentTurnPosition);

        for (Map.Entry<Square, Piece> entry : position.board().pieces().entrySet()) {
            Piece piece = entry.getValue();
            if (piece.color() == opponent) {
                Move attack = new Move(entry.getKey(), kingSquare);
                if (movementRule.isLegal(attack)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean hasLegalMoves(Position position, Color side) {
        MoveValidator validator = new MoveValidator(position);
        String files = "abcdefgh";

        for (Map.Entry<Square, Piece> entry : position.board().pieces().entrySet()) {
            if (entry.getValue().color() != side) continue;
            Square from = entry.getKey();

            for (int r = 1; r <= 8; r++) {
                for (int f = 0; f < 8; f++) {
                    Square to = Square.at("" + files.charAt(f) + r);
                    Move candidate = new Move(from, to);
                    if (validator.isLegal(candidate)) {
                        Position next = position.apply(candidate, null);
                        if (!isInCheck(next, side)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public boolean isThreefoldRepetition(Game game) {
        Map<String, Integer> counts = new HashMap<>();
        Position current = Position.starting();
        String initialKey = positionKey(current.toFen());
        counts.put(initialKey, 1);

        for (Move move : game.moves()) {
            current = current.apply(move, move.promotion());
            String key = positionKey(current.toFen());
            int count = counts.merge(key, 1, Integer::sum);
            if (count >= 3) {
                return true;
            }
        }
        return false;
    }

    private String positionKey(String fen) {
        String[] parts = fen.split(" ");
        return parts[0] + " " + parts[1] + " " + parts[2] + " " + parts[3];
    }


    public String statusOf(Game game) {
        Position position = game.position();
        String baseStatus = statusOf(position);
        if ("CHECKMATE".equals(baseStatus) || "STALEMATE".equals(baseStatus) || "DRAW_50_MOVES".equals(baseStatus)) {
            return baseStatus;
        }
        if (isThreefoldRepetition(game)) {
            return "DRAW_THREEFOLD";
        }
        return baseStatus;
    }

    public String statusOf(Position position) {
        Color sideToMove = position.state().side();
        boolean inCheck = isInCheck(position, sideToMove);
        boolean canMove = hasLegalMoves(position, sideToMove);

        if (inCheck && !canMove) return "CHECKMATE";
        if (!inCheck && !canMove) return "STALEMATE";
        if (position.state().halfMoveClock() >= 100) return "DRAW_50_MOVES";
        if (inCheck) return "CHECK";
        return "ACTIVE";
    }

}

