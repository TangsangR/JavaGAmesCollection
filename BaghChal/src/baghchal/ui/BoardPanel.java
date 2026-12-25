package baghchal.ui;

import baghchal.ai.BaghChalAI;
import baghchal.audio.SoundManager;
import baghchal.game.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * High-FPS (60+/120 FPS) animated Bagh Chal game board panel.
 * Responsive across any window aspect ratio and screen DPI.
 */
public class BoardPanel extends JPanel {
    public interface StateListener {
        void onStateChanged(GameState state, Move lastMove, boolean aiThinking);
        void onGameOver(GameState.Status status, String reason);
    }

    private final AssetManager assets;
    private final SoundManager sound;
    private final BaghChalAI ai = new BaghChalAI();
    private final StateListener listener;

    private GameState state = new GameState();
    private GameMode mode = GameMode.PVE_GOAT;
    private Difficulty difficulty = Difficulty.MEDIUM;

    private final Deque<HistoryEntry> history = new ArrayDeque<>();
    private Move lastMove = null;
    private boolean aiThinking = false;
    private int matchGeneration = 0; // Guards against stale AI callbacks after restart/menu

    private int selectedRow = -1, selectedCol = -1;
    private List<Move> selectedMoves = new ArrayList<>();
    private int hoverRow = -1, hoverCol = -1;

    // Board layout cache (recomputed dynamically per resize)
    private int boardX, boardY, boardSize, pad;
    private float step;
    private int tokenSize;

    // Animation state
    private float timeSec = 0f;
    private long lastNs = System.nanoTime();
    private final Timer loopTimer;
    private boolean showFps = false;
    private int fpsCount = 0;
    private float fpsTimer = 0f;
    private int currentFps = 0;
    private boolean highFpsTarget = true;

    // Active piece movement animation
    private boolean animatingMove = false;
    private Piece animPiece = Piece.EMPTY;
    private Move animMove = null;
    private float animProgress = 0f;
    private float animDuration = 0.24f;

    // Screen shake on capture
    private float shakeTime = 0f;
    private float shakeStrength = 0f;

    // Particle pool
    private final List<Particle> particles = new ArrayList<>();
    private final Random rng = new Random();

    // Victory overlay flag
    private boolean gameOverCelebrated = false;

    private static final class HistoryEntry {
        final GameState snapshot;
        final Move move;
        HistoryEntry(GameState snapshot, Move move) {
            this.snapshot = snapshot;
            this.move = move;
        }
    }

    // Cached render resources (avoid per-frame allocations in 60-120 FPS loop)
    private static final Color SHADOW_COLOR = new Color(0, 0, 0, 130);
    private static final Color SHEEN_COLOR = new Color(255, 240, 210, 26);
    private static final Color BEVEL_COLOR = new Color(88, 52, 26, 160);
    private static final Color COORD_COLOR = new Color(224, 186, 112, 195);
    private static final Color GROOVE_HI = new Color(245, 222, 182, 75);
    private static final Stroke FRAME_STROKE = new BasicStroke(2.2f);
    private static final Stroke BEVEL_STROKE = new BasicStroke(1.8f);
    private static final Stroke DASH_STROKE = new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
            1f, new float[]{8f, 6f}, 0f);
    private static final Color LAST_MOVE_FROM = new Color(252, 218, 134, 85);
    private static final Color LAST_MOVE_TO = new Color(252, 218, 134, 65);
    private static final Color CAPTURE_LINE = new Color(235, 86, 74, 150);
    private static final Color MOVE_LINE = new Color(252, 218, 134, 135);
    private static final Color HOVER_PLACE = new Color(94, 224, 182, 120);
    private static final Color HOVER_SELECT = new Color(252, 218, 134, 140);
    private static final Color SELECT_RING = new Color(252, 218, 134, 215);
    private static final Stroke SELECT_STROKE = new BasicStroke(3.2f);
    private static final Color DEST_CAPTURE = new Color(235, 86, 74, 225);
    private static final Color DEST_CAPTURE_FILL = new Color(235, 86, 74, 75);
    private static final Color DEST_CAPTURE_RING = new Color(235, 86, 74, 185);
    private static final Color DEST_MOVE = new Color(46, 168, 132, 230);
    private static final Color DEST_MOVE_RING = new Color(235, 255, 245, 210);
    private static final Stroke DEST_MOVE_STROKE = new BasicStroke(2.0f);
    private static final Stroke DEST_CAPTURE_STROKE = new BasicStroke(3.4f);
    private static final Stroke DOOMED_STROKE = new BasicStroke(2.6f);
    private static final Stroke HOVER_STROKE = new BasicStroke(2.6f);
    private static final Color TRAPPED_RING = new Color(94, 224, 182, 165);
    private static final Stroke TRAPPED_STROKE = new BasicStroke(3.0f);
    private static final Color FPS_BG = new Color(20, 18, 22, 190);
    private static final Color PIECE_SHADOW = new Color(0, 0, 0, 85);
    private static final Color PIECE_SHADOW_ELEVATED = new Color(0, 0, 0, 105);

    private int cachedLayoutW = -1, cachedLayoutH = -1;
    private Stroke grooveStroke;
    private Stroke lineStroke;
    private GradientPaint framePaint;
    private GradientPaint woodPaint;

    public BoardPanel(AssetManager assets, SoundManager sound, StateListener listener) {
        this.assets = assets;
        this.sound = sound;
        this.listener = listener;
        setOpaque(false);
        setDoubleBuffered(true);

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                updateHover(e.getX(), e.getY());
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    handleClick(e.getX(), e.getY());
                } else if (SwingUtilities.isRightMouseButton(e)) {
                    clearSelection();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow = -1;
                hoverCol = -1;
            }
        });

        loopTimer = new Timer(8, e -> tick());
    }

    public void startLoop() {
        lastNs = System.nanoTime();
        loopTimer.setDelay(highFpsTarget ? 8 : 16);
        if (!loopTimer.isRunning()) loopTimer.start();
    }

    public void stopLoop() {
        if (loopTimer.isRunning()) loopTimer.stop();
    }

    public void setHighFpsTarget(boolean highFps) {
        this.highFpsTarget = highFps;
        loopTimer.setDelay(highFps ? 8 : 16);
    }

    public void setShowFps(boolean show) {
        this.showFps = show;
        repaint();
    }

    public boolean isShowFps() {
        return showFps;
    }

    public void newMatch(GameMode mode, Difficulty difficulty) {
        this.mode = mode;
        this.difficulty = difficulty;
        this.matchGeneration++;
        this.state.reset();
        this.history.clear();
        this.lastMove = null;
        this.aiThinking = false;
        this.animatingMove = false;
        this.animMove = null;
        this.particles.clear();
        this.shakeTime = 0f;
        this.gameOverCelebrated = false;
        clearSelection();
        notifyListener();
        maybeTriggerAI();
    }

    public void restartMatch() {
        newMatch(this.mode, this.difficulty);
    }

    public boolean canUndo() {
        return !history.isEmpty() && !aiThinking;
    }

    public void undo() {
        if (history.isEmpty() || aiThinking || animatingMove) return;
        sound.play(SoundManager.Sfx.BUTTON);
        // In PvE, pop both AI reply and player's previous move if possible
        int pops = (mode != GameMode.PVP && history.size() >= 2 && isHumanTurn()) ? 2 : 1;
        for (int i = 0; i < pops && !history.isEmpty(); i++) {
            HistoryEntry entry = history.pop();
            state = entry.snapshot;
        }
        lastMove = history.isEmpty() ? null : history.peek().move;
        gameOverCelebrated = false;
        clearSelection();
        notifyListener();
    }

    public GameState getState() {
        return state;
    }

    public GameMode getMode() {
        return mode;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public boolean isHumanTurn() {
        if (state.getStatus() != GameState.Status.PLAYING) return false;
        if (mode == GameMode.PVP) return true;
        if (mode == GameMode.PVE_GOAT) return state.getTurn() == Piece.GOAT;
        return state.getTurn() == Piece.TIGER;
    }

    private void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        selectedMoves.clear();
    }

    private void notifyListener() {
        if (listener != null) {
            listener.onStateChanged(state, lastMove, aiThinking);
        }
    }

    private void computeLayout() {
        int w = getWidth();
        int h = getHeight();
        if (w == cachedLayoutW && h == cachedLayoutH) return;

        int margin = Math.max(18, Math.min(w, h) / 24);
        boardSize = Math.max(200, Math.min(w, h) - margin * 2);
        boardX = (w - boardSize) / 2;
        boardY = (h - boardSize) / 2;
        pad = Math.round(boardSize * 0.115f);
        int innerPx = boardSize - pad * 2;
        step = innerPx / 4f;
        tokenSize = Math.max(30, Math.round(step * 0.68f));

        grooveStroke = new BasicStroke(Math.max(4.5f, boardSize * 0.009f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        lineStroke = new BasicStroke(Math.max(2.6f, boardSize * 0.0052f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        framePaint = new GradientPaint(boardX, boardY, Theme.BOARD_FRAME_INNER,
                boardX + boardSize, boardY + boardSize, Theme.BOARD_FRAME_OUTER);
        int inset = Math.round(pad * 0.42f);
        woodPaint = new GradientPaint(boardX + inset, boardY + inset, Theme.BOARD_WOOD_LIGHT,
                boardX + boardSize - inset, boardY + boardSize - inset, Theme.BOARD_WOOD_DARK);

        cachedLayoutW = w;
        cachedLayoutH = h;
    }

    private Point nodeCenter(int r, int c) {
        return new Point(
                Math.round(boardX + pad + c * step),
                Math.round(boardY + pad + r * step)
        );
    }

    private int[] hitTestNode(int mx, int my) {
        float threshold = step * 0.42f;
        float bestDist = threshold * threshold;
        int br = -1, bc = -1;
        for (int r = 0; r < GameState.SIZE; r++) {
            for (int c = 0; c < GameState.SIZE; c++) {
                Point p = nodeCenter(r, c);
                float dx = mx - p.x;
                float dy = my - p.y;
                float d2 = dx * dx + dy * dy;
                if (d2 <= bestDist) {
                    bestDist = d2;
                    br = r;
                    bc = c;
                }
            }
        }
        return br >= 0 ? new int[]{br, bc} : null;
    }

    private void updateHover(int mx, int my) {
        int[] hit = hitTestNode(mx, my);
        if (hit != null) {
            hoverRow = hit[0];
            hoverCol = hit[1];
            setCursor(Cursor.getPredefinedCursor(isHumanTurn() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        } else {
            hoverRow = -1;
            hoverCol = -1;
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void handleClick(int mx, int my) {
        if (!isHumanTurn() || aiThinking || animatingMove) return;
        int[] hit = hitTestNode(mx, my);
        if (hit == null) {
            clearSelection();
            return;
        }
        int r = hit[0];
        int c = hit[1];
        Piece clickedPiece = state.get(r, c);
        Piece turn = state.getTurn();

        // Phase 1 for Goats: click any empty intersection to place immediately
        if (turn == Piece.GOAT && state.isPlacementPhase()) {
            if (clickedPiece == Piece.EMPTY) {
                executeMove(Move.placement(r, c));
            } else {
                sound.play(SoundManager.Sfx.INVALID);
            }
            return;
        }

        // Check if clicking a legal destination of the currently selected piece
        if (selectedRow >= 0) {
            for (Move m : selectedMoves) {
                if (m.toRow == r && m.toCol == c) {
                    executeMove(m);
                    return;
                }
            }
        }

        // Select own piece
        if (clickedPiece == turn) {
            List<Move> moves = state.getLegalMovesForPiece(r, c, turn);
            if (!moves.isEmpty()) {
                selectedRow = r;
                selectedCol = c;
                selectedMoves = moves;
                sound.play(SoundManager.Sfx.SELECT);
            } else {
                clearSelection();
                sound.play(SoundManager.Sfx.INVALID);
            }
        } else {
            clearSelection();
        }
    }

    private void executeMove(Move m) {
        // Save snapshot for undo before applying
        history.push(new HistoryEntry(state.copy(), lastMove));
        animPiece = m.isPlacement ? Piece.GOAT : state.get(m.fromRow, m.fromCol);
        animMove = m;
        animProgress = 0f;
        animDuration = m.isCapture ? 0.34f : (m.isPlacement ? 0.16f : 0.22f);
        animatingMove = true;

        clearSelection();

        // Audio cue immediately on action start for crisp feel
        if (m.isPlacement) {
            sound.play(SoundManager.Sfx.PLACE);
        } else if (m.isCapture) {
            sound.play(SoundManager.Sfx.CAPTURE);
        } else {
            sound.play(SoundManager.Sfx.MOVE);
        }
    }

    private void finalizeMoveAnimation() {
        Move m = animMove;
        animatingMove = false;
        animMove = null;
        if (m == null) return;

        state.applyMove(m);
        lastMove = m;

        // Landing ripple & capture burst VFX
        Point dest = nodeCenter(m.toRow, m.toCol);
        if (m.isCapture) {
            Point cap = nodeCenter(m.capRow, m.capCol);
            spawnCaptureBurst(cap.x, cap.y);
            shakeTime = 0.22f;
            shakeStrength = 5.5f;
        }
        particles.add(new Particle(dest.x, dest.y, 0, 0, tokenSize * 0.65f, 0.36f, 0f,
                m.isCapture ? Theme.CRIMSON_SOFT : Theme.GOLD_BRIGHT, true));

        notifyListener();

        if (state.getStatus() != GameState.Status.PLAYING) {
            handleGameOver();
        } else {
            maybeTriggerAI();
        }
    }

    private void handleGameOver() {
        if (gameOverCelebrated) return;
        gameOverCelebrated = true;
        GameState.Status st = state.getStatus();
        if (st == GameState.Status.TIGER_WIN) {
            sound.play(SoundManager.Sfx.WIN_TIGER);
            spawnVictoryConfetti(Theme.GOLD_BRIGHT, Theme.CRIMSON_SOFT);
        } else if (st == GameState.Status.GOAT_WIN) {
            sound.play(SoundManager.Sfx.WIN_GOAT);
            spawnVictoryConfetti(Theme.JADE_BRIGHT, Theme.GOLD_BRIGHT);
        } else {
            sound.play(SoundManager.Sfx.DRAW);
        }
        if (listener != null) {
            listener.onGameOver(st, state.getStatusReason());
        }
    }

    private void maybeTriggerAI() {
        if (state.getStatus() != GameState.Status.PLAYING) return;
        if (isHumanTurn()) return;

        aiThinking = true;
        notifyListener();
        final int gen = this.matchGeneration;
        final GameState snapshot = state.copy();
        final Difficulty diff = this.difficulty;

        new SwingWorker<Move, Void>() {
            @Override
            protected Move doInBackground() throws Exception {
                long start = System.currentTimeMillis();
                Move best = ai.chooseMove(snapshot, diff);
                // Short natural pause so AI moves feel deliberate and readable
                long elapsed = System.currentTimeMillis() - start;
                long minDelay = 280L;
                if (elapsed < minDelay) {
                    Thread.sleep(minDelay - elapsed);
                }
                return best;
            }

            @Override
            protected void done() {
                if (gen != matchGeneration) return;
                aiThinking = false;
                try {
                    Move best = get();
                    if (best != null && state.getStatus() == GameState.Status.PLAYING) {
                        executeMove(best);
                    }
                } catch (Exception ignored) {
                }
                notifyListener();
            }
        }.execute();
    }

    private void spawnCaptureBurst(int x, int y) {
        particles.add(new Particle(x, y, 0, 0, tokenSize * 0.45f, 0.42f, 0f, Theme.CRIMSON_SOFT, true));
        for (int i = 0; i < 24; i++) {
            double ang = rng.nextDouble() * Math.PI * 2;
            float spd = 80f + rng.nextFloat() * 190f;
            Color c = rng.nextBoolean() ? Theme.GOLD_BRIGHT : Theme.CRIMSON_SOFT;
            particles.add(new Particle(x, y, (float) Math.cos(ang) * spd, (float) Math.sin(ang) * spd,
                    4f + rng.nextFloat() * 5f, 0.45f + rng.nextFloat() * 0.35f, 220f, c, false));
        }
    }

    private void spawnVictoryConfetti(Color c1, Color c2) {
        int w = Math.max(400, getWidth());
        for (int i = 0; i < 75; i++) {
            float x = rng.nextFloat() * w;
            float y = -20f - rng.nextFloat() * 180f;
            float vx = (rng.nextFloat() - 0.5f) * 90f;
            float vy = 110f + rng.nextFloat() * 170f;
            Color c = (i % 3 == 0) ? Theme.TEXT_PRIMARY : (i % 2 == 0 ? c1 : c2);
            particles.add(new Particle(x, y, vx, vy, 5f + rng.nextFloat() * 5f,
                    2.6f + rng.nextFloat() * 1.6f, 65f, c, false));
        }
    }

    private void tick() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNs) / 1_000_000_000f);
        lastNs = now;
        timeSec += dt;

        // FPS tracker
        fpsCount++;
        fpsTimer += dt;
        if (fpsTimer >= 0.5f) {
            currentFps = Math.round(fpsCount / fpsTimer);
            fpsCount = 0;
            fpsTimer = 0f;
        }

        if (animatingMove && animMove != null) {
            animProgress += dt / animDuration;
            if (animProgress >= 1f) {
                animProgress = 1f;
                finalizeMoveAnimation();
            }
        }

        if (shakeTime > 0f) {
            shakeTime = Math.max(0f, shakeTime - dt);
        }

        for (int i = particles.size() - 1; i >= 0; i--) {
            if (!particles.get(i).update(dt)) {
                int last = particles.size() - 1;
                if (i != last) particles.set(i, particles.remove(last));
                else particles.remove(last);
            }
        }

        repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    private float easeOutCubic(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        computeLayout();
        Graphics2D g = (Graphics2D) g0.create();
        Theme.enableQualityHints(g);

        // Micro screen shake on capture
        if (shakeTime > 0f) {
            float sx = (rng.nextFloat() - 0.5f) * 2f * shakeStrength * (shakeTime / 0.22f);
            float sy = (rng.nextFloat() - 0.5f) * 2f * shakeStrength * (shakeTime / 0.22f);
            g.translate(Math.round(sx), Math.round(sy));
        }

        drawBoardSurface(g);
        drawBoardLines(g);
        drawLastMoveHighlight(g);
        drawNodeMarkersAndHints(g);
        drawPieces(g);
        drawParticles(g);

        if (showFps) {
            g.setFont(Theme.mono(Font.BOLD, 12f));
            Theme.drawCard(g, 10, 10, 82, 26, 8, FPS_BG, Theme.GOLD_DIM, 1f);
            g.setColor(currentFps >= 55 ? Theme.JADE_BRIGHT : Theme.GOLD_BRIGHT);
            Theme.drawCenteredString(g, currentFps + " FPS", 51, 23);
        }

        g.dispose();
    }

    private void drawBoardSurface(Graphics2D g) {
        // Outer drop shadow
        g.setColor(SHADOW_COLOR);
        g.fillRoundRect(boardX - 6, boardY + 12, boardSize + 12, boardSize + 6, 30, 30);

        // Outer royal carved teak frame
        g.setPaint(framePaint);
        g.fillRoundRect(boardX, boardY, boardSize, boardSize, 26, 26);

        // Brass filigree border line
        g.setStroke(FRAME_STROKE);
        g.setColor(Theme.GOLD_DIM);
        g.drawRoundRect(boardX + 6, boardY + 6, boardSize - 12, boardSize - 12, 21, 21);

        // Inner playing wood surface
        int inset = Math.round(pad * 0.42f);
        g.setPaint(woodPaint);
        g.fillRoundRect(boardX + inset, boardY + inset, boardSize - inset * 2, boardSize - inset * 2, 16, 16);

        // Subtle warm wood grain diagonal sheen
        g.setColor(SHEEN_COLOR);
        g.fillRoundRect(boardX + inset, boardY + inset, boardSize - inset * 2, (boardSize - inset * 2) / 3, 16, 16);

        // Inner border bevel
        g.setStroke(BEVEL_STROKE);
        g.setColor(BEVEL_COLOR);
        g.drawRoundRect(boardX + inset, boardY + inset, boardSize - inset * 2, boardSize - inset * 2, 16, 16);

        // Coordinate labels (A-E, 5-1)
        g.setFont(Theme.sans(Font.BOLD, Math.max(11f, boardSize * 0.022f)));
        g.setColor(COORD_COLOR);
        String cols = "ABCDE";
        for (int i = 0; i < 5; i++) {
            Point pBot = nodeCenter(4, i);
            Theme.drawCenteredString(g, String.valueOf(cols.charAt(i)), pBot.x, boardY + boardSize - inset / 2 + 1);
            Point pLeft = nodeCenter(i, 0);
            Theme.drawCenteredString(g, String.valueOf(5 - i), boardX + inset / 2, pLeft.y);
        }
    }

    private void drawBoardLines(Graphics2D g) {
        int x0 = Math.round(boardX + pad);
        int y0 = Math.round(boardY + pad);
        int inner = Math.round(step * 4f);
        int midX = Math.round(boardX + pad + step * 2f);
        int midY = Math.round(boardY + pad + step * 2f);

        int[][] segs = {
                // Main diagonals
                {x0, y0, x0 + inner, y0 + inner},
                {x0 + inner, y0, x0, y0 + inner},
                // Inner diamond diagonals (Alquerque exact 56 edges)
                {midX, y0, x0, midY},
                {midX, y0, x0 + inner, midY},
                {x0, midY, midX, y0 + inner},
                {x0 + inner, midY, midX, y0 + inner}
        };

        // Pass 1: subtle highlight groove
        g.setStroke(grooveStroke);
        g.setColor(GROOVE_HI);
        for (int i = 0; i < 5; i++) {
            int gx = Math.round(boardX + pad + i * step);
            int gy = Math.round(boardY + pad + i * step);
            g.drawLine(x0, gy + 1, x0 + inner, gy + 1);
            g.drawLine(gx + 1, y0, gx + 1, y0 + inner);
        }
        for (int[] s : segs) g.drawLine(s[0], s[1] + 1, s[2], s[3] + 1);

        // Pass 2: crisp dark teak inlaid lines
        g.setStroke(lineStroke);
        g.setColor(Theme.BOARD_LINE_DARK);
        for (int i = 0; i < 5; i++) {
            int gx = Math.round(boardX + pad + i * step);
            int gy = Math.round(boardY + pad + i * step);
            g.drawLine(x0, gy, x0 + inner, gy);
            g.drawLine(gx, y0, gx, y0 + inner);
        }
        for (int[] s : segs) g.drawLine(s[0], s[1], s[2], s[3]);
    }

    private void drawLastMoveHighlight(Graphics2D g) {
        if (lastMove == null) return;
        Point to = nodeCenter(lastMove.toRow, lastMove.toCol);
        int r = Math.round(tokenSize * 0.56f);
        if (!lastMove.isPlacement) {
            Point from = nodeCenter(lastMove.fromRow, lastMove.fromCol);
            g.setStroke(DASH_STROKE);
            g.setColor(lastMove.isCapture ? CAPTURE_LINE : MOVE_LINE);
            g.drawLine(from.x, from.y, to.x, to.y);
            g.setColor(LAST_MOVE_FROM);
            g.fillOval(from.x - 8, from.y - 8, 16, 16);
        }
        g.setColor(LAST_MOVE_TO);
        g.fillOval(to.x - r, to.y - r, r * 2, r * 2);
    }

    private void drawNodeMarkersAndHints(Graphics2D g) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(timeSec * 5.0);

        for (int r = 0; r < GameState.SIZE; r++) {
            for (int c = 0; c < GameState.SIZE; c++) {
                Point p = nodeCenter(r, c);
                boolean diag = GameState.hasDiagonals(r, c);
                int dotR = diag ? Math.max(5, boardSize / 85) : Math.max(4, boardSize / 108);
                g.setColor(diag ? new Color(112, 68, 28, 225) : new Color(76, 46, 22, 195));
                g.fillOval(p.x - dotR, p.y - dotR, dotR * 2, dotR * 2);
                if (diag) {
                    g.setColor(new Color(240, 198, 110, 180));
                    g.fillOval(p.x - dotR / 2, p.y - dotR / 2, dotR, dotR);
                }
            }
        }

        // Hover ring for interactive feedback
        if (isHumanTurn() && !aiThinking && !animatingMove && hoverRow >= 0) {
            Point hp = nodeCenter(hoverRow, hoverCol);
            boolean canPlace = (state.getTurn() == Piece.GOAT && state.isPlacementPhase() && state.get(hoverRow, hoverCol) == Piece.EMPTY);
            boolean canSelect = state.get(hoverRow, hoverCol) == state.getTurn();
            if (canPlace || canSelect) {
                int hr = Math.round(tokenSize * (canPlace ? 0.44f : 0.56f));
                g.setColor(canPlace ? HOVER_PLACE : HOVER_SELECT);
                g.setStroke(HOVER_STROKE);
                g.drawOval(hp.x - hr, hp.y - hr, hr * 2, hr * 2);
                if (canPlace) {
                    // Ghost goat preview
                    Composite old = g.getComposite();
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.48f));
                    AssetManager.drawScaled(g, assets.goatToken, hp.x - tokenSize / 2, hp.y - tokenSize / 2, tokenSize);
                    g.setComposite(old);
                }
            }
        }

        // Selected piece glowing ring & valid destination dots
        if (selectedRow >= 0) {
            Point sp = nodeCenter(selectedRow, selectedCol);
            int sr = Math.round(tokenSize * (0.54f + 0.04f * pulse));
            g.setColor(SELECT_RING);
            g.setStroke(SELECT_STROKE);
            g.drawOval(sp.x - sr, sp.y - sr, sr * 2, sr * 2);

            for (Move m : selectedMoves) {
                Point dp = nodeCenter(m.toRow, m.toCol);
                if (m.isCapture) {
                    int cr = Math.round(step * (0.24f + 0.025f * pulse));
                    g.setColor(DEST_CAPTURE);
                    g.setStroke(DEST_CAPTURE_STROKE);
                    g.drawOval(dp.x - cr, dp.y - cr, cr * 2, cr * 2);
                    g.setColor(DEST_CAPTURE_FILL);
                    g.fillOval(dp.x - cr, dp.y - cr, cr * 2, cr * 2);
                    // Highlight doomed goat
                    Point cp = nodeCenter(m.capRow, m.capCol);
                    int gr = Math.round(tokenSize * 0.54f);
                    g.setColor(DEST_CAPTURE_RING);
                    g.setStroke(DOOMED_STROKE);
                    g.drawOval(cp.x - gr, cp.y - gr, gr * 2, gr * 2);
                } else {
                    int dr = Math.round(step * (0.14f + 0.02f * pulse));
                    g.setColor(DEST_MOVE);
                    g.fillOval(dp.x - dr, dp.y - dr, dr * 2, dr * 2);
                    g.setColor(DEST_MOVE_RING);
                    g.setStroke(DEST_MOVE_STROKE);
                    g.drawOval(dp.x - dr, dp.y - dr, dr * 2, dr * 2);
                }
            }
        }
    }

    private void drawPieces(Graphics2D g) {
        for (int r = 0; r < GameState.SIZE; r++) {
            for (int c = 0; c < GameState.SIZE; c++) {
                // Hide moving piece at its origin while animating
                if (animatingMove && animMove != null && !animMove.isPlacement
                        && r == animMove.fromRow && c == animMove.fromCol) {
                    continue;
                }
                Piece p = state.get(r, c);
                if (p == Piece.EMPTY) continue;

                Point pt = nodeCenter(r, c);
                int drawSize = tokenSize;
                // Gentle lift if selected
                int liftY = (r == selectedRow && c == selectedCol) ? -5 : 0;

                // Subtle danger/trapped indicator ring around trapped tigers
                if (p == Piece.TIGER && !state.hasLegalMovesForPiece(r, c, Piece.TIGER)) {
                    g.setColor(TRAPPED_RING);
                    g.setStroke(TRAPPED_STROKE);
                    int tr = Math.round(drawSize * 0.54f);
                    g.drawOval(pt.x - tr, pt.y - tr, tr * 2, tr * 2);
                }

                // If goat is being jumped over, fade it out during second half of capture arc
                float alpha = 1f;
                if (animatingMove && animMove != null && animMove.isCapture
                        && r == animMove.capRow && c == animMove.capCol) {
                    alpha = Math.max(0f, 1f - Math.max(0f, (animProgress - 0.35f) / 0.55f));
                }

                drawPieceAt(g, p, pt.x, pt.y + liftY, drawSize, alpha, liftY != 0);
            }
        }

        // Draw animated moving piece on top
        if (animatingMove && animMove != null) {
            float t = easeOutCubic(animProgress);
            Point to = nodeCenter(animMove.toRow, animMove.toCol);
            if (animMove.isPlacement) {
                float scale = 0.65f + 0.35f * t;
                int sz = Math.round(tokenSize * scale);
                drawPieceAt(g, Piece.GOAT, to.x, to.y - Math.round((1f - t) * 18f), sz, Math.min(1f, t * 1.4f), true);
            } else {
                Point from = nodeCenter(animMove.fromRow, animMove.fromCol);
                int ax = Math.round(from.x + (to.x - from.x) * t);
                int ay = Math.round(from.y + (to.y - from.y) * t);
                int arc = animMove.isCapture ? Math.round((float) Math.sin(animProgress * Math.PI) * tokenSize * 0.68f) : 0;
                int sz = animMove.isCapture ? Math.round(tokenSize * (1f + 0.14f * (float) Math.sin(animProgress * Math.PI))) : tokenSize;
                drawPieceAt(g, animPiece, ax, ay - arc, sz, 1f, true);
            }
        }
    }

    private void drawPieceAt(Graphics2D g, Piece p, int cx, int cy, int size, float alpha, boolean elevated) {
        Composite old = g.getComposite();
        if (alpha < 0.999f) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, alpha)));
        }
        int shadowOffset = elevated ? 8 : 4;
        g.setColor(elevated ? PIECE_SHADOW_ELEVATED : PIECE_SHADOW);
        g.fillOval(cx - size / 2 + 2, cy - size / 2 + shadowOffset, size - 2, size - 2);

        Image img = (p == Piece.TIGER) ? assets.tigerToken : assets.goatToken;
        AssetManager.drawScaled(g, img, cx - size / 2, cy - size / 2, size);
        g.setComposite(old);
    }

    private void drawParticles(Graphics2D g) {
        for (Particle p : particles) {
            p.draw(g);
        }
    }
}
