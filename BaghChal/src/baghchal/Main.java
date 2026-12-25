package baghchal;

import baghchal.audio.SoundManager;
import baghchal.game.Difficulty;
import baghchal.game.GameMode;
import baghchal.ui.AssetManager;
import baghchal.ui.GameScreenPanel;
import baghchal.ui.HowToPlayPanel;
import baghchal.ui.MainMenuPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Bagh Chal — The Royal Strategy Game of Nepal.
 * Pure Java Swing/Java2D desktop application (zero external dependencies).
 */
public final class Main {
    private static final String CARD_MENU  = "MENU";
    private static final String CARD_GAME  = "GAME";
    private static final String CARD_GUIDE = "GUIDE";

    private static String previousCard = CARD_MENU;

    public static void main(String[] args) {
        // Enable smooth rendering & HiDPI-friendly defaults across platforms
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        if (System.getProperty("os.name", "").toLowerCase().contains("linux")) {
            System.setProperty("sun.java2d.opengl", "true");
        }

        SwingUtilities.invokeLater(Main::launch);
    }

    private static void launch() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        AssetManager assets = new AssetManager();
        SoundManager sound = new SoundManager();

        JFrame frame = new JFrame("Bagh Chal — Tigers & Goats of Nepal");
        frame.setIconImage(assets.appIcon);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(880, 620));

        // Responsive default size scaled to current display resolution
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        int initW = Math.min(1220, Math.max(940, Math.round(scr.width * 0.78f)));
        int initH = Math.min(820, Math.max(660, Math.round(scr.height * 0.80f)));
        frame.setSize(initW, initH);
        frame.setLocationRelativeTo(null);

        CardLayout cardLayout = new CardLayout();
        JPanel root = new JPanel(cardLayout);

        MainMenuPanel[] menuRef = new MainMenuPanel[1];
        GameScreenPanel[] gameRef = new GameScreenPanel[1];

        MainMenuPanel menuPanel = new MainMenuPanel(assets, sound, new MainMenuPanel.Listener() {
            @Override
            public void onStartGame(GameMode mode, Difficulty difficulty) {
                menuRef[0].stopAnim();
                previousCard = CARD_GAME;
                gameRef[0].setHighFpsTarget(menuRef[0].isHighFpsTarget());
                gameRef[0].startNewMatch(mode, difficulty);
                cardLayout.show(root, CARD_GAME);
            }

            @Override
            public void onOpenHowToPlay() {
                menuRef[0].stopAnim();
                previousCard = CARD_MENU;
                cardLayout.show(root, CARD_GUIDE);
            }

            @Override
            public void onExit() {
                sound.dispose();
                frame.dispose();
                System.exit(0);
            }

            @Override
            public void onToggleFpsCap() {
                if (gameRef[0] != null) {
                    gameRef[0].setHighFpsTarget(menuRef[0].isHighFpsTarget());
                }
            }
        });
        menuRef[0] = menuPanel;

        GameScreenPanel gamePanel = new GameScreenPanel(assets, sound, new GameScreenPanel.NavigationListener() {
            @Override
            public void onBackToMenu() {
                gameRef[0].stopLoop();
                previousCard = CARD_MENU;
                menuRef[0].startAnim();
                cardLayout.show(root, CARD_MENU);
            }

            @Override
            public void onOpenHowToPlay() {
                previousCard = CARD_GAME;
                cardLayout.show(root, CARD_GUIDE);
            }
        });
        gameRef[0] = gamePanel;

        HowToPlayPanel guidePanel = new HowToPlayPanel(assets, sound, () -> {
            if (CARD_GAME.equals(previousCard)) {
                cardLayout.show(root, CARD_GAME);
            } else {
                menuRef[0].startAnim();
                cardLayout.show(root, CARD_MENU);
            }
        });

        root.add(menuPanel, CARD_MENU);
        root.add(gamePanel, CARD_GAME);
        root.add(guidePanel, CARD_GUIDE);

        frame.setContentPane(root);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                menuPanel.stopAnim();
                gamePanel.stopLoop();
                sound.dispose();
            }
        });

        menuPanel.startAnim();
        cardLayout.show(root, CARD_MENU);
        frame.setVisible(true);
    }
}
