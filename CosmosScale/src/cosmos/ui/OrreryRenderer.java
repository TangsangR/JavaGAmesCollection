package cosmos.ui;

import cosmos.model.ScaleCatalog;
import cosmos.model.ScaleItem;
import cosmos.ui.HitTargets.HitCircle;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.List;
import java.util.Random;

/**
 * Dedicated Live Solar System Orrery renderer (8 planets, Pluto, Main Asteroid Belt,
 * Ceres, Halley's Comet, Hale-Bopp, Voyager 1, and central Sun).
 */
public final class OrreryRenderer {
    private static final class PlanetSpec {
        final String id, name;
        final float rOrbit, period, size, phase, ecc, tilt;
        final Color color;
        final boolean hasMoon;

        PlanetSpec(String id, String name, float rOrbit, float period, float size,
                   float phase, Color color, boolean hasMoon, float ecc, float tilt) {
            this.id = id;
            this.name = name;
            this.rOrbit = rOrbit;
            this.period = period;
            this.size = size;
            this.phase = phase;
            this.color = color;
            this.hasMoon = hasMoon;
            this.ecc = ecc;
            this.tilt = tilt;
        }
    }

    private static final PlanetSpec[] PLANETS = {
            new PlanetSpec("mercury", "Mercury", 56,  0.241f, 5.2f,  0.8f, Theme.rgb(184, 177, 167), false, 0f, 0f),
            new PlanetSpec("venus",   "Venus",   84,  0.615f, 8.2f,  2.2f, Theme.rgb(242, 205, 131), false, 0f, 0f),
            new PlanetSpec("earth",   "Earth",   118, 1.000f, 10.5f, 0.1f, Theme.rgb(70, 181, 255),  true,  0f, 0f),
            new PlanetSpec("mars",    "Mars",    152, 1.881f, 6.8f,  3.9f, Theme.rgb(224, 103, 72),  false, 0f, 0f),
            new PlanetSpec("jupiter", "Jupiter", 268, 11.86f, 20.5f, 1.4f, Theme.rgb(215, 161, 116), false, 0f, 0f),
            new PlanetSpec("saturn",  "Saturn",  330, 29.46f, 17.5f, 5.0f, Theme.rgb(230, 207, 152), false, 0f, 0f),
            new PlanetSpec("uranus",  "Uranus",  384, 84.02f, 11.2f, 2.7f, Theme.rgb(138, 226, 236), false, 0f, 0f),
            new PlanetSpec("neptune", "Neptune", 428, 164.8f, 10.6f, 4.2f, Theme.rgb(77, 124, 255),  false, 0f, 0f),
            new PlanetSpec("pluto",   "Pluto",   470, 247.9f, 5.0f,  0.9f, Theme.rgb(196, 180, 168), false, 0.16f, 0.35f)
    };

    private final float[][] belt = new float[340][4]; // ang, rad, size, shade
    private final Color[] beltColors = new Color[340];

    private static final Color ORBIT_COLOR = Theme.rgba(148, 197, 255, 46);
    private static final Color BELT_LABEL_COLOR = Theme.rgba(224, 176, 128, 225);
    private static final Color HOVER_RING_COLOR = Theme.rgba(92, 225, 255, 160);
    private static final Color VOYAGER_PATH_COLOR = Theme.rgba(255, 207, 110, 95);

    public OrreryRenderer() {
        Random rng = new Random(17);
        for (int i = 0; i < belt.length; i++) {
            belt[i][0] = (float) (i * Math.PI * 2.0 / belt.length + (rng.nextFloat() - 0.5f) * 0.15f);
            belt[i][1] = 176f + rng.nextFloat() * 54f;
            belt[i][2] = 1.4f + rng.nextFloat() * 2.5f;
            int sh = 140 + rng.nextInt(83); // 140..222
            belt[i][3] = sh;
            beltColors[i] = new Color(sh, Math.max(0, sh - 8), Math.max(0, sh - 18), 175);
        }
    }

    public void render(Graphics2D g, int w, int h, float timeSec, double orreryTime,
                       double zoom, double panX, double panY, boolean showOrbits,
                       ScaleItem hoveredBody, List<HitCircle> bodyHits) {
        double baseFit = Math.min(w, h) / 1020.0;
        double scale = baseFit * zoom;
        int cx = (int) (w / 2.0 + panX);
        int cy = (int) (h / 2.0 + panY);

        AffineTransform prevTransform = g.getTransform();
        Graphics2D gg = g;
        gg.translate(cx, cy);

        // Animated Asteroid Belt
        final double beltSpeed = orreryTime * 0.085;
        final float beltScalePow = (float) Math.pow(scale, 0.55);
        for (int i = 0; i < belt.length; i++) {
            float[] a = belt[i];
            double ang = a[0] + beltSpeed;
            gg.setColor(beltColors[i]);
            int sz = Math.max(2, Math.round(a[2] * beltScalePow));
            int ax = (int) (Math.cos(ang) * a[1] * scale);
            int ay = (int) (Math.sin(ang) * a[1] * scale);
            gg.fillOval(ax, ay, sz, sz);
        }
        gg.setFont(Theme.FONT_MONO_SM);
        gg.setColor(BELT_LABEL_COLOR);
        Theme.drawCentered(gg, "ASTEROID BELT (2.0-3.4 AU)", 0, (int) (-198 * scale));
        bodyHits.add(new HitCircle(cx, (int) (cy - 198 * scale), 44, ScaleCatalog.ORRERY_INFO.get("belt")));

        // Ceres
        double ca = orreryTime * 0.20 + 0.6;
        int cerX = (int) (Math.cos(ca) * 200 * scale);
        int cerY = (int) (Math.sin(ca) * 200 * scale);
        SpaceModels.drawMoon(gg, cerX, cerY, Math.max(4, (int) (5.2 * Math.pow(scale, 0.45))));
        gg.setColor(Theme.rgb(215, 225, 240));
        gg.drawString("Ceres", cerX - 15, cerY + 15);
        bodyHits.add(new HitCircle(cx + cerX, cy + cerY, 18, ScaleCatalog.ORRERY_INFO.get("ceres")));

        // Planets
        final float planetScalePow = (float) Math.pow(scale, 0.45);
        final boolean hasHover = hoveredBody != null;
        for (PlanetSpec p : PLANETS) {
            double a = p.phase + orreryTime / Math.sqrt(p.period);
            double rx = p.rOrbit * scale;
            double ry = p.rOrbit * (p.ecc > 0 ? (1 - p.ecc) : 1) * scale;
            double offX = p.ecc > 0 ? -rx * p.ecc * 0.65 : 0;

            if (showOrbits) {
                AffineTransform at = gg.getTransform();
                if (p.tilt > 0) gg.rotate(p.tilt);
                gg.setColor(ORBIT_COLOR);
                gg.setStroke(Theme.STROKE_1);
                gg.draw(new Ellipse2D.Double(offX - rx, -ry, rx * 2, ry * 2));
                gg.setTransform(at);
            }

            double lx = offX + Math.cos(a) * rx;
            double ly = Math.sin(a) * ry;
            int px;
            int py;
            if (p.tilt == 0f) {
                px = (int) lx;
                py = (int) ly;
            } else {
                double cosT = Math.cos(p.tilt);
                double sinT = Math.sin(p.tilt);
                px = (int) (lx * cosT - ly * sinT);
                py = (int) (lx * sinT + ly * cosT);
            }
            int pr = Math.max(5, (int) (p.size * planetScalePow));

            if (hasHover && hoveredBody.id.equals(p.id)) {
                gg.setColor(HOVER_RING_COLOR);
                gg.setStroke(Theme.STROKE_2);
                gg.drawOval(px - pr - 7, py - pr - 7, (pr + 7) * 2, (pr + 7) * 2);
            }

            if (p.id.equals("earth")) SpaceModels.drawEarth(gg, px, py, pr, timeSec, 1.0f);
            else if (p.id.equals("jupiter")) SpaceModels.drawJupiter(gg, px, py, pr, timeSec);
            else if (p.id.equals("saturn")) SpaceModels.drawSaturn(gg, px, py, pr);
            else if (p.id.equals("uranus")) SpaceModels.drawUranus(gg, px, py, pr);
            else SpaceModels.drawSphere(gg, px, py, pr, Color.WHITE, p.color);

            if (p.hasMoon) {
                double ma = orreryTime * 5.2;
                SpaceModels.drawMoon(gg, (int) (px + Math.cos(ma) * (pr + 10)),
                        (int) (py + Math.sin(ma) * (pr + 10)), 3);
            }

            gg.setFont(Theme.FONT_LABEL_BOLD);
            gg.setColor(Theme.TEXT);
            Theme.drawCentered(gg, p.name, px, py + pr + 15);
            bodyHits.add(new HitCircle(cx + px, cy + py, Math.max(20, pr + 10), ScaleCatalog.ORRERY_INFO.get(p.id)));
        }

        // Comets
        drawComet(gg, cx, cy, scale, orreryTime * 0.28, 250, 92, -0.52,
                Theme.CYAN, "Halley's Comet", ScaleCatalog.ORRERY_INFO.get("halley"), showOrbits, bodyHits);
        drawComet(gg, cx, cy, scale, orreryTime * 0.13 + 1.8, 385, 118, 0.92,
                Theme.GOLD, "Hale-Bopp", ScaleCatalog.ORRERY_INFO.get("halebopp"), showOrbits, bodyHits);

        // Voyager 1 spacecraft
        int vx = (int) (468 * scale * Math.cos(-0.62));
        int vy = (int) (468 * scale * Math.sin(-0.62));
        gg.setColor(VOYAGER_PATH_COLOR);
        gg.setStroke(Theme.STROKE_DASH);
        gg.drawLine(0, 0, vx, vy);
        float voyScale = Math.max(0.45f, Math.min(0.95f, planetScalePow * 0.72f));
        SpaceModels.drawVoyager(gg, vx, vy, voyScale, timeSec, true);
        if (hasHover && hoveredBody.id.equals("voyager")) {
            gg.setColor(Theme.CYAN);
            gg.setStroke(Theme.STROKE_2);
            gg.drawOval(vx - 30, vy - 30, 60, 60);
        }
        gg.setFont(Theme.FONT_MONO_XS);
        gg.setColor(Theme.GOLD);
        Theme.drawCentered(gg, "VOYAGER 1 (173 AU)", vx, vy - 28);
        bodyHits.add(new HitCircle(cx + vx, cy + vy, 30, ScaleCatalog.ORRERY_INFO.get("voyager")));

        // Central living Sun
        int sunR = Math.max(24, (int) (36 * planetScalePow));
        SpaceModels.drawSun(gg, 0, 0, sunR, timeSec);
        bodyHits.add(new HitCircle(cx, cy, sunR + 12, ScaleCatalog.ORRERY_INFO.get("sun")));

        g.setTransform(prevTransform);
    }

    private void drawComet(Graphics2D g, int cx, int cy, double scale, double angle, double aOrb, double bOrb,
                           double rot, Color col, String label, ScaleItem info,
                           boolean showOrbits, List<HitCircle> bodyHits) {
        double rx = aOrb * scale, ry = bOrb * scale;
        double fOff = Math.sqrt(Math.max(0, rx * rx - ry * ry)) * 0.88;
        if (showOrbits) {
            AffineTransform at = g.getTransform();
            g.rotate(rot);
            g.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), 75));
            g.setStroke(Theme.STROKE_DASH);
            g.draw(new Ellipse2D.Double(fOff - rx, -ry, rx * 2, ry * 2));
            g.setTransform(at);
        }
        double lx = fOff + Math.cos(angle) * rx, ly = Math.sin(angle) * ry;
        int px = (int) (lx * Math.cos(rot) - ly * Math.sin(rot));
        int py = (int) (lx * Math.sin(rot) + ly * Math.cos(rot));
        double dist = Math.max(1.0, Math.hypot(px, py));
        double dx = px / dist, dy = py / dist;
        double tl = Math.max(28, 66 * Math.pow(scale, 0.4));

        g.setPaint(new GradientPaint(px, py, Theme.rgba(92, 225, 255, 235),
                (float) (px + dx * tl), (float) (py + dy * tl), Theme.rgba(92, 225, 255, 0)));
        g.setStroke(Theme.STROKE_4);
        g.drawLine(px, py, (int) (px + dx * tl), (int) (py + dy * tl));

        g.setPaint(new GradientPaint(px, py, Theme.rgba(255, 214, 132, 185),
                (float) (px + (dx * 0.9 - dy * 0.28) * tl * 0.85),
                (float) (py + (dy * 0.9 + dx * 0.28) * tl * 0.85),
                Theme.rgba(255, 214, 132, 0)));
        g.setStroke(new BasicStroke(6.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(px, py, (int) (px + (dx * 0.9 - dy * 0.28) * tl * 0.85),
                (int) (py + (dy * 0.9 + dx * 0.28) * tl * 0.85));

        SpaceModels.drawSphere(g, px, py, 5, Color.WHITE, col);
        g.setFont(Theme.FONT_MONO_XS);
        g.setColor(col);
        Theme.drawCentered(g, label, px, py - 14);
        bodyHits.add(new HitCircle(cx + px, cy + py, 24, info));
    }
}
