package software.ulpgc.chess.architecture.model.castlingright;

import software.ulpgc.chess.architecture.model.CastlingRight;
import java.util.EnumSet;
import java.util.Set;

public final class SetCastlingRights {
    private final Set<CastlingRight> rights;

    public SetCastlingRights(Set<CastlingRight> rights) {
        this.rights = rights.isEmpty() ? EnumSet.noneOf(CastlingRight.class) : EnumSet.copyOf(rights);
    }

    public boolean has(CastlingRight right) {
        return rights.contains(right);
    }

    public SetCastlingRights without(CastlingRight right) {
        Set<CastlingRight> copy = EnumSet.copyOf(rights);
        copy.remove(right);
        return new SetCastlingRights(copy);
    }

    public String toFen() {
        if (rights.isEmpty()) return "-";
        StringBuilder sb = new StringBuilder();
        if (rights.contains(CastlingRight.WHITE_KING_SIDE))  sb.append('K');
        if (rights.contains(CastlingRight.WHITE_QUEEN_SIDE)) sb.append('Q');
        if (rights.contains(CastlingRight.BLACK_KING_SIDE))  sb.append('k');
        if (rights.contains(CastlingRight.BLACK_QUEEN_SIDE)) sb.append('q');
        return sb.toString();
    }
}
