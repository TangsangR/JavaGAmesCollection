package baghchal.ui;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * Loads custom transparent PNG game piece icons and app emblem from classpath or local resources.
 * Provides crisp procedural fallback tokens if images are unavailable.
 */
public final class AssetManager {
    public final BufferedImage tigerToken;
    public final BufferedImage goatToken;
    public final BufferedImage appIcon;
    public final BufferedImage appIcon64;

    public AssetManager() {
        tigerToken = loadImage("tiger_token.png", true);
        goatToken  = loadImage("goat_token.png", false);
        appIcon    = loadImage("app_icon.png", true);
        appIcon64  = loadImage("app_icon_64.png", true);
    }

    private BufferedImage loadImage(String name, boolean fallbackTiger) {
        try {
            InputStream is = AssetManager.class.getResourceAsStream("/images/" + name);
            if (is != null) {
                BufferedImage img = ImageIO.read(is);
                is.close();
                if (img != null) return img;
            }
            File f = new File("resources/images/" + name);
            if (f.exists()) {
                return ImageIO.read(f);
            }
        } catch (Exception ignored) {
        }
        return createFallbackToken(256, fallbackTiger);
    }

    private BufferedImage createFallbackToken(int size, boolean tiger) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Theme.enableQualityHints(g);
        Color rim = tiger ? Theme.GOLD : new Color(210, 218, 222);
        Color fill = tiger ? Theme.CRIMSON : Theme.JADE;
        g.setColor(rim);
        g.fillOval(4, 4, size - 8, size - 8);
        g.setColor(fill);
        g.fillOval(18, 18, size - 36, size - 36);
        g.setColor(Theme.TEXT_PRIMARY);
        g.setFont(Theme.serif(Font.BOLD, size * 0.42f));
        Theme.drawCenteredString(g, tiger ? "T" : "G", size / 2, size / 2);
        g.dispose();
        return img;
    }

    public static void drawScaled(Graphics2D g, Image img, int x, int y, int size) {
        if (img == null || size <= 0) return;
        g.drawImage(img, x, y, size, size, null);
    }
}
