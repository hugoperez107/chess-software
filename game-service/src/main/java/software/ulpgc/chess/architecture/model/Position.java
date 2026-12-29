package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.domain.CheckDetector;
import software.ulpgc.chess.architecture.domain.rules.PieceMovementRule;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static software.ulpgc.chess.architecture.model.board.Piece.*;

public record Position(Board board, State state) {
    public static final String STARTING_FEN =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    public static Position starting() {
        return new Position(Board.starting(), State.starting());
    }

    public static Position fromFen(String fen) {
        String[] parts = fen.split(" ");
        String[] ranks = parts[0].split("/");
        Map<Square, Piece> pieces = new HashMap<>();

        for (int r = 0; r < 8; r++) {
            int file = 0;
            int rankNumber = 8 - r;
            for (char ch : ranks[r].toCharArray()) {
                if (Character.isDigit(ch)) {
                    file += ch - '0';
                } else {
                    Square sq = Square.at("" + (char) ('a' + file) + rankNumber);
                    pieces.put(sq, pieceFromFen(ch));
                    file++;
                }
            }
        }

        Color side = "w".equals(parts[1]) ? Color.White : Color.Black;
        Set<CastlingRight> castling = new HashSet<>();
        if (parts.length > 2) {
            if (parts[2].contains("K")) castling.add(CastlingRight.WHITE_KING_SIDE);
            if (parts[2].contains("Q")) castling.add(CastlingRight.WHITE_QUEEN_SIDE);
            if (parts[2].contains("k")) castling.add(CastlingRight.BLACK_KING_SIDE);
            if (parts[2].contains("q")) castling.add(CastlingRight.BLACK_QUEEN_SIDE);
        }

        Square enPassantTarget = (parts.length > 3 && !"-".equals(parts[3]))
                ? Square.at(parts[3])
                : null;
        int halfMoveClock = (parts.length > 4) ? Integer.parseInt(parts[4]) : 0;
        int fullMoveNumber = (parts.length > 5) ? Integer.parseInt(parts[5]) : 1;

        return new Position(new Board(pieces), new State(side, castling, enPassantTarget, halfMoveClock, fullMoveNumber));
    }

    public Position apply(Move move) {
        return apply(move, null);
    }

    public Position apply(Move move, String promotion) {
        Piece piece = board.pieceAt(move.from())
                .orElseThrow(() -> new IllegalArgumentException("No piece at " + move.from().value()));

        boolean isWhitePiece = piece.name().startsWith("White");
        if ((state.side() == Color.White && !isWhitePiece) || (state.side() == Color.Black && isWhitePiece)) {
            throw new IllegalStateException("Piece at " + move.from().value() + " does not belong to side to move");
        }

        var targetOpt = board.pieceAt(move.to());
        boolean isCapture = targetOpt.isPresent();
        if (isCapture) {
            boolean isWhiteTarget = targetOpt.get().name().startsWith("White");
            if (isWhitePiece == isWhiteTarget) {
                throw new IllegalArgumentException("Cannot capture your own piece at " + move.to().value());
            }
        }

        // Captura al paso
        boolean isEnPassantCapture = piece.isPawn()
                && !isCapture
                && state.enPassantTarget() != null
                && move.to().equals(state.enPassantTarget())
                && move.from().fileIndex() != move.to().fileIndex();

        if (isEnPassantCapture) {
            isCapture = true;
        }

        Piece pieceToPlace = piece;
        if (piece.isPawn()) {
            int toRank = move.to().rankIndex();
            if ((isWhitePiece && toRank == 7) || (!isWhitePiece && toRank == 0)) {
                String code = (promotion == null || promotion.isBlank()) ? "Q" : promotion.toUpperCase();
                pieceToPlace = switch (code) {
                    case "R" -> isWhitePiece ? WhiteRook : BlackRook;
                    case "B" -> isWhitePiece ? WhiteBishop : BlackBishop;
                    case "N" -> isWhitePiece ? WhiteKnight : BlackKnight;
                    default  -> isWhitePiece ? WhiteQueen : BlackQueen;
                };
            }
        }

        Map<Square, Piece> nextPieces = new HashMap<>(board.pieces());
        nextPieces.remove(move.from());
        nextPieces.put(move.to(), pieceToPlace);

        if (isEnPassantCapture) {
            String files = "abcdefgh";
            Square capturedPawnSq = Square.at("" + files.charAt(move.to().fileIndex()) + (move.from().rankIndex() + 1));
            nextPieces.remove(capturedPawnSq);
        }

        // Enroque: mover también la torre
        if (piece == WhiteKing && move.from().value().equals("e1")) {
            if (move.to().value().equals("g1")) {
                nextPieces.remove(Square.at("h1"));
                nextPieces.put(Square.at("f1"), WhiteRook);
            } else if (move.to().value().equals("c1")) {
                nextPieces.remove(Square.at("a1"));
                nextPieces.put(Square.at("d1"), WhiteRook);
            }
        } else if (piece == BlackKing && move.from().value().equals("e8")) {
            if (move.to().value().equals("g8")) {
                nextPieces.remove(Square.at("h8"));
                nextPieces.put(Square.at("f8"), BlackRook);
            } else if (move.to().value().equals("c8")) {
                nextPieces.remove(Square.at("a8"));
                nextPieces.put(Square.at("d8"), BlackRook);
            }
        }

        // Actualizar derechos de enroque
        Set<CastlingRight> nextCastling = new HashSet<>(state.castlingRights());
        if (piece == WhiteKing) {
            nextCastling.remove(CastlingRight.WHITE_KING_SIDE);
            nextCastling.remove(CastlingRight.WHITE_QUEEN_SIDE);
        } else if (piece == BlackKing) {
            nextCastling.remove(CastlingRight.BLACK_KING_SIDE);
            nextCastling.remove(CastlingRight.BLACK_QUEEN_SIDE);
        }
        String fromVal = move.from().value();
        String toVal = move.to().value();
        if ("h1".equals(fromVal) || "h1".equals(toVal)) nextCastling.remove(CastlingRight.WHITE_KING_SIDE);
        if ("a1".equals(fromVal) || "a1".equals(toVal)) nextCastling.remove(CastlingRight.WHITE_QUEEN_SIDE);
        if ("h8".equals(fromVal) || "h8".equals(toVal)) nextCastling.remove(CastlingRight.BLACK_KING_SIDE);
        if ("a8".equals(fromVal) || "a8".equals(toVal)) nextCastling.remove(CastlingRight.BLACK_QUEEN_SIDE);

        // Nuevo objetivo de captura al paso
        Square nextEnPassant = null;
        if (piece.isPawn() && Math.abs(move.to().rankIndex() - move.from().rankIndex()) == 2) {
            int midRank = (move.from().rankIndex() + move.to().rankIndex()) / 2 + 1;
            String files = "abcdefgh";
            nextEnPassant = Square.at("" + files.charAt(move.from().fileIndex()) + midRank);
        }

        // Regla de los 50 movimientos (100 medios movimientos)
        int nextHalfMove = (piece.isPawn() || isCapture) ? 0 : state.halfMoveClock() + 1;
        int nextFullMove = state.side() == Color.Black ? state.fullMoveNumber() + 1 : state.fullMoveNumber();

        Color nextSide = state.side() == Color.White ? Color.Black : Color.White;
        State nextState = new State(nextSide, nextCastling, nextEnPassant, nextHalfMove, nextFullMove);
        return new Position(new Board(nextPieces), nextState);
    }

    public String toFen() {
        return toFen(state.fullMoveNumber());
    }

    public String toFen(int fullMove) {
        StringBuilder sb = new StringBuilder();
        for (int rankNumber = 8; rankNumber >= 1; rankNumber--) {
            int empty = 0;
            for (char file = 'a'; file <= 'h'; file++) {
                Square sq = Square.at("" + file + rankNumber);
                var pieceOpt = board.pieceAt(sq);
                if (pieceOpt.isEmpty()) {
                    empty++;
                } else {
                    if (empty > 0) {
                        sb.append(empty);
                        empty = 0;
                    }
                    sb.append(pieceToFen(pieceOpt.get()));
                }
            }
            if (empty > 0) sb.append(empty);
            if (rankNumber > 1) sb.append('/');
        }

        String turn = state.side() == Color.White ? "w" : "b";
        StringBuilder castling = new StringBuilder();
        if (state.castlingRights().contains(CastlingRight.WHITE_KING_SIDE)) castling.append('K');
        if (state.castlingRights().contains(CastlingRight.WHITE_QUEEN_SIDE)) castling.append('Q');
        if (state.castlingRights().contains(CastlingRight.BLACK_KING_SIDE)) castling.append('k');
        if (state.castlingRights().contains(CastlingRight.BLACK_QUEEN_SIDE)) castling.append('q');
        String castlingStr = castling.isEmpty() ? "-" : castling.toString();
        String enPassantStr = state.enPassantTarget() != null ? state.enPassantTarget().value() : "-";

        return sb + " " + turn + " " + castlingStr + " " + enPassantStr + " " + state.halfMoveClock() + " " + fullMove;
    }

    public boolean canCastleKingSide() {
        return state.side() == Color.White
                ? state.castlingRights().contains(CastlingRight.WHITE_KING_SIDE)
                : state.castlingRights().contains(CastlingRight.BLACK_KING_SIDE);
    }

    public boolean canCastleQueenside() {
        return state.side() == Color.White
                ? state.castlingRights().contains(CastlingRight.WHITE_QUEEN_SIDE)
                : state.castlingRights().contains(CastlingRight.BLACK_QUEEN_SIDE);
    }

    public boolean isInCheck() {
        return new CheckDetector().isInCheck(this, state.side());
    }

    public boolean isSquareAttacked(Square targetSquare) {
        Color opponent = state.side() == Color.White ? Color.Black : Color.White;
        Position opponentTurn = new Position(board, new State(opponent, state.castlingRights()));
        PieceMovementRule rule = new PieceMovementRule(opponentTurn);
        for (Map.Entry<Square, Piece> entry : board.pieces().entrySet()) {
            if (entry.getValue().color() == opponent) {
                if (rule.isLegal(new Move(entry.getKey(), targetSquare))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Piece pieceFromFen(char ch) {
        return switch (ch) {
            case 'P' -> WhitePawn;
            case 'N' -> WhiteKnight;
            case 'B' -> WhiteBishop;
            case 'R' -> WhiteRook;
            case 'Q' -> WhiteQueen;
            case 'K' -> WhiteKing;
            case 'p' -> BlackPawn;
            case 'n' -> BlackKnight;
            case 'b' -> BlackBishop;
            case 'r' -> BlackRook;
            case 'q' -> BlackQueen;
            case 'k' -> BlackKing;
            default -> throw new IllegalArgumentException("Invalid FEN piece: " + ch);
        };
    }

    private static char pieceToFen(Piece piece) {
        return switch (piece) {
            case WhitePawn -> 'P';
            case WhiteKnight -> 'N';
            case WhiteBishop -> 'B';
            case WhiteRook -> 'R';
            case WhiteQueen -> 'Q';
            case WhiteKing -> 'K';
            case BlackPawn -> 'p';
            case BlackKnight -> 'n';
            case BlackBishop -> 'b';
            case BlackRook -> 'r';
            case BlackQueen -> 'q';
            case BlackKing -> 'k';
        };
    }
}
