package cosmos;

import cosmos.audio.SoundEngine;
import cosmos.ui.AssetLibrary;
import cosmos.ui.CosmosPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * COSMOS SCALE — Nested Micro-to-Cosmos & Live Solar System Explorer (Pure Java 11+).
 */
public final class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        if (System.getProperty("os.name", "").toLowerCase().contains("linux")) {
            System.setProperty("sun.java2d.opengl", "true");
        }
        SwingUtilities.invokeLater(Main::launch);
    }

    private static void launch() {
        AssetLibrary assets = new AssetLibrary();
        SoundEngine sound = new SoundEngine();

        JFrame frame = new JFrame("COSMOS SCALE");
        if (assets.appIcon != null) frame.setIconImage(assets.appIcon);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(920, 620));

        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        frame.setSize(
                Math.min(1280, Math.max(980, (int) (scr.width * 0.80))),
                Math.min(820, Math.max(660, (int) (scr.height * 0.80)))
        );
        frame.setLocationRelativeTo(null);

        CosmosPanel panel = new CosmosPanel(assets, sound);
        frame.setContentPane(panel);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                panel.stop();
                sound.dispose();
            }
        });

        frame.setVisible(true);
        panel.start();
    }
}
