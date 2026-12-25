package baghchal.ui;

import baghchal.audio.SoundManager;
import baghchal.game.*;

import javax.swing.*;
import java.awt.*;

/**
 * Full gameplay screen pairing the animated BoardPanel with a crisp responsive HUD sidebar
 * and victory/draw modal banner.
 */
public class GameScreenPanel extends JPanel implements BoardPanel.StateListener {
    public interface NavigationListener {
        void onBackToMenu();
        void onOpenHowToPlay();
    }

    private final AssetManager assets;
    private final SoundManager sound;
    private final NavigationListener nav;
    private final BoardPanel boardPanel;
    private final ImageIcon tigerTurnIcon;
    private final ImageIcon goatTurnIcon;

    private final JLabel turnIcon;
    private final JLabel turnTitle;
    private final JLabel phaseLabel;
    private final JLabel reserveVal;
    private final JLabel capturedVal;
    private final JLabel trappedVal;
    private final JLabel modeBadge;
    private final JLabel statusBanner;
    private final JTextArea moveLogArea;
    private final StyledButton undoBtn;
    private final StyledButton muteBtn;
    private final StyledButton fpsBtn;
    private final JSlider volumeSlider;

    private final JPanel gameOverOverlay;
    private final JLabel overTitle = new JLabel("TIGERS WIN!");
    private final JLabel overReason = new JLabel("5 Goats captured");

    public GameScreenPanel(AssetManager assets, SoundManager sound, NavigationListener nav) {
        this.assets = assets;
        this.sound = sound;
        this.nav = nav;

        setLayout(new BorderLayout(0, 0));
        setOpaque(true);

        boardPanel = new BoardPanel(assets, sound, this);
        tigerTurnIcon = new ImageIcon(assets.tigerToken.getScaledInstance(42, 42, Image.SCALE_SMOOTH));
        goatTurnIcon = new ImageIcon(assets.goatToken.getScaledInstance(42, 42, Image.SCALE_SMOOTH));

        // Wrap board + victory overlay using OverlayLayout
        JPanel boardStage = new JPanel();
        boardStage.setOpaque(false);
        boardStage.setLayout(new OverlayLayout(boardStage));

        gameOverOverlay = buildGameOverOverlay();
        gameOverOverlay.setVisible(false);
        boardStage.add(gameOverOverlay);
        boardStage.add(boardPanel);

        add(boardStage, BorderLayout.CENTER);

        // Right responsive HUD Sidebar
        JPanel sidebar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.enableQualityHints(g);
                Theme.drawCard(g, 0, 0, getWidth(), getHeight(), 22,
                        new Color(28, 20, 22, 232), Theme.BORDER_SUBTLE, 1.4f);
                g.dispose();
            }
        };
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(296, 600));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        // Header brand + mode badge
        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);
        head.setMaximumSize(new Dimension(300, 48));
        JLabel appIco = new JLabel(new ImageIcon(assets.appIcon64.getScaledInstance(40, 40, Image.SCALE_SMOOTH)));
        head.add(appIco, BorderLayout.WEST);

        JPanel headText = new JPanel();
        headText.setOpaque(false);
        headText.setLayout(new BoxLayout(headText, BoxLayout.Y_AXIS));
        JLabel brand = new JLabel("BAGH CHAL");
        brand.setFont(Theme.serif(Font.BOLD, 22f));
        brand.setForeground(Theme.GOLD_BRIGHT);
        modeBadge = new JLabel("vs AI Tigers  •  Medium");
        modeBadge.setFont(Theme.sans(Font.PLAIN, 11.5f));
        modeBadge.setForeground(Theme.TEXT_SECONDARY);
        headText.add(brand);
        headText.add(modeBadge);
        head.add(headText, BorderLayout.CENTER);
        sidebar.add(head);
        sidebar.add(Box.createVerticalStrut(14));

        // Turn Indicator Card
        JPanel turnCard = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.enableQualityHints(g);
                Theme.drawCard(g, 0, 0, getWidth(), getHeight(), 14,
                        Theme.CARD_BG, Theme.GOLD_DIM, 1.3f);
                g.dispose();
            }
        };
        turnCard.setOpaque(false);
        turnCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        turnCard.setMaximumSize(new Dimension(300, 68));

        turnIcon = new JLabel();
        turnCard.add(turnIcon, BorderLayout.WEST);

        JPanel turnText = new JPanel();
        turnText.setOpaque(false);
        turnText.setLayout(new BoxLayout(turnText, BoxLayout.Y_AXIS));
        turnTitle = new JLabel("Goats' Turn");
        turnTitle.setFont(Theme.sans(Font.BOLD, 16f));
        turnTitle.setForeground(Theme.TEXT_PRIMARY);
        phaseLabel = new JLabel("Phase 1: Placement (20 left)");
        phaseLabel.setFont(Theme.sans(Font.PLAIN, 11.5f));
        phaseLabel.setForeground(Theme.GOLD);
        turnText.add(turnTitle);
        turnText.add(Box.createVerticalStrut(2));
        turnText.add(phaseLabel);
        turnCard.add(turnText, BorderLayout.CENTER);
        sidebar.add(turnCard);
        sidebar.add(Box.createVerticalStrut(12));

        // Stats Grid
        JPanel statsGrid = new JPanel(new GridLayout(1, 3, 8, 0));
        statsGrid.setOpaque(false);
        statsGrid.setMaximumSize(new Dimension(300, 74));

        reserveVal = makeStatValue();
        capturedVal = makeStatValue();
        capturedVal.setForeground(Theme.CRIMSON_SOFT);
        trappedVal = makeStatValue();
        trappedVal.setForeground(Theme.JADE_BRIGHT);

        statsGrid.add(makeStatCard("RESERVE", reserveVal, "/20"));
        statsGrid.add(makeStatCard("CAPTURED", capturedVal, "/5"));
        statsGrid.add(makeStatCard("TRAPPED", trappedVal, "/4"));
        sidebar.add(statsGrid);
        sidebar.add(Box.createVerticalStrut(10));

        // Live Hint/AI status
        statusBanner = new JLabel("Click any empty node to place a Goat");
        statusBanner.setFont(Theme.sans(Font.ITALIC, 11.5f));
        statusBanner.setForeground(Theme.TEXT_SECONDARY);
        statusBanner.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebar.add(statusBanner);
        sidebar.add(Box.createVerticalStrut(10));

        // Recent Moves Log
        JLabel logLbl = new JLabel("MOVE LOG");
        logLbl.setFont(Theme.sans(Font.BOLD, 10.5f));
        logLbl.setForeground(Theme.GOLD_DIM);
        logLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(logLbl);
        sidebar.add(Box.createVerticalStrut(4));

        moveLogArea = new JTextArea();
        moveLogArea.setEditable(false);
        moveLogArea.setOpaque(false);
        moveLogArea.setFont(Theme.mono(Font.PLAIN, 11.5f));
        moveLogArea.setForeground(Theme.TEXT_SECONDARY);
        moveLogArea.setLineWrap(true);
        moveLogArea.setWrapStyleWord(true);
        JScrollPane logScroll = new JScrollPane(moveLogArea) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.enableQualityHints(g);
                Theme.drawCard(g, 0, 0, getWidth(), getHeight(), 12,
                        new Color(20, 15, 17, 175), Theme.BORDER_SUBTLE, 1f);
                g.dispose();
            }
        };
        logScroll.setOpaque(false);
        logScroll.getViewport().setOpaque(false);
        logScroll.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        logScroll.setPreferredSize(new Dimension(260, 120));
        logScroll.setMaximumSize(new Dimension(300, 190));
        sidebar.add(logScroll);
        sidebar.add(Box.createVerticalStrut(12));

        // Audio volume slider row
        JPanel audioRow = new JPanel(new BorderLayout(8, 0));
        audioRow.setOpaque(false);
        audioRow.setMaximumSize(new Dimension(300, 32));
        muteBtn = new StyledButton("SFX: ON", StyledButton.Style.SUBTLE);
        muteBtn.setFont(Theme.sans(Font.PLAIN, 11f));
        muteBtn.setPreferredSize(new Dimension(82, 28));
        muteBtn.addActionListener(e -> {
            sound.toggleMute();
            muteBtn.setText(sound.isMuted() ? "SFX: OFF" : "SFX: ON");
            if (!sound.isMuted()) sound.play(SoundManager.Sfx.SELECT);
        });
        volumeSlider = new JSlider(0, 100, Math.round(sound.getVolume() * 100));
        volumeSlider.setOpaque(false);
        volumeSlider.addChangeListener(e -> sound.setVolume(volumeSlider.getValue() / 100f));
        audioRow.add(muteBtn, BorderLayout.WEST);
        audioRow.add(volumeSlider, BorderLayout.CENTER);
        sidebar.add(audioRow);
        sidebar.add(Box.createVerticalStrut(10));

        // Action Buttons Grid
        JPanel actRow1 = new JPanel(new GridLayout(1, 2, 8, 0));
        actRow1.setOpaque(false);
        actRow1.setMaximumSize(new Dimension(300, 38));
        undoBtn = new StyledButton("UNDO", StyledButton.Style.SECONDARY);
        undoBtn.setFont(Theme.sans(Font.BOLD, 12f));
        undoBtn.addActionListener(e -> {
            gameOverOverlay.setVisible(false);
            boardPanel.undo();
        });
        StyledButton restartBtn = new StyledButton("RESTART", StyledButton.Style.SECONDARY);
        restartBtn.setFont(Theme.sans(Font.BOLD, 12f));
        restartBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            gameOverOverlay.setVisible(false);
            moveLogArea.setText("");
            boardPanel.restartMatch();
        });
        actRow1.add(undoBtn);
        actRow1.add(restartBtn);
        sidebar.add(actRow1);
        sidebar.add(Box.createVerticalStrut(8));

        JPanel actRow2 = new JPanel(new GridLayout(1, 2, 8, 0));
        actRow2.setOpaque(false);
        actRow2.setMaximumSize(new Dimension(300, 36));
        fpsBtn = new StyledButton("FPS: OFF", StyledButton.Style.SUBTLE);
        fpsBtn.setFont(Theme.sans(Font.PLAIN, 11.5f));
        fpsBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.SELECT);
            boolean next = !boardPanel.isShowFps();
            boardPanel.setShowFps(next);
            fpsBtn.setText(next ? "FPS: ON" : "FPS: OFF");
        });
        StyledButton guideBtn = new StyledButton("RULES", StyledButton.Style.SUBTLE);
        guideBtn.setFont(Theme.sans(Font.PLAIN, 11.5f));
        guideBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            nav.onOpenHowToPlay();
        });
        actRow2.add(fpsBtn);
        actRow2.add(guideBtn);
        sidebar.add(actRow2);
        sidebar.add(Box.createVerticalStrut(8));

        StyledButton menuBtn = new StyledButton("MAIN MENU", StyledButton.Style.DANGER);
        menuBtn.setFont(Theme.sans(Font.BOLD, 12.5f));
        menuBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuBtn.setMaximumSize(new Dimension(300, 38));
        menuBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            gameOverOverlay.setVisible(false);
            nav.onBackToMenu();
        });
        sidebar.add(menuBtn);

        JPanel sideWrap = new JPanel(new BorderLayout());
        sideWrap.setOpaque(false);
        sideWrap.setBorder(BorderFactory.createEmptyBorder(16, 0, 16, 16));
        sideWrap.add(sidebar, BorderLayout.CENTER);
        add(sideWrap, BorderLayout.EAST);
    }

    // Victory/Draw Modal Overlay
    private JLabel makeStatValue() {
        JLabel l = new JLabel("0");
        l.setFont(Theme.serif(Font.BOLD, 24f));
        l.setForeground(Theme.TEXT_PRIMARY);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        return l;
    }

    private JPanel makeStatCard(String caption, JLabel valueLbl, String suffix) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.enableQualityHints(g);
                Theme.drawCard(g, 0, 0, getWidth(), getHeight(), 12,
                        new Color(38, 29, 30, 220), Theme.BORDER_SUBTLE, 1f);
                g.dispose();
            }
        };
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));

        JLabel cap = new JLabel(caption);
        cap.setFont(Theme.sans(Font.BOLD, 9.5f));
        cap.setForeground(Theme.TEXT_MUTED);
        cap.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel suf = new JLabel(suffix);
        suf.setFont(Theme.sans(Font.PLAIN, 10f));
        suf.setForeground(Theme.TEXT_SECONDARY);
        suf.setAlignmentX(Component.CENTER_ALIGNMENT);

        p.add(cap);
        p.add(valueLbl);
        p.add(suf);
        return p;
    }

    private JPanel buildGameOverOverlay() {
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.setAlignmentX(0.5f);
        wrap.setAlignmentY(0.5f);

        JPanel modal = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.enableQualityHints(g);
                Theme.drawCard(g, 0, 0, getWidth(), getHeight(), 22,
                        new Color(24, 17, 19, 240), Theme.GOLD, 2.2f);
                g.dispose();
            }
        };
        modal.setOpaque(false);
        modal.setLayout(new BoxLayout(modal, BoxLayout.Y_AXIS));
        modal.setBorder(BorderFactory.createEmptyBorder(26, 38, 26, 38));

        overTitle.setFont(Theme.serif(Font.BOLD, 34f));
        overTitle.setForeground(Theme.GOLD_BRIGHT);
        overTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        overReason.setFont(Theme.sans(Font.PLAIN, 14.5f));
        overReason.setForeground(Theme.TEXT_PRIMARY);
        overReason.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btns.setOpaque(false);
        StyledButton playAgain = new StyledButton("PLAY AGAIN", StyledButton.Style.PRIMARY);
        playAgain.setPreferredSize(new Dimension(148, 42));
        playAgain.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            gameOverOverlay.setVisible(false);
            moveLogArea.setText("");
            boardPanel.restartMatch();
        });
        StyledButton toMenu = new StyledButton("MENU", StyledButton.Style.SECONDARY);
        toMenu.setPreferredSize(new Dimension(110, 42));
        toMenu.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            gameOverOverlay.setVisible(false);
            nav.onBackToMenu();
        });
        btns.add(playAgain);
        btns.add(toMenu);

        modal.add(overTitle);
        modal.add(Box.createVerticalStrut(6));
        modal.add(overReason);
        modal.add(Box.createVerticalStrut(20));
        modal.add(btns);

        wrap.add(modal);
        return wrap;
    }

    public void startNewMatch(GameMode mode, Difficulty difficulty) {
        gameOverOverlay.setVisible(false);
        moveLogArea.setText("");
        muteBtn.setText(sound.isMuted() ? "SFX: OFF" : "SFX: ON");
        volumeSlider.setValue(Math.round(sound.getVolume() * 100));
        modeBadge.setText(mode == GameMode.PVP
                ? "Pass & Play (2 Players)"
                : mode.subtitle + "  •  " + difficulty.label);
        boardPanel.newMatch(mode, difficulty);
        boardPanel.startLoop();
    }

    public void setHighFpsTarget(boolean high) {
        boardPanel.setHighFpsTarget(high);
    }

    public void stopLoop() {
        boardPanel.stopLoop();
    }

    @Override
    public void onStateChanged(GameState state, Move lastMove, boolean aiThinking) {
        boolean isTiger = state.getTurn() == Piece.TIGER;
        turnIcon.setIcon(isTiger ? tigerTurnIcon : goatTurnIcon);
        turnTitle.setText(isTiger ? "Tigers' Turn" : "Goats' Turn");
        turnTitle.setForeground(isTiger ? Theme.GOLD_BRIGHT : Theme.JADE_BRIGHT);
        phaseLabel.setText(state.getPhaseLabel());

        reserveVal.setText(String.valueOf(state.getGoatsInReserve()));
        capturedVal.setText(String.valueOf(state.getGoatsCaptured()));
        trappedVal.setText(String.valueOf(state.countTrappedTigers()));
        undoBtn.setEnabled(boardPanel.canUndo());

        if (state.getStatus() != GameState.Status.PLAYING) {
            statusBanner.setText(state.getStatusReason());
        } else if (aiThinking) {
            statusBanner.setText("AI is thinking...");
        } else if (state.getTurn() == Piece.GOAT && state.isPlacementPhase()) {
            statusBanner.setText("Click any empty node to place a Goat");
        } else if (state.getTurn() == Piece.TIGER) {
            statusBanner.setText("Select a Tiger to move or jump a Goat");
        } else {
            statusBanner.setText("Select a Goat to slide to an empty node");
        }

        if (lastMove != null) {
            String mover = (state.getTurn() == Piece.GOAT) ? "T" : "G";
            String line = state.getMoveCount() + ". " + mover + ": " + lastMove.toNotation() + "   ";
            if (!moveLogArea.getText().endsWith(line)) {
                moveLogArea.append(line);
                if (state.getMoveCount() % 2 == 0) moveLogArea.append("\n");
                moveLogArea.setCaretPosition(moveLogArea.getDocument().getLength());
            }
        }
    }

    @Override
    public void onGameOver(GameState.Status status, String reason) {
        if (status == GameState.Status.TIGER_WIN) {
            overTitle.setText("TIGERS WIN!");
            overTitle.setForeground(Theme.GOLD_BRIGHT);
        } else if (status == GameState.Status.GOAT_WIN) {
            overTitle.setText("GOATS WIN!");
            overTitle.setForeground(Theme.JADE_BRIGHT);
        } else {
            overTitle.setText("DRAW MATCH");
            overTitle.setForeground(Theme.TEXT_PRIMARY);
        }
        overReason.setText(reason);
        gameOverOverlay.setVisible(true);
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.enableQualityHints(g);
        Theme.drawAmbientBackdrop(g, getWidth(), getHeight(), 0f);
        g.dispose();
    }
}
