import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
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
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.Random;

/**
 * Whack-a-Mole: MEADOW DELUXE
 * An expanded evolution of the original "Meadow Whack-a-Mole".
 *
 * New in Deluxe:
 *  - 3 game modes: Classic Frenzy, Survival (hearts), Zen Garden (no bombs)
 *  - 3 difficulty levels affecting speed & bomb frequency
 *  - 6 mole types: Normal, Golden (rare +50), Bomb (avoid!), Frost (freeze),
 *    Double (x2 points), Heart (+time / +heart)
 *  - Streak multiplier (x2 / x3 / x4) + FRENZY event at a 10-streak
 *  - Progressive levels: faster spawns, up to 3 moles at once
 *  - Particle effects, floating score popups, screen shake, mole rise/hide animation
 *  - Hand-drawn hammer cursor that swings on click
 *  - Synthesized sound effects (no audio files needed), with a mute toggle
 *  - Pause (SPACE / button / auto-pause on focus loss) + How-to-Play screen
 *  - Persistent high scores per mode & difficulty (saved to a local file)
 *  - End-of-game stats: best streak, moles whacked, accuracy
 */
public class WhackAMoleDeluxe extends JFrame implements ActionListener {

    // ==================================================================
    //  Content definitions
    // ==================================================================

    enum MoleType { NORMAL, GOLDEN, BOMB, FROST, DOUBLE, HEART }

    enum GameMode {
        CLASSIC("Classic Frenzy  (60s, all moles)"),
        SURVIVAL("Survival  (3 hearts, endless)"),
        ZEN("Zen Garden  (90s, no bombs)");
        final String label;
        GameMode(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    enum Difficulty {
        EASY("Easy"), NORMAL("Normal"), HARD("Hard");
        final String label;
        Difficulty(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    // Mole lifecycle phases
    static final int P_RISE = 0, P_UP = 1, P_HIDE = 2, P_HIT = 3, P_BOOM = 4;
    static final int RISE_TICKS = 7, HIDE_TICKS = 5, HIT_TICKS = 9, BOOM_TICKS = 14;
    static final int FROST_DURATION = 100, DOUBLE_DURATION = 240, FRENZY_DURATION = 150;
    static final int FRENZY_AT_STREAK = 10;
    static final int MAX_HEARTS = 5, START_HEARTS = 3;

    // Particle shapes
    static final int SH_CIRCLE = 0, SH_STAR = 1, SH_HEART = 2;

    // ==================================================================
    //  Game state
    // ==================================================================

    GameMode mode = GameMode.CLASSIC;
    Difficulty diff = Difficulty.NORMAL;

    boolean isPlaying = false;
    boolean paused = false;

    int score, timeLeft = 60, elapsed, level = 1;
    int hearts = START_HEARTS;

    int streak, bestStreak, missCounter;
    int whacked, escaped, escapeCount, clicks, hitClicks;

    int frostTicks, doubleTicks, frenzyTicks;
    int shakeTicks, whackTicks, animTick;

    static boolean soundOn = true;

    // last game summary shown on the menu overlay
    boolean hasLastGame, lastNewBest;
    int lastScore, lastBestStreak, lastWhacked, lastAcc;
    String lastModeLabel = "";

    final Point[] holes = new Point[9];
    Point mousePos;

    final List<Mole> moles = new ArrayList<>();
    final List<Particle> particles = new ArrayList<>();
    final List<FloatText> floaters = new ArrayList<>();

    Timer gameTimer, spawnTimer, animTimer;
    Random random = new Random();

    GamePanel gamePanel;
    JComboBox<GameMode> modeBox;
    JComboBox<Difficulty> diffBox;
    JButton startButton, pauseButton, helpButton;
    JToggleButton soundToggle;

    final Properties bestScores = new Properties();
    final File bestFile = new File("whackamole_deluxe_best.properties");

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
        int life = 44;
        FloatText(String text, double x, double y, Color col, int size) {
            this.text = text; this.x = x; this.y = y; this.col = col; this.size = size;
        }
    }

    // ==================================================================
    //  Setup
    // ==================================================================

    public WhackAMoleDeluxe() {
        setTitle("Meadow Whack-a-Mole: DELUXE");
        setSize(740, 660);
        setResizable(false);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        loadBestScores();

        // Organic staggered hole layout across the meadow
        int[] rowY = { 295, 395, 500 };
        int[][] colX = {
                { 185, 370, 555 },
                { 160, 370, 580 },
                { 140, 370, 600 }
        };
        int index = 0;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                holes[index++] = new Point(colX[r][c], rowY[r]);
            }
        }

        gamePanel = new GamePanel();
        // Hide the default cursor; we draw a swinging hammer instead
        BufferedImage blank = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        gamePanel.setCursor(Toolkit.getDefaultToolkit().createCustomCursor(blank, new Point(0, 0), "hammer"));
        gamePanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onMousePress(e.getPoint());
            }
        });
        gamePanel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mousePos = e.getPoint();
                gamePanel.repaint();
            }
            @Override
            public void mouseDragged(MouseEvent e) {
                mousePos = e.getPoint();
                gamePanel.repaint();
            }
        });
        add(gamePanel, BorderLayout.CENTER);

        // Organic mossy log bottom bar with the full control deck
        JPanel bottomPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint bark = new GradientPaint(0, 0, new Color(101, 67, 43), 0, getHeight(),
                        new Color(68, 43, 26));
                g2.setPaint(bark);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));

        modeBox = new JComboBox<>(GameMode.values());
        modeBox.setToolTipText("Choose a game mode");
        diffBox = new JComboBox<>(Difficulty.values());
        diffBox.setToolTipText("Harder = faster moles, more bombs");
        startButton = styledButton("Start Game", new Color(255, 202, 40));
        pauseButton = styledButton("Pause", new Color(129, 199, 132));
        pauseButton.setEnabled(false);
        helpButton = styledButton("How to Play", new Color(225, 246, 255));
        soundToggle = new JToggleButton("Sound: ON");
        soundToggle.setSelected(true);
        soundToggle.setFocusPainted(false);
        soundToggle.setBackground(new Color(255, 202, 40));
        soundToggle.setForeground(new Color(55, 35, 20));
        soundToggle.setFont(new Font("SansSerif", Font.BOLD, 12));
        soundToggle.setToolTipText("Toggle sound effects");

        startButton.addActionListener(this);
        pauseButton.addActionListener(e -> togglePause());
        helpButton.addActionListener(e -> showHelp());
        soundToggle.addActionListener(e -> {
            soundOn = soundToggle.isSelected();
            soundToggle.setText(soundOn ? "Sound: ON" : "Sound: OFF");
        });
        modeBox.addActionListener(e -> {
            mode = (GameMode) modeBox.getSelectedItem();
            gamePanel.repaint();
        });
        diffBox.addActionListener(e -> {
            diff = (Difficulty) diffBox.getSelectedItem();
            gamePanel.repaint();
        });

        bottomPanel.add(modeBox);
        bottomPanel.add(diffBox);
        bottomPanel.add(startButton);
        bottomPanel.add(pauseButton);
        bottomPanel.add(helpButton);
        bottomPanel.add(soundToggle);
        add(bottomPanel, BorderLayout.SOUTH);

        // 1-second clock (frost & pause hold the clock)
        gameTimer = new Timer(1000, e -> {
            if (!isPlaying || paused) return;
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
                addFloater(gamePanel.getWidth() / 2.0, 330, "LEVEL " + level + "!  faster & more moles!",
                        new Color(255, 179, 0), 17);
                sfxLevel();
            }
        });

        // Variable-speed spawner
        spawnTimer = new Timer(600, e -> {
            spawnTimer.setDelay(currentSpawnDelay());
            if (isPlaying && !paused && frostTicks <= 0 && moles.size() < maxConcurrent()) {
                spawnMole();
            }
        });

        // ~30fps animation loop: mole phases, particles, floaters, effects
        animTimer = new Timer(33, e -> tick());
        animTimer.start();

        // SPACE pauses/resumes
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("SPACE"), "togglePause");
        getRootPane().getActionMap().put("togglePause", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { togglePause(); }
        });

        // Auto-pause when the window loses focus mid-game
        addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent e) {
                if (isPlaying && !paused) togglePause();
            }
        });

        setVisible(true);
    }

    private JButton styledButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("SansSerif", Font.BOLD, 13));
        b.setBackground(bg);
        b.setForeground(new Color(55, 35, 20));
        b.setFocusPainted(false);
        return b;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == startButton) {
            startGame();
        }
    }

    // ==================================================================
    //  Game flow
    // ==================================================================

    void startGame() {
        score = 0; streak = 0; bestStreak = 0; missCounter = 0;
        whacked = 0; escaped = 0; escapeCount = 0; clicks = 0; hitClicks = 0;
        elapsed = 0; level = 1; hearts = START_HEARTS;
        timeLeft = (mode == GameMode.CLASSIC) ? 60 : (mode == GameMode.ZEN) ? 90 : Integer.MAX_VALUE;
        frostTicks = doubleTicks = frenzyTicks = shakeTicks = 0;
        moles.clear(); particles.clear(); floaters.clear();
        paused = false;
        isPlaying = true;

        startButton.setEnabled(false);
        startButton.setText("Whacking in Progress...");
        modeBox.setEnabled(false);
        diffBox.setEnabled(false);
        pauseButton.setEnabled(true);
        pauseButton.setText("Pause");

        spawnTimer.setDelay(500);
        spawnTimer.start();
        gameTimer.start();
        sfxStart();
    }

    void endGame() {
        isPlaying = false;
        paused = false;
        gameTimer.stop();
        spawnTimer.stop();
        moles.clear();
        particles.clear();
        floaters.clear();
        frostTicks = doubleTicks = frenzyTicks = 0;

        startButton.setEnabled(true);
        startButton.setText("Play Again");
        modeBox.setEnabled(true);
        diffBox.setEnabled(true);
        pauseButton.setEnabled(false);
        pauseButton.setText("Pause");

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
        hasLastGame = true;
        sfxGameOver();
    }

    void togglePause() {
        if (!isPlaying) return;
        paused = !paused;
        pauseButton.setText(paused ? "Resume" : "Pause");
        gamePanel.repaint();
    }

    void showHelp() {
        String help =
            "HOW TO PLAY\n"
            + "* Click moles as they pop out - the hammer follows your mouse!\n"
            + "* Chain hits to raise your multiplier:\n"
            + "    5 in a row = x2,  10 = x3 + FRENZY,  15 = x4\n"
            + "* Clicking empty grass is a whiff and breaks your streak.\n"
            + "\n"
            + "THE CAST\n"
            + "* Mole: +10 points.\n"
            + "* Golden Mole: +50, quick! In Survival, one escaping costs a heart.\n"
            + "* Bomb: NEVER whack it. -25 points, breaks streak,\n"
            + "    and costs a heart in Survival.\n"
            + "* Frost Mole: freezes time AND moles for ~3s of free hits.\n"
            + "* Double Mole: x2 points for 8 seconds.\n"
            + "* Heart Mole: +3s (Classic/Zen) or +1 heart (Survival).\n"
            + "\n"
            + "MODES\n"
            + "* Classic Frenzy: 60 seconds, everything enabled, levels ramp up.\n"
            + "* Survival: no timer - 3 hearts. Bombs and escaped moles\n"
            + "    cost hearts; grab Heart moles to recover (max 5).\n"
            + "* Zen Garden: 90s, no bombs, gentler pace.\n"
            + "\n"
            + "SPACE = pause (auto-pauses if the window loses focus).\n"
            + "High scores are saved per mode & difficulty.";
        JTextArea ta = new JTextArea(help);
        ta.setEditable(false);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setFont(new Font("SansSerif", Font.PLAIN, 13));
        ta.setPreferredSize(new Dimension(520, 420));
        JOptionPane.showMessageDialog(this, new JScrollPane(ta), "How to Play",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // ==================================================================
    //  Main animation tick (~30fps)
    // ==================================================================

    void tick() {
        animTick++;
        if (whackTicks > 0) whackTicks--;
        if (!isPlaying || paused) {
            gamePanel.repaint();
            return;
        }
        if (shakeTicks > 0) shakeTicks--;
        if (frostTicks > 0) frostTicks--;
        if (doubleTicks > 0) doubleTicks--;
        if (frenzyTicks > 0) frenzyTicks--;

        boolean frozen = frostTicks > 0;
        Iterator<Mole> it = moles.iterator();
        while (it.hasNext()) {
            Mole m = it.next();
            if (frozen && m.phase != P_HIT && m.phase != P_BOOM) continue; // frozen in place
            m.phaseTick++;
            if (m.phase == P_RISE && m.phaseTick >= RISE_TICKS) {
                m.phase = P_UP; m.phaseTick = 0;
            } else if (m.phase == P_UP && m.phaseTick >= m.upTicks) {
                m.phase = P_HIDE; m.phaseTick = 0;
            } else if (m.phase == P_HIDE && m.phaseTick >= HIDE_TICKS) {
                handleEscape(m);
                it.remove();
            } else if (m.phase == P_HIT && m.phaseTick >= HIT_TICKS) {
                it.remove();
            } else if (m.phase == P_BOOM && m.phaseTick >= BOOM_TICKS) {
                it.remove();
            }
            if (m.phase == P_UP && m.type == MoleType.GOLDEN && random.nextInt(100) < 4) {
                Point hp = holes[m.hole];
                addParticle(hp.x + random.nextInt(44) - 22, hp.y - 60 + random.nextInt(20),
                        random.nextDouble() * 0.6 - 0.3, -0.5, 24, 5,
                        new Color(255, 224, 100), SH_STAR, true);
            }
        }

        updateParticles();
        updateFloaters();
        gamePanel.repaint();
    }

    int computeLevel() {
        if (mode == GameMode.SURVIVAL) return Math.min(5, 1 + whacked / 15);
        return Math.min(5, 1 + elapsed / 20);
    }

    int currentSpawnDelay() {
        int base = (diff == Difficulty.EASY) ? 950 : (diff == Difficulty.HARD) ? 540 : 700;
        if (mode == GameMode.ZEN) base += 150;
        int d = base - (level - 1) * 55;
        if (frenzyTicks > 0) d /= 2;
        return Math.max(240, d);
    }

    int maxConcurrent() {
        int mc = level >= 4 ? 3 : level >= 2 ? 2 : 1;
        if (mode == GameMode.ZEN || diff == Difficulty.EASY) mc = Math.min(mc, 2);
        return mc;
    }

    void spawnMole() {
        // find a free hole
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            boolean used = false;
            for (Mole m : moles) if (m.hole == i) used = true;
            if (!used) free.add(i);
        }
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
        int speed = (diff == Difficulty.EASY) ? 6 : (diff == Difficulty.HARD) ? -6 : 0;
        int lvl = (level - 1) * 3;
        switch (type) {
            case NORMAL: return Math.max(12, 32 - lvl + speed);
            case GOLDEN: return Math.max(10, 17 - lvl / 2 + speed / 2);
            case HEART:  return Math.max(12, 24 + speed);
            default:     return Math.max(12, 26 - lvl / 2 + speed); // bomb, frost, double
        }
    }

    // ==================================================================
    //  Input & scoring
    // ==================================================================

    void onMousePress(Point p) {
        if (!isPlaying || paused) return;
        clicks++;
        whackTicks = 5;
        mousePos = p;

        Mole target = null;
        for (int i = moles.size() - 1; i >= 0; i--) {
            Mole m = moles.get(i);
            if (m.phase == P_HIT || m.phase == P_BOOM) continue;
            Point hp = holes[m.hole];
            Ellipse2D box = new Ellipse2D.Double(hp.x - 42, hp.y - 80, 84, 90);
            if (box.contains(p)) { target = m; break; }
        }

        if (target == null) {
            // Whiffed on empty grass
            streak = 0;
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
        gamePanel.repaint();
    }

    void handleHit(Mole m) {
        hitClicks++;
        Point hp = holes[m.hole];

        if (m.type == MoleType.BOMB) {
            m.phase = P_BOOM;
            m.phaseTick = 0;
            score = Math.max(0, score - 25);
            streak = 0;
            shakeTicks = 12;
            boomParticles(hp.x, hp.y - 40);
            addFloater(hp.x, hp.y - 84, "-25  BOOM!", new Color(229, 57, 53), 16);
            sfxBomb();
            if (mode == GameMode.SURVIVAL) loseHeart("BOMB!");
            return;
        }

        m.phase = P_HIT;
        m.phaseTick = 0;
        streak++;
        missCounter = 0;
        bestStreak = Math.max(bestStreak, streak);
        whacked++;
        int pts = pointsFor(m.type);
        score += pts;
        hitParticles(m.type, hp.x, hp.y - 40);
        addFloater(hp.x, hp.y - 84, "+" + pts, colorFor(m.type), 16);

        switch (m.type) {
            case GOLDEN: sfxGolden(); break;
            case FROST:
                frostTicks = FROST_DURATION;
                addFloater(hp.x, hp.y - 110, "TIME FROZEN!", new Color(2, 136, 209), 14);
                sfxFreeze();
                break;
            case DOUBLE:
                doubleTicks = DOUBLE_DURATION;
                addFloater(hp.x, hp.y - 110, "DOUBLE POINTS!", new Color(230, 126, 0), 14);
                sfxDouble();
                break;
            case HEART: applyHeart(hp); break;
            default: sfxHit();
        }

        if (streak == FRENZY_AT_STREAK && frenzyTicks <= 0) {
            frenzyTicks = FRENZY_DURATION;
            addFloater(gamePanel.getWidth() / 2.0, 330, "FRENZY!  EVERYTHING x2",
                    new Color(229, 57, 53), 20);
            sfxLevel();
        }
    }

    int pointsFor(MoleType type) {
        int base = (type == MoleType.GOLDEN) ? 50 : 10;
        int mult = comboMult() * (doubleTicks > 0 ? 2 : 1) * (frenzyTicks > 0 ? 2 : 1);
        return base * mult;
    }

    int comboMult() {
        return streak >= 15 ? 4 : streak >= 10 ? 3 : streak >= 5 ? 2 : 1;
    }

    void applyHeart(Point hp) {
        if (mode == GameMode.SURVIVAL) {
            if (hearts < MAX_HEARTS) {
                hearts++;
                addFloater(hp.x, hp.y - 110, "+1 HEART!", new Color(240, 98, 146), 14);
            } else {
                score += 25;
                addFloater(hp.x, hp.y - 110, "+25 (HEARTS FULL)", new Color(240, 98, 146), 14);
            }
        } else {
            timeLeft = Math.min(99, timeLeft + 3);
            addFloater(hp.x, hp.y - 110, "+3 SECONDS!", new Color(240, 98, 146), 14);
        }
        sfxHeart();
    }

    void loseHeart(String why) {
        if (mode != GameMode.SURVIVAL) return;
        hearts--;
        shakeTicks = Math.max(shakeTicks, 8);
        addFloater(gamePanel.getWidth() / 2.0, 360, "LOST A HEART!  (" + why + ")",
                new Color(183, 28, 28), 16);
        sfxHeartLost();
        if (hearts <= 0) endGame();
    }

    void handleEscape(Mole m) {
        if (m.type == MoleType.NORMAL || m.type == MoleType.GOLDEN) {
            escaped++;
            escapeCount++;
            streak = 0;
            missCounter++;
            if (mode == GameMode.SURVIVAL) {
                if (m.type == MoleType.GOLDEN) {
                    loseHeart("GOLDEN ESCAPED!");
                } else if (escapeCount % 3 == 0) {
                    loseHeart("3 MOLES ESCAPED!");
                }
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
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1.5, 26,
                            4 + random.nextInt(4), new Color(255, 202, 40), SH_STAR, false);
                }
                break;
            case FROST:
                for (int i = 0; i < 12; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 1 + random.nextDouble() * 2.5;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1, 24,
                            3 + random.nextInt(4), new Color(129, 212, 250), SH_CIRCLE, false);
                }
                break;
            case DOUBLE:
                for (int i = 0; i < 12; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 1 + random.nextDouble() * 3;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1.5, 24,
                            3 + random.nextInt(4), new Color(255, 167, 38), SH_CIRCLE, false);
                }
                break;
            case HEART:
                for (int i = 0; i < 10; i++) {
                    addParticle(x + random.nextInt(50) - 25, y + random.nextInt(20) - 10,
                            random.nextDouble() * 1.2 - 0.6, -0.6 - random.nextDouble(), 30,
                            5, new Color(240, 98, 146), SH_HEART, true);
                }
                break;
            default: // NORMAL: dirt + stars
                for (int i = 0; i < 12; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 1 + random.nextDouble() * 3;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 1.5, 22,
                            3 + random.nextInt(4), new Color(115, 79, 64), SH_CIRCLE, false);
                }
                for (int i = 0; i < 5; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double sp = 2 + random.nextDouble() * 2;
                    addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp - 2, 20, 5,
                            new Color(255, 241, 118), SH_STAR, false);
                }
        }
    }

    void boomParticles(int x, int y) {
        for (int i = 0; i < 14; i++) {
            addParticle(x + random.nextInt(30) - 15, y + random.nextInt(16) - 8,
                    random.nextDouble() * 1 - 0.5, -0.6 - random.nextDouble() * 0.9, 40,
                    8 + random.nextInt(8), new Color(120, 110, 100), SH_CIRCLE, true);
        }
        for (int i = 0; i < 12; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            double sp = 2 + random.nextDouble() * 4;
            addParticle(x, y, Math.cos(a) * sp, Math.sin(a) * sp, 20,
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
            f.y -= 0.7;
            f.life--;
            if (f.life <= 0) it.remove();
        }
    }

    // ==================================================================
    //  High score persistence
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
        if (!soundOn) return;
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
                        short v = (short) (Math.sin(2 * Math.PI * f * i / 44100.0) * env * amp);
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
        if (!soundOn) return;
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
                    last = (last + 0.02 * white) / 1.02; // crude low-pass rumble
                    double val = last * amp * 8 * env
                            + Math.sin(2 * Math.PI * 70 * i / 44100.0) * amp * 0.6 * env;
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

    static void sfxHit()       { playSeq(new double[]{660, 990}, 45, 8000); }
    static void sfxGolden()    { playSeq(new double[]{523, 659, 784, 1047}, 60, 8500); }
    static void sfxBomb()      { playNoise(300, 11000); playSeq(new double[]{90}, 220, 9000); }
    static void sfxWhiff()     { playSeq(new double[]{180}, 60, 6000); }
    static void sfxFreeze()    { playSeq(new double[]{900, 700, 500, 380}, 55, 7500); }
    static void sfxDouble()    { playSeq(new double[]{660, 880, 660, 880}, 55, 8000); }
    static void sfxHeart()     { playSeq(new double[]{587, 880}, 90, 8000); }
    static void sfxLevel()     { playSeq(new double[]{523, 659, 784, 1047}, 70, 8500); }
    static void sfxHeartLost() { playSeq(new double[]{160, 130}, 120, 9000); }
    static void sfxStart()     { playSeq(new double[]{392, 523, 659}, 80, 8500); }
    static void sfxGameOver()  { playSeq(new double[]{523, 392, 330, 262}, 140, 8500); }
    static void sfxTick()      { playSeq(new double[]{880}, 60, 5000); }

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
    //  The meadow
    // ==================================================================

    class GamePanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // 1. Soft Sky Gradient (fills everything so screen-shake gaps stay sky-coloured)
            GradientPaint sky = new GradientPaint(0, 0, new Color(110, 195, 255), 0, 260, new Color(225, 246, 255));
            g2.setPaint(sky);
            g2.fillRect(0, 0, w, h);

            // Screen shake (game over / menu is always calm)
            if (shakeTicks > 0 && isPlaying && !paused) {
                int mag = Math.min(5, shakeTicks / 3);
                g2.translate(random.nextInt(mag * 2 + 1) - mag, random.nextInt(mag * 2 + 1) - mag);
            }

            // 2. Warm Glowing Sun
            g2.setColor(new Color(255, 238, 130, 90));
            g2.fillOval(575, 18, 105, 105);
            g2.setColor(new Color(255, 215, 64));
            g2.fillOval(592, 35, 70, 70);

            // 3. Fluffy Puffy Clouds
            drawCloud(g2, 230, 35, 1.0);
            drawCloud(g2, 430, 60, 0.8);

            // 4. Curved Rolling Distant Hills
            Path2D backHill = new Path2D.Double();
            backHill.moveTo(0, 240);
            backHill.curveTo(180, 140, 420, 160, w, 220);
            backHill.lineTo(w, 300);
            backHill.lineTo(0, 300);
            backHill.closePath();
            g2.setColor(new Color(129, 199, 132));
            g2.fill(backHill);

            // 5. Curved Main Meadow Field
            Path2D meadow = new Path2D.Double();
            meadow.moveTo(0, 220);
            meadow.curveTo(260, 185, 500, 245, w, 205);
            meadow.lineTo(w, h);
            meadow.lineTo(0, h);
            meadow.closePath();
            GradientPaint grass = new GradientPaint(0, 200, new Color(102, 182, 68), 0, h, new Color(62, 132, 40));
            g2.setPaint(grass);
            g2.fill(meadow);

            // 6. Organic Trees Framing Left & Right (branches hold the HUD planks)
            drawOrganicTree(g2, 55, 235, true, false);
            drawOrganicTree(g2, w - 55, 235, false, true);

            // 7. HUD planks
            drawHangingPlank(g2, 95, 95, "SCORE: " + score);

            String statText;
            Color statCol = new Color(255, 248, 225);
            if (isPlaying && mode == GameMode.SURVIVAL) {
                statText = "HEARTS: " + hearts;
            } else {
                statText = "TIME: " + timeLeft + "s";
                if (isPlaying && mode != GameMode.SURVIVAL && timeLeft <= 10) {
                    statCol = new Color(255, 138, 128);
                }
            }
            drawHangingPlank(g2, 95, 152, statText, statCol);
            drawHangingPlank(g2, w - 240, 148, "LEVEL: " + level);
            drawHangingPlank(g2, w - 240, 205, "BEST: " + bestScore());

            // Survival heart charms dangling under the hearts plank
            if (isPlaying && mode == GameMode.SURVIVAL) {
                for (int i = 0; i < MAX_HEARTS; i++) {
                    drawHeartShape(g2, 118 + i * 20, 200, 7,
                            i < hearts ? new Color(229, 57, 53) : new Color(120, 100, 90, 140));
                }
            }

            drawMultiBadge(g2);
            if (isPlaying) drawEffectsHud(g2);

            // 8. Decorative Grass Tufts & Wildflowers
            drawGrassTuft(g2, 90, 350);
            drawGrassTuft(g2, 640, 330);
            drawGrassTuft(g2, 270, 445);
            drawGrassTuft(g2, 475, 535);

            // 9. Dirt burrows...
            for (int i = 0; i < 9; i++) {
                drawHoleBase(g2, holes[i].x, holes[i].y);
            }
            // ...and whoever is popping out of them
            for (Mole m : moles) {
                drawMole(g2, m);
            }

            // 10. Particles & floating score popups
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
                int alpha = Math.min(255, (int) (255.0 * f.life / 18));
                g2.setColor(new Color(f.col.getRed(), f.col.getGreen(), f.col.getBlue(), alpha));
                g2.setFont(new Font("SansSerif", Font.BOLD, f.size));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(f.text, (int) (f.x - fm.stringWidth(f.text) / 2.0), (int) f.y);
            }

            // 11. Weather-ish full-screen effect tints
            if (isPlaying && frostTicks > 0) {
                g2.setColor(new Color(100, 190, 255, 30));
                g2.fillRect(0, 0, w, h);
            }
            if (isPlaying && frenzyTicks > 0) {
                int a = 18 + (animTick % 20 < 10 ? 8 : 0);
                g2.setColor(new Color(255, 82, 82, a));
                g2.fillRect(0, 0, w, h);
            }

            // 12. Overlays & hammer cursor
            if (!isPlaying) {
                drawMenuOverlay(g2, w, h);
            } else if (paused) {
                drawPauseOverlay(g2, w, h);
            }
            drawHammer(g2);
        }

        // ------------------------------------------------------------
        //  HUD pieces
        // ------------------------------------------------------------

        private void drawEffectsHud(Graphics2D g2) {
            int pw = getWidth();
            // Streak meter
            int bw = 190, bx = pw / 2 - bw / 2, by = 42;
            g2.setColor(new Color(62, 39, 35, 170));
            g2.fillRoundRect(bx, by, bw, 20, 12, 12);
            int fillW = (int) (bw * Math.min(streak, 15) / 15.0);
            Color fill = streak >= 10 ? new Color(239, 83, 80)
                    : streak >= 5 ? new Color(255, 167, 38) : new Color(129, 199, 132);
            if (fillW > 3) {
                g2.setColor(fill);
                g2.fillRoundRect(bx + 2, by + 2, Math.max(fillW - 4, 3), 16, 10, 10);
            }
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            String txt = "STREAK " + streak + (comboMult() > 1 ? "   x" + comboMult() : "");
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(txt, pw / 2 - fm.stringWidth(txt) / 2, by + 14);

            // Active effect badges
            List<String> badges = new ArrayList<>();
            List<Color> bcols = new ArrayList<>();
            if (doubleTicks > 0) { badges.add("2X POINTS  " + secs(doubleTicks) + "s"); bcols.add(new Color(255, 202, 40)); }
            if (frostTicks > 0)  { badges.add("FROZEN  " + secs(frostTicks) + "s"); bcols.add(new Color(79, 195, 247)); }
            if (frenzyTicks > 0) { badges.add("FRENZY  " + secs(frenzyTicks) + "s"); bcols.add(new Color(239, 83, 80)); }
            int totalW = 0;
            for (String b : badges) totalW += b.length() * 7 + 26 + 8;
            int cx = pw / 2 - totalW / 2;
            for (int i = 0; i < badges.size(); i++) {
                String b = badges.get(i);
                int bwid = b.length() * 7 + 26;
                g2.setColor(bcols.get(i));
                g2.fillRoundRect(cx, 68, bwid, 20, 12, 12);
                g2.setColor(new Color(62, 39, 35));
                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                g2.drawString(b, cx + 13, 82);
                cx += bwid + 8;
            }
        }

        private int secs(int ticks) {
            return (ticks + 29) / 30;
        }

        private void drawMultiBadge(Graphics2D g2) {
            if (!isPlaying) return;
            boolean frenzy = frenzyTicks > 0;
            int mult = comboMult();
            if (mult <= 1 && !frenzy) return;
            int cx = 246, cy = 115;
            int r = frenzy ? 14 + (animTick % 14 < 7 ? 2 : 0) : 13;
            g2.setColor(frenzy ? new Color(239, 83, 80) : new Color(255, 202, 40));
            g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g2.setColor(new Color(62, 39, 35));
            g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            String t = frenzy ? "x2!" : "x" + mult;
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(t, cx - fm.stringWidth(t) / 2, cy + 4);
        }

        // ------------------------------------------------------------
        //  Overlays
        // ------------------------------------------------------------

        private void drawMenuOverlay(Graphics2D g2, int pw, int ph) {
            int cardW = 560, cardH = 470;
            int x0 = (pw - cardW) / 2;
            int y0 = Math.max(20, (ph - cardH) / 2 - 20);
            g2.setColor(new Color(255, 250, 231, 240));
            g2.fillRoundRect(x0, y0, cardW, cardH, 26, 26);
            g2.setColor(new Color(121, 85, 72));
            g2.setStroke(new BasicStroke(4f));
            g2.drawRoundRect(x0, y0, cardW, cardH, 26, 26);

            g2.setColor(new Color(62, 39, 35));
            g2.setFont(new Font("SansSerif", Font.BOLD, 34));
            String t1 = "WHACK-A-MOLE";
            g2.drawString(t1, x0 + cardW / 2 - g2.getFontMetrics().stringWidth(t1) / 2, y0 + 52);
            g2.setColor(new Color(202, 140, 10));
            g2.setFont(new Font("SansSerif", Font.BOLD, 20));
            String t2 = "~ M E A D O W   D E L U X E ~";
            g2.drawString(t2, x0 + cardW / 2 - g2.getFontMetrics().stringWidth(t2) / 2, y0 + 80);

            g2.setColor(new Color(93, 64, 55));
            g2.setFont(new Font("SansSerif", Font.ITALIC, 13));
            String t3 = "pick a MODE + DIFFICULTY on the log below, then press START";
            g2.drawString(t3, x0 + cardW / 2 - g2.getFontMetrics().stringWidth(t3) / 2, y0 + 104);

            // Mole legend, two columns
            MoleType[] types = { MoleType.NORMAL, MoleType.GOLDEN, MoleType.BOMB,
                    MoleType.FROST, MoleType.DOUBLE, MoleType.HEART };
            String[] labels = {
                    "Mole:  +10",
                    "Golden:  +50  (fast!)",
                    "Bomb:  -25 & heart!",
                    "Frost:  freeze 3s",
                    "Double:  x2 for 8s",
                    "Heart:  +3s / +1 heart"
            };
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            for (int i = 0; i < types.length; i++) {
                int ix = x0 + 52 + (i % 2) * 268;
                int iy = y0 + 142 + (i / 2) * 52;
                drawMoleIcon(g2, ix, iy, types[i]);
                g2.setColor(new Color(62, 39, 35));
                g2.drawString(labels[i], ix + 28, iy + 5);
            }

            // Best score for the currently selected mode/difficulty
            g2.setColor(new Color(121, 85, 72));
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            String bestLine = "BEST  -  " + mode.name() + " / " + diff.name() + ":  " + bestScore();
            g2.drawString(bestLine, x0 + cardW / 2 - g2.getFontMetrics().stringWidth(bestLine) / 2, y0 + 336);

            // Last game results
            if (hasLastGame) {
                int lx = x0 + 36, ly = y0 + 356, lw = cardW - 72, lh = 92;
                g2.setColor(new Color(255, 236, 179));
                g2.fillRoundRect(lx, ly, lw, lh, 16, 16);
                g2.setColor(new Color(202, 140, 10));
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(lx, ly, lw, lh, 16, 16);
                g2.setColor(new Color(62, 39, 35));
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                g2.drawString("LAST GAME  (" + lastModeLabel + ")", lx + 14, ly + 22);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
                g2.drawString("Score " + lastScore + "     Best streak " + lastBestStreak
                                + "     Whacked " + lastWhacked + "     Accuracy " + lastAcc + "%",
                        lx + 14, ly + 44);
                if (lastNewBest) {
                    g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                    Color gold = animTick % 24 < 12 ? new Color(230, 126, 0) : new Color(255, 202, 40);
                    g2.setColor(gold);
                    g2.drawString("* NEW BEST! *", lx + 14, ly + 74);
                }
            }
        }

        private void drawPauseOverlay(Graphics2D g2, int pw, int ph) {
            g2.setColor(new Color(20, 26, 20, 120));
            g2.fillRect(0, 0, pw, ph);
            g2.setColor(new Color(255, 248, 225));
            g2.setFont(new Font("SansSerif", Font.BOLD, 44));
            String t = "PAUSED";
            g2.drawString(t, pw / 2 - g2.getFontMetrics().stringWidth(t) / 2, ph / 2 - 14);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 15));
            String t2 = "press SPACE or click Resume to keep whacking";
            g2.drawString(t2, pw / 2 - g2.getFontMetrics().stringWidth(t2) / 2, ph / 2 + 26);
        }

        // ------------------------------------------------------------
        //  Scenery (from the original meadow, plus a mirrored branch)
        // ------------------------------------------------------------

        private void drawCloud(Graphics2D g2, int x, int y, double scale) {
            g2.setColor(new Color(255, 255, 255, 230));
            int s50 = (int) (50 * scale);
            int s35 = (int) (35 * scale);
            int s65 = (int) (65 * scale);
            int s45 = (int) (45 * scale);
            g2.fillOval(x, y + (int) (10 * scale), s50, s35);
            g2.fillOval(x + (int) (22 * scale), y, s65, s45);
            g2.fillOval(x + (int) (55 * scale), y + (int) (10 * scale), s50, s35);
        }

        private void drawOrganicTree(Graphics2D g2, int baseX, int baseY,
                                     boolean extendBranchRight, boolean extendBranchLeft) {
            // Curved tapered trunk with roots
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

            // Layered organic leafy canopy puffs
            g2.setColor(new Color(46, 125, 50));
            g2.fillOval(baseX - 75, baseY - 220, 95, 85);
            g2.fillOval(baseX - 15, baseY - 225, 100, 90);
            g2.setColor(new Color(67, 160, 71));
            g2.fillOval(baseX - 55, baseY - 245, 110, 95);
            g2.setColor(new Color(102, 187, 106));
            g2.fillOval(baseX - 35, baseY - 230, 75, 65);
        }

        private void drawHangingPlank(Graphics2D g2, int x, int y, String text) {
            drawHangingPlank(g2, x, y, text, new Color(255, 248, 225));
        }

        private void drawHangingPlank(Graphics2D g2, int x, int y, String text, Color textColor) {
            // Ropes holding the plank
            g2.setColor(new Color(194, 164, 120));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawLine(x + 22, y - 14, x + 22, y + 6);
            g2.drawLine(x + 118, y - 14, x + 118, y + 6);

            // Organic curved wooden plank (slightly warped edges, not a rigid rectangle)
            Path2D plank = new Path2D.Double();
            plank.moveTo(x + 6, y + 4);
            plank.quadTo(x + 70, y, x + 136, y + 5);
            plank.quadTo(x + 142, y + 22, x + 135, y + 40);
            plank.quadTo(x + 70, y + 44, x + 5, y + 39);
            plank.quadTo(x, y + 22, x + 6, y + 4);
            plank.closePath();
            g2.setColor(new Color(141, 90, 52));
            g2.fill(plank);
            g2.setColor(new Color(78, 52, 46));
            g2.setStroke(new BasicStroke(2.5f));
            g2.draw(plank);
            g2.setColor(textColor);
            g2.setFont(new Font("SansSerif", Font.BOLD, 16));
            g2.drawString(text, x + 20, y + 28);
        }

        private void drawGrassTuft(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(56, 124, 36));
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new QuadCurve2D.Double(x, y, x - 6, y - 12, x - 12, y - 16));
            g2.draw(new QuadCurve2D.Double(x + 4, y, x + 4, y - 14, x + 3, y - 20));
            g2.draw(new QuadCurve2D.Double(x + 8, y, x + 14, y - 12, x + 19, y - 15));
        }

        private void drawHoleBase(Graphics2D g2, int cx, int cy) {
            // Irregular organic dirt mound (overlapping ellipses)
            g2.setColor(new Color(115, 79, 64));
            g2.fillOval(cx - 60, cy - 17, 120, 42);
            g2.fillOval(cx - 52, cy - 21, 75, 36);
            g2.fillOval(cx - 18, cy - 20, 72, 38);
            // Small pebbles around burrow
            g2.setColor(new Color(158, 158, 158));
            g2.fillOval(cx - 56, cy + 12, 11, 7);
            g2.fillOval(cx + 45, cy + 10, 13, 8);
            g2.setColor(new Color(120, 120, 120));
            g2.fillOval(cx + 36, cy + 17, 8, 5);
            // Dark burrow interior
            g2.setColor(new Color(42, 25, 20));
            g2.fillOval(cx - 46, cy - 12, 92, 30);
        }

        // ------------------------------------------------------------
        //  The cast
        // ------------------------------------------------------------

        private void drawMole(Graphics2D g2, Mole m) {
            Point hp = holes[m.hole];
            int cx = hp.x, cy = hp.y;

            double t;
            if (m.phase == P_RISE) t = m.phaseTick / (double) RISE_TICKS;
            else if (m.phase == P_HIDE) t = 1.0 - m.phaseTick / (double) HIDE_TICKS;
            else t = 1.0;
            double ease = t * t * (3 - 2 * t);
            int off = (int) ((1 - ease) * 76);

            // Clip to the burrow mouth so the mole rises from inside the hole
            Shape oldClip = g2.getClip();
            g2.setClip(new Ellipse2D.Double(cx - 48, cy - 92, 96, 94));
            g2.translate(0, off);
            if (m.phase == P_BOOM) {
                drawBombBlast(g2, cx, cy, m.phaseTick);
            } else if (m.type == MoleType.BOMB) {
                drawBomb(g2, cx, cy);
            } else {
                drawMoleBody(g2, cx, cy, m);
            }
            g2.translate(0, -off);
            g2.setClip(oldClip);

            // Frozen shimmer while time is stopped
            if (frostTicks > 0 && m.phase != P_HIT && m.phase != P_BOOM) {
                g2.setColor(new Color(120, 200, 255, 80));
                g2.fillOval(cx - 34, cy - 66, 68, 74);
                drawSnowflake(g2, cx + 26, cy - 62, 7);
            }

            // Front dirt lip so the mole emerges naturally from the hole
            g2.setColor(new Color(115, 79, 64));
            g2.fillArc(cx - 60, cy - 17, 120, 42, 180, 180);

            // Speech bubble (drawn outside the clip)
            if (m.phase == P_UP) drawMoleBubble(g2, cx, cy, m);
        }

        private void drawMoleBody(Graphics2D g2, int cx, int cy, Mole m) {
            boolean hit = m.phase == P_HIT;
            Color body = colorFor(m.type);
            if (hit && m.type == MoleType.NORMAL) body = new Color(229, 115, 115);
            g2.setColor(body);
            g2.fillRoundRect(cx - 32, cy - 58, 64, 68, 55, 55);
            // Snout
            g2.setColor(new Color(235, 198, 174));
            g2.fillOval(cx - 19, cy - 31, 38, 23);
            g2.setColor(new Color(240, 98, 146));
            g2.fillOval(cx - 7, cy - 29, 14, 10);

            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            if (hit) {
                // Dizzy X eyes for everyone
                g2.setColor(Color.BLACK);
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                g2.drawString("X", cx - 18, cy - 35);
                g2.drawString("X", cx + 9, cy - 35);
                return;
            }

            switch (m.type) {
                case GOLDEN: {
                    // Crown
                    Polygon crown = new Polygon(
                            new int[] { cx - 17, cx - 17, cx - 11, cx - 5, cx + 1, cx + 7, cx + 13, cx + 17, cx + 17 },
                            new int[] { cy - 55, cy - 69, cy - 57, cy - 71, cy - 57, cy - 71, cy - 57, cy - 69, cy - 55 }, 9);
                    g2.setColor(new Color(255, 202, 40));
                    g2.fillPolygon(crown);
                    g2.setColor(new Color(202, 140, 10));
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawPolygon(crown);
                    // Star eyes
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
                    // Coin badge
                    g2.setColor(new Color(255, 202, 40));
                    g2.fillOval(cx + 16, cy - 52, 22, 22);
                    g2.setColor(new Color(121, 85, 72));
                    g2.drawOval(cx + 16, cy - 52, 22, 22);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                    g2.drawString("2X", cx + 20, cy - 37);
                    g2.setColor(Color.BLACK);
                    g2.setStroke(new BasicStroke(2.2f));
                    g2.draw(new QuadCurve2D.Double(cx - 10, cy - 15, cx + 1, cy - 9, cx + 12, cy - 17));
                    break;
                }
                case HEART: {
                    g2.setColor(Color.BLACK);
                    // Happy closed ^ ^ eyes
                    g2.draw(new QuadCurve2D.Double(cx - 18, cy - 37, cx - 12, cy - 46, cx - 6, cy - 37));
                    g2.draw(new QuadCurve2D.Double(cx + 6, cy - 37, cx + 12, cy - 46, cx + 18, cy - 37));
                    // Blush
                    g2.setColor(new Color(240, 98, 146, 120));
                    g2.fillOval(cx - 24, cy - 34, 10, 6);
                    g2.fillOval(cx + 14, cy - 34, 10, 6);
                    drawHeartShape(g2, cx + 18, cy - 52, 6, Color.WHITE);
                    g2.setColor(Color.BLACK);
                    g2.draw(new QuadCurve2D.Double(cx - 8, cy - 15, cx, cy - 10, cx + 8, cy - 15));
                    break;
                }
                default: {
                    // NORMAL - mood face (streak makes it scared, misses make it laugh)
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    if (streak >= 3) {
                        // SCARED: wide eyes, worried brows, wavy mouth, sweat drop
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
                    } else if (missCounter >= 2) {
                        // LAUGHING at you
                        g2.setColor(Color.BLACK);
                        g2.draw(new QuadCurve2D.Double(cx - 19, cy - 37, cx - 13, cy - 46, cx - 7, cy - 37));
                        g2.draw(new QuadCurve2D.Double(cx + 7, cy - 37, cx + 13, cy - 46, cx + 19, cy - 37));
                        g2.setColor(new Color(183, 28, 28));
                        g2.fillArc(cx - 11, cy - 20, 22, 14, 180, 180);
                    } else {
                        // TAUNTING: smug default
                        g2.setColor(Color.BLACK);
                        g2.fillOval(cx - 16, cy - 43, 8, 8);
                        g2.fillOval(cx + 8, cy - 43, 8, 8);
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
            // Round black bomb body
            g2.setColor(new Color(55, 71, 79));
            g2.fillOval(cx - 30, cy - 56, 60, 58);
            g2.setColor(new Color(84, 110, 122));
            g2.fillOval(cx - 22, cy - 50, 18, 14); // shine
            // Fuse
            g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(141, 110, 74));
            g2.draw(new QuadCurve2D.Double(cx, cy - 56, cx + 2, cy - 72, cx + 14, cy - 78));
            // Spark
            int fl = (animTick % 6 < 3) ? 6 : 4;
            drawStar(g2, cx + 15, cy - 79, fl, new Color(255, 179, 0));
            // Angry eyes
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
            // Nasty grin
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
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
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
            // Little bubble tail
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
                    case GOLDEN: drawStar(g2, x, y - 18, 6, new Color(255, 202, 40)); break;
                    case FROST:  drawSnowflake(g2, x + 12, y - 10, 5); break;
                    case DOUBLE:
                        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                        g2.drawString("2X", x - 16, y - 6);
                        break;
                    case HEART:  drawHeartShape(g2, x - 16, y - 12, 5, new Color(240, 98, 146)); break;
                    default: break;
                }
            }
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
        //  Hammer cursor
        // ------------------------------------------------------------

        private void drawHammer(Graphics2D g2) {
            if (mousePos == null) return;
            double swing = 0;
            if (whackTicks > 0) {
                swing = Math.toRadians(75 * whackTicks / 5.0);
            }
            Graphics2D g = (Graphics2D) g2.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(mousePos.x, mousePos.y);
            g.rotate(Math.toRadians(-38) + swing);
            // Handle
            g.setColor(new Color(141, 110, 74));
            g.fillRoundRect(-5, 6, 10, 62, 6, 6);
            g.setColor(new Color(104, 79, 52));
            g.drawRoundRect(-5, 6, 10, 62, 6, 6);
            // Head
            g.setColor(new Color(144, 164, 174));
            g.fillRoundRect(-26, -16, 52, 24, 9, 9);
            g.setColor(new Color(96, 125, 139));
            g.drawRoundRect(-26, -16, 52, 24, 9, 9);
            g.setColor(new Color(176, 190, 197));
            g.fillRoundRect(-26, -16, 52, 8, 9, 9);
            g.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WhackAMoleDeluxe::new);
    }
}
