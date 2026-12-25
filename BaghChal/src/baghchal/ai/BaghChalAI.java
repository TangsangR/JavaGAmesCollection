package baghchal.ai;

import baghchal.game.Difficulty;
import baghchal.game.GameState;
import baghchal.game.Move;
import baghchal.game.Piece;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Alpha-Beta Minimax AI for Bagh Chal.
 * Evaluates board positions from the Tiger's perspective (positive = Tiger advantage,
 * negative = Goat advantage).
 */
public final class BaghChalAI {
    private static final int INF = 1_000_000;
    private static final int WIN_SCORE = 100_000;

    // Positional weights favoring center and diagonal hub nodes
    private static final int[][] NODE_WEIGHT = {
            {4, 1, 3, 1, 4},
            {1, 6, 3, 6, 1},
            {3, 3, 8, 3, 3},
            {1, 6, 3, 6, 1},
            {4, 1, 3, 1, 4}
    };

    private final Random rng = new Random();

    public Move chooseMove(GameState original, Difficulty difficulty) {
        GameState state = original.copy();
        List<Move> moves = state.getLegalMoves();
        if (moves.isEmpty()) return null;
        if (moves.size() == 1) return moves.get(0);

        boolean maximizing = (state.getTurn() == Piece.TIGER);
        int depth = difficulty.depth;
        // Slightly reduce depth during wide Phase 1 placement branching to keep AI snappy
        if (state.isPlacementPhase() && depth >= 5) {
            depth = 4;
        }

        orderMoves(state, moves);

        Move bestMove = moves.get(0);
        int bestScore = maximizing ? -INF : INF;
        int alpha = -INF;
        int beta = INF;

        for (Move m : moves) {
            state.applyMoveFast(m);
            int score = alphabeta(state, depth - 1, alpha, beta, !maximizing);
            state.undoMoveFast(m);

            // Add tiny tie-break noise so games stay varied
            int jitter = (difficulty == Difficulty.EASY)
                    ? rng.nextInt(140) - 70
                    : rng.nextInt(9) - 4;
            int adjScore = score + jitter;

            if (maximizing) {
                if (adjScore > bestScore) {
                    bestScore = adjScore;
                    bestMove = m;
                }
                if (score > alpha) alpha = score;
            } else {
                if (adjScore < bestScore) {
                    bestScore = adjScore;
                    bestMove = m;
                }
                if (score < beta) beta = score;
            }
        }
        return bestMove;
    }

    private int alphabeta(GameState state, int depth, int alpha, int beta, boolean maximizing) {
        GameState.Status st = state.getStatus();
        if (st == GameState.Status.TIGER_WIN) return WIN_SCORE + depth * 100;
        if (st == GameState.Status.GOAT_WIN) return -WIN_SCORE - depth * 100;
        if (st == GameState.Status.DRAW) return 0;
        if (depth <= 0) return evaluate(state);

        List<Move> moves = state.getLegalMoves();
        if (moves.isEmpty()) {
            return state.getTurn() == Piece.TIGER ? -WIN_SCORE : WIN_SCORE;
        }
        orderMoves(state, moves);

        if (maximizing) {
            int maxEval = -INF;
            for (Move m : moves) {
                state.applyMoveFast(m);
                int eval = alphabeta(state, depth - 1, alpha, beta, false);
                state.undoMoveFast(m);
                if (eval > maxEval) maxEval = eval;
                if (eval > alpha) alpha = eval;
                if (beta <= alpha) break;
            }
            return maxEval;
        } else {
            int minEval = INF;
            for (Move m : moves) {
                state.applyMoveFast(m);
                int eval = alphabeta(state, depth - 1, alpha, beta, true);
                state.undoMoveFast(m);
                if (eval < minEval) minEval = eval;
                if (eval < beta) beta = eval;
                if (beta <= alpha) break;
            }
            return minEval;
        }
    }

    private void orderMoves(GameState state, List<Move> moves) {
        moves.sort(Comparator.comparingInt(m -> -movePriority(state, m)));
    }

    private int movePriority(GameState state, Move m) {
        int p = NODE_WEIGHT[m.toRow][m.toCol] * 3;
        if (m.isCapture) p += 200;
        // Prefer placements that don't leave a goat trivially hanging
        if (m.isPlacement) {
            if (isEdge(m.toRow, m.toCol)) p += 8;
        }
        return p;
    }

    private boolean isEdge(int r, int c) {
        return r == 0 || r == 4 || c == 0 || c == 4;
    }

    /** Positive favors Tigers, negative favors Goats. */
    private int evaluate(GameState state) {
        int captured = state.getGoatsCaptured();
        int score = captured * 950;

        int tigerMobility = 0;
        int trappedTigers = 0;
        int captureThreats = 0;
        int tigerPos = 0;

        for (int r = 0; r < GameState.SIZE; r++) {
            for (int c = 0; c < GameState.SIZE; c++) {
                Piece p = state.get(r, c);
                if (p == Piece.TIGER) {
                    List<Move> tm = state.getLegalMovesForPiece(r, c, Piece.TIGER);
                    int mCount = tm.size();
                    tigerMobility += mCount;
                    if (mCount == 0) {
                        trappedTigers++;
                    }
                    for (Move m : tm) {
                        if (m.isCapture) captureThreats++;
                    }
                    tigerPos += NODE_WEIGHT[r][c] * 5;
                } else if (p == Piece.GOAT) {
                    // Goats prefer edges early & protecting neighbors
                    if (isEdge(r, c)) score -= 6;
                    // Reward goats that back each other up (no empty landing square behind)
                    for (int[] d : GameState.dirsFrom(r, c)) {
                        int nr = r + d[0];
                        int nc = c + d[1];
                        if (GameState.inBounds(nr, nc) && state.get(nr, nc) == Piece.GOAT) {
                            score -= 5;
                        }
                    }
                }
            }
        }

        score += tigerMobility * 38;
        score -= trappedTigers * 320;
        score += captureThreats * 185;
        score += tigerPos;

        return score;
    }
}
