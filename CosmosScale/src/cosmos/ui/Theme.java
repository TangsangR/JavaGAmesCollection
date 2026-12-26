package cosmos.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;

/**
 * Shared color palette, cached fonts/strokes, and reusable glass UI helpers.
 * Caching Font and BasicStroke objects eliminates per-frame GC allocations at 60/120 FPS.
 */
public final class Theme {
    private Theme() {}

    // Lock-free cache for constant RGBA colors used throughout the renderers.
    // Avoids hundreds of Color allocations per animation frame.
    private static final int COLOR_CACHE_SIZE = 1024;
    private static final int[] COLOR_KEYS = new int[COLOR_CACHE_SIZE];
    private static final Color[] COLOR_VALS = new Color[COLOR_CACHE_SIZE];

    private static Color cachedColor(int argb) {
        int idx = (argb * 0x9E3779B9) >>> 22;
        Color c = COLOR_VALS[idx];
        if (c != null && COLOR_KEYS[idx] == argb) return c;
        c = new Color(argb, true);
        COLOR_KEYS[idx] = argb;
        COLOR_VALS[idx] = c;
        return c;
    }

    public static Color rgb(int r, int g, int b) {
        return cachedColor(0xFF000000 | (r << 16) | (g << 8) | b);
    }

    public static Color rgba(int r, int g, int b, int a) {
        return cachedColor((a << 24) | (r << 16) | (g << 8) | b);
    }

    // Palette
    public static final Color BG_TOP   = new Color(14, 24, 54);
    public static final Color BG_MID   = new Color(7, 12, 26);
    public static final Color BG_EDGE  = new Color(3, 4, 11);

    public static final Color CYAN     = new Color(92, 225, 255);
    public static final Color GOLD     = new Color(255, 207, 110);
    public static final Color EMER     = new Color(82, 240, 184);
    public static final Color CORAL    = new Color(255, 122, 107);
    public static final Color VIOLET   = new Color(182, 138, 255);
    public static final Color TEXT     = new Color(238, 244, 255);
    public static final Color MUTED    = new Color(156, 176, 208);
    public static final Color GLASS    = new Color(10, 15, 30, 202);
    public static final Color GLASS_HI = new Color(9, 14, 28, 238);
    public static final Color BORDER   = new Color(148, 197, 255, 58);

    public static final Color TAB_FILL   = new Color(92, 225, 255, 62);
    public static final Color PILL_HOV   = new Color(38, 56, 94, 225);
    public static final Color PILL_IDLE  = new Color(18, 25, 45, 205);

    // Cached Fonts (zero allocations per frame)
    public static final Font FONT_BRAND      = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_TITLE_LG   = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_MENU_TITLE = new Font("SansSerif", Font.BOLD, 50);
    public static final Font FONT_BANNER     = new Font("SansSerif", Font.BOLD, 36);
    public static final Font FONT_TAB        = new Font("SansSerif", Font.BOLD, 12);
    public static final Font FONT_LABEL_BOLD = new Font("SansSerif", Font.BOLD, 11);
    public static final Font FONT_BODY       = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_CHIP       = new Font("SansSerif", Font.BOLD, 10);
    public static final Font FONT_CHIP_SM    = new Font("SansSerif", Font.BOLD, 9);

    public static final Font FONT_MONO_LG    = new Font("Monospaced", Font.BOLD, 15);
    public static final Font FONT_MONO_MD    = new Font("Monospaced", Font.BOLD, 12);
    public static final Font FONT_MONO_SM    = new Font("Monospaced", Font.BOLD, 11);
    public static final Font FONT_MONO_XS    = new Font("Monospaced", Font.BOLD, 10);
    public static final Font FONT_MONO_PLAIN = new Font("Monospaced", Font.PLAIN, 11);
    public static final Font FONT_MONO_TINY  = new Font("Monospaced", Font.PLAIN, 10);
    public static final Font FONT_MONO_KEY   = new Font("Monospaced", Font.PLAIN, 9);

    // Cached Strokes
    public static final Stroke STROKE_1     = new BasicStroke(1.0f);
    public static final Stroke STROKE_1_2   = new BasicStroke(1.2f);
    public static final Stroke STROKE_1_8   = new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    public static final Stroke STROKE_2     = new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    public static final Stroke STROKE_2_6   = new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    public static final Stroke STROKE_3     = new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    public static final Stroke STROKE_4     = new BasicStroke(4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    public static final Stroke STROKE_DASH  = new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{5f, 5f}, 0f);
    public static final Stroke STROKE_ORBIT = new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 8f}, 0f);

    // Cached SRC_OVER composites quantized to 8-bit alpha (no per-frame allocations).
    private static final AlphaComposite[] ALPHA_COMPOSITES = new AlphaComposite[256];
    static {
        for (int i = 0; i < 256; i++) {
            ALPHA_COMPOSITES[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / 255f);
        }
    }

    public static AlphaComposite alphaComposite(float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return ALPHA_COMPOSITES[a];
    }

    public static void enableQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public static void drawGlass(Graphics2D g, int x, int y, int w, int h, int arc, Color bg, Color border) {
        RoundRectangle2D.Float shape = new RoundRectangle2D.Float(x, y, w, h, arc, arc);
        g.setColor(bg);
        g.fill(shape);
        g.setColor(border);
        g.setStroke(STROKE_1_2);
        g.draw(shape);
    }

    public static void drawTab(Graphics2D g, Rectangle r, String text, boolean active) {
        if (active) {
            g.setColor(TAB_FILL);
            g.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
            g.setColor(CYAN);
            g.setStroke(STROKE_1_2);
            g.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        }
        g.setFont(FONT_TAB);
        g.setColor(active ? Color.WHITE : MUTED);
        drawCentered(g, text, r.x + r.width / 2, r.y + r.height / 2);
    }

    public static void drawPill(Graphics2D g, Rectangle r, String text, boolean active, boolean hover) {
        g.setColor(active ? TAB_FILL : (hover ? PILL_HOV : PILL_IDLE));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        g.setColor(active || hover ? CYAN : BORDER);
        g.setStroke(STROKE_1_2);
        g.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        g.setFont(FONT_MONO_XS);
        g.setColor(active || hover ? Color.WHITE : MUTED);
        drawCentered(g, text, r.x + r.width / 2, r.y + r.height / 2);
    }

    public static void drawPillSmall(Graphics2D g, Rectangle r, String text, boolean active, boolean hover) {
        g.setColor(active ? TAB_FILL : (hover ? PILL_HOV : PILL_IDLE));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 9, 9);
        g.setColor(active || hover ? CYAN : BORDER);
        g.setStroke(STROKE_1_2);
        g.drawRoundRect(r.x, r.y, r.width, r.height, 9, 9);
        g.setFont(r.width < 52 ? FONT_CHIP_SM : FONT_CHIP);
        g.setColor(active || hover ? Color.WHITE : MUTED);
        drawCentered(g, text, r.x + r.width / 2, r.y + r.height / 2);
    }

    public static void drawCentered(Graphics2D g, String s, int cx, int cy) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, cx - fm.stringWidth(s) / 2, cy + (fm.getAscent() - fm.getDescent()) / 2);
    }

    // Wrapped inspector copy is constant for a given text/width/font; cache it to avoid
    // splitting and measuring strings on every animation frame.
    private static final Map<String, String[]> WRAP_CACHE = new HashMap<>(64);

    public static void drawWrappedText(Graphics2D g, String text, int x, int y, int maxW, int lh) {
        String key = g.getFont().getFontName() + "|" + g.getFont().getSize() + "|" + maxW + "|" + text;
        String[] lines = WRAP_CACHE.get(key);
        if (lines == null) {
            lines = wrapText(g, text, maxW);
            if (WRAP_CACHE.size() > 128) WRAP_CACHE.clear();
            WRAP_CACHE.put(key, lines);
        }
        int cy = y;
        for (String line : lines) {
            g.drawString(line, x, cy);
            cy += lh;
        }
    }

    private static String[] wrapText(Graphics2D g, String text, int maxW) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split(" ");
        java.util.List<String> out = new java.util.ArrayList<>(8);
        StringBuilder line = new StringBuilder();
        for (String wd : words) {
            String test = line.length() == 0 ? wd : line + " " + wd;
            if (fm.stringWidth(test) > maxW) {
                if (line.length() > 0) out.add(line.toString());
                line.setLength(0);
                line.append(wd);
            } else {
                line.setLength(0);
                line.append(test);
            }
        }
        if (line.length() > 0) out.add(line.toString());
        return out.toArray(new String[0]);
    }
}
