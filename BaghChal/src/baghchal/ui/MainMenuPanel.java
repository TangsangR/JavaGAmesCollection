package baghchal.ui;

import baghchal.audio.SoundManager;
import baghchal.game.Difficulty;
import baghchal.game.GameMode;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Professional animated Main Menu screen for Bagh Chal.
 */
public class MainMenuPanel extends JPanel {
    public interface Listener {
        void onStartGame(GameMode mode, Difficulty difficulty);
        void onOpenHowToPlay();
        void onExit();
        void onToggleFpsCap();
    }

    private final AssetManager assets;
    private final SoundManager sound;
    private final Listener listener;

    private GameMode selectedMode = GameMode.PVE_GOAT;
    private Difficulty selectedDifficulty = Difficulty.MEDIUM;
    private boolean highFps = true; // 120 FPS option vs 60 FPS

    private final List<Particle> embers = new ArrayList<>();
    private final Random rng = new Random();
    private float timeSec = 0f;
    private long lastNs = System.nanoTime();
    private final Timer animTimer;

    private final StyledButton[] modeButtons = new StyledButton[3];
    private final StyledButton[] diffButtons = new StyledButton[3];
    private final StyledButton muteBtn;
    private final StyledButton fpsBtn;
    private final JPanel diffRow;

    public MainMenuPanel(AssetManager assets, SoundManager sound, Listener listener) {
        this.assets = assets;
        this.sound = sound;
        this.listener = listener;
        setLayout(new GridBagLayout());
        setOpaque(true);

        // Seed ambient golden embers
        for (int i = 0; i < 36; i++) {
            embers.add(spawnEmber(true));
        }

        // Central glass card container
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.enableQualityHints(g);
                Theme.drawCard(g, 0, 0, getWidth(), getHeight(), 26,
                        new Color(28, 21, 23, 218), Theme.BORDER_SUBTLE, 1.5f);
                // Top ornamental gold hairline
                g.setPaint(new GradientPaint(40, 0, new Color(224, 179, 86, 0),
                        getWidth() / 2f, 0, Theme.GOLD_BRIGHT, true));
                g.fillRect(40, 2, getWidth() - 80, 2);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(28, 42, 28, 42));

        // Emblem icon
        JLabel emblemLabel = new JLabel(new ImageIcon(assets.appIcon.getScaledInstance(92, 92, Image.SCALE_SMOOTH)));
        emblemLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(emblemLabel);
        card.add(Box.createVerticalStrut(12));

        // Title
        JLabel title = new JLabel("BAGH CHAL");
        title.setFont(Theme.serif(Font.BOLD, 46f));
        title.setForeground(Theme.GOLD_BRIGHT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);

        JLabel subtitle = new JLabel("The Royal Strategy Game of Nepal  •  Tigers & Goats");
        subtitle.setFont(Theme.sans(Font.ITALIC, 14.5f));
        subtitle.setForeground(Theme.TEXT_SECONDARY);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(22));

        // Mode Selection Header
        JLabel modeLbl = new JLabel("GAME MODE");
        modeLbl.setFont(Theme.sans(Font.BOLD, 10.5f));
        modeLbl.setForeground(Theme.GOLD);
        modeLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(modeLbl);
        card.add(Box.createVerticalStrut(8));

        JPanel modeRow = new JPanel(new GridLayout(1, 3, 10, 0));
        modeRow.setOpaque(false);
        modeRow.setMaximumSize(new Dimension(500, 56));
        modeRow.setPreferredSize(new Dimension(480, 54));
        GameMode[] modes = GameMode.values();
        for (int i = 0; i < modes.length; i++) {
            final GameMode m = modes[i];
            StyledButton b = new StyledButton(m.title, StyledButton.Style.SECONDARY);
            b.setFont(Theme.sans(Font.BOLD, 13f));
            b.setToolTipText(m.subtitle);
            b.addActionListener(e -> {
                sound.play(SoundManager.Sfx.BUTTON);
                selectedMode = m;
                refreshSelections();
            });
            modeButtons[i] = b;
            modeRow.add(b);
        }
        card.add(modeRow);
        card.add(Box.createVerticalStrut(14));

        // Difficulty Row (hidden when Pass & Play is selected)
        diffRow = new JPanel();
        diffRow.setOpaque(false);
        diffRow.setLayout(new BoxLayout(diffRow, BoxLayout.Y_AXIS));
        JLabel diffLbl = new JLabel("AI DIFFICULTY");
        diffLbl.setFont(Theme.sans(Font.BOLD, 10.5f));
        diffLbl.setForeground(Theme.GOLD);
        diffLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        diffRow.add(diffLbl);
        diffRow.add(Box.createVerticalStrut(8));

        JPanel diffBtns = new JPanel(new GridLayout(1, 3, 10, 0));
        diffBtns.setOpaque(false);
        diffBtns.setMaximumSize(new Dimension(380, 42));
        diffBtns.setPreferredSize(new Dimension(360, 40));
        Difficulty[] diffs = Difficulty.values();
        for (int i = 0; i < diffs.length; i++) {
            final Difficulty d = diffs[i];
            StyledButton b = new StyledButton(d.label, StyledButton.Style.SUBTLE);
            b.setFont(Theme.sans(Font.BOLD, 12.5f));
            b.addActionListener(e -> {
                sound.play(SoundManager.Sfx.BUTTON);
                selectedDifficulty = d;
                refreshSelections();
            });
            diffButtons[i] = b;
            diffBtns.add(b);
        }
        diffRow.add(diffBtns);
        card.add(diffRow);
        card.add(Box.createVerticalStrut(22));

        // Play Button
        StyledButton playBtn = new StyledButton("PLAY MATCH", StyledButton.Style.PRIMARY);
        playBtn.setFont(Theme.sans(Font.BOLD, 16f));
        playBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        playBtn.setMaximumSize(new Dimension(320, 52));
        playBtn.setPreferredSize(new Dimension(300, 50));
        playBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            listener.onStartGame(selectedMode, selectedDifficulty);
        });
        card.add(playBtn);
        card.add(Box.createVerticalStrut(12));

        // Secondary action row
        JPanel secRow = new JPanel(new GridLayout(1, 2, 12, 0));
        secRow.setOpaque(false);
        secRow.setMaximumSize(new Dimension(320, 42));
        secRow.setPreferredSize(new Dimension(300, 40));

        StyledButton guideBtn = new StyledButton("HOW TO PLAY", StyledButton.Style.SECONDARY);
        guideBtn.setFont(Theme.sans(Font.BOLD, 12.5f));
        guideBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            listener.onOpenHowToPlay();
        });

        StyledButton exitBtn = new StyledButton("QUIT", StyledButton.Style.DANGER);
        exitBtn.setFont(Theme.sans(Font.BOLD, 12.5f));
        exitBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            listener.onExit();
        });

        secRow.add(guideBtn);
        secRow.add(exitBtn);
        card.add(secRow);
        card.add(Box.createVerticalStrut(16));

        // Footer quick toggles (Audio & FPS target)
        JPanel utilRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        utilRow.setOpaque(false);
        muteBtn = new StyledButton("Audio: ON", StyledButton.Style.SUBTLE);
        muteBtn.setFont(Theme.sans(Font.PLAIN, 12f));
        muteBtn.setPreferredSize(new Dimension(120, 32));
        muteBtn.addActionListener(e -> {
            sound.toggleMute();
            muteBtn.setText(sound.isMuted() ? "Audio: OFF" : "Audio: ON");
            if (!sound.isMuted()) sound.play(SoundManager.Sfx.SELECT);
        });

        fpsBtn = new StyledButton("Target: 120 FPS", StyledButton.Style.SUBTLE);
        fpsBtn.setFont(Theme.sans(Font.PLAIN, 12f));
        fpsBtn.setPreferredSize(new Dimension(140, 32));
        fpsBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.SELECT);
            highFps = !highFps;
            fpsBtn.setText(highFps ? "Target: 120 FPS" : "Target: 60 FPS");
            listener.onToggleFpsCap();
        });

        utilRow.add(muteBtn);
        utilRow.add(fpsBtn);
        card.add(utilRow);

        refreshSelections();
        add(card);

        animTimer = new Timer(16, e -> tick());
    }

    public void startAnim() {
        lastNs = System.nanoTime();
        muteBtn.setText(sound.isMuted() ? "Audio: OFF" : "Audio: ON");
        if (!animTimer.isRunning()) animTimer.start();
    }

    public void stopAnim() {
        if (animTimer.isRunning()) animTimer.stop();
    }

    public boolean isHighFpsTarget() {
        return highFps;
    }

    private void refreshSelections() {
        GameMode[] modes = GameMode.values();
        for (int i = 0; i < modes.length; i++) {
            modeButtons[i].setSelectedState(modes[i] == selectedMode);
        }
        Difficulty[] diffs = Difficulty.values();
        for (int i = 0; i < diffs.length; i++) {
            diffButtons[i].setSelectedState(diffs[i] == selectedDifficulty);
        }
        diffRow.setVisible(selectedMode != GameMode.PVP);
    }

    private Particle spawnEmber(boolean randomY) {
        int w = Math.max(800, getWidth());
        int h = Math.max(600, getHeight());
        float x = rng.nextFloat() * w;
        float y = randomY ? rng.nextFloat() * h : h + 10;
        float vx = (rng.nextFloat() - 0.5f) * 20f;
        float vy = -(18f + rng.nextFloat() * 34f);
        float size = 2.5f + rng.nextFloat() * 4.5f;
        float life = 5f + rng.nextFloat() * 7f;
        Color col = rng.nextBoolean()
                ? new Color(252, 206, 112, 130)
                : new Color(230, 128, 72, 110);
        return new Particle(x, y, vx, vy, size, life, -2f, col, false);
    }

    private void tick() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNs) / 1_000_000_000f);
        lastNs = now;
        timeSec += dt;

        for (int i = 0; i < embers.size(); i++) {
            Particle p = embers.get(i);
            p.x += (float) Math.sin(timeSec * 1.4 + i) * 10f * dt;
            if (!p.update(dt) || p.y < -20) {
                embers.set(i, spawnEmber(false));
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.enableQualityHints(g);
        int w = getWidth();
        int h = getHeight();

        Theme.drawAmbientBackdrop(g, w, h, timeSec);

        // Decorative giant watermark tokens on sides
        int decoSize = Math.min(w, h) / 3;
        Composite oldComp = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.14f));
        AssetManager.drawScaled(g, assets.tigerToken, -decoSize / 4, h / 2 - decoSize / 2, decoSize);
        AssetManager.drawScaled(g, assets.goatToken, w - decoSize * 3 / 4, h / 2 - decoSize / 2, decoSize);
        g.setComposite(oldComp);

        // Floating embers
        for (Particle p : embers) {
            p.draw(g);
        }

        g.dispose();
    }
}
