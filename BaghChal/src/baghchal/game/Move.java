package baghchal.game;

public final class Move {
    public final int fromRow;
    public final int fromCol;
    public final int toRow;
    public final int toCol;
    public final int capRow;
    public final int capCol;
    public final boolean isPlacement;
    public final boolean isCapture;

    private Move(int fromRow, int fromCol, int toRow, int toCol,
                 int capRow, int capCol, boolean isPlacement, boolean isCapture) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.capRow = capRow;
        this.capCol = capCol;
        this.isPlacement = isPlacement;
        this.isCapture = isCapture;
    }

    public static Move placement(int toRow, int toCol) {
        return new Move(-1, -1, toRow, toCol, -1, -1, true, false);
    }

    public static Move slide(int fromRow, int fromCol, int toRow, int toCol) {
        return new Move(fromRow, fromCol, toRow, toCol, -1, -1, false, false);
    }

    public static Move capture(int fromRow, int fromCol, int toRow, int toCol, int capRow, int capCol) {
        return new Move(fromRow, fromCol, toRow, toCol, capRow, capCol, false, true);
    }

    public String toNotation() {
        String cols = "ABCDE";
        if (isPlacement) {
            return "G+" + cols.charAt(toCol) + (5 - toRow);
        }
        String arrow = isCapture ? "x" : "->";
        return cols.charAt(fromCol) + "" + (5 - fromRow) + arrow + cols.charAt(toCol) + (5 - toRow);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Move)) return false;
        Move m = (Move) o;
        return fromRow == m.fromRow && fromCol == m.fromCol
                && toRow == m.toRow && toCol == m.toCol
                && capRow == m.capRow && capCol == m.capCol
                && isPlacement == m.isPlacement && isCapture == m.isCapture;
    }

    @Override
    public int hashCode() {
        int r = fromRow + 2;
        r = 31 * r + (fromCol + 2);
        r = 31 * r + toRow;
        r = 31 * r + toCol;
        r = 31 * r + (isCapture ? 1 : 0);
        r = 31 * r + (isPlacement ? 2 : 0);
        return r;
    }

    @Override
    public String toString() {
        return toNotation();
    }
}
