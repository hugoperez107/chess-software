package software.ulpgc.chess.architecture.model;

import java.util.Set;

public interface CastlingRights {
    static Set<CastlingRight> all() {
        return Set.of(CastlingRight.values());
    }

    boolean whiteCanCastleByKingSide();
    boolean whiteCanCastleByQueenSide();
    boolean blackCanCastleByKingSide();
    boolean blackCanCastleByQueenSide();
}
