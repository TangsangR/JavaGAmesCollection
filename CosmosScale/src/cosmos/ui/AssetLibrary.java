package cosmos.ui;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/**
 * Loads the app emblem eagerly and other transparent PNG models lazily on demand,
 * keeping startup fast and heap usage minimal when procedural renderers are active.
 */
public final class AssetLibrary {
    public final BufferedImage appIcon;
    private BufferedImage earth, saturn, jupiter, sun;

    public AssetLibrary() {
        appIcon = load("app_icon.png");
    }

    public synchronized BufferedImage getEarth() {
        if (earth == null) earth = load("earth.png");
        return earth;
    }

    public synchronized BufferedImage getSaturn() {
        if (saturn == null) saturn = load("saturn.png");
        return saturn;
    }

    public synchronized BufferedImage getJupiter() {
        if (jupiter == null) jupiter = load("jupiter.png");
        return jupiter;
    }

    public synchronized BufferedImage getSun() {
        if (sun == null) sun = load("sun.png");
        return sun;
    }

    private BufferedImage load(String name) {
        try {
            InputStream is = AssetLibrary.class.getResourceAsStream("/images/" + name);
            if (is != null) {
                try {
                    BufferedImage img = ImageIO.read(is);
                    if (img != null) return img;
                } finally {
                    is.close();
                }
            }
            File f = new File("resources/images/" + name);
            if (f.exists()) return ImageIO.read(f);
        } catch (Exception ignored) {}
        return null;
    }
}
