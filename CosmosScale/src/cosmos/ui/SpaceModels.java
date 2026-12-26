package cosmos.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.QuadCurve2D;

/**
 * Reusable animated stylized artistic renderers for celestial bodies and spacecraft.
 */
public final class SpaceModels {
    private static final double[][] CONTINENTS = {
            {-0.7, -0.3, 0.55, 0.42}, {0.1, -0.1, 0.65, 0.48},
            {-0.3, 0.38, 0.45, 0.28}, {0.9, -0.25, 0.5, 0.38}
    };
    private static final int[] ISS_PANEL_X = {-74, -56, 40, 58};
    private static final int[] ISS_PANEL_Y = {-54, 12};
    private static final int[][] JWST_HEX_OFFSETS = {
            {0, -44}, {-22, -44}, {22, -44},
            {-11, -63}, {11, -63}, {-33, -63}, {33, -63},
            {-11, -25}, {11, -25}, {-33, -25}, {33, -25},
            {0, -82}, {-22, -82}, {22, -82},
            {0, -6}, {-22, -6}, {22, -6}
    };

    private SpaceModels() {}

    public static void drawSphere(Graphics2D g, int cx, int cy, int r, Color light, Color dark) {
        if (r <= 0) return;
        g.setPaint(new RadialGradientPaint(cx - r * 0.3f, cy - r * 0.3f, Math.max(2f, r),
                new float[]{0f, 1f}, new Color[]{light, dark}));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
    }

    public static void drawHexagon(Graphics2D g, int cx, int cy, float r, Color fill, Color stroke) {
        Polygon p = new Polygon();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0 + Math.PI / 6.0;
            p.addPoint(cx + Math.round((float) Math.cos(a) * r), cy + Math.round((float) Math.sin(a) * r));
        }
        g.setColor(fill);
        g.fillPolygon(p);
        g.setColor(stroke);
        g.setStroke(Theme.STROKE_1_2);
        g.drawPolygon(p);
    }

    public static void drawSun(Graphics2D g, int cx, int cy, int r, float timeSec) {
        float pulse = 1f + 0.05f * (float) Math.sin(timeSec * 2.8);
        int hr = Math.round(r * 1.95f * pulse);
        g.setPaint(new RadialGradientPaint(cx, cy, Math.max(4f, hr),
                new float[]{0f, 0.45f, 0.72f, 1f},
                new Color[]{Theme.rgba(255, 230, 140, 195), Theme.rgba(255, 152, 42, 110),
                        Theme.rgba(255, 92, 24, 34), Theme.rgba(255, 64, 12, 0)}));
        g.fillOval(cx - hr, cy - hr, hr * 2, hr * 2);

        g.setStroke(new BasicStroke(Math.max(2f, r * 0.06f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.rgba(255, 184, 62, 155));
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3.0 + timeSec * 0.18;
            float fl = r * (1.02f + 0.12f * (float) Math.sin(timeSec * 3.1 + i * 1.7));
            int x1 = cx + Math.round((float) Math.cos(ang - 0.16) * r * 0.96f);
            int y1 = cy + Math.round((float) Math.sin(ang - 0.16) * r * 0.96f);
            int x2 = cx + Math.round((float) Math.cos(ang + 0.16) * r * 0.96f);
            int y2 = cy + Math.round((float) Math.sin(ang + 0.16) * r * 0.96f);
            int ctrlX = cx + Math.round((float) Math.cos(ang) * fl * 1.18f);
            int ctrlY = cy + Math.round((float) Math.sin(ang) * fl * 1.18f);
            g.draw(new QuadCurve2D.Float(x1, y1, ctrlX, ctrlY, x2, y2));
        }

        g.setPaint(new RadialGradientPaint(cx - r * 0.25f, cy - r * 0.25f, Math.max(4f, r * 1.15f),
                new float[]{0f, 0.52f, 0.88f, 1f},
                new Color[]{Theme.rgb(255, 252, 224), Theme.rgb(255, 206, 78),
                        Theme.rgb(255, 118, 28), Theme.rgb(196, 54, 14)}));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
    }

    public static void drawEarth(Graphics2D g, int cx, int cy, int r, float timeSec, float rotSpeed) {
        if (r <= 1) return;
        int gr = Math.round(r * 1.24f);
        g.setPaint(new RadialGradientPaint(cx, cy, gr,
                new float[]{0.76f, 0.9f, 1f},
                new Color[]{Theme.rgba(92, 225, 255, 0), Theme.rgba(92, 225, 255, 95), Theme.rgba(92, 225, 255, 0)}));
        g.fillOval(cx - gr, cy - gr, gr * 2, gr * 2);

        Shape prevClip = g.getClip();
        Ellipse2D globe = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
        g.clip(globe);

        g.setPaint(new RadialGradientPaint(cx - r * 0.35f, cy - r * 0.35f, r * 1.35f,
                new float[]{0f, 0.7f, 1f},
                new Color[]{Theme.rgb(78, 198, 255), Theme.rgb(24, 102, 198), Theme.rgb(8, 32, 86)}));
        g.fill(globe);

        float shift = ((timeSec * 0.14f * rotSpeed) % 1f) * r * 2.4f;
        g.setColor(Theme.rgba(86, 202, 112, 220));
        for (double[] ct : CONTINENTS) {
            float x = (float) (cx + ct[0] * r + shift);
            while (x > cx + r * 1.4f) x -= r * 2.4f;
            int y = Math.round(cy + (float) ct[1] * r);
            g.fillOval(Math.round(x), y, Math.round((float) ct[2] * r), Math.round((float) ct[3] * r));
        }

        float cShift = ((timeSec * 0.22f * rotSpeed) % 1f) * r * 2.4f;
        g.setColor(Theme.rgba(245, 252, 255, 130));
        for (int i = -1; i <= 2; i++) {
            float x = cx - r + (i * r * 0.85f + cShift) % (r * 2.4f) - r * 0.3f;
            g.fillRoundRect(Math.round(x), Math.round(cy + (i % 2 == 0 ? -r * 0.45f : r * 0.15f)),
                    Math.round(r * 0.72f), Math.max(2, Math.round(r * 0.16f)), r, r);
        }

        g.setPaint(new RadialGradientPaint(cx + r * 0.5f, cy + r * 0.4f, r * 1.3f,
                new float[]{0.35f, 1f}, new Color[]{Theme.rgba(2, 6, 18, 0), Theme.rgba(2, 6, 18, 135)}));
        g.fill(globe);
        g.setClip(prevClip);
    }

    public static void drawJupiter(Graphics2D g, int cx, int cy, int r, float timeSec) {
        Shape prevClip = g.getClip();
        Ellipse2D globe = new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
        g.clip(globe);
        g.setPaint(new GradientPaint(cx, cy - r, Theme.rgb(188, 146, 108), cx, cy + r, Theme.rgb(128, 92, 66)));
        g.fill(globe);

        Color[] bands = {Theme.rgb(238, 212, 178), Theme.rgb(196, 128, 86), Theme.rgb(244, 226, 198),
                Theme.rgb(172, 106, 72), Theme.rgb(224, 186, 142)};
        for (int i = 0; i < 6; i++) {
            int by = Math.round(cy - r + (i + 0.3f) * (r * 2f / 6f));
            int bh = Math.max(2, Math.round(r * 0.22f));
            g.setColor(bands[i % bands.length]);
            g.fillRect(cx - r, by, r * 2, bh);
        }
        float spotX = cx + (float) Math.sin(timeSec * 0.4) * r * 0.45f;
        g.setColor(Theme.rgb(204, 78, 52));
        g.fillOval(Math.round(spotX - r * 0.22f), Math.round(cy + r * 0.14f),
                Math.round(r * 0.44f), Math.max(3, Math.round(r * 0.24f)));

        g.setPaint(new RadialGradientPaint(cx + r * 0.45f, cy + r * 0.35f, r * 1.3f,
                new float[]{0.3f, 1f}, new Color[]{Theme.rgba(4, 4, 12, 0), Theme.rgba(4, 4, 12, 145)}));
        g.fill(globe);
        g.setClip(prevClip);
    }

    public static void drawSaturn(Graphics2D g, int cx, int cy, int r) {
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        g.rotate(-0.28);

        g.setColor(Theme.rgba(224, 200, 148, 175));
        g.setStroke(new BasicStroke(Math.max(2f, r * 0.26f)));
        g.draw(new Arc2D.Float(-r * 2.15f, -r * 0.56f, r * 4.3f, r * 1.12f, 0, 180, Arc2D.OPEN));
        g.setColor(Theme.rgba(188, 164, 122, 120));
        g.setStroke(new BasicStroke(Math.max(1f, r * 0.12f)));
        g.draw(new Arc2D.Float(-r * 1.72f, -r * 0.42f, r * 3.44f, r * 0.84f, 0, 180, Arc2D.OPEN));

        g.setPaint(new RadialGradientPaint(-r * 0.3f, -r * 0.3f, Math.max(4f, r * 1.3f),
                new float[]{0f, 0.7f, 1f},
                new Color[]{Theme.rgb(252, 236, 186), Theme.rgb(214, 182, 122), Theme.rgb(118, 92, 54)}));
        g.fillOval(-r, -r, r * 2, r * 2);

        g.setColor(Theme.rgba(240, 218, 166, 215));
        g.setStroke(new BasicStroke(Math.max(2f, r * 0.26f)));
        g.draw(new Arc2D.Float(-r * 2.15f, -r * 0.56f, r * 4.3f, r * 1.12f, 180, 180, Arc2D.OPEN));
        g.setColor(Theme.rgba(198, 174, 128, 145));
        g.setStroke(new BasicStroke(Math.max(1f, r * 0.12f)));
        g.draw(new Arc2D.Float(-r * 1.72f, -r * 0.42f, r * 3.44f, r * 0.84f, 180, 180, Arc2D.OPEN));
        g.setTransform(at);
    }

    public static void drawUranus(Graphics2D g, int cx, int cy, int r) {
        g.setColor(Theme.rgba(166, 240, 248, 138));
        g.setStroke(new BasicStroke(Math.max(1.2f, r * 0.12f)));
        g.drawOval(Math.round(cx - r * 0.48f), Math.round(cy - r * 1.65f),
                Math.round(r * 0.96f), Math.round(r * 3.3f));
        drawSphere(g, cx, cy, r, Theme.rgb(198, 250, 255), Theme.rgb(56, 148, 174));
    }

    public static void drawMoon(Graphics2D g, int cx, int cy, int r) {
        drawSphere(g, cx, cy, r, Theme.rgb(238, 242, 248), Theme.rgb(92, 102, 120));
        g.setColor(Theme.rgba(88, 96, 114, 120));
        g.fillOval(cx - r / 3, cy - r / 4, Math.max(2, r / 3), Math.max(2, r / 3));
        g.fillOval(cx + r / 6, cy + r / 5, Math.max(2, r / 4), Math.max(2, r / 4));
    }

    public static void drawVoyager(Graphics2D g, int cx, int cy, float s, float timeSec, boolean showRadioWaves) {
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        g.scale(s, s);
        g.rotate(-0.22 + Math.sin(timeSec * 0.9) * 0.06);

        if (showRadioWaves) {
            g.setStroke(Theme.STROKE_1_8);
            for (int i = 0; i < 3; i++) {
                float t = (timeSec * 0.55f + i * 0.33f) % 1f;
                float r = 18f + t * 56f;
                g.setColor(new Color(92, 225, 255, Math.round((1f - t) * 145)));
                g.draw(new Arc2D.Float(-r, -r, r * 2, r * 2, 130, 80, Arc2D.OPEN));
            }
        }

        // Magnetometer boom
        g.setColor(Theme.rgba(195, 212, 232, 210));
        g.setStroke(Theme.STROKE_1_8);
        g.drawLine(-4, 2, -62, -26);
        g.setColor(Theme.rgba(140, 162, 192, 150));
        g.setStroke(Theme.STROKE_1);
        g.drawLine(-4, 8, -62, -26);

        // RTG power boom + glowing canisters
        g.setColor(Theme.rgb(175, 186, 202));
        g.setStroke(Theme.STROKE_3);
        g.drawLine(6, 12, 42, 34);
        g.setColor(Theme.rgb(255, 168, 72));
        for (int i = 0; i < 3; i++) {
            float rx = 20 + i * 9;
            float ry = 20 + i * 5.8f;
            g.fillOval(Math.round(rx - 4), Math.round(ry - 4), 8, 8);
        }

        // Scan platform
        g.setColor(Theme.rgb(165, 180, 202));
        g.setStroke(Theme.STROKE_2);
        g.drawLine(-10, 10, -28, 22);
        g.setColor(Theme.GOLD);
        g.fillRect(-35, 19, 10, 7);

        // Central octagonal bus
        g.setPaint(new GradientPaint(-12, 0, Theme.rgb(245, 202, 108), 12, 16, Theme.rgb(138, 102, 42)));
        g.fillRoundRect(-11, 0, 22, 18, 6, 6);

        // Large white parabolic dish antenna
        g.setPaint(new GradientPaint(-24, -18, Color.WHITE, 24, 6, Theme.rgb(172, 190, 214)));
        g.fillOval(-26, -15, 52, 22);
        g.setColor(Theme.rgb(110, 132, 162));
        g.setStroke(Theme.STROKE_1_2);
        g.drawOval(-26, -15, 52, 22);
        g.drawLine(-12, -5, 0, -22);
        g.drawLine(12, -5, 0, -22);
        g.setColor(Theme.GOLD);
        g.fillOval(-3, -25, 6, 6);

        if ((timeSec % 1.4f) < 0.25f) {
            g.setColor(Theme.CYAN);
            g.fillOval(-2, 7, 4, 4);
        }
        g.setTransform(at);
    }

    public static void drawJwst(Graphics2D g, int cx, int cy, float s, float timeSec) {
        AffineTransform at = g.getTransform();
        g.translate(cx, cy + (float) Math.sin(timeSec * 1.4) * 6f);
        g.scale(s, s);
        g.rotate(Math.sin(timeSec * 0.7) * 0.04);

        for (int layer = 4; layer >= 0; layer--) {
            int dy = layer * 6;
            Color lc = layer == 0
                    ? Theme.rgb(218, 226, 244)
                    : new Color(156 - layer * 14, 148 - layer * 10, 196 - layer * 12, 215);
            g.setColor(lc);
            g.fillPolygon(new int[]{0, 118, 0, -118}, new int[]{10 + dy, 46 + dy, 74 + dy, 46 + dy}, 4);
            g.setColor(Theme.rgba(255, 255, 255, 65));
            g.setStroke(Theme.STROKE_1);
            g.drawPolygon(new int[]{0, 118, 0, -118}, new int[]{10 + dy, 46 + dy, 74 + dy, 46 + dy}, 4);
        }

        float shimmer = 0.85f + 0.15f * (float) Math.sin(timeSec * 3.0);
        for (int i = 0; i < JWST_HEX_OFFSETS.length; i++) {
            drawHexagon(g, JWST_HEX_OFFSETS[i][0], JWST_HEX_OFFSETS[i][1], 11f,
                    new Color(255, Math.round(218 * shimmer), Math.round(92 + (i % 3) * 18)),
                    Theme.rgb(148, 96, 18));
        }

        g.setColor(Theme.rgb(28, 32, 42));
        g.fillOval(-7, -51, 14, 14);
        g.setColor(Theme.rgb(200, 212, 228));
        g.setStroke(Theme.STROKE_2);
        g.drawLine(-34, -22, 0, -108);
        g.drawLine(34, -22, 0, -108);
        g.drawLine(0, -84, 0, -108);
        drawSphere(g, 0, -108, 6, Color.WHITE, Theme.GOLD);
        g.setTransform(at);
    }

    public static void drawIss(Graphics2D g, int cx, int cy, float s, float timeSec) {
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        g.scale(s, s);
        g.rotate(-0.08 + Math.sin(timeSec * 0.7) * 0.04);

        for (int wx : ISS_PANEL_X) {
            for (int sy : ISS_PANEL_Y) {
                g.setPaint(new GradientPaint(wx, sy, Theme.rgb(48, 122, 228), wx + 13, sy + 42, Theme.rgb(26, 62, 146)));
                g.fillRect(wx, sy, 13, 42);
                g.setColor(Theme.rgba(255, 207, 110, 120));
                g.setStroke(Theme.STROKE_1);
                g.drawRect(wx, sy, 13, 42);
                g.drawLine(wx, sy + 21, wx + 13, sy + 21);
            }
        }
        g.setColor(Theme.rgb(218, 228, 242));
        g.fillRect(-84, -4, 168, 8);
        g.setPaint(new GradientPaint(-12, -26, Color.WHITE, 12, 26, Theme.rgb(158, 174, 198)));
        g.fillRoundRect(-9, -28, 18, 56, 8, 8);
        g.fillRoundRect(-28, -9, 56, 18, 6, 6);
        if ((timeSec % 1.2f) < 0.2f) {
            g.setColor(Theme.CORAL);
            g.fillOval(-2, -32, 5, 5);
        }
        g.setTransform(at);
    }

    public static void drawHubble(Graphics2D g, int cx, int cy, float s, float timeSec) {
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        g.scale(s, s);
        g.rotate(0.28 + Math.sin(timeSec * 0.8) * 0.04);

        g.setPaint(new GradientPaint(-44, -8, Theme.rgb(56, 138, 238), -12, 8, Theme.rgb(28, 68, 152)));
        g.fillRect(-48, -10, 34, 18);
        g.fillRect(14, -10, 34, 18);
        g.setColor(Theme.rgba(180, 220, 255, 130));
        g.setStroke(Theme.STROKE_1);
        g.drawRect(-48, -10, 34, 18);
        g.drawRect(14, -10, 34, 18);

        g.setPaint(new GradientPaint(-12, -30, Color.WHITE, 12, 30, Theme.rgb(138, 152, 176)));
        g.fillRoundRect(-13, -32, 26, 62, 6, 6);
        g.setColor(Theme.rgb(206, 218, 232));
        g.fillPolygon(new int[]{-12, 12, 22, -2}, new int[]{-32, -32, -46, -46}, 4);
        g.setColor(Theme.GOLD);
        g.drawLine(0, 12, 26, 36);
        g.fillOval(22, 32, 8, 8);
        g.setTransform(at);
    }
}
