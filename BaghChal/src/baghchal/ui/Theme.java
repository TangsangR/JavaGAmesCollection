package baghchal.ui;

import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;

/**
 * Cohesive Himalayan Royal Heritage palette and Java2D rendering utilities.
 */
public final class Theme {
    private Theme() {}

    // Core Surfaces
    public static final Color BG_DARK        = new Color(18, 16, 20);
    public static final Color BG_DEEP        = new Color(26, 21, 24);
    public static final Color PANEL_SURFACE  = new Color(34, 27, 29, 232);
    public static final Color CARD_BG        = new Color(45, 35, 36, 220);
    public static final Color CARD_HOVER     = new Color(62, 46, 44, 235);
    public static final Color BORDER_SUBTLE  = new Color(138, 106, 62, 105);

    // Royal Teak Board Colors
    public static final Color BOARD_FRAME_OUTER = new Color(56, 31, 19);
    public static final Color BOARD_FRAME_INNER = new Color(92, 54, 31);
    public static final Color BOARD_WOOD_LIGHT  = new Color(209, 169, 117);
    public static final Color BOARD_WOOD_DARK   = new Color(172, 126, 76);
    public static final Color BOARD_LINE_DARK   = new Color(58, 34, 18);
    public static final Color BOARD_LINE_GOLD   = new Color(118, 78, 38, 140);

    // Accents
    public static final Color GOLD           = new Color(224, 179, 86);
    public static final Color GOLD_BRIGHT    = new Color(252, 218, 134);
    public static final Color GOLD_DIM       = new Color(156, 118, 48);
    public static final Color CRIMSON        = new Color(196, 52, 46);
    public static final Color CRIMSON_SOFT   = new Color(235, 86, 74);
    public static final Color JADE           = new Color(46, 168, 132);
    public static final Color JADE_BRIGHT    = new Color(94, 224, 182);

    // Text
    public static final Color TEXT_PRIMARY   = new Color(248, 240, 224);
    public static final Color TEXT_SECONDARY = new Color(198, 182, 158);
    public static final Color TEXT_MUTED     = new Color(142, 128, 112);

    // Typography (bundled fonts for consistent royal/modern feel + system fallbacks)
    private static final Font DISPLAY_REGULAR = loadFontResource("/fonts/Cinzel-Regular.ttf");
    private static final Font DISPLAY_BOLD = loadFontResource("/fonts/Cinzel-Bold.ttf");
    private static final Font UI_REGULAR = loadFontResource("/fonts/SS3-Regular.ttf");
    private static final Font UI_BOLD = loadFontResource("/fonts/SS3-Bold.ttf");
    private static final Font UI_ITALIC = loadFontResource("/fonts/SS3-It.ttf");
    private static final Font UI_BOLD_ITALIC = loadFontResource("/fonts/SS3-BoldIt.ttf");

    private static final String DISPLAY_FAMILY = resolveFamily(DISPLAY_BOLD != null ? DISPLAY_BOLD : DISPLAY_REGULAR,
            "Palatino Linotype", "Book Antiqua", "Georgia", "Garamond", "Noto Serif", "Serif");
    private static final String UI_FAMILY = resolveFamily(UI_REGULAR,
            "Segoe UI", "Candara", "Gill Sans MT", "Trebuchet MS", "Noto Sans", "SansSerif");
    private static final String MONO_FAMILY = pickFamily(
            "Cascadia Mono", "Consolas", "DejaVu Sans Mono", "Liberation Mono", "Monospaced");

    private static Font loadFontResource(String resourcePath) {
        try (java.io.InputStream is = Theme.class.getResourceAsStream(resourcePath)) {
            if (is != null) return Font.createFont(Font.TRUETYPE_FONT, is);
            java.io.File f = new java.io.File("resources/fonts/" + resourcePath.substring(resourcePath.lastIndexOf('/') + 1));
            if (f.exists()) {
                try (java.io.FileInputStream fis = new java.io.FileInputStream(f)) {
                    return Font.createFont(Font.TRUETYPE_FONT, fis);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String resolveFamily(Font base, String... fallbacks) {
        if (base != null) {
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(base);
            return base.getFamily();
        }
        return pickFamily(fallbacks);
    }

    static {
        // Register all bundled faces so family/style resolution works consistently.
        registerFont(DISPLAY_REGULAR);
        registerFont(DISPLAY_BOLD);
        registerFont(UI_BOLD);
        registerFont(UI_ITALIC);
        registerFont(UI_BOLD_ITALIC);
    }

    private static void registerFont(Font f) {
        if (f != null) GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
    }

    private static String pickFamily(String... candidates) {
        java.util.Set<String> available = new java.util.HashSet<>(
                java.util.Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String name : candidates) {
            if (available.contains(name)) return name;
        }
        return candidates[candidates.length - 1];
    }

    public static Font serif(int style, float size) {
        Font base = ((style & Font.BOLD) != 0) ? DISPLAY_BOLD : DISPLAY_REGULAR;
        if (base == null) base = (style & Font.BOLD) != 0 ? DISPLAY_REGULAR : DISPLAY_BOLD;
        return derive(base, DISPLAY_FAMILY, style, size);
    }

    public static Font sans(int style, float size) {
        boolean bold = (style & Font.BOLD) != 0;
        boolean italic = (style & Font.ITALIC) != 0;
        Font base;
        if (bold && italic) base = UI_BOLD_ITALIC;
        else if (bold) base = UI_BOLD;
        else if (italic) base = UI_ITALIC;
        else base = UI_REGULAR;
        if (base == null) base = UI_REGULAR;
        return derive(base, UI_FAMILY, style, size);
    }

    public static Font mono(int style, float size) {
        return derive(null, MONO_FAMILY, style, size);
    }

    private static Font derive(Font base, String family, int style, float size) {
        if (base != null) {
            return base.deriveFont(style, size);
        }
        java.util.Map<TextAttribute, Object> attrs = new java.util.HashMap<>();
        attrs.put(TextAttribute.FAMILY, family);
        attrs.put(TextAttribute.SIZE, size);
        attrs.put(TextAttribute.WEIGHT, (style & Font.BOLD) != 0 ? TextAttribute.WEIGHT_BOLD : TextAttribute.WEIGHT_REGULAR);
        attrs.put(TextAttribute.POSTURE, (style & Font.ITALIC) != 0 ? TextAttribute.POSTURE_OBLIQUE : TextAttribute.POSTURE_REGULAR);
        return new Font(attrs);
    }

    public static void enableQualityHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private static final Color CARD_SHADOW = new Color(0, 0, 0, 70);

    public static void drawCard(Graphics2D g, int x, int y, int w, int h, int arc, Color bg, Color border, float strokeW) {
        Shape r = new RoundRectangle2D.Float(x, y, w, h, arc, arc);
        // Subtle drop shadow
        g.setColor(CARD_SHADOW);
        g.fillRoundRect(x, y + 4, w, h, arc, arc);
        g.setColor(bg);
        g.fill(r);
        if (border != null && strokeW > 0f) {
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(strokeW));
            g.setColor(border);
            g.draw(r);
            g.setStroke(old);
        }
    }

    public static void drawCenteredString(Graphics2D g, String text, int cx, int cy) {
        FontMetrics fm = g.getFontMetrics();
        int tx = cx - fm.stringWidth(text) / 2;
        int ty = cy + (fm.getAscent() - fm.getDescent()) / 2;
        g.drawString(text, tx, ty);
    }

    public static void drawAmbientBackdrop(Graphics2D g, int w, int h, float timeSec) {
        GradientPaint gp = new GradientPaint(0, 0, new Color(28, 19, 22), w, h, new Color(14, 15, 22));
        g.setPaint(gp);
        g.fillRect(0, 0, w, h);

        // Subtle warm radial glow in top-center
        float glowR = Math.max(w, h) * 0.62f;
        float[] dist = {0f, 0.55f, 1f};
        Color[] cols = {
                new Color(140, 56, 32, 48),
                new Color(80, 32, 24, 22),
                new Color(0, 0, 0, 0)
        };
        g.setPaint(new RadialGradientPaint(w * 0.5f, h * 0.28f, Math.max(10f, glowR), dist, cols));
        g.fillRect(0, 0, w, h);

        // Distant Himalayan ridge silhouettes
        drawMountainRidge(g, w, h, 0.78f, 0.11f, 0.4f, new Color(24, 18, 24, 180));
        drawMountainRidge(g, w, h, 0.85f, 0.08f, 1.8f, new Color(16, 13, 18, 215));
    }

    private static void drawMountainRidge(Graphics2D g, int w, int h, float baseYRatio, float ampRatio, float seed, Color color) {
        int pts = 18;
        int[] xs = new int[pts + 3];
        int[] ys = new int[pts + 3];
        int baseY = Math.round(h * baseYRatio);
        float amp = h * ampRatio;
        for (int i = 0; i <= pts; i++) {
            float t = (float) i / pts;
            xs[i] = Math.round(t * w);
            float n = (float) (Math.sin(t * 7.2 + seed) * 0.55
                    + Math.sin(t * 14.5 + seed * 2.1) * 0.30
                    + Math.cos(t * 23.0 + seed * 0.7) * 0.15);
            ys[i] = baseY - Math.round(Math.abs(n) * amp);
        }
        xs[pts + 1] = w;
        ys[pts + 1] = h;
        xs[pts + 2] = 0;
        ys[pts + 2] = h;
        g.setColor(color);
        g.fillPolygon(xs, ys, pts + 3);
    }
}
