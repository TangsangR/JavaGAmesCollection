package baghchal.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure Bagh Chal rules engine and board state.
 * 5x5 Alquerque-style board: 25 intersections, 56 connecting edges.
 * Diagonals exist only on intersections where (row + col) % 2 == 0.
 */
public final class GameState {
    public static final int SIZE = 5;
    public static final int TOTAL_GOATS = 20;
    public static final int CAPTURES_TO_WIN = 5;
    public static final int REPETITION_LIMIT = 3;

    public enum Status {
        PLAYING,
        TIGER_WIN,
        GOAT_WIN,
        DRAW
    }

    private final Piece[][] board = new Piece[SIZE][SIZE];
    private Piece turn = Piece.GOAT; // Goats move first in standard Bagh Chal
    private int goatsInReserve = TOTAL_GOATS;
    private int goatsCaptured = 0;
    private Status status = Status.PLAYING;
    private String statusReason = "";
    private int moveCount = 0;
    private final Map<String, Integer> positionCounts = new HashMap<>();

    // Precomputed orthogonal and diagonal directions
    private static final int[][] ORTHO_DIRS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final int[][] ALL_DIRS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    public GameState() {
        reset();
    }

    public void reset() {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                board[r][c] = Piece.EMPTY;
            }
        }
        // Tigers start at the four corners
        board[0][0] = Piece.TIGER;
        board[0][4] = Piece.TIGER;
        board[4][0] = Piece.TIGER;
        board[4][4] = Piece.TIGER;

        turn = Piece.GOAT;
        goatsInReserve = TOTAL_GOATS;
        goatsCaptured = 0;
        status = Status.PLAYING;
        statusReason = "";
        moveCount = 0;
        positionCounts.clear();
        recordPosition();
    }

    public GameState copy() {
        GameState s = new GameState();
        for (int r = 0; r < SIZE; r++) {
            System.arraycopy(this.board[r], 0, s.board[r], 0, SIZE);
        }
        s.turn = this.turn;
        s.goatsInReserve = this.goatsInReserve;
        s.goatsCaptured = this.goatsCaptured;
        s.status = this.status;
        s.statusReason = this.statusReason;
        s.moveCount = this.moveCount;
        s.positionCounts.putAll(this.positionCounts);
        return s;
    }

    public static boolean inBounds(int r, int c) {
        return r >= 0 && r < SIZE && c >= 0 && c < SIZE;
    }

    /** True if the intersection has diagonal lines drawn on the standard Bagh Chal board. */
    public static boolean hasDiagonals(int r, int c) {
        return ((r + c) & 1) == 0;
    }

    /** True if (r1,c1) and (r2,c2) are directly connected by a drawn line on the board. */
    public static boolean areAdjacent(int r1, int c1, int r2, int c2) {
        if (!inBounds(r1, c1) || !inBounds(r2, c2)) return false;
        int dr = Math.abs(r1 - r2);
        int dc = Math.abs(c1 - c2);
        if (dr == 0 && dc == 0) return false;
        if (dr + dc == 1) return true; // orthogonal
        if (dr == 1 && dc == 1) {
            return hasDiagonals(r1, c1) && hasDiagonals(r2, c2);
        }
        return false;
    }

    public static int[][] dirsFrom(int r, int c) {
        return hasDiagonals(r, c) ? ALL_DIRS : ORTHO_DIRS;
    }

    public Piece get(int r, int c) {
        return board[r][c];
    }

    public Piece getTurn() {
        return turn;
    }

    public int getGoatsInReserve() {
        return goatsInReserve;
    }

    public int getGoatsCaptured() {
        return goatsCaptured;
    }

    public int getGoatsOnBoard() {
        return TOTAL_GOATS - goatsInReserve - goatsCaptured;
    }

    public boolean isPlacementPhase() {
        return goatsInReserve > 0;
    }

    public Status getStatus() {
        return status;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public int getMoveCount() {
        return moveCount;
    }

    public int countTrappedTigers() {
        int trapped = 0;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] == Piece.TIGER && !hasLegalMovesForPiece(r, c, Piece.TIGER)) {
                    trapped++;
                }
            }
        }
        return trapped;
    }

    public List<Move> getLegalMoves() {
        return getLegalMoves(turn);
    }

    public List<Move> getLegalMoves(Piece player) {
        List<Move> moves = new ArrayList<>();
        if (status != Status.PLAYING) return moves;

        if (player == Piece.GOAT) {
            if (goatsInReserve > 0) {
                // Phase 1: Place a new goat on any empty intersection
                for (int r = 0; r < SIZE; r++) {
                    for (int c = 0; c < SIZE; c++) {
                        if (board[r][c] == Piece.EMPTY) {
                            moves.add(Move.placement(r, c));
                        }
                    }
                }
            } else {
                // Phase 2: Move one goat along a connected line to an empty adjacent intersection
                for (int r = 0; r < SIZE; r++) {
                    for (int c = 0; c < SIZE; c++) {
                        if (board[r][c] == Piece.GOAT) {
                            addSlideMoves(r, c, moves);
                        }
                    }
                }
            }
        } else if (player == Piece.TIGER) {
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    if (board[r][c] == Piece.TIGER) {
                        addCaptureMoves(r, c, moves);
                        addSlideMoves(r, c, moves);
                    }
                }
            }
        }
        return moves;
    }

    public List<Move> getLegalMovesForPiece(int r, int c, Piece piece) {
        List<Move> moves = new ArrayList<>();
        if (!inBounds(r, c) || board[r][c] != piece) return moves;
        if (piece == Piece.TIGER) {
            addCaptureMoves(r, c, moves);
            addSlideMoves(r, c, moves);
        } else if (piece == Piece.GOAT && goatsInReserve == 0) {
            addSlideMoves(r, c, moves);
        }
        return moves;
    }

    /** No-allocation legality check used by UI hot paths and end-condition checks. */
    public boolean hasLegalMovesForPiece(int r, int c, Piece piece) {
        if (!inBounds(r, c) || board[r][c] != piece) return false;
        if (piece == Piece.TIGER) {
            return hasCaptureMove(r, c) || hasSlideMove(r, c);
        } else if (piece == Piece.GOAT && goatsInReserve == 0) {
            return hasSlideMove(r, c);
        }
        return false;
    }

    private boolean hasSlideMove(int r, int c) {
        for (int[] d : dirsFrom(r, c)) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (inBounds(nr, nc) && board[nr][nc] == Piece.EMPTY) return true;
        }
        return false;
    }

    private boolean hasCaptureMove(int r, int c) {
        for (int[] d : dirsFrom(r, c)) {
            int mr = r + d[0];
            int mc = c + d[1];
            int lr = r + d[0] * 2;
            int lc = c + d[1] * 2;
            if (inBounds(mr, mc) && inBounds(lr, lc)
                    && board[mr][mc] == Piece.GOAT
                    && board[lr][lc] == Piece.EMPTY
                    && areAdjacent(r, c, mr, mc) && areAdjacent(mr, mc, lr, lc)) {
                return true;
            }
        }
        return false;
    }

    private void addSlideMoves(int r, int c, List<Move> out) {
        for (int[] d : dirsFrom(r, c)) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (inBounds(nr, nc) && board[nr][nc] == Piece.EMPTY) {
                out.add(Move.slide(r, c, nr, nc));
            }
        }
    }

    private void addCaptureMoves(int r, int c, List<Move> out) {
        for (int[] d : dirsFrom(r, c)) {
            int mr = r + d[0];
            int mc = c + d[1];
            int lr = r + d[0] * 2;
            int lc = c + d[1] * 2;
            if (inBounds(mr, mc) && inBounds(lr, lc)
                    && board[mr][mc] == Piece.GOAT
                    && board[lr][lc] == Piece.EMPTY) {
                // Verify straight line segment has valid diagonal connections if diagonal jump
                if (areAdjacent(r, c, mr, mc) && areAdjacent(mr, mc, lr, lc)) {
                    out.add(Move.capture(r, c, lr, lc, mr, mc));
                }
            }
        }
    }

    public boolean isLegalMove(Move m) {
        if (m == null || status != Status.PLAYING) return false;
        return getLegalMoves(turn).contains(m);
    }

    public void applyMove(Move m) {
        if (status != Status.PLAYING) return;
        if (m.isPlacement) {
            board[m.toRow][m.toCol] = Piece.GOAT;
            goatsInReserve--;
        } else if (m.isCapture) {
            Piece mover = board[m.fromRow][m.fromCol];
            board[m.fromRow][m.fromCol] = Piece.EMPTY;
            board[m.capRow][m.capCol] = Piece.EMPTY;
            board[m.toRow][m.toCol] = mover;
            goatsCaptured++;
        } else {
            Piece mover = board[m.fromRow][m.fromCol];
            board[m.fromRow][m.fromCol] = Piece.EMPTY;
            board[m.toRow][m.toCol] = mover;
        }

        turn = (turn == Piece.GOAT) ? Piece.TIGER : Piece.GOAT;
        moveCount++;
        evaluateEndCondition();
        if (goatsInReserve == 0) {
            recordPosition();
            if (status == Status.PLAYING && positionCounts.getOrDefault(positionKey(), 0) >= REPETITION_LIMIT) {
                status = Status.DRAW;
                statusReason = "Threefold repetition — match drawn!";
            }
        }
    }

    /** Fast lightweight move apply for AI search (skips repetition map allocation). */
    public void applyMoveFast(Move m) {
        if (m.isPlacement) {
            board[m.toRow][m.toCol] = Piece.GOAT;
            goatsInReserve--;
        } else if (m.isCapture) {
            Piece mover = board[m.fromRow][m.fromCol];
            board[m.fromRow][m.fromCol] = Piece.EMPTY;
            board[m.capRow][m.capCol] = Piece.EMPTY;
            board[m.toRow][m.toCol] = mover;
            goatsCaptured++;
        } else {
            Piece mover = board[m.fromRow][m.fromCol];
            board[m.fromRow][m.fromCol] = Piece.EMPTY;
            board[m.toRow][m.toCol] = mover;
        }
        turn = (turn == Piece.GOAT) ? Piece.TIGER : Piece.GOAT;
        moveCount++;
        evaluateEndCondition();
    }

    public void undoMoveFast(Move m) {
        moveCount--;
        turn = (turn == Piece.GOAT) ? Piece.TIGER : Piece.GOAT;
        status = Status.PLAYING;
        statusReason = "";
        if (m.isPlacement) {
            board[m.toRow][m.toCol] = Piece.EMPTY;
            goatsInReserve++;
        } else if (m.isCapture) {
            Piece mover = board[m.toRow][m.toCol];
            board[m.toRow][m.toCol] = Piece.EMPTY;
            board[m.capRow][m.capCol] = Piece.GOAT;
            board[m.fromRow][m.fromCol] = mover;
            goatsCaptured--;
        } else {
            Piece mover = board[m.toRow][m.toCol];
            board[m.toRow][m.toCol] = Piece.EMPTY;
            board[m.fromRow][m.fromCol] = mover;
        }
    }

    private void evaluateEndCondition() {
        if (goatsCaptured >= CAPTURES_TO_WIN) {
            status = Status.TIGER_WIN;
            statusReason = "Tigers captured " + CAPTURES_TO_WIN + " goats!";
            return;
        }
        // Check if Tigers are completely immobilized (Goats win)
        if (!hasAnyTigerMove()) {
            status = Status.GOAT_WIN;
            statusReason = "All 4 Tigers are completely trapped!";
            return;
        }
        // Rare case: in Phase 2 it's Goat's turn and no goat can move
        if (turn == Piece.GOAT && goatsInReserve == 0 && getLegalMoves(Piece.GOAT).isEmpty()) {
            status = Status.TIGER_WIN;
            statusReason = "All Goats are immobilized!";
        }
    }

    private boolean hasAnyTigerMove() {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] == Piece.TIGER && hasLegalMovesForPiece(r, c, Piece.TIGER)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void recordPosition() {
        String key = positionKey();
        positionCounts.put(key, positionCounts.getOrDefault(key, 0) + 1);
    }

    public String positionKey() {
        StringBuilder sb = new StringBuilder(28);
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Piece p = board[r][c];
                sb.append(p == Piece.EMPTY ? '.' : (p == Piece.TIGER ? 'T' : 'G'));
            }
        }
        sb.append(turn == Piece.TIGER ? 't' : 'g');
        sb.append(goatsInReserve);
        return sb.toString();
    }

    public String getPhaseLabel() {
        return isPlacementPhase()
                ? "Phase 1: Placement (" + goatsInReserve + " left)"
                : "Phase 2: Movement";
    }
}
