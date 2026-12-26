package cosmos.ui;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Dedicated artistic renderers for living nature & classical atmosphere layers:
 * Spider (orb web), Fish (coral reef), Birds (flock), Snake (sinuous scaled body),
 * Blue Whale (deep ocean), Giant Tree (redwood), and Earth's classical Atmosphere cutaway.
 */
public final class NatureScenes {
    private NatureScenes() {}

    private static final float[][] FISH = new float[6][5];
    private static final float[][] BUBBLES = new float[16][3];
    private static final float[][] KRILL = new float[26][3];

    private static final String[] CALLOUT_LABELS = {
            "EXOSPHERE  \u2022  600+ km",
            "THERMOSPHERE  \u2022  Auroras",
            "KARMAN LINE  \u2022  100 km",
            "MESOSPHERE  \u2022  Meteors",
            "STRATOSPHERE  \u2022  Ozone",
            "TROPOSPHERE  \u2022  Clouds"
    };
    private static final int[] CALLOUT_Y = {-210, -126, -46, 8, 62, 106};
    private static final Color[] CALLOUT_COLORS = {
            Theme.rgb(178, 196, 255),
            Theme.rgb(82, 240, 184),
            Theme.rgb(255, 207, 110),
            Theme.rgb(152, 226, 255),
            Theme.rgb(92, 225, 255),
            Theme.rgb(238, 246, 255)
    };
    private static final Stroke KARMAN_STROKE =
            new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{8f, 8f}, 0f);
    private static final Stroke AURORA_STROKE =
            new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    // Static atmosphere shells & labels are pre-rendered once (independent of viewport
    // size); only the sky gradient, aurora, meteor, clouds and Earth animate each frame.
    private static BufferedImage atmShells, atmOverlay;

    static {
        Random rng = new Random(99);
        for (int i = 0; i < FISH.length; i++) {
            FISH[i][0] = rng.nextFloat();
            FISH[i][1] = -95f + i * 38f;
            FISH[i][2] = 0.08f + rng.nextFloat() * 0.07f;
            FISH[i][3] = 0.72f + (i % 3) * 0.24f;
            FISH[i][4] = i % 3;
        }
        for (int i = 0; i < BUBBLES.length; i++) {
            BUBBLES[i][0] = (rng.nextFloat() - 0.5f) * 860f;
            BUBBLES[i][1] = rng.nextFloat();
            BUBBLES[i][2] = 3f + rng.nextFloat() * 6f;
        }
        for (int i = 0; i < KRILL.length; i++) {
            KRILL[i][0] = (rng.nextFloat() - 0.5f) * 900f;
            KRILL[i][1] = (rng.nextFloat() - 0.5f) * 460f;
            KRILL[i][2] = rng.nextFloat() * 6.28f;
        }
    }

    public static void drawSpiderScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new RadialGradientPaint(0, -40, 420,
                new float[]{0f, 1f}, new Color[]{Theme.rgb(26, 48, 44), Theme.rgb(8, 16, 22)}));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setColor(Theme.rgb(74, 52, 34));
        g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(-420, -240, 420, -210);
        g.drawLine(-400, 220, -260, -250);
        g.drawLine(390, 220, 280, -230);

        float sway = (float) Math.sin(timeSec * 1.4) * 5f;
        g.setStroke(new BasicStroke(1.3f));
        g.setColor(Theme.rgba(220, 236, 255, 110));
        int spokes = 12;
        for (int i = 0; i < spokes; i++) {
            double ang = i * Math.PI * 2.0 / spokes;
            g.drawLine(Math.round(sway), 0,
                    Math.round((float) Math.cos(ang) * 280f),
                    Math.round((float) Math.sin(ang) * 220f));
        }
        for (int ring = 1; ring <= 6; ring++) {
            float rx = ring * 38f;
            float ry = ring * 32f;
            g.setColor(new Color(214, 232, 255, 92 - ring * 8));
            g.drawOval(Math.round(sway - rx), Math.round(-ry), Math.round(rx * 2), Math.round(ry * 2));
            if (ring % 2 == 0) {
                double a = ring * 1.2 + Math.sin(timeSec) * 0.04;
                int dx = Math.round(sway + (float) Math.cos(a) * rx);
                int dy = Math.round((float) Math.sin(a) * ry);
                SpaceModels.drawSphere(g, dx, dy, 4, Color.WHITE, Theme.CYAN);
            }
        }
        drawDetailedSpider(g, Math.round(sway), Math.round((float) Math.sin(timeSec * 2.2) * 5f), 1.0f, timeSec);
    }

    public static void drawDetailedSpider(Graphics2D g, int cx, int cy, float s, float timeSec) {
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        g.scale(s, s);

        g.setStroke(Theme.STROKE_3);
        g.setColor(Theme.rgb(38, 28, 52));
        for (int side = -1; side <= 1; side += 2) {
            for (int l = 0; l < 4; l++) {
                float twitch = (float) Math.sin(timeSec * 3.8 + l * 1.1 + side) * 4f;
                float baseAng = (-0.85f + l * 0.52f);
                int kneeX = Math.round(side * (34f + (l == 0 || l == 3 ? 8f : 18f)));
                int kneeY = Math.round(baseAng * 44f - 18f + twitch);
                int tipX = Math.round(side * (66f + (l == 1 || l == 2 ? 12f : 0f)));
                int tipY = Math.round(baseAng * 78f + 10f - twitch * 0.5f);
                g.drawLine(side * 10, l * 4 - 6, kneeX, kneeY);
                g.drawLine(kneeX, kneeY, tipX, tipY);
            }
        }
        SpaceModels.drawSphere(g, 0, -24, 28, Theme.rgb(156, 128, 214), Theme.rgb(36, 22, 54));
        g.setColor(Theme.rgba(255, 207, 110, 175));
        g.fillOval(-10, -34, 20, 14);
        SpaceModels.drawSphere(g, 0, 12, 16, Theme.rgb(118, 92, 176), Theme.rgb(28, 18, 42));

        g.setColor(Color.WHITE);
        g.fillOval(-7, 18, 4, 4);
        g.fillOval(3, 18, 4, 4);
        g.fillOval(-12, 16, 3, 3);
        g.fillOval(9, 16, 3, 3);
        g.setTransform(at);
    }

    public static void drawFishScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(14, 112, 148), 0, h * 0.5f, Theme.rgb(6, 34, 62)));
        g.fillRect(-w, -h, w * 2, h * 2);

        for (int i = -2; i <= 2; i++) {
            float sx = i * 165f + (float) Math.sin(timeSec * 0.8 + i) * 24f;
            g.setColor(Theme.rgba(140, 240, 255, 24));
            g.fillPolygon(new int[]{Math.round(sx - 35), Math.round(sx + 35), Math.round(sx + 120), Math.round(sx + 20)},
                    new int[]{-h / 2, -h / 2, h / 2, h / 2}, 4);
        }
        g.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -6; i <= 6; i += 2) {
            float sw = (float) Math.sin(timeSec * 1.8 + i) * 22f;
            g.setColor(i % 4 == 0 ? Theme.rgba(36, 152, 114, 155) : Theme.rgba(24, 118, 96, 145));
            g.draw(new QuadCurve2D.Float(i * 92, 260, i * 92 + sw * 0.5f, 120, i * 92 + sw, -20));
        }
        g.setStroke(Theme.STROKE_1_2);
        for (float[] b : BUBBLES) {
            float t = (b[1] + timeSec * 0.14f) % 1f;
            int bx = Math.round(b[0] + (float) Math.sin(timeSec * 2.5 + b[1] * 6) * 14f);
            int by = Math.round(240f - t * 480f);
            int br = Math.round(b[2]);
            g.setColor(Theme.rgba(190, 246, 255, 115));
            g.drawOval(bx - br, by - br, br * 2, br * 2);
            g.fillOval(bx - br / 3, by - br / 2, Math.max(2, br / 2), Math.max(2, br / 2));
        }
        for (int i = 0; i < FISH.length; i++) {
            float[] f = FISH[i];
            float fx = (((f[0] + timeSec * f[2]) % 1.25f) - 0.12f) * 920f - 460f;
            float fy = f[1] + (float) Math.sin(timeSec * 2.0 + i) * 14f;
            Color body = f[4] == 0 ? Theme.rgb(255, 154, 88) : (f[4] == 1 ? Theme.CYAN : Theme.GOLD);
            Color fin = f[4] == 0 ? Theme.rgb(255, 224, 140) : (f[4] == 1 ? Theme.rgb(26, 112, 168) : Theme.CORAL);
            drawTropicalFish(g, Math.round(fx), Math.round(fy), f[3], body, fin, timeSec + i);
        }
    }

    public static void drawTropicalFish(Graphics2D g, int cx, int cy, float s, Color body, Color fin, float t) {
        AffineTransform at = g.getTransform();
        g.translate(cx, cy);
        g.scale(s, s);
        float wag = (float) Math.sin(t * 9.5) * 8f;

        g.setColor(fin);
        g.fillPolygon(new int[]{-32, -56, -56}, new int[]{0, Math.round(-20 + wag), Math.round(20 + wag)}, 3);
        g.fillPolygon(new int[]{-14, 6, 18}, new int[]{-16, -32, -16}, 3);
        g.fillPolygon(new int[]{-10, 4, 12}, new int[]{16, 26, 15}, 3);

        g.setPaint(new GradientPaint(0, -22, body.brighter(), 0, 22, body.darker()));
        g.fillOval(-36, -20, 74, 40);
        g.setColor(Theme.rgba(255, 255, 255, 130));
        g.fillRoundRect(-8, -18, 8, 36, 6, 6);
        g.setColor(Color.WHITE);
        g.fillOval(18, -8, 10, 10);
        g.setColor(Color.BLACK);
        g.fillOval(22, -6, 5, 5);
        g.setTransform(at);
    }

    public static void drawBirdScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(18, 62, 128), 0, h * 0.5f, Theme.rgb(138, 212, 240)));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setColor(Theme.rgba(248, 252, 255, 95));
        for (int c = -1; c <= 1; c++) {
            float cx = (((c * 320f - timeSec * 28f) % 1040f) + 1040f) % 1040f - 520f;
            int cy = -110 + Math.abs(c) * 95;
            g.fillOval(Math.round(cx), cy, 130, 52);
            g.fillOval(Math.round(cx + 35), cy - 22, 100, 58);
        }

        g.setColor(Theme.rgba(32, 58, 92, 155));
        g.setStroke(Theme.STROKE_2_6);
        for (int i = 0; i < 4; i++) {
            float bx = -260f + i * 165f + (float) Math.sin(timeSec + i) * 18f;
            float by = -125f + (i % 2) * 55f + (float) Math.cos(timeSec * 1.4 + i) * 12f;
            float flap = (float) Math.sin(timeSec * 6.5 + i * 1.4) * 10f;
            GeneralPath gp = new GeneralPath();
            gp.moveTo(bx - 22, by - flap);
            gp.quadTo(bx - 10, by - 10, bx, by);
            gp.quadTo(bx + 10, by - 10, bx + 22, by - flap);
            g.draw(gp);
        }

        float flap = (float) Math.sin(timeSec * 5.2) * 32f;
        float bob = (float) Math.sin(timeSec * 2.6) * 12f;
        AffineTransform at = g.getTransform();
        g.translate(0, bob);

        g.setColor(Theme.rgb(52, 92, 142));
        g.fillPolygon(new int[]{-14, 18, 86, 18}, new int[]{-10, -14, Math.round(-68 + flap), 2}, 4);
        g.setPaint(new GradientPaint(-42, -16, Theme.rgb(242, 248, 255), 42, 18, Theme.rgb(84, 128, 178)));
        g.fillOval(-56, -20, 118, 40);
        g.setColor(Theme.rgb(46, 78, 122));
        g.fillPolygon(new int[]{-48, -94, -84, -46}, new int[]{-6, -22, 20, 10}, 4);
        SpaceModels.drawSphere(g, 58, -10, 20, Color.WHITE, Theme.rgb(188, 208, 232));
        g.setColor(Theme.GOLD);
        g.fillPolygon(new int[]{74, 98, 74}, new int[]{-14, -6, 0}, 3);
        g.setColor(Color.BLACK);
        g.fillOval(62, -16, 6, 6);
        g.setPaint(new GradientPaint(0, 0, Theme.rgb(92, 168, 224), 0, -90, Theme.rgb(36, 72, 118)));
        g.fillPolygon(new int[]{-24, 24, -48, -106}, new int[]{4, 0, Math.round(-76 - flap), Math.round(-42 - flap)}, 4);
        g.setTransform(at);
    }

    /**
     * Detailed, lively slithering emerald snake — ZERO negative dash phases!
     * Uses tapered body segments, overlapping diamond scales, warm belly edge,
     * golden slit eye, brow ridge, and flicking forked tongue.
     */
    public static void drawSnakeScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(24, 68, 42), 0, h * 0.5f, Theme.rgb(14, 38, 22)));
        g.fillRect(-w, -h, w * 2, h * 2);

        // Warm sun dappled forest grass glow
        g.setPaint(new RadialGradientPaint(40, -60, 380,
                new float[]{0f, 1f}, new Color[]{Theme.rgba(195, 238, 128, 38), Theme.rgba(0, 0, 0, 0)}));
        g.fillOval(-340, -440, 760, 760);

        // Swaying meadow grass blades behind & in front
        g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -10; i <= 10; i++) {
            float sw = (float) Math.sin(timeSec * 1.8 + i * 0.7) * 9f;
            g.setColor(i % 2 == 0 ? Theme.rgba(72, 166, 82, 92) : Theme.rgba(38, 112, 54, 98));
            g.drawLine(i * 50, 210, Math.round(i * 50 + sw), 110);
        }

        // Compute smooth sinusoidal spine (tapers cleanly from tail to neck)
        int segs = 32;
        float[] sx = new float[segs + 1];
        float[] sy = new float[segs + 1];
        float startX = -275f;
        float stepX = 16.5f;
        for (int i = 0; i <= segs; i++) {
            float frac = i / (float) segs;
            sx[i] = startX + i * stepX;
            sy[i] = (float) Math.sin(i * 0.42 - timeSec * 4.4) * (36f * (0.28f + 0.72f * frac));
        }

        // Soft ground shadow beneath snake
        g.setColor(Theme.rgba(0, 0, 0, 72));
        for (int i = 0; i <= segs; i++) {
            float frac = i / (float) segs;
            int r = Math.max(4, Math.round(6 + 13 * (float) Math.sin(frac * Math.PI * 0.85 + 0.2)));
            g.fillOval(Math.round(sx[i] - r), Math.round(sy[i] + 14 - r * 0.5f), r * 2, r);
        }

        // Draw tapered body segments back-to-front with real scale shading & gold diamonds
        for (int i = 0; i <= segs; i++) {
            float frac = i / (float) segs;
            float r = 5f + 13f * (float) Math.sin(frac * Math.PI * 0.82 + 0.22);
            int ix = Math.round(sx[i]);
            int iy = Math.round(sy[i]);
            int ir = Math.max(4, Math.round(r));

            // Cream-gold underside rim
            g.setColor(Theme.rgba(208, 224, 146, 175));
            g.fillOval(ix - ir, iy - ir + 3, ir * 2, ir * 2);

            // Shaded emerald body sphere
            SpaceModels.drawSphere(g, ix, iy, ir,
                    Theme.rgb(102, 214, 108), Theme.rgb(22, 82, 38));

            // Alternating diamond saddle markings
            if (i > 1 && i < segs - 1 && i % 2 == 0) {
                int dw = Math.max(3, Math.round(ir * 0.58f));
                int dh = Math.max(3, Math.round(ir * 0.42f));
                g.setColor(i % 4 == 0 ? Theme.rgba(255, 224, 118, 175) : Theme.rgba(18, 62, 32, 165));
                g.fillPolygon(new int[]{ix, ix + dw, ix, ix - dw},
                        new int[]{iy - dh - 2, iy - 2, iy + dh - 2, iy - 2}, 4);
            }
        }

        // Expressive sculpted head angled along spine velocity
        float hx = sx[segs];
        float hy = sy[segs];
        double headAng = Math.atan2(sy[segs] - sy[segs - 2], sx[segs] - sx[segs - 2]);
        AffineTransform hAt = g.getTransform();
        g.translate(hx, hy);
        g.rotate(headAng);

        // Flicking forked crimson tongue
        if ((timeSec % 2.1f) < 0.52f) {
            float flick = 20f + (float) Math.abs(Math.sin(timeSec * 30.0)) * 14f;
            g.setColor(Theme.rgb(255, 86, 98));
            g.setStroke(Theme.STROKE_2_6);
            g.drawLine(24, 2, Math.round(24 + flick), 2);
            g.drawLine(Math.round(24 + flick), 2, Math.round(33 + flick), -6);
            g.drawLine(Math.round(24 + flick), 2, Math.round(33 + flick), 10);
        }

        // Jaw & snout
        g.setPaint(new GradientPaint(-18, -18, Theme.rgb(118, 228, 122), 26, 18, Theme.rgb(26, 92, 42)));
        g.fillOval(-18, -17, 50, 34);
        // Subtle nose scale dot
        g.setColor(Theme.rgb(18, 54, 28));
        g.fillOval(22, -4, 4, 4);
        // Golden slit eye with brow ridge
        g.setColor(Theme.rgb(255, 214, 78));
        g.fillOval(6, -12, 12, 12);
        g.setColor(Color.BLACK);
        g.fillRect(11, -11, 2, 10);
        g.setColor(Color.WHITE);
        g.fillOval(8, -10, 3, 3);
        g.setTransform(hAt);
    }

    public static void drawWhaleScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(8, 56, 118), 0, h * 0.5f, Theme.rgb(3, 14, 34)));
        g.fillRect(-w, -h, w * 2, h * 2);

        for (int i = -2; i <= 2; i++) {
            float rx = i * 190f + (float) Math.sin(timeSec * 0.6 + i) * 20f;
            g.setColor(Theme.rgba(120, 210, 255, 22));
            g.fillPolygon(new int[]{Math.round(rx - 40), Math.round(rx + 40), Math.round(rx + 150), Math.round(rx + 10)},
                    new int[]{-h / 2, -h / 2, h / 2, h / 2}, 4);
        }
        g.setColor(Theme.rgba(255, 207, 130, 120));
        for (float[] k : KRILL) {
            float kx = k[0] + (float) Math.sin(timeSec * 0.9 + k[2]) * 18f;
            float ky = k[1] + (float) Math.cos(timeSec * 0.7 + k[2]) * 12f;
            g.fillOval(Math.round(kx), Math.round(ky), 3, 3);
        }

        float bob = (float) Math.sin(timeSec * 1.1) * 14f;
        float tailWag = (float) Math.sin(timeSec * 2.2) * 24f;
        AffineTransform at = g.getTransform();
        g.translate(0, bob);

        g.setColor(Theme.rgb(24, 72, 134));
        g.fillPolygon(new int[]{-225, -310, -285, -310},
                new int[]{0, Math.round(-44 + tailWag), Math.round(tailWag * 0.5f), Math.round(44 + tailWag)}, 4);

        g.setPaint(new GradientPaint(0, -68, Theme.rgb(76, 152, 224), 0, 74, Theme.rgb(18, 48, 96)));
        GeneralPath whale = new GeneralPath();
        whale.moveTo(-240, 0);
        whale.curveTo(-120, -68, 120, -74, 240, 6);
        whale.curveTo(160, 56, -80, 62, -240, 0);
        whale.closePath();
        g.fill(whale);

        g.setColor(Theme.rgba(168, 214, 248, 95));
        g.setStroke(Theme.STROKE_2);
        for (int i = 0; i < 4; i++) {
            g.draw(new QuadCurve2D.Float(30, 26 + i * 7, 125, 36 + i * 6, 200, 14 + i * 4));
        }
        g.setColor(Theme.rgb(38, 102, 174));
        g.fillPolygon(new int[]{42, 82, 28, -28}, new int[]{18, 26, 86, 62}, 4);
        g.setColor(Theme.rgb(14, 24, 42));
        g.fillOval(176, 4, 8, 8);
        g.setTransform(at);

        float dy = -128f + (float) Math.sin(timeSec * 1.8) * 6f;
        g.setColor(Theme.GOLD);
        g.fillOval(178, Math.round(dy), 10, 10);
        g.setColor(Theme.CYAN);
        g.fillRoundRect(162, Math.round(dy + 4), 18, 7, 4, 4);
        g.setFont(Theme.FONT_MONO_XS);
        g.setColor(Theme.GOLD);
        Theme.drawCentered(g, "<- You (1.7 m)", 236, Math.round(dy + 8));
    }

    public static void drawTreeScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(24, 72, 108), 0, h * 0.5f, Theme.rgb(46, 104, 62)));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setColor(Theme.rgb(28, 58, 34));
        g.fillRect(-w, 168, w * 2, 180);

        g.setPaint(new GradientPaint(-42, 0, Theme.rgb(118, 66, 38), 42, 0, Theme.rgb(68, 36, 22)));
        g.fillPolygon(new int[]{-48, -26, 26, 48}, new int[]{172, -160, -160, 172}, 4);

        AffineTransform can = g.getTransform();
        g.rotate(Math.sin(timeSec * 1.1) * 0.018, 0, -40);
        SpaceModels.drawSphere(g, -92, -62, 68, Theme.rgb(84, 184, 96), Theme.rgb(24, 74, 38));
        SpaceModels.drawSphere(g, 92, -52, 68, Theme.rgb(76, 172, 90), Theme.rgb(22, 68, 34));
        SpaceModels.drawSphere(g, 0, -128, 92, Theme.rgb(108, 214, 118), Theme.rgb(28, 86, 42));
        SpaceModels.drawSphere(g, -46, -182, 54, Theme.rgb(96, 198, 108), Theme.rgb(26, 78, 38));
        SpaceModels.drawSphere(g, 48, -176, 54, Theme.rgb(96, 198, 108), Theme.rgb(26, 78, 38));
        g.setTransform(can);

        for (int i = 0; i < 8; i++) {
            float t = (timeSec * 0.22f + i * 0.13f) % 1f;
            float lx = -120 + i * 36 + (float) Math.sin(t * 7 + i) * 24f;
            float ly = -120 + t * 290f;
            g.setColor(new Color(148, 232, 130, Math.round((1f - t) * 200)));
            g.fillOval(Math.round(lx), Math.round(ly), 8, 4);
        }

        g.setColor(Theme.CYAN);
        g.fillRoundRect(92, 148, 7, 22, 3, 3);
        g.setColor(Theme.rgb(242, 200, 162));
        g.fillOval(92, 140, 7, 7);
        g.setFont(Theme.FONT_MONO_XS);
        g.setColor(Theme.GOLD);
        g.drawString("<- You (1.7 m)", 106, 158);
    }

    private static final int SHELL_R = 835;
    private static final int SHELL_ORIGIN = -(SHELL_R + 1); // image origin in scene coords
    private static final int SHELL_CENTER = SHELL_R + 1;

    private static synchronized void ensureAtmosphereLayers() {
        if (atmShells != null) return;
        int size = SHELL_CENTER * 2;

        atmShells = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D bg = atmShells.createGraphics();
        Theme.enableQuality(bg);
        // Shells are centered at (0, 665) in scene space => (SHELL_CENTER, SHELL_CENTER) in image space.
        // Smooth concentric translucent atmosphere shells (outside-in)
        int[] radii = {835, 755, 682, 622, 578};
        Color[] fills = {
                Theme.rgba(48, 36, 98, 65),    // Exosphere fade
                Theme.rgba(38, 78, 156, 88),   // Thermosphere
                Theme.rgba(52, 128, 212, 108), // Mesosphere
                Theme.rgba(74, 178, 236, 132), // Stratosphere
                Theme.rgba(142, 226, 255, 165) // Troposphere
        };
        for (int i = 0; i < radii.length; i++) {
            int r = radii[i];
            bg.setColor(fills[i]);
            bg.fillOval(SHELL_CENTER - r, SHELL_CENTER - r, r * 2, r * 2);
            // Crisp fine classical boundary arc
            bg.setColor(Theme.rgba(200, 235, 255, 72));
            bg.setStroke(i == 2 ? Theme.STROKE_ORBIT : Theme.STROKE_1);
            bg.draw(new Arc2D.Float(SHELL_CENTER - r, SHELL_CENTER - r, r * 2, r * 2, 42, 96, Arc2D.OPEN));
        }
        // Luminous glowing Karman Line (~100 km)
        int karmanR = 682;
        bg.setColor(Theme.rgba(255, 207, 110, 190));
        bg.setStroke(KARMAN_STROKE);
        bg.draw(new Arc2D.Float(SHELL_CENTER - karmanR, SHELL_CENTER - karmanR,
                karmanR * 2, karmanR * 2, 48, 84, Arc2D.OPEN));
        bg.dispose();

        // Compact callout overlay (scene region x: 80..440, y: -220..130)
        atmOverlay = new BufferedImage(380, 360, BufferedImage.TYPE_INT_ARGB);
        Graphics2D ov = atmOverlay.createGraphics();
        Theme.enableQuality(ov);
        ov.translate(-80, 220);
        ov.setFont(Theme.FONT_MONO_XS);
        for (int i = 0; i < CALLOUT_LABELS.length; i++) {
            int ly = CALLOUT_Y[i];
            Color c = CALLOUT_COLORS[i];
            ov.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 145));
            ov.setStroke(Theme.STROKE_1);
            ov.drawLine(90, ly, 165, ly);
            ov.fillOval(87, ly - 3, 6, 6);
            ov.setColor(c);
            ov.drawString(CALLOUT_LABELS[i], 174, ly + 4);
        }
        ov.dispose();
    }

    /**
     * Classical astronomical cross-section of Earth's Atmosphere:
     * Crisp concentric curved shells, delicate dashed boundary arcs,
     * classic right-side leader labels, vertical dancing Aurora Borealis curtains,
     * burning meteor trail in the mesosphere, and shimmering ozone band.
     */
    public static void drawAtmosphereScene(Graphics2D g, int w, int h, float timeSec) {
        int earthCy = 665;
        int earthR = 540;
        ensureAtmosphereLayers();
        // Deep classical indigo-to-navy sky backdrop
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(3, 6, 16), 0, h * 0.35f, Theme.rgb(10, 26, 58)));
        g.fillRect(-w, -h, w * 2, h * 2);
        // Static shells + Karman line (cached)
        g.drawImage(atmShells, SHELL_ORIGIN, earthCy - SHELL_CENTER, null);

        // Vertical silky Aurora Borealis curtains shimmering in the Thermosphere!
        for (int i = -10; i <= 10; i++) {
            float x = -110f + i * 16f;
            float wave = (float) Math.sin(timeSec * 1.9 + i * 0.45) * 18f;
            float hgt = 54f + (float) Math.sin(timeSec * 1.2 + i * 0.7) * 20f;
            float baseY = -125f + wave;
            g.setPaint(new GradientPaint(x, baseY + hgt, Theme.rgba(82, 240, 184, 115),
                    x + 6, baseY, Theme.rgba(182, 138, 255, 0)));
            g.setStroke(AURORA_STROKE);
            g.drawLine(Math.round(x), Math.round(baseY + hgt), Math.round(x + 8), Math.round(baseY));
        }

        // Bright golden shooting meteor burning through the Mesosphere
        float mt = (timeSec * 0.36f) % 1f;
        if (mt < 0.42f) {
            float k = mt / 0.42f;
            int mx = Math.round(-290 + k * 250f);
            int my = Math.round(-115 + k * 82f);
            g.setPaint(new GradientPaint(mx, my, Color.WHITE, mx - 76, my - 26, Theme.rgba(255, 186, 86, 0)));
            g.setStroke(Theme.STROKE_3);
            g.drawLine(mx, my, mx - 76, my - 26);
            SpaceModels.drawSphere(g, mx, my, 4, Color.WHITE, Theme.GOLD);
        }

        // Tiny drifting weather clouds hugging the Troposphere
        g.setColor(Theme.rgba(245, 252, 255, 175));
        for (int c = -2; c <= 2; c++) {
            float cx = c * 74f + (float) Math.sin(timeSec * 0.5 + c) * 16f;
            float cy = earthCy - earthR - 14f + Math.abs(c) * 5f;
            g.fillOval(Math.round(cx - 18), Math.round(cy - 6), 36, 12);
        }

        // Curved Earth surface underneath with crisp atmospheric limb glow
        SpaceModels.drawEarth(g, 0, earthCy, earthR, timeSec, 0.25f);

        // Classical right-aligned leader lines & typography (cached overlay)
        g.drawImage(atmOverlay, 80, -220, null);
    }
}
