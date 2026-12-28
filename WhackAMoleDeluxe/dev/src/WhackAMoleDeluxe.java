import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Whack-a-Mole: MEADOW DELUXE (v2 - rebuilt UI)
 *
 * Screens: Title menu -> New Game (mode & difficulty select) -> Game ->
 *          Results, plus a dedicated How to Play screen.
 * All UI is custom painted: hover-animated buttons, floating HUD chips,
 * 60 fps animation with easing (mole pop, hammer swing, drifting clouds).
 *
 * Folders / packaging:
 *   dev/     - source + build scripts (for development)
 *   release/ - player-facing build: native launcher (.exe via jpackage) + portable jar
 */
public class WhackAMoleDeluxe extends JFrame {

    // ==================================================================
    //  Content definitions
    // ==================================================================

    enum MoleType { NORMAL, GOLDEN, BOMB, FROST, DOUBLE, HEART }

    enum GameMode {
        CLASSIC("Classic Frenzy", new String[] { "60 seconds", "All mole types", "Levels ramp up" }),
        SURVIVAL("Survival", new String[] { "Endless", "3 hearts", "Escapes & bombs cost hearts" }),
        ZEN("Zen Garden", new String[] { "90 seconds", "No bombs", "Chill pace" });
        final String title;
        final String[] desc;
        GameMode(String title, String[] desc) { this.title = title; this.desc = desc; }
    }

    enum Difficulty { EASY, NORMAL, HARD }

    enum Screen { MENU, SETUP, HELP, GAME, GAMEOVER }

    // Mole lifecycle phases
    static final int P_RISE = 0, P_UP = 1, P_HIDE = 2, P_HIT = 3, P_BOOM = 4;
    static final int RISE_TICKS = 10, HIDE_TICKS = 10, HIT_TICKS = 18, BOOM_TICKS = 24;
    static final int FROST_DURATION = 180, DOUBLE_DURATION = 480, FRENZY_DURATION = 300;
    static final int FRENZY_AT_STREAK = 10;
    static final int MAX_HEARTS = 5, START_HEARTS = 3;

    // Logical canvas size. Everything is drawn in this coordinate space and
    // scaled uniformly to fit the actual panel, so the layout stays aligned
    // at any window size / fullscreen resolution.
    static final int BASE_W = 840, BASE_H = 730;

    // Particle shapes
    static final int SH_CIRCLE = 0, SH_STAR = 1, SH_HEART = 2;

    // Button kinds
    static final int K_PILL = 0, K_PRIMARY = 1, K_GHOST = 2, K_CHIP = 3, K_CARD = 4;
    static final int ICON_NONE = 0, ICON_PAUSE = 1, ICON_SOUND = 2;

    // Palette
    static final Color COL_TEXT_DARK = new Color(62, 39, 35);
    static final Color COL_CREAM = new Color(255, 248, 225);
    static final Color COL_GOLD = new Color(255, 202, 40);
    static final Color COL_GREEN = new Color(67, 160, 71);
    static final Color COL_GREEN_HOVER = new Color(102, 187, 106);
    static final Color COL_RED = new Color(229, 57, 53);

    private static final Map<Integer, Font> FONT_CACHE = new HashMap<>();

    static Font font(int style, int size) {
        return FONT_CACHE.computeIfAbsent(style * 10000 + size, k -> new Font("Segoe UI", style, size));
    }

    static boolean soundOn = true;
    static double sfxVolume = 1.0;
    static double musicVolume = 0.7;
    boolean audioPanelOpen = false;

    // Streak stays alive for 4 seconds after the last hit.
    static final int STREAK_WINDOW = 240;

    // Background music state
    static final float SR = 44100f;
    static volatile int musicGen = 0;
    static volatile SourceDataLine musicLine = null;
    static volatile String currentMusic = "";

    // ==================================================================
    //  Game state
    // ==================================================================

    Screen screen = Screen.MENU;
    GameMode mode = GameMode.CLASSIC;
    Difficulty diff = Difficulty.NORMAL;

    boolean paused = false;
    boolean pendingGameOver = false;
    String gameOverReason = "TIME'S UP!";

    int score, timeLeft = 60, elapsed, level = 1;
    int hearts = START_HEARTS;

    int streak, bestStreak, missCounter, streakTimer;
    int whacked, escaped, escapeCount, clicks, hitClicks;
    double dispStreak; // smoothly animated streak-bar fill source

    int frostTicks, doubleTicks, frenzyTicks;
    int shakeTicks, whackTicks, animTick;

    // last game summary for the results screen
    boolean lastNewBest;
    int lastScore, lastBestStreak, lastWhacked, lastAcc;
    String lastModeLabel = "";

    final Point[] holes = new Point[9];
    boolean holesLaid = false;
    Point mousePos;

    final List<Mole> moles = new ArrayList<>();
    final List<Particle> particles = new ArrayList<>();
    final List<FloatText> floaters = new ArrayList<>();
    List<MenuButton> activeButtons = new ArrayList<>();

    Timer gameTimer, spawnTimer, animTimer;
    Random random = new Random();

    GamePanel gamePanel;

    final Properties bestScores = new Properties();
    final File bestFile = new File(System.getProperty("user.home"), ".whackamole_deluxe.properties");

    class Mole {
        final MoleType type;
        final int hole;
        int phase = P_RISE;
        int phaseTick = 0;
        final int upTicks;
        Mole(MoleType type, int hole, int upTicks) {
            this.type = type;
            this.hole = hole;
            this.upTicks = upTicks;
        }
    }

    class Particle {
        double x, y, vx, vy;
        int life, maxLife, size, shape;
        Color col;
        boolean floatUp;
        Particle(double x, double y, double vx, double vy, int life, int size, Color col, int shape, boolean floatUp) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy;
            this.life = life; this.maxLife = life;
            this.size = size; this.col = col; this.shape = shape;
            this.floatUp = floatUp;
        }
    }

    class FloatText {
        String text;
        double x, y;
        Color col;
        int size;
        int life = 54;
        FloatText(String text, double x, double y, Color col, int size) {
            this.text = text; this.x = x; this.y = y; this.col = col; this.size = size;
        }
    }

    class MenuButton {
        String label;
        final String[] sublabels;
        final int kind;
        final Rectangle bounds = new Rectangle();
        double hover = 0;
        final Runnable action;
        final BooleanSupplier selected;   // optional toggle indicator
        final Supplier<String> labelSrc;  // optional dynamic label
        int icon = ICON_NONE;             // optional corner-button icon
        Color baseCol = null;             // optional custom colors (pause/sound)
        Color hoverCol = null;

        MenuButton(String label, int kind, Runnable action, BooleanSupplier selected, Supplier<String> labelSrc, String... sublabels) {
            this.label = label;
            this.kind = kind;
            this.action = action;
            this.selected = selected;
            this.labelSrc = labelSrc;
            this.sublabels = sublabels;
        }
        String text() { return labelSrc != null ? labelSrc.get() : label; }
        boolean isSelected() { return selected != null && selected.getAsBoolean(); }
    }

    // ==================================================================
    //  Buttons
    // ==================================================================

    final MenuButton btnPlay = new MenuButton("PLAY", K_PRIMARY, () -> enterScreen(Screen.SETUP), null, null);
    final MenuButton btnHow = new MenuButton("HOW TO PLAY", K_PILL, () -> enterScreen(Screen.HELP), null, null);
    final MenuButton btnQuit = new MenuButton("QUIT", K_GHOST, () -> System.exit(0), null, null);
    final MenuButton btnSound = new MenuButton("AUDIO", K_CHIP, () -> {
        audioPanelOpen = !audioPanelOpen;
        refreshButtons();
    }, null, () -> "AUDIO");

    final MenuButton btnMaster = new MenuButton("MASTER: ON", K_CHIP, () -> {
        soundOn = !soundOn;
        restartMusic();
        sfxClick();
    }, null, () -> soundOn ? "MASTER: ON" : "MASTER: OFF");
    final MenuButton btnSfxDown = new MenuButton("-", K_CHIP, () -> {
        sfxVolume = Math.max(0, Math.round((sfxVolume - 0.1) * 10) / 10.0);
        sfxClick();
    }, null, null);
    final MenuButton btnSfxUp = new MenuButton("+", K_CHIP, () -> {
        sfxVolume = Math.min(1, Math.round((sfxVolume + 0.1) * 10) / 10.0);
        sfxClick();
    }, null, null);
    final MenuButton btnMusDown = new MenuButton("-", K_CHIP, () -> {
        musicVolume = Math.max(0, Math.round((musicVolume - 0.1) * 10) / 10.0);
        applyMusicVolume();
    }, null, null);
    final MenuButton btnMusUp = new MenuButton("+", K_CHIP, () -> {
        musicVolume = Math.min(1, Math.round((musicVolume + 0.1) * 10) / 10.0);
        applyMusicVolume();
    }, null, null);
    final MenuButton btnAudioClose = new MenuButton("CLOSE", K_CHIP, () -> {
        audioPanelOpen = false;
        refreshButtons();
    }, null, null);

    final MenuButton btnSetupBack = new MenuButton("<  BACK", K_CHIP, () -> enterScreen(Screen.MENU), null, null);
    final MenuButton btnModeClassic = new MenuButton("Classic Frenzy", K_CARD, () -> { mode = GameMode.CLASSIC; updateMusic(); sfxClick(); },
            () -> mode == GameMode.CLASSIC, null, GameMode.CLASSIC.desc);
    final MenuButton btnModeSurvival = new MenuButton("Survival", K_CARD, () -> { mode = GameMode.SURVIVAL; updateMusic(); sfxClick(); },
            () -> mode == GameMode.SURVIVAL, null, GameMode.SURVIVAL.desc);
    final MenuButton btnModeZen = new MenuButton("Zen Garden", K_CARD, () -> { mode = GameMode.ZEN; updateMusic(); sfxClick(); },
            () -> mode == GameMode.ZEN, null, GameMode.ZEN.desc);
    final MenuButton btnDiffEasy = new MenuButton("EASY", K_PILL, () -> { diff = Difficulty.EASY; sfxClick(); },
            () -> diff == Difficulty.EASY, null);
    final MenuButton btnDiffNormal = new MenuButton("NORMAL", K_PILL, () -> { diff = Difficulty.NORMAL; sfxClick(); },
            () -> diff == Difficulty.NORMAL, null);
    final MenuButton btnDiffHard = new MenuButton("HARD", K_PILL, () -> { diff = Difficulty.HARD; sfxClick(); },
            () -> diff == Difficulty.HARD, null);
    final MenuButton btnStart = new MenuButton("START GAME", K_PRIMARY, this::startGame, null, null);

    final MenuButton btnHelpBack = new MenuButton("<  BACK", K_CHIP, () -> enterScreen(Screen.MENU), null, null);

    final MenuButton btnPauseChip = new MenuButton("PAUSE", K_CHIP, this::togglePause, null, null);
    final MenuButton btnResume = new MenuButton("RESUME", K_PRIMARY, this::togglePause, null, null);
    final MenuButton btnRestart = new MenuButton("RESTART", K_PILL, this::startGame, null, null);
    final MenuButton btnPauseMenu = new MenuButton("QUIT TO MENU", K_GHOST, () -> enterScreen(Screen.MENU), null, null);

    final MenuButton btnPlayAgain = new MenuButton("PLAY AGAIN", K_PRIMARY, this::startGame, null, null);
    final MenuButton btnOverMenu = new MenuButton("MAIN MENU", K_PILL, () -> enterScreen(Screen.MENU), null, null);

    // ==================================================================
    //  Setup
    // ==================================================================

    public WhackAMoleDeluxe() {
        setTitle("Whack-a-Mole: Meadow Deluxe");
        setSize(BASE_W, BASE_H);
        setResizable(true);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        loadBestScores();

        // Distinct styling for the corner buttons so pause & sound don't blend together
        btnPauseChip.icon = ICON_PAUSE;
        btnPauseChip.baseCol = new Color(43, 92, 138);
        btnPauseChip.hoverCol = new Color(66, 122, 178);
        btnSound.icon = ICON_SOUND;
        btnSound.baseCol = new Color(58, 58, 66);
        btnSound.hoverCol = new Color(88, 88, 98);

        gamePanel = new GamePanel();
        BufferedImage blank = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        gamePanel.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(blank, new Point(0, 0), "hammer"));
        gamePanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) { onMousePress(toLogical(e.getPoint())); }
        });
        gamePanel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) { mousePos = toLogical(e.getPoint()); }
            @Override
            public void mouseDragged(MouseEvent e) { mousePos = toLogical(e.getPoint()); }
        });
        add(gamePanel, BorderLayout.CENTER);

        gameTimer = new Timer(1000, e -> gameClock());
        spawnTimer = new Timer(600, e -> {
            spawnTimer.setDelay(currentSpawnDelay());
            if (screen == Screen.GAME && !paused && frostTicks <= 0 && moles.size() < maxConcurrent()) {
                spawnMole();
            }
        });
        animTimer = new Timer(16, e -> tick()); // ~60 fps
        animTimer.start();

        // SPACE / ESCAPE
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "act");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "act");
        getRootPane().getActionMap().put("act", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { onKey(); }
        });

        addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent e) {
                if (screen == Screen.GAME && !paused) togglePause();
            }
        });

        refreshButtons();
        updateMusic();
        setVisible(true);
    }

    /** Picks the OST for the current screen/mode. */
    void updateMusic() {
        if (screen == Screen.GAME && mode == GameMode.SURVIVAL) setMusic("SURVIVAL");
        else if (screen == Screen.GAME && mode == GameMode.ZEN) setMusic("ZEN");
        else setMusic("CLASSIC");
    }

    /** Converts a panel pixel point into the logical 840x730 canvas space. */
    Point toLogical(Point p) {
        int pw = gamePanel.getWidth(), ph = gamePanel.getHeight();
        if (pw <= 0 || ph <= 0) return p;
        double scale = Math.min(pw / (double) BASE_W, ph / (double) BASE_H);
        double offX = (pw - BASE_W * scale) / 2.0;
        double offY = (ph - BASE_H * scale) / 2.0;
        return new Point((int) Math.round((p.x - offX) / scale),
                         (int) Math.round((p.y - offY) / scale));
    }

    // ==================================================================
    //  Screen flow
    // ==================================================================

    void enterScreen(Screen s) {
        screen = s;
        paused = false;
        audioPanelOpen = false;
        if (s != Screen.GAME) {
            gameTimer.stop();
            spawnTimer.stop();
            moles.clear();
            particles.clear();
            floaters.clear();
            frostTicks = doubleTicks = frenzyTicks = shakeTicks = 0;
            score = 0;
            timeLeft = 60;
            hearts = START_HEARTS;
        }
        refreshButtons();
        updateMusic();
        gamePanel.repaint();
    }

    void startGame() {
        screen = Screen.GAME;
        paused = false;
        score = 0; streak = 0; bestStreak = 0; missCounter = 0;
        whacked = 0; escaped = 0; escapeCount = 0; clicks = 0; hitClicks = 0;
        elapsed = 0; level = 1; hearts = START_HEARTS;
        pendingGameOver = false;
        audioPanelOpen = false;
        streakTimer = 0;
        timeLeft = (mode == GameMode.CLASSIC) ? 60 : (mode == GameMode.ZEN) ? 90 : Integer.MAX_VALUE;
        frostTicks = doubleTicks = frenzyTicks = shakeTicks = 0;
        dispStreak = 0;
        moles.clear(); particles.clear(); floaters.clear();

        spawnTimer.setDelay(500);
        spawnTimer.start();
        gameTimer.start();
        refreshButtons();
        updateMusic();
        sfxStart();
    }

    void endGame() {
        gameOverReason = (mode == GameMode.SURVIVAL) ? "OUT OF HEARTS!" : "TIME'S UP!";
        gameTimer.stop();
        spawnTimer.stop();
        moles.clear();
        particles.clear();
        floaters.clear();
        frostTicks = doubleTicks = frenzyTicks = shakeTicks = 0;
        screen = Screen.GAMEOVER;

        lastScore = score;
        lastBestStreak = bestStreak;
        lastWhacked = whacked;
        lastAcc = clicks == 0 ? 0 : (int) (100.0 * hitClicks / clicks);
        lastModeLabel = mode.name() + " / " + diff.name();
        lastNewBest = score > 0 && score > bestScore();
        if (lastNewBest) {
            bestScores.setProperty(bestKey(), String.valueOf(score));
            saveBestScores();
        }
        refreshButtons();
        updateMusic();
        sfxGameOver();
    }

    void togglePause() {
        if (screen != Screen.GAME) return;
        paused = !paused;
        refreshButtons();
        sfxClick();
        gamePanel.repaint();
    }

    void onKey() {
        if (screen == Screen.GAME) togglePause();
        else if (screen == Screen.SETUP || screen == Screen.HELP) enterScreen(Screen.MENU);
    }

    void refreshButtons() {
        List<MenuButton> list = new ArrayList<>();
        switch (screen) {
            case MENU: list.add(btnPlay); list.add(btnHow); list.add(btnQuit); list.add(btnSound); break;
            case SETUP:
                list.add(btnSetupBack);
                list.add(btnModeClassic); list.add(btnModeSurvival); list.add(btnModeZen);
                list.add(btnDiffEasy); list.add(btnDiffNormal); list.add(btnDiffHard);
                list.add(btnStart);
                break;
            case HELP: list.add(btnHelpBack); break;
            case GAME:
                if (paused) { list.add(btnResume); list.add(btnRestart); list.add(btnPauseMenu); list.add(btnSound); }
                else { list.add(btnPauseChip); list.add(btnSound); }
                break;
            case GAMEOVER: list.add(btnPlayAgain); list.add(btnOverMenu); list.add(btnSound); break;
        }
        if (audioPanelOpen) {
            list.remove(btnSound);
            list.add(btnMaster);
            list.add(btnSfxDown); list.add(btnSfxUp);
            list.add(btnMusDown); list.add(btnMusUp);
            list.add(btnAudioClose);
        }
        activeButtons = list;
    }

    void layoutButtons(int w, int h) {
        int cx = w / 2;
        switch (screen) {
            case MENU:
                btnPlay.bounds.setBounds(cx - 130, 330, 260, 58);
                btnHow.bounds.setBounds(cx - 130, 402, 260, 52);
                btnQuit.bounds.setBounds(cx - 130, 468, 260, 48);
                btnSound.bounds.setBounds(w - 122, 14, 104, 40);
                break;
            case SETUP: {
                btnSetupBack.bounds.setBounds(18, 14, 96, 36);
                int cw = 230, gap = 22;
                int totalW = cw * 3 + gap * 2;
                int x0 = cx - totalW / 2;
                btnModeClassic.bounds.setBounds(x0, 150, cw, 190);
                btnModeSurvival.bounds.setBounds(x0 + cw + gap, 150, cw, 190);
                btnModeZen.bounds.setBounds(x0 + (cw + gap) * 2, 150, cw, 190);
                int pw = 124, pg = 14;
                int px0 = cx - (pw * 3 + pg * 2) / 2;
                btnDiffEasy.bounds.setBounds(px0, 386, pw, 44);
                btnDiffNormal.bounds.setBounds(px0 + pw + pg, 386, pw, 44);
                btnDiffHard.bounds.setBounds(px0 + (pw + pg) * 2, 386, pw, 44);
                btnStart.bounds.setBounds(cx - 140, 462, 280, 58);
                break;
            }
            case HELP:
                btnHelpBack.bounds.setBounds(18, 14, 96, 36);
                break;
            case GAME:
                btnPauseChip.bounds.setBounds(w - 244, 14, 110, 40);
                btnSound.bounds.setBounds(w - 122, 14, 104, 40);
                break;
            case GAMEOVER: {
                int cardY = 120;
                btnPlayAgain.bounds.setBounds(cx - 140, cardY + 268, 280, 54);
                btnOverMenu.bounds.setBounds(cx - 140, cardY + 336, 280, 46);
                btnSound.bounds.setBounds(w - 122, 14, 104, 40);
                break;
            }
        }
        if (audioPanelOpen) {
            int px = w - 274, py = 64;
            btnMaster.bounds.setBounds(px + 14, py + 42, 230, 34);
            btnSfxDown.bounds.setBounds(px + 14, py + 88, 40, 32);
            btnSfxUp.bounds.setBounds(px + 204, py + 88, 40, 32);
            btnMusDown.bounds.setBounds(px + 14, py + 128, 40, 32);
            btnMusUp.bounds.setBounds(px + 204, py + 128, 40, 32);
            btnAudioClose.bounds.setBounds(px + 14, py + 172, 230, 32);
        }
        if (screen == Screen.GAME && paused) {
            int cardX = cx - 190, cardY = 150;
            btnResume.bounds.setBounds(cx - 120, cardY + 82, 240, 52);
            btnRestart.bounds.setBounds(cx - 120, cardY + 148, 240, 46);
            btnPauseMenu.bounds.setBounds(cx - 120, cardY + 206, 240, 46);
            btnSound.bounds.setBounds(w - 122, 14, 104, 40);
        }
    }

    // ==================================================================
    //  Input
    // ==================================================================

    void onMousePress(Point p) {
        whackTicks = 12;
        for (MenuButton b : activeButtons) {
            if (b.bounds.contains(p)) {
                b.action.run();
                gamePanel.repaint();
                return;
            }
        }
        if (audioPanelOpen && new Rectangle(BASE_W - 274, 64, 258, 216).contains(p)) {
            gamePanel.repaint();
            return;
        }
        if (screen == Screen.GAME && !paused) {
            clicks++;
            Mole target = null;
            for (int i = moles.size() - 1; i >= 0; i--) {
                Mole m = moles.get(i);
                if (m.phase == P_HIT || m.phase == P_BOOM) continue;
                Point hp = holes[m.hole];
                Ellipse2D box = new Ellipse2D.Double(hp.x - 42, hp.y - 80, 84, 90);
                if (box.contains(p)) { target = m; break; }
            }
            if (target == null) {
                streak = 0;
                streakTimer = 0;
                missCounter++;
                addFloater(p.x, p.y - 14, "WHOOSH!", new Color(90, 90, 90), 13);
                for (int i = 0; i < 3; i++) {
                    addParticle(p.x, p.y, random.nextDouble() * 2 - 1, -random.nextDouble(),
                            14, 4, new Color(180, 170, 150), SH_CIRCLE, false);
                }
                sfxWhiff();
            } else {
                handleHit(target);
            }
        }
        if (pendingGameOver) { pendingGameOver = false; endGame(); }
        gamePanel.repaint();
    }

    // ==================================================================
    //  Main loop (~60 fps)
    // ==================================================================

    void tick() {
        animTick++;
        if (whackTicks > 0) whackTicks--;

        // Button hover animation
        for (MenuButton b : activeButtons) {
            double target = (mousePos != null && b.bounds.contains(mousePos)) ? 1 : 0;
            b.hover += (target - b.hover) * 0.22;
        }

        boolean inGame = screen == Screen.GAME && !paused;
        if (inGame) {
            if (streak > 0) {
                if (streakTimer > 0) streakTimer--;
                else streak = 0;
            }
            if (shakeTicks > 0) shakeTicks--;
            if (frostTicks > 0) frostTicks--;
            if (doubleTicks > 0) doubleTicks--;
            if (frenzyTicks > 0) frenzyTicks--;
            dispStreak += (Math.min(streak, 25) - dispStreak) * 0.2;

            boolean frozen = frostTicks > 0;
            Iterator<Mole> it = moles.iterator();
            while (it.hasNext()) {
                Mole m = it.next();
                if (frozen && m.phase != P_HIT && m.phase != P_BOOM) continue;
                if (advanceMole(m)) {
                    handleEscape(m);
                    it.remove();
                    continue;
                }
                if (m.phase == P_UP && m.type == MoleType.GOLDEN && random.nextInt(100) < 4) {
                    Point hp = holes[m.hole];
                    addParticle(hp.x + random.nextInt(44) - 22, hp.y - 60 + random.nextInt(20),
                            random.nextDouble() * 0.6 - 0.3, -0.5, 26, 5,
                            new Color(255, 224, 100), SH_STAR, true);
                }
            }
            updateParticles();
            updateFloaters();
            if (pendingGameOver) { pendingGameOver = false; endGame(); }
        } else {
            // Menu / results: ambient moles poking out for life
            if (screen != Screen.GAME && moles.size() < 2 && random.nextInt(100) < 2 && holesLaid) {
                List<Integer> free = freeHoles();
                if (!free.isEmpty()) {
                    int hole = free.get(random.nextInt(free.size()));
                    MoleType t = random.nextInt(10) < 2 ? MoleType.GOLDEN : MoleType.NORMAL;
                    moles.add(new Mole(t, hole, 50 + random.nextInt(40)));
                }
            }
            Iterator<Mole> it = moles.iterator();
            while (it.hasNext()) {
                Mole m = it.next();
                if (advanceMole(m)) { it.remove(); continue; }
                if (m.phase == P_UP && m.type == MoleType.GOLDEN && random.nextInt(100) < 4) {
                    Point hp = holes[m.hole];
                    addParticle(hp.x + random.nextInt(44) - 22, hp.y - 60 + random.nextInt(20),
                            random.nextDouble() * 0.6 - 0.3, -0.5, 26, 5,
                            new Color(255, 224, 100), SH_STAR, true);
                }
            }
            updateParticles();
            updateFloaters();
        }
        gamePanel.repaint();
    }

    /** Advances one mole's lifecycle; returns true when it should be removed. */
    boolean advanceMole(Mole m) {
        m.phaseTick++;
        if (m.phase == P_RISE && m.phaseTick >= RISE_TICKS) { m.phase = P_UP; m.phaseTick = 0; return false; }
        if (m.phase == P_UP && m.phaseTick >= m.upTicks) { m.phase = P_HIDE; m.phaseTick = 0; return false; }
        if (m.phase == P_HIDE && m.phaseTick >= HIDE_TICKS) return true;
        if (m.phase == P_HIT && m.phaseTick >= HIT_TICKS) return true;
        if (m.phase == P_BOOM && m.phaseTick >= BOOM_TICKS) return true;
        return false;
    }

    // ==================================================================
    //  Game clock & spawning
    // ==================================================================

    void gameClock() {
        if (screen != Screen.GAME || paused) return;
        if (mode != GameMode.SURVIVAL && frostTicks > 0) return; // frozen clock
        elapsed++;
        if (mode != GameMode.SURVIVAL) {
            timeLeft--;
            if (timeLeft <= 5 && timeLeft > 0) sfxTick();
            if (timeLeft <= 0) { endGame(); return; }
        }
        int nl = computeLevel();
        if (nl != level) {
            level = nl;
            addFloater(BASE_W / 2.0, 340, "LEVEL " + level + "!  faster & more moles!",
                    new Color(255, 179, 0), 17);
            sfxLevel();
        }
    }

    int computeLevel() {
        if (mode == GameMode.SURVIVAL) return Math.min(5, 1 + whacked / 15);
        return Math.min(5, 1 + elapsed / 20);
    }

    int currentSpawnDelay() {
        int base = (diff == Difficulty.EASY) ? 760 : (diff == Difficulty.HARD) ? 430 : 560;
        if (mode == GameMode.ZEN) base += 150;
        int d = base - (level - 1) * 50;
        if (frenzyTicks > 0) d /= 2;
        return Math.max(200, d);
    }

    int maxConcurrent() {
        // Two moles at once from the start so streaks are actually buildable.
        int mc = level >= 4 ? 4 : level >= 2 ? 3 : 2;
        if (mode == GameMode.ZEN || diff == Difficulty.EASY) mc = Math.min(mc, 2);
        return mc;
    }

    List<Integer> freeHoles() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            boolean used = false;
            for (Mole m : moles) if (m.hole == i) used = true;
            if (!used) free.add(i);
        }
        return free;
    }

    void spawnMole() {
        List<Integer> free = freeHoles();
        if (free.isEmpty()) return;
        int hole = free.get(random.nextInt(free.size()));
        MoleType t = rollType();
        moles.add(new Mole(t, hole, upTicksFor(t)));
    }

    MoleType rollType() {
        double bombFactor = (diff == Difficulty.EASY) ? 0.5 : (diff == Difficulty.HARD) ? 1.6 : 1.0;
        double wN, wG, wB, wF, wD, wH;
        switch (mode) {
            case CLASSIC:  wN = 60; wG = 10; wB = 14 * bombFactor; wF = 6; wD = 6; wH = 4; break;
            case SURVIVAL: wN = 55; wG = 8;  wB = 18 * bombFactor; wF = 6; wD = 7; wH = 6; break;
            default:       wN = 72; wG = 12; wB = 0;               wF = 6; wD = 6; wH = 4; break;
        }
        double total = wN + wG + wB + wF + wD + wH;
        double r = random.nextDouble() * total;
        if ((r -= wN) < 0) return MoleType.NORMAL;
        if ((r -= wG) < 0) return MoleType.GOLDEN;
        if ((r -= wB) < 0) return MoleType.BOMB;
        if ((r -= wF) < 0) return MoleType.FROST;
        if ((r -= wD) < 0) return MoleType.DOUBLE;
        return MoleType.HEART;
    }

    int upTicksFor(MoleType type) {
        int speed = (diff == Difficulty.EASY) ? 14 : (diff == Difficulty.HARD) ? -14 : 0;
        int lvl = (level - 1) * 5;
        switch (type) {
            case NORMAL: return Math.max(24, 62 - lvl + speed);
            case GOLDEN: return Math.max(16, 32 - lvl / 2 + speed / 2);
            case HEART:  return Math.max(24, 46 + speed);
            default:     return Math.max(24, 50 - lvl / 2 + speed); // bomb, frost, double
        }
    }

    // ==================================================================
    //  Scoring
    // ==================================================================

    void handleHit(Mole m) {
        hitClicks++;
        Point hp = holes[m.hole];

        if (m.type == MoleType.BOMB) {
            m.phase = P_BOOM;
            m.phaseTick = 0;
            score = Math.max(0, score - 25);
            streak = 0;
            shakeTicks = 14;
            boomParticles(hp.x, hp.y - 40);
            addFloater(hp.x, hp.y - 84, "-25  BOOM!", COL_RED, 16);
            sfxBomb();
            if (mode == GameMode.SURVIVAL) loseHeart("BOMB!");
            return;
        }

        m.phase = P_HIT;
        m.phaseTick = 0;
        streak++;
        streakTimer = STREAK_WINDOW;
        missCounter = 0;
        bestStreak = Math.max(bestStreak, streak);
        whacked++;
        int pts = pointsFor(m.type);
        score += pts;
        hitParticles(m.type, hp.x, hp.y - 40);
        addFloater(hp.x, hp.y - 84, "+" + pts, colorFor(m.type), 17);

        switch (m.type) {
            case GOLDEN: sfxGolden(); break;
            case FROST:
                frostTicks = FROST_DURATION;
                addFloater(hp.x, hp.y - 112, "TIME FROZEN!", new Color(2, 136, 209), 14);
                sfxFreeze();
                break;
            case DOUBLE:
                doubleTicks = DOUBLE_DURATION;
                addFloater(hp.x, hp.y - 112, "DOUBLE POINTS!", new Color(230, 126, 0), 14);
                sfxDouble();
                break;
            case HEART: applyHeart(hp); break;
            default: sfxHit();
        }

        // Streak achievement feedback: rising chime each hit, fanfare on
        // every 5-streak milestone (5+ is an ULTRA STREAK).
        sfxStreak(streak);
        if (streak >= 5 && streak % 5 == 0) {
            addFloater(BASE_W / 2.0, 296, "ULTRA STREAK!  x" + streak, COL_GOLD, 20);
        }

        if (streak == FRENZY_AT_STREAK && frenzyTicks <= 0) {
            frenzyTicks = FRENZY_DURATION;
            addFloater(BASE_W / 2.0, 340, "FRENZY!  EVERYTHING x2", COL_RED, 21);
            sfxLevel();
        }
    }

    int pointsFor(MoleType type) {
        int base = (type == MoleType.GOLDEN) ? 50 : 10;
        int mult = comboMult() * (doubleTicks > 0 ? 2 : 1) * (frenzyTicks > 0 ? 2 : 1);
        return base * mult;
    }

    int comboMult() {
        return streak >= 25 ? 6 : streak >= 20 ? 5 : streak >= 15 ? 4
                : streak >= 10 ? 3 : streak >= 5 ? 2 : 1;
    }

    void applyHeart(Point hp) {
        if (mode == GameMode.SURVIVAL) {
            if (hearts < MAX_HEARTS) {
                hearts++;
                addFloater(hp.x, hp.y - 112, "+1 HEART!", new Color(240, 98, 146), 14);
            } else {
                score += 25;
                addFloater(hp.x, hp.y - 112, "+25 (HEARTS FULL)", new Color(240, 98, 146), 14);
            }
        } else {
            timeLeft = Math.min(99, timeLeft + 3);
            addFloater(hp.x, hp.y - 112, "+3 SECONDS!", new Color(240, 98, 146), 14);
        }
        sfxHeart();
    }

    void loseHeart(String why) {
        if (mode != GameMode.SURVIVAL) return;
        hearts--;
        shakeTicks = Math.max(shakeTicks, 10);
        addFloater(BASE_W / 2.0, 370, "LOST A HEART!  (" + why + ")", new Color(183, 28, 28), 16);
        sfxHeartLost();
        if (hearts <= 0) pendingGameOver = true;
    }

    void handleEscape(Mole m) {
        if (m.type == MoleType.NORMAL || m.type == MoleType.GOLDEN) {
            escaped++;
            escapeCount++;
            missCounter++;
            // Escapes no longer kill the streak - only a whiff or the
            // streak timer running out does.
            if (mode == GameMode.SURVIVAL) {
                if (m.type == MoleType.GOLDEN) loseHeart("GOLDEN ESCAPED!");
                else if (escapeCount % 3 == 0) loseHeart("3 MOLES ESCAPED!");
            }
        }
    }

    // ==================================================================
    //  Particles & floating text
    // ==================================================================

    void addParticle(double x, double y, double vx, double vy, int life, int size,
                     Color col, int shape, boolean floatUp) {
        particles.add(new Particle(x, y, vx, vy, life, size, col, shape, floatUp));
    }

    void hitParticles(MoleType t, int x, int y) {
        switch (t) {
            case GOLDEN:
                for (int i = 0; i < 14; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 1.5 + random.nextDouble() * 3.5;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1.5, 28,
                            4 + random.nextInt(4), COL_GOLD, SH_STAR, false);
                }
                break;
            case FROST:
                for (int i = 0; i < 12; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 1 + random.nextDouble() * 2.5;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1, 26,
                            3 + random.nextInt(4), new Color(129, 212, 250), SH_CIRCLE, false);
                }
                break;
            case DOUBLE:
                for (int i = 0; i < 12; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 1 + random.nextDouble() * 3;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1.5, 26,
                            3 + random.nextInt(4), new Color(255, 167, 38), SH_CIRCLE, false);
                }
                break;
            case HEART:
                for (int i = 0; i < 10; i++) {
                    addParticle(x + random.nextInt(50) - 25, y + random.nextInt(20) - 10,
                            random.nextDouble() * 1.2 - 0.6, -0.6 - random.nextDouble(), 32,
                            5, new Color(240, 98, 146), SH_HEART, true);
                }
                break;
            default:
                for (int i = 0; i < 12; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 1 + random.nextDouble() * 3;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1.5, 24,
                            3 + random.nextInt(4), new Color(115, 79, 64), SH_CIRCLE, false);
                }
                for (int i = 0; i < 5; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 2 + random.nextDouble() * 2;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 2, 22, 5,
                            new Color(255, 241, 118), SH_STAR, false);
                }
        }
    }

    void boomParticles(int x, int y) {
        for (int i = 0; i < 14; i++) {
            addParticle(x + random.nextInt(30) - 15, y + random.nextInt(16) - 8,
                    random.nextDouble() * 1 - 0.5, -0.6 - random.nextDouble() * 0.9, 44,
                    8 + random.nextInt(8), new Color(120, 110, 100), SH_CIRCLE, true);
        }
        for (int i = 0; i < 12; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double sp = 2 + random.nextDouble() * 4;
            addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp, 22,
                    3 + random.nextInt(3), random.nextBoolean() ? new Color(255, 152, 0) : new Color(255, 241, 118),
                    SH_CIRCLE, false);
        }
    }

    void updateParticles() {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            if (!p.floatUp) p.vy += 0.14; else p.vy *= 0.98;
            p.life--;
            if (p.life <= 0) it.remove();
        }
    }

    void addFloater(double x, double y, String text, Color col, int size) {
        floaters.add(new FloatText(text, x, y, col, size));
    }

    void updateFloaters() {
        Iterator<FloatText> it = floaters.iterator();
        while (it.hasNext()) {
            FloatText f = it.next();
            f.y -= 0.8;
            f.life--;
            if (f.life <= 0) it.remove();
        }
    }

    // ==================================================================
    //  High score persistence (stored in the user's home folder)
    // ==================================================================

    String bestKey() {
        return mode.name() + "." + diff.name();
    }

    int bestScore() {
        try {
            return Integer.parseInt(bestScores.getProperty(bestKey(), "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    void loadBestScores() {
        try (FileInputStream in = new FileInputStream(bestFile)) {
            bestScores.load(in);
        } catch (Exception ignored) { }
    }

    void saveBestScores() {
        try (FileOutputStream out = new FileOutputStream(bestFile)) {
            bestScores.store(out, "Whack-a-Mole Deluxe best scores (MODE.DIFF = score)");
        } catch (Exception ignored) { }
    }

    // ==================================================================
    //  Synthesized sound effects (no audio files needed)
    // ==================================================================

    static void playSeq(double[] freqs, int msEach, int amp) {
        if (!soundOn || sfxVolume <= 0.001) return;
        final double vol = sfxVolume;
        Thread t = new Thread(() -> {
            try {
                AudioFormat fmt = new AudioFormat(44100f, 16, 1, true, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(fmt);
                line.open(fmt);
                line.start();
                for (double f : freqs) {
                    int n = (int) (44100.0 * msEach / 1000);
                    byte[] buf = new byte[n * 2];
                    for (int i = 0; i < n; i++) {
                        double env = 1.0 - (double) i / n;
                        short v = (short) (Math.sin(2 * Math.PI * f * i / 44100.0) * env * amp * vol);
                        buf[2 * i] = (byte) v;
                        buf[2 * i + 1] = (byte) (v >> 8);
                    }
                    line.write(buf, 0, buf.length);
                }
                line.drain();
                line.close();
            } catch (Exception ignored) { }
        });
        t.setDaemon(true);
        t.start();
    }

    static void playNoise(int ms, int amp) {
        if (!soundOn || sfxVolume <= 0.001) return;
        final double vol = sfxVolume;
        Thread t = new Thread(() -> {
            try {
                AudioFormat fmt = new AudioFormat(44100f, 16, 1, true, false);
                SourceDataLine line = AudioSystem.getSourceDataLine(fmt);
                line.open(fmt);
                line.start();
                int n = (int) (44100.0 * ms / 1000);
                byte[] buf = new byte[n * 2];
                double last = 0;
                for (int i = 0; i < n; i++) {
                    double env = 1.0 - (double) i / n;
                    double white = Math.random() * 2 - 1;
                    last = (last + 0.02 * white) / 1.02;
                    double val = last * amp * 8 * env * vol
                            + Math.sin(2 * Math.PI * 70 * i / 44100.0) * amp * 0.6 * env * vol;
                    short v = (short) Math.max(-32000, Math.min(32000, val));
                    buf[2 * i] = (byte) v;
                    buf[2 * i + 1] = (byte) (v >> 8);
                }
                line.write(buf, 0, buf.length);
                line.drain();
                line.close();
            } catch (Exception ignored) { }
        });
        t.setDaemon(true);
        t.start();
    }

    static void sfxClick()    { playSeq(new double[]{700}, 40, 5000); }
    static void sfxHit()      { playSeq(new double[]{660, 990}, 45, 8000); }
    static void sfxGolden()   { playSeq(new double[]{523, 659, 784, 1047}, 60, 8500); }
    static void sfxBomb()     { playNoise(300, 11000); playSeq(new double[]{90}, 220, 9000); }
    static void sfxWhiff()    { playSeq(new double[]{180}, 60, 6000); }
    static void sfxFreeze()   { playSeq(new double[]{900, 700, 500, 380}, 55, 7500); }
    static void sfxDouble()   { playSeq(new double[]{660, 880, 660, 880}, 55, 8000); }
    static void sfxHeart()    { playSeq(new double[]{587, 880}, 90, 8000); }
    static void sfxLevel()    { playSeq(new double[]{523, 659, 784, 1047}, 70, 8500); }
    static void sfxHeartLost(){ playSeq(new double[]{160, 130}, 120, 9000); }
    static void sfxStart()    { playSeq(new double[]{392, 523, 659}, 80, 8500); }
    static void sfxGameOver() { playSeq(new double[]{523, 392, 330, 262}, 140, 8500); }
    static void sfxTick()     { playSeq(new double[]{880}, 60, 5000); }

    /** Streak achievement chime: rising pitch every hit, fanfare on 5-streak milestones. */
    static void sfxStreak(int streak) {
        if (streak <= 0) return;
        if (streak >= 5 && streak % 5 == 0) {
            playSeq(new double[]{523, 659, 784, 1047, 1319}, 55, 9000);
        } else {
            double base = 440 * Math.pow(2, Math.min(streak, 12) / 12.0);
            playSeq(new double[]{base, base * 1.5}, 32, 6000);
        }
    }

    static void applyMusicVolume() {
        SourceDataLine line = musicLine;
        if (line == null) return;
        try {
            FloatControl gain = (FloatControl) line.getControl(FloatControl.Type.MASTER_GAIN);
            float db = musicVolume <= 0.001 ? gain.getMinimum()
                    : (float) (20.0 * Math.log10(musicVolume));
            db = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db));
            gain.setValue(db);
        } catch (Exception ignored) { }
    }

    // ==================================================================
    //  Background music (synthesized OSTs, one per mode)
    // ==================================================================

    static synchronized void setMusic(String id) {
        if (id.equals(currentMusic) && musicLine != null) return;
        currentMusic = id;
        restartMusic();
    }

    static synchronized void restartMusic() {
        musicGen++;
        final int gen = musicGen;
        if (musicLine != null) {
            try { musicLine.stop(); musicLine.close(); } catch (Exception ignored) { }
            musicLine = null;
        }
        if (!soundOn || currentMusic.isEmpty()) return;
        final String id = currentMusic;
        Thread t = new Thread(() -> musicLoop(gen, id));
        t.setDaemon(true);
        t.start();
    }

    static void musicLoop(int gen, String id) {
        try {
            byte[] pcm;
            switch (id) {
                case "SURVIVAL": pcm = musicSurvival(); break;
                case "ZEN": pcm = musicZen(); break;
                default: pcm = musicChill(); break;
            }
            AudioFormat fmt = new AudioFormat(SR, 16, 1, true, false);
            SourceDataLine line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt);
            line.start();
            musicLine = line;
            applyMusicVolume();
            while (gen == musicGen && soundOn) {
                line.write(pcm, 0, pcm.length);
            }
            line.stop();
            line.close();
            if (musicLine == line) musicLine = null;
        } catch (Exception ignored) { }
    }

    /** Adds one synthesized note into a float mix buffer. */
    static void addNote(float[] buf, double atSec, double durSec, double midi,
                        double amp, int wave, boolean pluck) {
        int s0 = (int) (atSec * SR);
        int n = (int) (durSec * SR);
        if (s0 < 0 || s0 >= buf.length || n <= 0) return;
        if (s0 + n > buf.length) n = buf.length - s0;
        double freq = 440.0 * Math.pow(2, (midi - 69) / 12.0);
        int attack = Math.max(1, (int) (n * (pluck ? 0.01 : 0.08)));
        int rel = Math.max(1, (int) (n * 0.08));
        for (int i = 0; i < n; i++) {
            double env;
            if (i < attack) env = i / (double) attack;
            else if (pluck) env = Math.exp(-2.8 * (i - attack) / (double) n);
            else env = Math.min(1.0, (n - i) / (n * 0.25));
            if (i > n - rel) env *= (n - i) / (double) rel;
            double ph = 2 * Math.PI * freq * i / SR;
            double v;
            switch (wave) {
                case 1: v = (2 / Math.PI) * Math.asin(Math.sin(ph)); break;          // triangle
                case 2: v = Math.sin(ph) + 0.30 * Math.sin(2 * ph) + 0.12 * Math.sin(3 * ph); break;
                default: v = Math.sin(ph); break;
            }
            buf[s0 + i] += (float) (v * env * amp);
        }
    }

    static byte[] toPcm(float[] buf) {
        byte[] out = new byte[buf.length * 2];
        for (int i = 0; i < buf.length; i++) {
            float v = buf[i];
            if (v > 0.98f) v = 0.98f; else if (v < -0.98f) v = -0.98f;
            short s = (short) (v * 32767);
            out[2 * i] = (byte) s;
            out[2 * i + 1] = (byte) (s >> 8);
        }
        return out;
    }

    /** Classic Frenzy: warm, relaxed meadow stroll (G major, 84 bpm). */
    static byte[] musicChill() {
        double bpm = 84, beat = 60.0 / bpm;
        int bars = 8;
        float[] buf = new float[(int) (bars * 4 * beat * SR)];
        int[][] chords = {
                {55, 59, 62}, {52, 55, 59}, {48, 52, 55}, {50, 54, 57},
                {55, 59, 62}, {52, 55, 59}, {48, 52, 55}, {50, 54, 57}
        };
        int[][] melody = {
                {71, 0, 74, 0, 76, 0, 74, 0},
                {76, 0, 74, 0, 71, 0, 67, 0},
                {72, 0, 76, 0, 79, 0, 76, 0},
                {74, 0, 78, 0, 81, 0, 78, 0},
                {79, 0, 76, 0, 74, 0, 71, 0},
                {67, 0, 71, 0, 74, 0, 76, 0},
                {76, 0, 74, 0, 72, 0, 76, 0},
                {74, 0, 71, 0, 69, 0, 0, 0}
        };
        for (int b = 0; b < bars; b++) {
            double t0 = b * 4 * beat;
            int[] c = chords[b];
            addNote(buf, t0, beat * 2, c[0] - 12, 0.16, 0, false);
            addNote(buf, t0 + 2 * beat, beat * 1.6, c[0] - 12, 0.12, 0, false);
            for (int e = 0; e < 8; e++) {
                int note = c[e % 3] + (e >= 4 ? 12 : 0);
                addNote(buf, t0 + e * beat / 2, beat * 0.5, note, 0.08, 1, true);
            }
            for (int e = 0; e < 8; e++) {
                int mn = melody[b][e];
                if (mn > 0) addNote(buf, t0 + e * beat / 2, beat * 0.85, mn, 0.13, 2, true);
            }
        }
        return toPcm(buf);
    }

    /** Survival: tense slow pulse that bursts into a rapid chase (A minor). */
    static byte[] musicSurvival() {
        double slowBeat = 60.0 / 74, fastBeat = 60.0 / 156;
        double slowLen = 4 * 4 * slowBeat, fastLen = 4 * 4 * fastBeat;
        float[] buf = new float[(int) ((slowLen + fastLen) * SR)];
        int[][] chords = {{45, 48, 52}, {41, 45, 48}, {43, 47, 50}, {45, 48, 53}};

        // Slow first half: low heartbeat pulse + eerie high stabs
        for (int b = 0; b < 4; b++) {
            double t0 = b * 4 * slowBeat;
            int[] c = chords[b];
            for (int q = 0; q < 4; q++) {
                addNote(buf, t0 + q * slowBeat, slowBeat * 0.7, c[0] - 12, 0.20, 0, true);
                if (q % 2 == 1) addNote(buf, t0 + q * slowBeat, slowBeat * 0.5, c[2], 0.09, 2, true);
            }
            addNote(buf, t0 + 0.5 * slowBeat, slowBeat, c[2] + 12, 0.07, 0, true);
            addNote(buf, t0 + 2.5 * slowBeat, slowBeat, c[1] + 12, 0.07, 0, true);
        }

        // Rapid second half: driving 16th pulse + urgent melody
        int[] mel = {76, 0, 79, 0, 81, 0, 79, 76, 0, 74, 0, 76, 0, 72, 0, 71};
        for (int b = 0; b < 4; b++) {
            double t0 = slowLen + b * 4 * fastBeat;
            int[] c = chords[b];
            for (int e = 0; e < 16; e++) {
                double t = t0 + e * fastBeat / 4;
                addNote(buf, t, fastBeat / 4 * 0.9, c[0] - 12, 0.15, 0, true);
                int arp = c[e % 3] + ((e / 3) % 2) * 12;
                addNote(buf, t, fastBeat / 4 * 0.8, arp, 0.09, 1, true);
            }
            for (int e = 0; e < 16; e++) {
                if (mel[e] > 0) addNote(buf, t0 + e * fastBeat / 4, fastBeat * 0.9, mel[e], 0.13, 2, true);
            }
        }
        return toPcm(buf);
    }

    /** Zen Garden: gentle pentatonic bells over soft pads (C major, 58 bpm). */
    static byte[] musicZen() {
        double bpm = 58, beat = 60.0 / bpm;
        int bars = 6;
        float[] buf = new float[(int) (bars * 4 * beat * SR)];
        int[][] pads = {
                {48, 55, 60, 64}, {52, 59, 62, 67}, {50, 57, 62, 65},
                {48, 55, 60, 64}, {53, 60, 65, 69}, {55, 62, 67, 71}
        };
        int[] bells = {
                72, 0, 74, 0, 76, 0, 79, 0,  81, 0, 79, 0, 76, 0, 74, 0,
                72, 0, 76, 0, 79, 0, 84, 0,  81, 0, 79, 0, 76, 0, 72, 0,
                74, 0, 76, 0, 79, 0, 81, 0,  79, 0, 76, 0, 74, 0, 72, 0
        };
        for (int b = 0; b < bars; b++) {
            double t0 = b * 4 * beat;
            int[] c = pads[b];
            for (int i = 0; i < c.length; i++) addNote(buf, t0, beat * 4, c[i], 0.06, 2, false);
            for (int e = 0; e < 8; e++) {
                int bn = bells[b * 8 + e];
                if (bn > 0) addNote(buf, t0 + e * beat / 2, beat * 2.2, bn, 0.10, 0, true);
            }
        }
        return toPcm(buf);
    }

    Color colorFor(MoleType type) {
        switch (type) {
            case GOLDEN: return new Color(255, 193, 7);
            case BOMB:   return new Color(55, 71, 79);
            case FROST:  return new Color(79, 195, 247);
            case DOUBLE: return new Color(255, 152, 0);
            case HEART:  return new Color(244, 143, 177);
            default:     return new Color(156, 106, 76);
        }
    }

    // ==================================================================
    //  The panel: scene, screens, HUD
    // ==================================================================

    class GamePanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int pw = getWidth(), ph = getHeight();
            if (pw <= 0 || ph <= 0) return;

            // Fit the logical 840x730 canvas into the real panel, preserving
            // aspect ratio, and letterbox the leftover area.
            double scale = Math.min(pw / (double) BASE_W, ph / (double) BASE_H);
            double offX = (pw - BASE_W * scale) / 2.0;
            double offY = (ph - BASE_H * scale) / 2.0;
            g2.setColor(new Color(20, 32, 26));
            g2.fillRect(0, 0, pw, ph);
            g2.translate(offX, offY);
            g2.scale(scale, scale);

            int w = BASE_W;
            int h = BASE_H;

            if (!holesLaid) layoutHoles(w, h);
            layoutButtons(w, h);

            int shx = 0, shy = 0;
            if (shakeTicks > 0 && screen == Screen.GAME && !paused) {
                int mag = Math.min(5, shakeTicks / 3);
                shx = random.nextInt(mag * 2 + 1) - mag;
                shy = random.nextInt(mag * 2 + 1) - mag;
            }

            // Static landscape (sky, hills, meadow, trees, burrows) is cached -
            // redrawing it as vectors every frame was the main performance hog.
            ensureBgCache(w, h);
            g2.setColor(new Color(110, 195, 255)); // covers shake gaps
            g2.fillRect(0, 0, w, h);
            g2.drawImage(bgCache, shx, shy, null);
            g2.translate(shx, shy);

            drawSun(g2);
            drawClouds(g2, w);

            for (Mole m : moles) {
                drawMole(g2, m);
            }

            for (Particle p : particles) {
                int alpha = (int) (255.0 * p.life / p.maxLife);
                Color c = new Color(p.col.getRed(), p.col.getGreen(), p.col.getBlue(),
                        Math.max(0, Math.min(255, alpha)));
                switch (p.shape) {
                    case SH_STAR: drawStar(g2, p.x, p.y, p.size, c); break;
                    case SH_HEART: drawHeartShape(g2, (int) p.x, (int) p.y, p.size, c); break;
                    default:
                        g2.setColor(c);
                        g2.fillOval((int) (p.x - p.size / 2.0), (int) (p.y - p.size / 2.0), p.size, p.size);
                }
            }
            for (FloatText f : floaters) {
                int alpha = Math.min(255, (int) (255.0 * f.life / 20));
                g2.setColor(new Color(f.col.getRed(), f.col.getGreen(), f.col.getBlue(), alpha));
                g2.setFont(font(Font.BOLD, f.size));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(f.text, (int) (f.x - fm.stringWidth(f.text) / 2.0), (int) f.y);
            }

            // Effect tints
            if (screen == Screen.GAME && frostTicks > 0) {
                g2.setColor(new Color(100, 190, 255, 30));
                g2.fillRect(0, 0, w, h);
            }
            if (screen == Screen.GAME && frenzyTicks > 0) {
                int a = 18 + (animTick % 30 < 15 ? 8 : 0);
                g2.setColor(new Color(255, 82, 82, a));
                g2.fillRect(0, 0, w, h);
            }

            g2.translate(-shx, -shy);

            // Screen-specific furniture
            switch (screen) {
                case MENU: drawMenuScreen(g2, w); break;
                case SETUP: drawSetupScreen(g2, w); break;
                case HELP: drawHelpScreen(g2, w, h); break;
                case GAME: drawHud(g2, w); break;
                case GAMEOVER: drawGameOverScreen(g2, w); break;
            }

            if (screen == Screen.GAME && frostTicks > 0 && !paused) {
                g2.setColor(new Color(225, 245, 254));
                g2.setFont(font(Font.BOLD, 13));
                String msg = "TIME IS FROZEN - free hits!";
                FontMetrics fmz = g2.getFontMetrics();
                g2.drawString(msg, w / 2 - fmz.stringWidth(msg) / 2, 140);
            }

            if (audioPanelOpen) drawAudioPanel(g2, w);

            // Buttons on top of everything
            for (MenuButton b : activeButtons) {
                drawButton(g2, b);
            }

            drawHammer(g2);
        }

        // ------------------------------------------------------------
        //  Scene
        // ------------------------------------------------------------

        void layoutHoles(int w, int h) {
            int cx = w / 2;
            double stagger = w / 840.0;
            int[] rowY = { (int) (h * 0.46), (int) (h * 0.585), (int) (h * 0.71) };
            int[][] colX = {
                    { (int) (cx - 190 * stagger), cx, (int) (cx + 190 * stagger) },
                    { (int) (cx - 218 * stagger), cx, (int) (cx + 218 * stagger) },
                    { (int) (cx - 246 * stagger), cx, (int) (cx + 246 * stagger) }
            };
            int index = 0;
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    holes[index++] = new Point(colX[r][c], rowY[r]);
                }
            }
            holesLaid = true;
        }

        private BufferedImage bgCache;

        /** Builds the static landscape once and reuses it every frame (big perf win). */
        private void ensureBgCache(int w, int h) {
            if (bgCache != null && bgCache.getWidth() == w && bgCache.getHeight() == h) return;
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D bg = img.createGraphics();
            bg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint sky = new GradientPaint(0, 0, new Color(110, 195, 255), 0, 260, new Color(225, 246, 255));
            bg.setPaint(sky);
            bg.fillRect(0, 0, w, h);
            drawHillsAndMeadow(bg, w, h);
            drawOrganicTree(bg, 55, 260, true, false);
            drawOrganicTree(bg, w - 55, 260, false, true);
            drawGrassTuft(bg, 90, h - 260);
            drawGrassTuft(bg, w - 100, h - 280);
            drawGrassTuft(bg, 270, h - 170);
            drawGrassTuft(bg, w - 265, h - 200);
            for (int i = 0; i < 9; i++) {
                drawHoleBase(bg, holes[i].x, holes[i].y);
            }
            bg.dispose();
            bgCache = img;
        }

        private void drawSun(Graphics2D g2) {
            int cx = 630, cy = 78;
            // Slowly rotating rays
            g2.setColor(new Color(255, 238, 130, 70));
            g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double a0 = animTick * 0.008;
            for (int i = 0; i < 12; i++) {
                double a = a0 + i * Math.PI / 6;
                g2.drawLine((int) (cx + Math.cos(a) * 62), (int) (cy + Math.sin(a) * 62),
                        (int) (cx + Math.cos(a) * 82), (int) (cy + Math.sin(a) * 82));
            }
            g2.setColor(new Color(255, 238, 130, 90));
            g2.fillOval(cx - 52, cy - 52, 104, 104);
            g2.setColor(new Color(255, 215, 64));
            g2.fillOval(cx - 35, cy - 35, 70, 70);
        }

        private void drawClouds(Graphics2D g2, int w) {
            int x1 = (int) ((230 + animTick * 0.35) % (w + 280)) - 140;
            drawCloud(g2, x1, 40, 1.0);
            int x2 = (int) ((430 + animTick * 0.22) % (w + 280)) - 140;
            drawCloud(g2, x2, 78, 0.75);
        }

        private void drawCloud(Graphics2D g2, int x, int y, double scale) {
            g2.setColor(new Color(255, 255, 255, 235));
            int s50 = (int) (50 * scale);
            int s35 = (int) (35 * scale);
            int s65 = (int) (65 * scale);
            int s45 = (int) (45 * scale);
            g2.fillOval(x, y + (int) (10 * scale), s50, s35);
            g2.fillOval(x + (int) (22 * scale), y, s65, s45);
            g2.fillOval(x + (int) (55 * scale), y + (int) (10 * scale), s50, s35);
        }

        private void drawHillsAndMeadow(Graphics2D g2, int w, int h) {
            Path2D backHill = new Path2D.Double();
            backHill.moveTo(0, 240);
            backHill.curveTo(180, 140, 420, 160, w, 220);
            backHill.lineTo(w, 300);
            backHill.lineTo(0, 300);
            backHill.closePath();
            g2.setColor(new Color(129, 199, 132));
            g2.fill(backHill);

            Path2D meadow = new Path2D.Double();
            meadow.moveTo(0, 220);
            meadow.curveTo(260, 185, 500, 245, w, 205);
            meadow.lineTo(w, h);
            meadow.lineTo(0, h);
            meadow.closePath();
            GradientPaint grass = new GradientPaint(0, 200, new Color(102, 182, 68), 0, h, new Color(62, 132, 40));
            g2.setPaint(grass);
            g2.fill(meadow);
        }

        private void drawOrganicTree(Graphics2D g2, int baseX, int baseY,
                                     boolean extendBranchRight, boolean extendBranchLeft) {
            Path2D trunk = new Path2D.Double();
            trunk.moveTo(baseX - 28, baseY + 12);
            trunk.quadTo(baseX - 14, baseY - 60, baseX - 16, baseY - 150);
            trunk.lineTo(baseX + 16, baseY - 150);
            trunk.quadTo(baseX + 14, baseY - 60, baseX + 28, baseY + 12);
            trunk.quadTo(baseX, baseY + 18, baseX - 28, baseY + 12);
            trunk.closePath();
            g2.setColor(new Color(109, 76, 65));
            g2.fill(trunk);

            g2.setStroke(new BasicStroke(1f));
            if (extendBranchRight) {
                Path2D branch = new Path2D.Double();
                branch.moveTo(baseX + 10, baseY - 140);
                branch.quadTo(baseX + 90, baseY - 155, baseX + 175, baseY - 145);
                branch.quadTo(baseX + 90, baseY - 135, baseX + 10, baseY - 122);
                branch.closePath();
                g2.fill(branch);
            }
            if (extendBranchLeft) {
                Path2D branch = new Path2D.Double();
                branch.moveTo(baseX - 10, baseY - 140);
                branch.quadTo(baseX - 90, baseY - 155, baseX - 175, baseY - 145);
                branch.quadTo(baseX - 90, baseY - 135, baseX - 10, baseY - 122);
                branch.closePath();
                g2.fill(branch);
            }

            g2.setColor(new Color(46, 125, 50));
            g2.fillOval(baseX - 75, baseY - 220, 95, 85);
            g2.fillOval(baseX - 15, baseY - 225, 100, 90);
            g2.setColor(new Color(67, 160, 71));
            g2.fillOval(baseX - 55, baseY - 245, 110, 95);
            g2.setColor(new Color(102, 187, 106));
            g2.fillOval(baseX - 35, baseY - 230, 75, 65);
        }

        private void drawGrassTuft(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(56, 124, 36));
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new QuadCurve2D.Double(x, y, x - 6, y - 12, x - 12, y - 16));
            g2.draw(new QuadCurve2D.Double(x + 4, y, x + 4, y - 14, x + 3, y - 20));
            g2.draw(new QuadCurve2D.Double(x + 8, y, x + 14, y - 12, x + 19, y - 15));
        }

        private void drawHoleBase(Graphics2D g2, int cx, int cy) {
            g2.setColor(new Color(115, 79, 64));
            g2.fillOval(cx - 60, cy - 17, 120, 42);
            g2.fillOval(cx - 52, cy - 21, 75, 36);
            g2.fillOval(cx - 18, cy - 20, 72, 38);
            g2.setColor(new Color(158, 158, 158));
            g2.fillOval(cx - 56, cy + 12, 11, 7);
            g2.fillOval(cx + 45, cy + 10, 13, 8);
            g2.setColor(new Color(120, 120, 120));
            g2.fillOval(cx + 36, cy + 17, 8, 5);
            g2.setColor(new Color(42, 25, 20));
            g2.fillOval(cx - 46, cy - 12, 92, 30);
        }

        // ------------------------------------------------------------
        //  Mole drawing
        // ------------------------------------------------------------

        private void drawMole(Graphics2D g2, Mole m) {
            Point hp = holes[m.hole];
            int cx = hp.x, cy = hp.y;

            double t;
            if (m.phase == P_RISE) t = m.phaseTick / (double) RISE_TICKS;
            else if (m.phase == P_HIDE) t = m.phaseTick / (double) HIDE_TICKS;
            else t = 1.0;

            double off;
            if (m.phase == P_HIDE) {
                double e = t * t * t; // ease-in cubic sink
                off = e * 76;
            } else {
                double e = easeOutBack(t); // springy pop
                off = (1 - e) * 76;
            }

            // --- alive idle / impact motion ---
            int seed = m.hole * 41 + m.type.ordinal() * 17;
            double bob = 0, sway = 0, sx = 1, sy = 1;
            if (m.phase == P_UP || m.phase == P_RISE || m.phase == P_HIT) {
                double ph = (animTick + seed) * 0.11;
                bob = Math.sin(ph) * 1.6;
                sway = Math.sin(ph * 0.7) * 2.2;
                double breath = 1 + Math.sin(ph * 0.85) * 0.025;
                sx = 2 - breath;
                sy = breath;
            }
            if (m.phase == P_RISE) {
                // tall stretch while popping up
                sx *= 1.08 - 0.08 * t;
                sy *= 0.90 + 0.10 * t;
            }
            if (m.phase == P_HIT) {
                // squash + jiggle on impact
                double ht = m.phaseTick / (double) HIT_TICKS;
                double sq = Math.max(0, 1 - ht * 2.2);
                sx *= 1 + 0.22 * sq;
                sy *= 1 - 0.28 * sq;
                sway += Math.sin(m.phaseTick * 0.9) * 6 * (1 - ht);
            }
            if (m.phase == P_HIDE) {
                sx *= 1 - 0.08 * t;
                sy *= 1 + 0.08 * t;
            }

            AffineTransform oldTx = g2.getTransform();
            Shape oldClip = g2.getClip();
            g2.setClip(new Ellipse2D.Double(cx - 48, cy - 92, 96, 94));
            g2.translate(0, off + bob);
            AffineTransform tr = new AffineTransform();
            tr.translate(cx, cy);
            tr.rotate(Math.toRadians(sway));
            tr.scale(sx, sy);
            tr.translate(-cx, -cy);
            g2.transform(tr);
            if (m.phase == P_BOOM) {
                drawBombBlast(g2, cx, cy, m.phaseTick);
            } else if (m.type == MoleType.BOMB) {
                drawBomb(g2, cx, cy);
            } else {
                drawMoleBody(g2, cx, cy, m);
            }
            g2.setTransform(oldTx);
            g2.setClip(oldClip);

            if (screen == Screen.GAME && frostTicks > 0 && m.phase != P_HIT && m.phase != P_BOOM) {
                g2.setColor(new Color(120, 200, 255, 80));
                g2.fillOval(cx - 34, cy - 66, 68, 74);
                drawSnowflake(g2, cx + 26, cy - 62, 7);
            }

            g2.setColor(new Color(115, 79, 64));
            g2.fillArc(cx - 60, cy - 17, 120, 42, 180, 180);

            if (m.phase == P_UP && screen == Screen.GAME) drawMoleBubble(g2, cx, cy, m);
        }

        private double easeOutBack(double t) {
            double c1 = 1.70158, c3 = c1 + 1;
            double u = t - 1;
            return 1 + c3 * u * u * u + c1 * u * u;
        }

        private void drawMoleBody(Graphics2D g2, int cx, int cy, Mole m) {
            boolean hit = m.phase == P_HIT;
            Color body = colorFor(m.type);
            if (hit && m.type == MoleType.NORMAL) body = new Color(229, 115, 115);
            g2.setColor(body);
            g2.fillRoundRect(cx - 32, cy - 58, 64, 68, 55, 55);
            g2.setColor(new Color(235, 198, 174));
            g2.fillOval(cx - 19, cy - 31, 38, 23);
            g2.setColor(new Color(240, 98, 146));
            g2.fillOval(cx - 7, cy - 29, 14, 10);

            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            if (hit) {
                g2.setColor(Color.BLACK);
                g2.setFont(font(Font.BOLD, 14));
                g2.drawString("X", cx - 18, cy - 35);
                g2.drawString("X", cx + 9, cy - 35);
                return;
            }

            switch (m.type) {
                case GOLDEN: {
                    Polygon crown = new Polygon(
                            new int[] { cx - 17, cx - 17, cx - 11, cx - 5, cx + 1, cx + 7, cx + 13, cx + 17, cx + 17 },
                            new int[] { cy - 55, cy - 69, cy - 57, cy - 71, cy - 57, cy - 71, cy - 57, cy - 69, cy - 55 }, 9);
                    g2.setColor(COL_GOLD);
                    g2.fillPolygon(crown);
                    g2.setColor(new Color(202, 140, 10));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawPolygon(crown);
                    drawStar(g2, cx - 12, cy - 40, 5, Color.BLACK);
                    drawStar(g2, cx + 12, cy - 40, 5, Color.BLACK);
                    g2.setColor(Color.BLACK);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new QuadCurve2D.Double(cx - 9, cy - 16, cx, cy - 10, cx + 9, cy - 16));
                    break;
                }
                case FROST: {
                    g2.setColor(Color.WHITE);
                    g2.fillOval(cx - 18, cy - 46, 12, 12);
                    g2.fillOval(cx + 6, cy - 46, 12, 12);
                    g2.setColor(Color.BLACK);
                    g2.fillOval(cx - 13, cy - 41, 4, 5);
                    g2.fillOval(cx + 11, cy - 41, 4, 5);
                    drawSnowflake(g2, cx + 24, cy - 42, 7);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new QuadCurve2D.Double(cx - 8, cy - 14, cx, cy - 18, cx + 8, cy - 14));
                    break;
                }
                case DOUBLE: {
                    g2.setColor(Color.BLACK);
                    g2.fillOval(cx - 16, cy - 43, 8, 9);
                    g2.fillOval(cx + 8, cy - 43, 8, 9);
                    g2.setColor(COL_GOLD);
                    g2.fillOval(cx + 16, cy - 52, 22, 22);
                    g2.setColor(new Color(121, 85, 72));
                    g2.drawOval(cx + 16, cy - 52, 22, 22);
                    g2.setFont(font(Font.BOLD, 11));
                    g2.drawString("2X", cx + 20, cy - 37);
                    g2.setColor(Color.BLACK);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new QuadCurve2D.Double(cx - 10, cy - 15, cx + 1, cy - 9, cx + 12, cy - 17));
                    break;
                }
                case HEART: {
                    g2.setColor(Color.BLACK);
                    g2.draw(new QuadCurve2D.Double(cx - 18, cy - 37, cx - 12, cy - 46, cx - 6, cy - 37));
                    g2.draw(new QuadCurve2D.Double(cx + 6, cy - 37, cx + 12, cy - 46, cx + 18, cy - 37));
                    g2.setColor(new Color(240, 98, 146, 120));
                    g2.fillOval(cx - 24, cy - 34, 10, 6);
                    g2.fillOval(cx + 14, cy - 34, 10, 6);
                    drawHeartShape(g2, cx + 18, cy - 52, 6, Color.WHITE);
                    g2.setColor(Color.BLACK);
                    g2.draw(new QuadCurve2D.Double(cx - 8, cy - 15, cx, cy - 10, cx + 8, cy - 15));
                    break;
                }
                default: {
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    boolean blink = ((animTick + m.hole * 31 + m.type.ordinal() * 7) % 150) < 7;
                    if (streak >= 3 && screen == Screen.GAME) {
                        g2.setColor(Color.WHITE);
                        g2.fillOval(cx - 19, cy - 46, 13, 13);
                        g2.fillOval(cx + 6, cy - 46, 13, 13);
                        g2.setColor(Color.BLACK);
                        g2.fillOval(cx - 14, cy - 41, 4, 4);
                        g2.fillOval(cx + 11, cy - 41, 4, 4);
                        g2.drawLine(cx - 20, cy - 48, cx - 8, cy - 52);
                        g2.drawLine(cx + 20, cy - 48, cx + 8, cy - 52);
                        g2.draw(new QuadCurve2D.Double(cx - 9, cy - 14, cx, cy - 20, cx + 9, cy - 14));
                        g2.setColor(new Color(129, 212, 250));
                        g2.fillOval(cx + 23, cy - 46, 6, 10);
                    } else if (missCounter >= 2 && screen == Screen.GAME) {
                        g2.setColor(Color.BLACK);
                        g2.draw(new QuadCurve2D.Double(cx - 19, cy - 37, cx - 13, cy - 46, cx - 7, cy - 37));
                        g2.draw(new QuadCurve2D.Double(cx + 7, cy - 37, cx + 13, cy - 46, cx + 19, cy - 37));
                        g2.setColor(new Color(183, 28, 28));
                        g2.fillArc(cx - 11, cy - 20, 22, 14, 180, 180);
                    } else {
                        g2.setColor(Color.BLACK);
                        if (blink) {
                            g2.drawLine(cx - 16, cy - 40, cx - 8, cy - 40);
                            g2.drawLine(cx + 8, cy - 40, cx + 16, cy - 40);
                        } else {
                            int look = (int) Math.round(Math.sin((animTick + m.hole * 23) * 0.05) * 2);
                            g2.fillOval(cx - 16 + look, cy - 43, 8, 8);
                            g2.fillOval(cx + 8 + look, cy - 43, 8, 8);
                        }
                        g2.drawLine(cx - 19, cy - 48, cx - 7, cy - 44);
                        g2.drawLine(cx + 19, cy - 48, cx + 7, cy - 44);
                        g2.draw(new QuadCurve2D.Double(cx - 10, cy - 16, cx + 2, cy - 11, cx + 12, cy - 19));
                        g2.setColor(Color.WHITE);
                        g2.fillRect(cx + 2, cy - 15, 5, 5);
                    }
                }
            }
        }

        private void drawBomb(Graphics2D g2, int cx, int cy) {
            g2.setColor(new Color(55, 71, 79));
            g2.fillOval(cx - 30, cy - 56, 60, 58);
            g2.setColor(new Color(84, 110, 122));
            g2.fillOval(cx - 22, cy - 50, 18, 14);
            g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(141, 110, 74));
            g2.draw(new QuadCurve2D.Double(cx, cy - 56, cx + 2, cy - 72, cx + 14, cy - 78));
            int fl = (animTick % 6 < 3) ? 6 : 4;
            drawStar(g2, cx + 15, cy - 79, fl, new Color(255, 179, 0));
            g2.setColor(Color.WHITE);
            g2.fillOval(cx - 17, cy - 44, 12, 11);
            g2.fillOval(cx + 5, cy - 44, 12, 11);
            g2.setColor(new Color(183, 28, 28));
            g2.fillOval(cx - 13, cy - 41, 5, 5);
            g2.fillOval(cx + 9, cy - 41, 5, 5);
            g2.setColor(Color.BLACK);
            g2.setStroke(new BasicStroke(2.4f));
            g2.drawLine(cx - 19, cy - 48, cx - 7, cy - 44);
            g2.drawLine(cx + 19, cy - 48, cx + 7, cy - 44);
            g2.draw(new QuadCurve2D.Double(cx - 10, cy - 24, cx + 1, cy - 18, cx + 12, cy - 26));
        }

        private void drawBombBlast(Graphics2D g2, int cx, int cy, int k) {
            int r = 12 + k * 3;
            int a = Math.max(0, 210 - k * 14);
            g2.setColor(new Color(255, 152, 0, a));
            g2.fillOval(cx - r, cy - 40 - r, 2 * r, 2 * r);
            int r2 = 6 + k * 2;
            g2.setColor(new Color(255, 241, 118, a));
            g2.fillOval(cx - r2, cy - 40 - r2, 2 * r2, 2 * r2);
        }

        private void drawMoleBubble(Graphics2D g2, int cx, int cy, Mole m) {
            String msg = null;
            Color bg = Color.WHITE;
            if (m.phase == P_HIT) {
                switch (m.type) {
                    case GOLDEN: msg = "SHINY BONK!"; bg = new Color(255, 241, 118); break;
                    case FROST:  msg = "FREEZE!"; bg = new Color(179, 229, 252); break;
                    case DOUBLE: msg = "2X ACTIVE!"; bg = new Color(255, 224, 178); break;
                    case HEART:  msg = "LOVE UP!"; bg = new Color(252, 228, 236); break;
                    default:     msg = "BONK!"; bg = new Color(255, 241, 118);
                }
            } else {
                switch (m.type) {
                    case BOMB:   msg = "TAP ME..."; bg = new Color(255, 205, 210); break;
                    case GOLDEN: msg = "QUICK! +50"; bg = new Color(255, 241, 118); break;
                    case FROST:  msg = "BRRR..."; bg = new Color(179, 229, 252); break;
                    case DOUBLE: msg = "2X POINTS!"; bg = new Color(255, 224, 178); break;
                    case HEART:  msg = "SO SWEET!"; bg = new Color(252, 228, 236); break;
                    default:
                        if (streak >= 3) { msg = "UH OH!!"; bg = new Color(255, 205, 210); }
                        else if (missCounter >= 2) { msg = "HAHAHA!"; bg = Color.WHITE; }
                        else if (score == 0 && missCounter == 1) { msg = "MISSED ME!"; bg = Color.WHITE; }
                }
            }
            if (msg == null) return;
            drawSpeechBubble(g2, cx, cy - 72, msg, bg);
        }

        private void drawSpeechBubble(Graphics2D g2, int cx, int y, String msg, Color bg) {
            g2.setFont(font(Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(msg);
            int boxW = textW + 16;
            int boxH = 22;
            int bx = cx - boxW / 2;
            g2.setColor(bg);
            g2.fillRoundRect(bx, y - boxH, boxW, boxH, 14, 14);
            g2.setColor(new Color(62, 39, 35));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(bx, y - boxH, boxW, boxH, 14, 14);
            Polygon tail = new Polygon(
                    new int[] { cx - 4, cx + 4, cx },
                    new int[] { y, y, y + 6 },
                    3);
            g2.setColor(bg);
            g2.fill(tail);
            g2.setColor(new Color(46, 29, 24));
            g2.drawString(msg, bx + 8, y - 6);
        }

        private void drawMoleIcon(Graphics2D g2, int x, int y, MoleType type) {
            Color body = colorFor(type);
            g2.setColor(body);
            g2.fillRoundRect(x - 17, y - 15, 34, 32, 20, 20);
            g2.setColor(new Color(235, 198, 174));
            g2.fillOval(x - 10, y + 1, 20, 12);
            g2.setColor(new Color(240, 98, 146));
            g2.fillOval(x - 4, y + 3, 8, 6);
            if (type == MoleType.BOMB) {
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(new Color(141, 110, 74));
                g2.draw(new QuadCurve2D.Double(x, y - 15, x + 2, y - 22, x + 8, y - 25));
                drawStar(g2, x + 9, y - 26, 4, new Color(255, 179, 0));
                g2.setColor(Color.WHITE);
                g2.fillOval(x - 10, y - 9, 7, 7);
                g2.fillOval(x + 3, y - 9, 7, 7);
            } else {
                g2.setColor(Color.BLACK);
                g2.fillOval(x - 10, y - 9, 6, 7);
                g2.fillOval(x + 4, y - 9, 6, 7);
                switch (type) {
                    case GOLDEN: drawStar(g2, x, y - 18, 6, COL_GOLD); break;
                    case FROST:  drawSnowflake(g2, x + 12, y - 10, 5); break;
                    case DOUBLE:
                        g2.setFont(font(Font.BOLD, 10));
                        g2.drawString("2X", x - 16, y - 6);
                        break;
                    case HEART:  drawHeartShape(g2, x - 16, y - 12, 5, new Color(240, 98, 146)); break;
                    default: break;
                }
            }
        }

        // ------------------------------------------------------------
        //  HUD
        // ------------------------------------------------------------

        private void drawHud(Graphics2D g2, int w) {
            int cx = w / 2;
            int topY = 14, chH = 42;

            // LEFT cluster: score + best (their own column, never near the corner buttons)
            drawHudChip(g2, 16, topY, 168, chH, "SCORE", String.valueOf(score),
                    comboMult() > 1 ? COL_GOLD : Color.WHITE,
                    comboMult() > 1 ? "  x" + comboMult() : "");
            drawHudChip(g2, 16, topY + chH + 8, 168, 30, "BEST", String.valueOf(bestScore()), COL_CREAM, "");

            // CENTER cluster: time/hearts + level, grouped and centered with margins
            int timeW = 168, lvlW = 100, gap = 10;
            int groupW = timeW + gap + lvlW;
            int gx = cx - groupW / 2;
            if (mode == GameMode.SURVIVAL) {
                drawHudChipHearts(g2, gx, topY, timeW, chH, "HEARTS", hearts);
            } else {
                Color tc = timeLeft <= 10 ? new Color(255, 138, 128) : Color.WHITE;
                drawHudChip(g2, gx, topY, timeW, chH, "TIME", timeLeft + "s", tc, "");
            }
            drawHudChip(g2, gx + timeW + gap, topY, lvlW, chH, "LEVEL", String.valueOf(level),
                    new Color(129, 199, 132), "");

            // Streak meter, centered below the chip row
            int bw = 200, bx = cx - bw / 2, by = topY + chH + 14;
            g2.setColor(new Color(20, 32, 26, 165));
            g2.fillRoundRect(bx, by, bw, 22, 12, 12);
            g2.setColor(new Color(255, 255, 255, 40));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(bx, by, bw, 22, 12, 12);
            int fillW = (int) ((bw - 6) * dispStreak / 25.0);
            Color fill = streak >= 10 ? COL_RED : streak >= 5 ? new Color(255, 167, 38) : new Color(129, 199, 132);
            if (fillW > 3) {
                g2.setColor(fill);
                g2.fillRoundRect(bx + 3, by + 3, Math.max(fillW, 3), 16, 8, 8);
            }
            g2.setColor(Color.WHITE);
            g2.setFont(font(Font.BOLD, 11));
            String txt = (streak >= 5 ? "ULTRA STREAK " : "STREAK ") + streak
                    + (comboMult() > 1 ? "   x" + comboMult() : "");
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt, cx - fm.stringWidth(txt) / 2, by + 15);

            // Effect badges
            List<String> badges = new ArrayList<>();
            List<Color> bcols = new ArrayList<>();
            if (doubleTicks > 0) { badges.add("2X POINTS  " + secs(doubleTicks) + "s"); bcols.add(COL_GOLD); }
            if (frostTicks > 0)  { badges.add("FROZEN  " + secs(frostTicks) + "s"); bcols.add(new Color(79, 195, 247)); }
            if (frenzyTicks > 0) { badges.add("FRENZY  " + secs(frenzyTicks) + "s"); bcols.add(COL_RED); }
            int totalW = 0;
            for (String b : badges) totalW += b.length() * 7 + 26 + 8;
            int bxx = cx - totalW / 2;
            int badgeY = by + 30;
            for (int i = 0; i < badges.size(); i++) {
                String b = badges.get(i);
                int bwid = b.length() * 7 + 26;
                g2.setColor(bcols.get(i));
                g2.fillRoundRect(bxx, badgeY, bwid, 22, 12, 12);
                g2.setColor(new Color(62, 39, 35));
                g2.setFont(font(Font.BOLD, 11));
                g2.drawString(b, bxx + 13, badgeY + 15);
                bxx += bwid + 8;
            }
        }

        private int secs(int ticks) {
            return (int) Math.ceil(ticks / 60.0);
        }

        /** Single-line chip: label left, value right, both vertically centered. */
        private void drawHudChip(Graphics2D g2, int x, int y, int w, int h,
                                 String label, String value, Color valueColor, String suffix) {
            g2.setColor(new Color(20, 32, 26, 170));
            g2.fillRoundRect(x, y, w, h, 14, 14);
            g2.setColor(new Color(255, 255, 255, 40));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(x, y, w, h, 14, 14);
            g2.setFont(font(Font.PLAIN, 11));
            FontMetrics lfm = g2.getFontMetrics();
            g2.setColor(new Color(255, 248, 225, 190));
            g2.drawString(label, x + 12, y + h / 2 + lfm.getAscent() / 2 - 2);
            String val = value + suffix;
            g2.setFont(font(Font.BOLD, 17));
            FontMetrics vfm = g2.getFontMetrics();
            g2.setColor(valueColor);
            g2.drawString(val, x + w - 12 - vfm.stringWidth(val), y + h / 2 + vfm.getAscent() / 2 - 2);
        }

        /** Hearts chip: label left, a centered row of heart icons on the same line. */
        private void drawHudChipHearts(Graphics2D g2, int x, int y, int w, int h, String label, int hearts) {
            g2.setColor(new Color(20, 32, 26, 170));
            g2.fillRoundRect(x, y, w, h, 14, 14);
            g2.setColor(new Color(255, 255, 255, 40));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(x, y, w, h, 14, 14);
            g2.setFont(font(Font.PLAIN, 11));
            FontMetrics lfm = g2.getFontMetrics();
            g2.setColor(new Color(255, 248, 225, 190));
            g2.drawString(label, x + 12, y + h / 2 + lfm.getAscent() / 2 - 2);
            int zoneL = x + 12 + lfm.stringWidth(label) + 10;
            int zoneR = x + w - 12;
            int total = MAX_HEARTS * 22 - 8; // heart is 14 wide, spacing 22
            int hx = zoneL + Math.max(0, (zoneR - zoneL - total) / 2);
            int hy = y + h / 2 - 7;
            for (int i = 0; i < MAX_HEARTS; i++) {
                drawHeartShape(g2, hx + i * 22, hy, 7,
                        i < hearts ? new Color(239, 83, 80) : new Color(255, 255, 255, 60));
            }
        }

        // ------------------------------------------------------------
        //  Screens
        // ------------------------------------------------------------

        private void drawMenuScreen(Graphics2D g2, int w) {
            int bob = (int) (Math.sin(animTick * 0.04) * 4);
            int cx = w / 2;

            g2.setFont(font(Font.BOLD, 54));
            FontMetrics fm = g2.getFontMetrics();
            String t1 = "WHACK-A-MOLE";
            int t1x = cx - fm.stringWidth(t1) / 2;
            g2.setColor(new Color(30, 22, 18, 140));
            g2.drawString(t1, t1x + 4, 128 + bob + 4);
            g2.setColor(COL_CREAM);
            g2.drawString(t1, t1x, 128 + bob);

            g2.setFont(font(Font.BOLD, 22));
            fm = g2.getFontMetrics();
            String t2 = "M E A D O W   D E L U X E";
            g2.setColor(new Color(30, 22, 18, 120));
            g2.drawString(t2, cx - fm.stringWidth(t2) / 2 + 2, 164 + bob + 2);
            g2.setColor(COL_GOLD);
            g2.drawString(t2, cx - fm.stringWidth(t2) / 2, 164 + bob);

            g2.setFont(font(Font.BOLD, 14));
            fm = g2.getFontMetrics();
            String bestLine = "BEST  -  " + mode.name() + " / " + diff.name() + ":  " + bestScore();
            g2.setColor(new Color(255, 248, 225, 220));
            g2.drawString(bestLine, cx - fm.stringWidth(bestLine) / 2, 548);

            g2.setFont(font(Font.PLAIN, 12));
            fm = g2.getFontMetrics();
            String tip = "click moles  -  avoid bombs  -  SPACE pauses  -  high scores save automatically";
            g2.setColor(new Color(255, 255, 255, 190));
            g2.drawString(tip, cx - fm.stringWidth(tip) / 2, BASE_H - 22);
        }

        private void drawSetupScreen(Graphics2D g2, int w) {
            int cx = w / 2;
            g2.setFont(font(Font.BOLD, 30));
            FontMetrics fm = g2.getFontMetrics();
            String t = "NEW GAME";
            g2.setColor(new Color(30, 22, 18, 120));
            g2.drawString(t, cx - fm.stringWidth(t) / 2 + 2, 92 + 2);
            g2.setColor(COL_CREAM);
            g2.drawString(t, cx - fm.stringWidth(t) / 2, 92);

            g2.setFont(font(Font.BOLD, 14));
            fm = g2.getFontMetrics();
            String dl = "DIFFICULTY";
            g2.setColor(new Color(255, 248, 225, 220));
            g2.drawString(dl, cx - fm.stringWidth(dl) / 2, 366);

            g2.setFont(font(Font.BOLD, 13));
            fm = g2.getFontMetrics();
            String bestLine = "BEST  -  " + mode.name() + " / " + diff.name() + ":  " + bestScore();
            g2.setColor(new Color(255, 248, 225, 220));
            g2.drawString(bestLine, cx - fm.stringWidth(bestLine) / 2, 552);
        }

        private void drawHelpScreen(Graphics2D g2, int w, int h) {
            int cardW = 640, cardH = 520;
            int x0 = w / 2 - cardW / 2;
            int y0 = 66;
            g2.setColor(new Color(255, 250, 236, 242));
            g2.fillRoundRect(x0, y0, cardW, cardH, 24, 24);
            g2.setColor(new Color(121, 85, 72));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(x0, y0, cardW, cardH, 24, 24);

            g2.setColor(COL_TEXT_DARK);
            g2.setFont(font(Font.BOLD, 24));
            g2.drawString("HOW TO PLAY", x0 + 28, y0 + 42);

            // Cast grid: 2 columns x 3 rows
            MoleType[] types = { MoleType.NORMAL, MoleType.GOLDEN, MoleType.BOMB,
                    MoleType.FROST, MoleType.DOUBLE, MoleType.HEART };
            String[] labels = {
                    "Mole:  +10 points",
                    "Golden:  +50  (fast!)",
                    "Bomb:  -25 & a heart  -  NEVER whack",
                    "Frost:  freezes time for ~3s",
                    "Double:  x2 points for 8s",
                    "Heart:  +3s, or +1 heart in Survival"
            };
            g2.setFont(font(Font.BOLD, 13));
            for (int i = 0; i < types.length; i++) {
                int ix = x0 + 56 + (i % 2) * 290;
                int iy = y0 + 82 + (i / 2) * 56;
                drawMoleIcon(g2, ix, iy, types[i]);
                g2.setColor(COL_TEXT_DARK);
                g2.drawString(labels[i], ix + 28, iy + 5);
            }

            g2.setColor(new Color(121, 85, 72));
            g2.drawLine(x0 + 28, y0 + 262, x0 + cardW - 28, y0 + 262);

            g2.setFont(font(Font.BOLD, 14));
            g2.setColor(new Color(202, 140, 10));
            g2.drawString("STREAKS", x0 + 28, y0 + 292);
            g2.setFont(font(Font.PLAIN, 13));
            g2.setColor(COL_TEXT_DARK);
            g2.drawString("5 in a row = x2      10 = x3 + FRENZY      15 = x4      20 = x5", x0 + 28, y0 + 314);
            g2.drawString("Chain hits within 4s. 5+ = ULTRA STREAK! A whiff still breaks it.", x0 + 28, y0 + 334);

            g2.setFont(font(Font.BOLD, 14));
            g2.setColor(new Color(202, 140, 10));
            g2.drawString("MODES", x0 + 28, y0 + 368);
            g2.setFont(font(Font.PLAIN, 13));
            g2.setColor(COL_TEXT_DARK);
            g2.drawString("Classic Frenzy - 60s, everything enabled, levels ramp up.", x0 + 28, y0 + 390);
            g2.drawString("Survival - endless, 3 hearts; bombs & escaped moles cost hearts.", x0 + 28, y0 + 410);
            g2.drawString("Zen Garden - 90s, no bombs, gentler pace.", x0 + 28, y0 + 430);

            g2.setFont(font(Font.BOLD, 14));
            g2.setColor(new Color(202, 140, 10));
            g2.drawString("CONTROLS", x0 + 28, y0 + 462);
            g2.setFont(font(Font.PLAIN, 13));
            g2.setColor(COL_TEXT_DARK);
            g2.drawString("Click to whack (the hammer follows your mouse)  -  SPACE / ESC pause  -  sound toggle top-right.", x0 + 28, y0 + 484);
        }

        private void drawGameOverScreen(Graphics2D g2, int w) {
            int cx = w / 2;
            int cardX = cx - 250, cardY = 120;
            int cardW = 500, cardH = 420;

            g2.setColor(new Color(255, 250, 236, 244));
            g2.fillRoundRect(cardX, cardY, cardW, cardH, 24, 24);
            g2.setColor(new Color(121, 85, 72));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(cardX, cardY, cardW, cardH, 24, 24);

            g2.setColor(COL_RED);
            g2.setFont(font(Font.BOLD, 30));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(gameOverReason, cx - fm.stringWidth(gameOverReason) / 2, cardY + 58);

            g2.setFont(font(Font.BOLD, 15));
            g2.setColor(new Color(121, 85, 72));
            g2.drawString(lastModeLabel, cx - fm.stringWidth(lastModeLabel) / 2, cardY + 86);

            String[][] rows = {
                    { "SCORE", String.valueOf(lastScore) },
                    { "BEST STREAK", "x" + lastBestStreak },
                    { "MOLES WHACKED", String.valueOf(lastWhacked) },
                    { "ACCURACY", lastAcc + "%" }
            };
            int ry = cardY + 124;
            for (String[] row : rows) {
                g2.setFont(font(Font.BOLD, 13));
                g2.setColor(new Color(121, 85, 72));
                g2.drawString(row[0], cardX + 60, ry);
                g2.setFont(font(Font.BOLD, 20));
                g2.setColor(COL_TEXT_DARK);
                g2.drawString(row[1], cardX + 300, ry + 2);
                ry += 36;
            }

            if (lastNewBest) {
                g2.setFont(font(Font.BOLD, 19));
                Color gold = animTick % 30 < 15 ? new Color(230, 126, 0) : COL_GOLD;
                g2.setColor(gold);
                fm = g2.getFontMetrics();
                String nb = "*  NEW BEST!  *";
                g2.drawString(nb, cx - fm.stringWidth(nb) / 2, cardY + 252);
            } else {
                g2.setFont(font(Font.PLAIN, 13));
                g2.setColor(new Color(121, 85, 72));
                fm = g2.getFontMetrics();
                String nb = "beat " + bestScore() + " to set a new best";
                g2.drawString(nb, cx - fm.stringWidth(nb) / 2, cardY + 250);
            }
        }

        // ------------------------------------------------------------
        //  Buttons
        // ------------------------------------------------------------

        private void drawAudioPanel(Graphics2D g2, int w) {
            int px = w - 274, py = 64, pw = 258, ph = 216;
            g2.setColor(new Color(20, 24, 22, 80));
            g2.fillRoundRect(px, py + 5, pw, ph, 18, 18);
            g2.setColor(new Color(250, 243, 221, 248));
            g2.fillRoundRect(px, py, pw, ph, 18, 18);
            g2.setColor(new Color(121, 85, 72, 160));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(px, py, pw, ph, 18, 18);

            g2.setColor(COL_TEXT_DARK);
            g2.setFont(font(Font.BOLD, 16));
            g2.drawString("AUDIO", px + 16, py + 26);

            g2.setFont(font(Font.BOLD, 12));
            g2.setColor(new Color(110, 90, 80));
            int rowY = py + 88;
            g2.drawString("SFX", px + 64, rowY + 21);
            String sp = Math.round(sfxVolume * 100) + "%";
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(COL_TEXT_DARK);
            g2.drawString(sp, px + 200 - fm.stringWidth(sp), rowY + 21);

            g2.setColor(new Color(110, 90, 80));
            int rowY2 = py + 128;
            g2.drawString("MUSIC", px + 64, rowY2 + 21);
            String mp = Math.round(musicVolume * 100) + "%";
            fm = g2.getFontMetrics();
            g2.setColor(COL_TEXT_DARK);
            g2.drawString(mp, px + 200 - fm.stringWidth(mp), rowY2 + 21);
        }

        private Color mix(Color a, Color b, double t) {
            t = Math.max(0, Math.min(1, t));
            return new Color(
                    (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                    (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                    (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                    (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
        }

        private void drawButton(Graphics2D g2, MenuButton b) {
            Rectangle r = b.bounds;
            if (r.width == 0) return;
            int grow = (int) (b.hover * 3);
            int x = r.x - grow;
            int y = r.y - grow - (b.kind == K_CARD ? (int) (b.hover * 2) : 0);
            int w = r.width + grow * 2;
            int h = r.height + grow * 2;
            int rad = (b.kind == K_CARD) ? 20 : (b.kind == K_CHIP) ? 12 : h / 2;
            boolean sel = b.isSelected();

            // soft shadow
            g2.setColor(new Color(30, 25, 20, 60));
            g2.fillRoundRect(x, y + 5, w, h, rad, rad);

            Color bg;
            Color fg;
            Color border = null;
            switch (b.kind) {
                case K_PRIMARY:
                    bg = mix(COL_GREEN, COL_GREEN_HOVER, b.hover);
                    fg = Color.WHITE;
                    break;
                case K_GHOST:
                    bg = mix(new Color(55, 45, 38, 210), new Color(84, 70, 58, 220), b.hover);
                    fg = COL_CREAM;
                    break;
                case K_CHIP:
                    bg = b.baseCol != null
                            ? mix(b.baseCol, b.hoverCol, b.hover)
                            : mix(new Color(20, 32, 26, 150), new Color(45, 65, 50, 190), b.hover);
                    fg = COL_CREAM;
                    break;
                case K_CARD:
                    bg = sel ? mix(new Color(232, 245, 233, 244), new Color(220, 240, 224, 244), b.hover)
                             : mix(new Color(255, 250, 236, 240), new Color(255, 255, 248, 240), b.hover);
                    fg = COL_TEXT_DARK;
                    border = sel ? COL_GREEN : new Color(121, 85, 72, 140);
                    break;
                default: // K_PILL
                    bg = sel ? mix(new Color(255, 236, 179), COL_GOLD, b.hover)
                             : mix(new Color(250, 243, 221), new Color(255, 255, 248), b.hover);
                    fg = COL_TEXT_DARK;
                    border = sel ? COL_GREEN : new Color(121, 85, 72, 90);
                    break;
            }
            g2.setColor(bg);
            g2.fillRoundRect(x, y, w, h, rad, rad);
            if (border != null) {
                g2.setColor(border);
                g2.setStroke(new BasicStroke(sel ? 3f : 1.6f));
                g2.drawRoundRect(x, y, w, h, rad, rad);
            }

            g2.setColor(fg);
            int textCx = x + w / 2;
            if (b.kind == K_CARD) {
                g2.setFont(font(Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                String label = b.text();
                g2.drawString(label, textCx - fm.stringWidth(label) / 2, y + 52);
                g2.setFont(font(Font.PLAIN, 12));
                fm = g2.getFontMetrics();
                g2.setColor(sel ? new Color(46, 105, 52) : new Color(110, 90, 80));
                int ly = y + 82;
                for (String line : b.sublabels) {
                    g2.drawString(line, textCx - fm.stringWidth(line) / 2, ly);
                    ly += 20;
                }
                // little mole mascot at the bottom of the card
                drawMoleIcon(g2, textCx, y + h - 38, modeIcon(b));
                if (sel) {
                    g2.setColor(COL_GREEN);
                    g2.fillOval(x + w - 30, y + 14, 14, 14);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x + w - 26, y + 21, x + w - 21, y + 25);
                    g2.drawLine(x + w - 21, y + 25, x + w - 16, y + 17);
                }
            } else if (b.kind == K_CHIP) {
                int tx = x;
                if (b.icon == ICON_PAUSE) {
                    drawPauseIcon(g2, x + 16, y + h / 2, fg);
                    tx = x + 34;
                } else if (b.icon == ICON_SOUND) {
                    drawSoundIcon(g2, x + 14, y + h / 2, fg);
                    tx = x + 32;
                }
                g2.setFont(font(Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                String label = b.text();
                int avail = (x + w - 8) - tx;
                g2.drawString(label, tx + Math.max(0, (avail - fm.stringWidth(label)) / 2), y + h / 2 + 4);
            } else {
                g2.setFont(font(Font.BOLD, 17));
                FontMetrics fm = g2.getFontMetrics();
                String label = b.text();
                g2.drawString(label, textCx - fm.stringWidth(label) / 2, y + h / 2 + 6);
            }
        }

        private MoleType modeIcon(MenuButton b) {
            if (b == btnModeClassic) return MoleType.GOLDEN;
            if (b == btnModeSurvival) return MoleType.HEART;
            if (b == btnModeZen) return MoleType.FROST;
            return MoleType.NORMAL;
        }

        // ------------------------------------------------------------
        //  Shape helpers
        // ------------------------------------------------------------

        private void drawStar(Graphics2D g2, double cx, double cy, double r, Color c) {
            Polygon p = new Polygon();
            for (int i = 0; i < 10; i++) {
                double ang = Math.PI / 5 * i - Math.PI / 2;
                double rad = (i % 2 == 0) ? r : r * 0.45;
                p.addPoint((int) Math.round(cx + rad * Math.cos(ang)),
                        (int) Math.round(cy + rad * Math.sin(ang)));
            }
            g2.setColor(c);
            g2.fillPolygon(p);
        }

        private void drawHeartShape(Graphics2D g2, int x, int y, int s, Color c) {
            g2.setColor(c);
            g2.fillOval(x, y, s, s);
            g2.fillOval(x + s, y, s, s);
            Polygon tri = new Polygon(
                    new int[] { x, x + 2 * s, x + s },
                    new int[] { y + (int) (s * 0.68), y + (int) (s * 0.68), y + 2 * s }, 3);
            g2.fillPolygon(tri);
        }

        private void drawPauseIcon(Graphics2D g2, int cx, int cy, Color c) {
            g2.setColor(c);
            g2.fillRoundRect(cx - 6, cy - 7, 5, 14, 2, 2);
            g2.fillRoundRect(cx + 1, cy - 7, 5, 14, 2, 2);
        }

        private void drawSoundIcon(Graphics2D g2, int cx, int cy, Color c) {
            Polygon sp = new Polygon(
                    new int[] { cx - 7, cx - 3, cx + 1, cx + 1, cx - 3, cx - 7 },
                    new int[] { cy - 3, cy - 3, cy - 7, cy + 7, cy + 3, cy + 3 }, 6);
            g2.setColor(c);
            g2.fill(sp);
            if (soundOn) {
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Arc2D.Double(cx + 2, cy - 6, 7, 12, -60, 120, Arc2D.OPEN));
                g2.draw(new Arc2D.Double(cx + 4, cy - 9, 11, 18, -60, 120, Arc2D.OPEN));
            } else {
                g2.setColor(new Color(239, 83, 80));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(cx + 3, cy - 5, cx + 11, cy + 5);
                g2.drawLine(cx + 11, cy - 5, cx + 3, cy + 5);
            }
        }

        private void drawSnowflake(Graphics2D g2, int cx, int cy, int r) {
            g2.setColor(new Color(225, 245, 254));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i < 3; i++) {
                double a = Math.PI / 3 * i;
                g2.drawLine((int) (cx - r * Math.cos(a)), (int) (cy - r * Math.sin(a)),
                        (int) (cx + r * Math.cos(a)), (int) (cy + r * Math.sin(a)));
            }
            g2.fillOval(cx - 1, cy - 1, 3, 3);
        }

        // ------------------------------------------------------------
        //  Hammer cursor (smooth swing)
        // ------------------------------------------------------------

        private void drawHammer(Graphics2D g2) {
            if (mousePos == null) return;
            final int L = 62;          // handle length: pivot to head centre
            final int TOTAL = 12;
            double q = whackTicks > 0 ? 1.0 - whackTicks / (double) TOTAL : 1.0;

            // swing: 0 = resting, negative = wind-up, 1 = full strike on cursor
            double swing;
            if (whackTicks > 0) {
                if (q < 0.20) {                       // anticipation: lift back
                    double a = q / 0.20;
                    swing = -0.35 * a * a;
                } else if (q < 0.52) {                // fast downward strike
                    double a = (q - 0.20) / 0.32;
                    swing = -0.35 + 1.35 * a * a;
                } else {                              // rebound and settle
                    double a = (q - 0.52) / 0.48;
                    double e = 1 - Math.pow(1 - a, 3);
                    swing = 1.0 * (1 - e) - Math.sin(a * Math.PI) * 0.06;
                }
            } else {
                swing = 0;
            }

            double idleAngle = Math.toRadians(58) + Math.sin(animTick * 0.05) * Math.toRadians(3);
            double strikeAngle = Math.toRadians(-10);
            double angle = idleAngle + (strikeAngle - idleAngle) * swing;

            // Pivot sits below the cursor so the head dips low onto the cursor at full strike.
            double pivotX = mousePos.x;
            double pivotY = mousePos.y + L + 4 - (1 - swing) * 6;

            // Impact ring when the head slams down.
            if (whackTicks > 0 && q >= 0.20 && q <= 0.72) {
                double k = (q - 0.20) / 0.52;
                int r = 10 + (int) (k * 28);
                int alpha = Math.max(0, (int) (150 * (1 - k)));
                g2.setColor(new Color(255, 255, 255, alpha));
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval((int) (mousePos.x - r), (int) (mousePos.y - r * 0.6),
                        r * 2, (int) (r * 1.2));
            }

            Graphics2D g = (Graphics2D) g2.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(pivotX, pivotY);
            g.rotate(angle);

            // Motion streaks on the fast down-swing.
            if (whackTicks > 0 && q > 0.18 && q < 0.58) {
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int i = 1; i <= 3; i++) {
                    double off = Math.toRadians(16 * i);
                    g.setColor(new Color(255, 255, 255, 60 - i * 15));
                    g.drawArc(-L, -L, L * 2, L * 2,
                            (int) Math.toDegrees(off) - 90, 26);
                }
            }

            // Handle with a wood gradient and wrapped grip.
            GradientPaint handle = new GradientPaint(-5, 0, new Color(176, 132, 86),
                    5, 0, new Color(110, 78, 48));
            g.setPaint(handle);
            g.fillRoundRect(-5, -L + 4, 10, L + 6, 8, 8);
            g.setColor(new Color(86, 60, 37));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(-5, -L + 4, 10, L + 6, 8, 8);
            g.setColor(new Color(70, 48, 30));
            for (int gy = -8; gy >= -30; gy -= 7) {
                g.drawLine(-5, gy, 5, gy - 4);
            }

            // Steel head, squashed slightly on impact.
            boolean impact = whackTicks > 0 && q > 0.45 && q < 0.80;
            int hw = impact ? 56 : 52;
            int hh = impact ? 20 : 22;
            GradientPaint steel = new GradientPaint(0, -L - hh / 2, new Color(220, 232, 238),
                    0, -L + hh / 2, new Color(120, 144, 156));
            g.setPaint(steel);
            g.fillRoundRect(-hw / 2, -L - hh / 2, hw, hh, 9, 9);
            g.setColor(new Color(84, 110, 122));
            g.setStroke(new BasicStroke(1.6f));
            g.drawRoundRect(-hw / 2, -L - hh / 2, hw, hh, 9, 9);
            g.setColor(new Color(255, 255, 255, 140));
            g.fillRoundRect(-hw / 2 + 5, -L - hh / 2 + 3, hw - 10, 5, 4, 4);
            g.setColor(new Color(60, 45, 30, 70));
            g.fillRoundRect(-hw / 2 + 4, -L + hh / 2 - 2, hw - 8, 4, 3, 3);

            g.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WhackAMoleDeluxe::new);
    }
}
