package cosmos.ui;

import cosmos.model.ScaleCatalog;
import cosmos.model.ScaleItem;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.QuadCurve2D;
import java.util.List;
import java.util.Random;

/**
 * Renders the nested Z-axis Dive Zoom scenes from Hydrogen Atom (10^-10 m)
 * through You (1.7 m) up to the Sun (1.39M km), including the seamless
 * Hair-to-Blood-Cell capillary dive.
 */
public final class MicroMacroScenes {
    private final float[][] rbc = new float[20][5];
    private final float[][] ants = new float[7][5];
    private final float[][] capCells = new float[10][3];
    private final float[][] motes = new float[26][4];
    private final float[][] birds = new float[4][4];

    public MicroMacroScenes() {
        Random rng = new Random(42);
        for (int i = 0; i < rbc.length; i++) {
            rbc[i][0] = rng.nextFloat() * 1.2f;
            rbc[i][1] = 0.15f + rng.nextFloat() * 0.70f;
            rbc[i][2] = 0.12f + rng.nextFloat() * 0.14f;
            rbc[i][3] = 24f + rng.nextFloat() * 18f;
            rbc[i][4] = rng.nextFloat() * 6.28f;
        }
        for (int i = 0; i < ants.length; i++) {
            ants[i][0] = rng.nextFloat();
            ants[i][1] = (i % 2 == 0) ? 1f : -1f;
            ants[i][2] = 0.085f + rng.nextFloat() * 0.055f;
            ants[i][3] = 0.58f + (i % 3) * 0.12f;
            ants[i][4] = (i % 3 == 0) ? 1f : 0f;
        }
        for (int i = 0; i < capCells.length; i++) {
            capCells[i][0] = rng.nextFloat();
            capCells[i][1] = (rng.nextFloat() - 0.5f) * 20f;
            capCells[i][2] = 6f + rng.nextFloat() * 5f;
        }
        for (int i = 0; i < motes.length; i++) {
            motes[i][0] = rng.nextFloat();
            motes[i][1] = rng.nextFloat();
            motes[i][2] = 0.02f + rng.nextFloat() * 0.04f;
            motes[i][3] = rng.nextFloat() * 6.28f;
        }
        for (int i = 0; i < birds.length; i++) {
            birds[i][0] = rng.nextFloat();
            birds[i][1] = 0.15f + rng.nextFloat() * 0.22f;
            birds[i][2] = 0.04f + rng.nextFloat() * 0.03f;
            birds[i][3] = rng.nextFloat() * 6.28f;
        }
    }

    public void renderDiveZoom(Graphics2D g, int w, int h, double logScale, float timeSec) {
        List<ScaleItem> list = ScaleCatalog.DIVE_LAYERS;
        int idxA = 0;
        for (int i = 0; i < list.size() - 1; i++) {
            if (logScale >= list.get(i).logScale) idxA = i;
        }
        int idxB = Math.min(list.size() - 1, idxA + 1);
        ScaleItem a = list.get(idxA);
        ScaleItem b = list.get(idxB);
        double span = Math.max(0.01, b.logScale - a.logScale);
        double u = Math.max(0.0, Math.min(1.0, (logScale - a.logScale) / span));

        // Seamless Hair -> Capillary -> Bloodstream dive!
        if (a.id.equals("vein") && b.id.equals("skin")) {
            float zoomIntoVein = (float) u;
            if (zoomIntoVein < 0.85f) {
                float vAlpha = 1f - Math.max(0f, (zoomIntoVein - 0.55f) / 0.30f);
                drawScene("vein", g, w, h, vAlpha, 1.0f + zoomIntoVein * 0.45f, 0, 0, timeSec);
            }
            if (zoomIntoVein > 0.15f) {
                float sAlpha = Math.min(1f, (zoomIntoVein - 0.15f) / 0.35f);
                float sScale = 1.0f + (1f - zoomIntoVein) * 2.8f;
                drawScene("skin", g, w, h, sAlpha, sScale, 0, Math.round((1f - zoomIntoVein) * -280f), timeSec);
            }
            return;
        }

        float blend = 0f;
        if (u > 0.34 && u < 0.66) {
            float k = (float) ((u - 0.34) / 0.32);
            blend = k * k * (3f - 2f * k);
        } else if (u >= 0.66) {
            blend = 1f;
        }

        float scaleA = (float) Math.max(0.38, Math.min(2.2, Math.pow(0.56, u)));
        float scaleB = (float) Math.max(0.38, Math.min(2.2, Math.pow(1.78, 1.0 - u)));

        if (blend < 0.999f) drawScene(a.id, g, w, h, 1f - blend, scaleA, 0, 0, timeSec);
        if (idxB != idxA && blend > 0.001f) drawScene(b.id, g, w, h, blend, scaleB, 0, 0, timeSec);
    }

    private void drawScene(String id, Graphics2D g, int w, int h, float alpha, float s,
                           int offX, int offY, float timeSec) {
        // Reuse the parent Graphics2D and restore its state instead of creating a new
        // Graphics2D + AlphaComposite every scene (up to twice per frame).
        AffineTransform prevTransform = g.getTransform();
        Composite prevComposite = g.getComposite();
        g.setComposite(Theme.alphaComposite(alpha));
        g.translate(w / 2.0 + offX, h / 2.0 + offY);
        g.scale(s, s);
        Graphics2D gg = g;

        switch (id) {
            case "yard":
            case "house":
                drawYardAndHouse(gg, w, h, id.equals("house"), timeSec);
                break;
            case "dog":
                drawDogScene(gg, w, h, timeSec);
                break;
            case "mouse":
                drawMouseScene(gg, w, h, timeSec);
                break;
            case "ants":
                drawAntsScene(gg, w, h, timeSec);
                break;
            case "spider":
                NatureScenes.drawSpiderScene(gg, w, h, timeSec);
                break;
            case "fish":
                NatureScenes.drawFishScene(gg, w, h, timeSec);
                break;
            case "bird":
                NatureScenes.drawBirdScene(gg, w, h, timeSec);
                break;
            case "snake":
                NatureScenes.drawSnakeScene(gg, w, h, timeSec);
                break;
            case "whale":
                NatureScenes.drawWhaleScene(gg, w, h, timeSec);
                break;
            case "tree":
                NatureScenes.drawTreeScene(gg, w, h, timeSec);
                break;
            case "atmosphere":
                NatureScenes.drawAtmosphereScene(gg, w, h, timeSec);
                break;
            case "skin":
                drawSkinHairScene(gg, w, h, timeSec);
                break;
            case "vein":
                drawVeinScene(gg, w, h, timeSec);
                break;
            case "dna":
                drawDnaScene(gg, w, h, timeSec);
                break;
            case "water":
                drawWaterScene(gg, w, h, timeSec);
                break;
            case "atom":
                drawAtomScene(gg, w, h, timeSec);
                break;
            case "jwst_craft":
                SpaceModels.drawJwst(gg, 0, 0, 1.38f, timeSec);
                break;
            case "plane":
                drawPlaneScene(gg, w, h, timeSec);
                break;
            case "everest":
                drawEverestScene(gg, w, h, timeSec);
                break;
            case "satellites":
                drawSatellitesScene(gg, timeSec);
                break;
            case "earth":
                SpaceModels.drawEarth(gg, 0, 0, 154, timeSec, 1.0f);
                break;
            case "earth_moon":
                drawEarthMoonScene(gg, timeSec);
                break;
            case "sun":
                drawSunScene(gg, timeSec);
                break;
        }
        g.setComposite(prevComposite);
        g.setTransform(prevTransform);
    }

    private void drawYardAndHouse(Graphics2D g, int w, int h, boolean focusHouse, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.6f, Theme.rgb(16, 46, 98), 0, h * 0.12f, Theme.rgb(128, 200, 228)));
        g.fillRect(-w, -h, w * 2, (int) (h * 1.25));

        g.setPaint(new RadialGradientPaint(-240, -165, 190,
                new float[]{0f, 0.3f, 1f},
                new Color[]{Theme.rgba(255, 245, 200, 175), Theme.rgba(255, 200, 110, 65), Theme.rgba(255, 180, 90, 0)}));
        g.fillOval(-430, -355, 380, 380);

        for (int c = -1; c <= 1; c++) {
            float cx = ((c * 310f + timeSec * (18f + c * 3f) + 520f) % 1040f) - 520f;
            float cy = -180 + Math.abs(c) * 30;
            g.setColor(Theme.rgba(242, 248, 255, 76));
            g.fillOval(Math.round(cx), Math.round(cy), 64, 38);
            g.fillOval(Math.round(cx + 24), Math.round(cy - 16), 72, 54);
            g.fillOval(Math.round(cx + 58), Math.round(cy - 4), 56, 38);
        }

        // Flapping birds
        g.setColor(Theme.rgba(22, 42, 74, 175));
        g.setStroke(Theme.STROKE_2);
        for (float[] b : birds) {
            float bx = (((b[0] + timeSec * b[2]) % 1.2f) - 0.1f) * 900f - 450f;
            float by = -220f + b[1] * 260f + (float) Math.sin(timeSec * 2.2 + b[3]) * 8f;
            float wing = (float) Math.sin(timeSec * 9.5 + b[3]) * 6f;
            GeneralPath gp = new GeneralPath();
            gp.moveTo(bx - 10, by - wing);
            gp.quadTo(bx - 4, by - 5, bx, by);
            gp.quadTo(bx + 4, by - 5, bx + 10, by - wing);
            g.draw(gp);
        }

        // Distant Himalayan ridge
        g.setColor(Theme.rgba(32, 62, 98, 165));
        GeneralPath ridge = new GeneralPath();
        ridge.moveTo(-w, h * 0.12f);
        for (int i = -10; i <= 10; i++) {
            float rx = i * (w / 10f);
            float ry = (float) (h * 0.08 - (Math.abs(Math.sin(i * 1.25)) * 96 + 20));
            ridge.lineTo(rx, ry);
        }
        ridge.lineTo(w, h * 0.5f);
        ridge.lineTo(-w, h * 0.5f);
        ridge.closePath();
        g.fill(ridge);

        // Rolling lawn
        g.setPaint(new GradientPaint(0, h * 0.04f, Theme.rgb(62, 146, 82), 0, h * 0.58f, Theme.rgb(22, 62, 36)));
        g.fillRect(-w, (int) (h * 0.05), w * 2, h);

        // Garden path
        g.setColor(Theme.rgba(216, 198, 168, 95));
        GeneralPath path = new GeneralPath();
        path.moveTo(focusHouse ? -28 : 165, 58);
        path.quadTo(focusHouse ? -4 : 110, 120, focusHouse ? 28 : 40, 260);
        path.lineTo(focusHouse ? 84 : 110, 260);
        path.quadTo(focusHouse ? 40 : 165, 120, focusHouse ? 26 : 215, 58);
        path.closePath();
        g.fill(path);

        // Picket fence
        g.setColor(Theme.rgba(238, 228, 212, 108));
        g.fillRect(-480, 44, 960, 4);
        for (int fx = -460; fx <= 460; fx += 34) {
            g.fillPolygon(new int[]{fx, fx + 3, fx + 6, fx + 6, fx}, new int[]{42, 36, 42, 68, 68}, 5);
        }

        // Cozy House
        AffineTransform houseAt = g.getTransform();
        g.translate(focusHouse ? 0 : 196, -14);
        float hs = focusHouse ? 1.32f : 0.94f;
        g.scale(hs, hs);

        g.setColor(Theme.rgb(120, 62, 52));
        g.fillRect(48, -138, 26, 62);
        for (int p = 0; p < 4; p++) {
            float t = (timeSec * 0.45f + p * 0.25f) % 1f;
            float sy = -146 - t * 95f;
            float sx = 61 + (float) Math.sin(t * 5.0 + p) * 14f + t * 22f;
            float sr = 10 + t * 22;
            g.setColor(new Color(240, 245, 255, Math.round((1f - t) * 110)));
            g.fillOval(Math.round(sx - sr), Math.round(sy - sr), Math.round(sr * 2), Math.round(sr * 2));
        }

        g.setColor(Theme.rgba(10, 32, 18, 70));
        g.fillOval(-110, 62, 220, 18);
        g.setPaint(new GradientPaint(-95, -55, Theme.rgb(245, 222, 194), 95, 70, Theme.rgb(214, 184, 152)));
        g.fillRoundRect(-95, -55, 190, 125, 6, 6);
        g.setPaint(new GradientPaint(0, -140, Theme.rgb(224, 96, 72), 0, -48, Theme.rgb(156, 52, 38)));
        g.fillPolygon(new int[]{-118, 0, 118}, new int[]{-48, -138, -48}, 3);

        float glow = 0.85f + 0.15f * (float) Math.sin(timeSec * 3.1);
        Color winCol = new Color(255, Math.round(212 * glow), Math.round(115 * glow));
        int[][] wins = {{-64, -30}, {28, -30}, {-64, 16}, {28, 16}};
        g.setStroke(Theme.STROKE_2);
        for (int[] wn : wins) {
            g.setColor(winCol);
            g.fillRoundRect(wn[0], wn[1], 36, 30, 5, 5);
            g.setColor(Theme.rgba(92, 56, 36, 175));
            g.drawRect(wn[0], wn[1], 36, 30);
            g.drawLine(wn[0] + 18, wn[1], wn[0] + 18, wn[1] + 30);
            g.drawLine(wn[0], wn[1] + 15, wn[0] + 36, wn[1] + 15);
        }
        g.setColor(Theme.rgb(102, 60, 36));
        g.fillRoundRect(-17, 16, 34, 54, 8, 8);
        g.setColor(Theme.GOLD);
        g.fillOval(8, 42, 6, 6);
        g.setTransform(houseAt);

        // Swaying tree
        AffineTransform treeAt = g.getTransform();
        g.translate(-212, 74);
        g.setColor(Theme.rgb(94, 60, 36));
        g.fillRoundRect(-14, -96, 28, 102, 8, 8);
        g.rotate(Math.sin(timeSec * 1.45) * 0.032, 0, -86);
        SpaceModels.drawSphere(g, -30, -118, 40, Theme.rgb(102, 206, 114), Theme.rgb(32, 84, 42));
        SpaceModels.drawSphere(g, 34, -114, 38, Theme.rgb(88, 186, 102), Theme.rgb(28, 76, 38));
        SpaceModels.drawSphere(g, 2, -148, 52, Theme.rgb(116, 224, 128), Theme.rgb(34, 96, 48));
        g.setTransform(treeAt);

        // Drifting breeze leaves
        for (int i = 0; i < 6; i++) {
            float t = (timeSec * 0.22f + i * 0.17f) % 1f;
            float lx = -210 + t * 280 + (float) Math.sin(t * 9 + i) * 18f;
            float ly = -60 + t * 130 + (float) Math.cos(t * 6 + i) * 8f;
            g.setColor(new Color(140, 232, 130, Math.round((1f - t) * 190)));
            g.fillOval(Math.round(lx), Math.round(ly), 6, 3);
        }

        // Animated waving explorer ("You")
        AffineTransform manAt = g.getTransform();
        float breath = (float) Math.sin(timeSec * 2.6) * 2f;
        g.translate(focusHouse ? -26 : -6, 30 + breath);
        g.setColor(Theme.rgba(0, 0, 0, 72));
        g.fillOval(-28, Math.round(56 - breath), 56, 12);
        g.setColor(Theme.rgb(32, 46, 70));
        g.fillRoundRect(-14, 16, 11, 44, 6, 6);
        g.fillRoundRect(3, 16, 11, 44, 6, 6);

        g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.CYAN.darker());
        g.drawLine(-16, -22, -26, 12);
        double waveAng = Math.sin(timeSec * 5.2) * 0.45 - 0.55;
        int rx = Math.round(16 + (float) Math.cos(waveAng) * 28f);
        int ry = Math.round(-22 + (float) Math.sin(waveAng) * 28f);
        g.setColor(Theme.CYAN);
        g.drawLine(16, -22, rx, ry);
        g.setColor(Theme.rgb(242, 200, 162));
        g.fillOval(rx - 5, ry - 5, 10, 10);

        g.setPaint(new GradientPaint(-18, -32, Theme.CYAN, 18, 20, Theme.rgb(42, 132, 188)));
        g.fillRoundRect(-18, -32, 36, 52, 16, 16);
        g.setColor(Theme.rgb(242, 200, 162));
        g.fillOval(-16, -68, 32, 32);
        g.setColor(Theme.rgb(44, 30, 24));
        g.fillArc(-17, -71, 34, 28, 0, 180);
        boolean blink = (timeSec % 3.8f) > 3.66f;
        g.setColor(Theme.rgb(32, 24, 22));
        if (blink) {
            g.setStroke(Theme.STROKE_1_8);
            g.drawLine(-8, -51, -3, -51);
            g.drawLine(3, -51, 8, -51);
        } else {
            g.fillOval(-8, -54, 4, 5);
            g.fillOval(4, -54, 4, 5);
        }
        g.setStroke(Theme.STROKE_1_8);
        g.drawArc(-6, -48, 12, 7, 195, 150);
        g.setTransform(manAt);

        drawMiniDog(g, focusHouse ? 38 : 74, 72, timeSec);
    }

    private void drawMiniDog(Graphics2D g, int x, int y, float timeSec) {
        AffineTransform at = g.getTransform();
        float bounce = (float) Math.abs(Math.sin(timeSec * 4.5)) * 7f;
        g.translate(x, y - bounce);

        g.setColor(Theme.rgba(0, 0, 0, 62));
        g.fillOval(-24, Math.round(18 + bounce), 48, 8);

        double tailWag = Math.sin(timeSec * 14.0) * 0.55;
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.rgb(216, 154, 62));
        g.drawLine(-20, -4,
                Math.round(-20 - (float) Math.sin(tailWag) * 16f),
                Math.round(-8 - (float) Math.cos(tailWag) * 16f));

        float legSwing = (float) Math.sin(timeSec * 9.0) * 4f;
        g.setColor(Theme.rgb(218, 158, 66));
        g.fillRoundRect(Math.round(-16 - legSwing), 6, 7, 16, 4, 4);
        g.fillRoundRect(Math.round(8 + legSwing), 6, 7, 16, 4, 4);

        g.setColor(Theme.rgb(238, 180, 82));
        g.fillRoundRect(-22, -10, 42, 22, 16, 16);
        g.setColor(Theme.CORAL);
        g.fillRect(10, -8, 6, 16);
        g.setColor(Theme.rgb(245, 192, 96));
        g.fillOval(12, -26, 24, 24);
        g.setColor(Theme.rgb(188, 126, 40));
        g.fillOval(14, -22, 9, 17);
        g.setColor(Theme.rgb(28, 20, 16));
        g.fillOval(26, -18, 4, 4);
        g.fillOval(33, -15, 5, 4);

        float ballY = 12 - (float) Math.abs(Math.sin(timeSec * 4.8 + 0.5)) * 22f;
        SpaceModels.drawSphere(g, 52, Math.round(ballY), 7, Theme.rgb(255, 150, 140), Theme.rgb(172, 42, 36));
        g.setTransform(at);
    }

    private void drawDogScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(46, 122, 74), 0, h * 0.5f, Theme.rgb(16, 48, 28)));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setColor(Theme.rgba(255, 244, 180, 68));
        for (int i = 0; i < 14; i++) {
            float[] m = motes[i];
            float mx = (m[0] - 0.5f) * 860f + (float) Math.sin(timeSec * 1.1 + m[3]) * 24f;
            float my = (m[1] - 0.5f) * 420f + (float) Math.cos(timeSec * 0.9 + m[3]) * 18f;
            g.fillOval(Math.round(mx), Math.round(my), 7, 7);
        }

        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = -10; i <= 10; i++) {
            float sw = (float) Math.sin(timeSec * 2.1 + i * 0.7) * 8f;
            g.setColor(i % 2 == 0 ? Theme.rgba(76, 178, 96, 115) : Theme.rgba(42, 128, 62, 120));
            g.drawLine(i * 48, 175, Math.round(i * 48 + sw), 115);
        }

        AffineTransform at = g.getTransform();
        float hop = (float) Math.abs(Math.sin(timeSec * 4.0)) * 18f;
        float breath = (float) Math.sin(timeSec * 3.4) * 3f;
        g.translate(-22, 14 - hop);

        g.setColor(new Color(0, 0, 0, Math.round(92 - hop * 2)));
        g.fillOval(-110, Math.round(88 + hop), 224, 24);

        // Expressive wagging tail
        AffineTransform tailAt = g.getTransform();
        g.translate(-86, -12);
        g.rotate(-0.65 + Math.sin(timeSec * 13.5) * 0.58);
        g.setPaint(new GradientPaint(0, 0, Theme.rgb(216, 150, 56), -48, -68, Theme.rgb(252, 204, 108)));
        g.setStroke(new BasicStroke(24f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Float(0, 0, -34, -36, -12, -84));
        g.setTransform(tailAt);

        float step = (float) Math.sin(timeSec * 8.0) * 10f;
        g.setColor(Theme.rgb(196, 134, 46));
        g.fillRoundRect(Math.round(-70 - step), 22, 24, 68, 14, 14);
        g.fillRoundRect(Math.round(32 + step), 22, 24, 68, 14, 14);

        g.setPaint(new GradientPaint(-95, -50, Theme.rgb(250, 198, 98), 75, 45, Theme.rgb(210, 146, 52)));
        g.fillRoundRect(-98, Math.round(-44 - breath * 0.5f), 174, Math.round(84 + breath), 54, 54);

        g.setColor(Theme.rgb(236, 178, 78));
        g.fillRoundRect(Math.round(-56 + step), 28, 25, 68, 14, 14);
        g.fillRoundRect(Math.round(18 - step), 28, 25, 68, 14, 14);
        g.setColor(Theme.rgb(252, 224, 172));
        g.fillOval(Math.round(-60 + step), 86, 32, 14);
        g.fillOval(Math.round(14 - step), 86, 32, 14);

        g.setColor(Theme.CORAL);
        g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(22, -46, 62, 62, 200, 110);
        float tagSwing = (float) Math.sin(timeSec * 6.0) * 5f;
        SpaceModels.drawSphere(g, Math.round(58 + tagSwing), 22, 10, Theme.GOLD, Theme.rgb(184, 128, 28));

        g.translate(0, (float) Math.sin(timeSec * 4.0 + 0.5) * 4f);
        g.setPaint(new GradientPaint(36, -108, Theme.rgb(255, 214, 120), 120, -18, Theme.rgb(224, 162, 64)));
        g.fillOval(28, -106, 98, 92);
        g.setColor(Theme.rgb(252, 218, 152));
        g.fillOval(82, -68, 56, 40);
        g.setColor(Theme.rgb(26, 18, 16));
        g.fillOval(122, -62, 18, 14);
        g.setColor(Theme.rgba(255, 255, 255, 165));
        g.fillOval(127, -59, 6, 4);

        float pant = 4f + (float) Math.abs(Math.sin(timeSec * 7.5)) * 7f;
        g.setColor(Theme.rgb(255, 116, 134));
        g.fillRoundRect(102, -38, 16, Math.round(14 + pant), 10, 10);

        AffineTransform earAt = g.getTransform();
        g.translate(54, -84);
        g.rotate(Math.sin(timeSec * 4.0) * 0.14);
        g.setColor(Theme.rgb(176, 112, 32));
        g.fillOval(-18, -6, 36, 68);
        g.setTransform(earAt);

        boolean blink = (timeSec % 3.2f) > 3.06f;
        g.setColor(Theme.rgb(26, 18, 14));
        if (blink) {
            g.setStroke(Theme.STROKE_3);
            g.drawLine(82, -68, 96, -68);
        } else {
            g.fillOval(82, -76, 14, 15);
            g.setColor(Color.WHITE);
            g.fillOval(85, -73, 5, 5);
        }
        g.setTransform(at);

        float ballY = 82 - (float) Math.abs(Math.sin(timeSec * 4.6f + 0.6f)) * 68f;
        g.setColor(new Color(0, 0, 0, Math.round(80 - (82 - ballY) * 0.7f)));
        g.fillOval(150, 102, 52, 14);
        SpaceModels.drawSphere(g, 176, Math.round(ballY), 26, Theme.rgb(255, 158, 168), Theme.rgb(166, 28, 44));
    }

    private void drawMouseScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(22, 66, 42), 0, h * 0.5f, Theme.rgb(12, 30, 19)));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setStroke(new BasicStroke(14f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.rgba(44, 126, 66, 92));
        for (int i = -6; i <= 6; i++) {
            int sw = Math.round((float) Math.sin(timeSec * 1.4 + i) * 14f);
            g.drawLine(i * 110, 230, i * 110 + sw, -180);
        }

        float mx = (float) Math.sin(timeSec * 1.25) * 48f;
        float breath = (float) Math.sin(timeSec * 6.5) * 3f;
        g.translate(mx, 22);

        g.setColor(Theme.rgba(0, 0, 0, 75));
        g.fillOval(-88, 52, 176, 18);

        float tw = (float) Math.sin(timeSec * 4.2) * 26f;
        g.setColor(Theme.rgb(224, 172, 182));
        g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new CubicCurve2D.Float(-68, 22, -135, 36, -155, -35 + tw, -205, -24 - tw * 0.5f));

        float paw = (float) Math.sin(timeSec * 7.5) * 6f;
        g.setColor(Theme.rgb(235, 180, 190));
        g.fillOval(Math.round(-44 + paw), 42, 26, 12);
        g.fillOval(Math.round(22 - paw), 42, 26, 12);

        g.setPaint(new GradientPaint(-70, -40, Theme.rgb(214, 224, 238), 70, 50, Theme.rgb(118, 130, 148)));
        g.fillOval(-78, Math.round(-36 - breath * 0.5f), 156, Math.round(92 + breath));

        g.setColor(Theme.rgb(176, 188, 206));
        g.fillOval(6, -68, 48, 48);
        g.fillOval(28, -62, 48, 48);
        g.setColor(Theme.rgb(238, 188, 198));
        g.fillOval(16, -58, 28, 28);
        g.fillOval(38, -52, 28, 28);

        boolean blink = (timeSec % 2.8f) > 2.68f;
        g.setColor(Theme.rgb(20, 18, 22));
        if (blink) {
            g.setStroke(Theme.STROKE_2_6);
            g.drawLine(50, -8, 62, -8);
        } else {
            g.fillOval(50, -16, 13, 13);
            g.setColor(Color.WHITE);
            g.fillOval(53, -13, 5, 5);
        }

        float sniff = (float) Math.sin(timeSec * 14.0) * 2.5f;
        g.setColor(Theme.rgb(255, 142, 166));
        g.fillOval(74, Math.round(-2 + sniff), 18, 16);
        g.setColor(Theme.rgba(235, 242, 255, 190));
        g.setStroke(Theme.STROKE_1_8);
        for (int i = -1; i <= 1; i++) {
            float wt = (float) Math.sin(timeSec * 12.0 + i) * 5f;
            g.drawLine(80, Math.round(6 + sniff), 130, Math.round(4 + i * 16 + wt));
        }
    }

    private void drawAntsScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(18, 64, 34), 0, h * 0.5f, Theme.rgb(62, 40, 22)));
        g.fillRect(-w, -h, w * 2, h * 2);

        for (int i = -7; i <= 7; i++) {
            float sway = (float) Math.sin(timeSec * 1.65 + i * 0.9) * 16f;
            g.setStroke(new BasicStroke(24f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(i % 2 == 0 ? Theme.rgba(92, 212, 112, 128) : Theme.rgba(46, 142, 66, 138));
            g.draw(new QuadCurve2D.Float(i * 80, 255, i * 80 + sway * 0.4f, 40, i * 80 + sway, -230));
            if (i % 3 == 0) {
                float dx = i * 80 + sway * 0.65f;
                SpaceModels.drawSphere(g, Math.round(dx + 8), -75, 7, Color.WHITE, Theme.rgba(92, 225, 255, 180));
            }
        }

        g.setPaint(new GradientPaint(0, 68, Theme.rgb(92, 60, 36), 0, 280, Theme.rgb(42, 26, 14)));
        g.fillRect(-w, 68, w * 2, 280);

        // Buzzing housefly
        float fx = (float) Math.sin(timeSec * 2.2) * 210f;
        float fy = -115f + (float) Math.sin(timeSec * 4.4) * 34f;
        float wingBuzz = (float) Math.sin(timeSec * 52.0) * 10.0f;
        g.setColor(Theme.rgba(220, 240, 255, 155));
        g.fillOval(Math.round(fx - 12), Math.round(fy - 14 + wingBuzz * 0.3f), 18, 10);
        g.fillOval(Math.round(fx - 6), Math.round(fy - 14 - wingBuzz * 0.3f), 18, 10);
        SpaceModels.drawSphere(g, Math.round(fx), Math.round(fy), 8, Theme.rgb(110, 126, 142), Theme.rgb(24, 28, 36));
        g.setColor(Theme.rgb(220, 68, 62));
        g.fillOval(Math.round(fx + 5), Math.round(fy - 4), 5, 5);

        for (int idx = 0; idx < ants.length; idx++) {
            float[] a = ants[idx];
            float px = (((a[0] + timeSec * a[2] * a[1]) % 1f) + 1f) % 1f;
            int ax = Math.round((px - 0.5f) * 820f);
            int ay = Math.round((a[3] - 0.44f) * 300f);
            drawDetailedAnt(g, ax, ay, a[1] > 0 ? 1 : -1, idx, a[4] > 0.5f, 1.0f, timeSec);
        }
    }

    public static void drawDetailedAnt(Graphics2D g, int ax, int ay, int dir, int phaseIdx,
                                       boolean carryCargo, float scale, float timeSec) {
        AffineTransform at = g.getTransform();
        g.translate(ax, ay);
        g.scale(dir * scale, scale);

        // 6 Articulated legs (alternating tripod gait)
        float stride = timeSec * 16.0f + phaseIdx * 1.9f;
        int[] legRoots = {-8, -1, 7};
        g.setStroke(Theme.STROKE_2_6);
        for (int side = -1; side <= 1; side += 2) {
            g.setColor(side < 0 ? Theme.rgb(72, 28, 12) : Theme.rgb(128, 52, 24));
            for (int l = 0; l < 3; l++) {
                float swing = (float) Math.sin(stride + (l % 2 == 0 ? 0 : Math.PI) + (side > 0 ? Math.PI : 0)) * 5.5f;
                int rx = legRoots[l];
                int kneeX = rx + (l - 1) * 6 + Math.round(swing * 0.5f);
                int kneeY = side < 0 ? -12 : -5;
                int footX = rx + (l - 1) * 11 + Math.round(swing);
                int footY = side < 0 ? 13 : 17;
                g.drawLine(rx, 0, kneeX, kneeY);
                g.drawLine(kneeX, kneeY, footX, footY);
            }
        }

        // Bobbing curved antennae
        float antBob = (float) Math.sin(timeSec * 8.0 + phaseIdx) * 4f;
        g.setColor(Theme.rgb(92, 34, 14));
        g.setStroke(Theme.STROKE_2);
        g.draw(new QuadCurve2D.Float(22, -4, 32, -16 + antBob, 40, -10 + antBob));
        g.draw(new QuadCurve2D.Float(22, -1, 34, -8 - antBob * 0.5f, 41, 2 - antBob * 0.4f));

        SpaceModels.drawSphere(g, -18, 0, 12, Theme.rgb(242, 134, 88), Theme.rgb(84, 30, 12));
        g.setColor(Theme.rgba(255, 198, 152, 95));
        g.drawArc(-26, -8, 16, 16, 120, 110);
        SpaceModels.drawSphere(g, 0, 0, 8, Theme.rgb(218, 108, 64), Theme.rgb(70, 24, 10));
        SpaceModels.drawSphere(g, 16, -1, 9, Theme.rgb(242, 136, 90), Theme.rgb(82, 28, 12));
        g.setColor(Color.BLACK);
        g.fillOval(18, -5, 4, 4);

        if (carryCargo) {
            if (phaseIdx % 2 == 0) {
                SpaceModels.drawSphere(g, 28, -9, 7, Theme.rgb(255, 238, 158), Theme.rgb(204, 146, 42));
            } else {
                g.setColor(Theme.rgb(102, 218, 106));
                g.fillOval(22, -18, 18, 11);
            }
        }
        g.setTransform(at);
    }

    private void drawSkinHairScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(238, 192, 156), 0, h * 0.08f, Theme.rgb(196, 118, 96)));
        g.fillRect(-w, -h, w * 2, (int) (h * 0.72));

        g.setPaint(new GradientPaint(0, h * 0.05f, Theme.rgb(158, 62, 68), 0, h * 0.5f, Theme.rgb(82, 14, 26)));
        g.fillRect(-w, (int) (h * 0.05), w * 2, h);

        g.setColor(Theme.rgba(255, 224, 198, 38));
        for (int i = -5; i <= 5; i++) {
            float cy = -55 + (i % 3) * 38 + (float) Math.sin(timeSec * 1.4 + i) * 4f;
            g.fillOval(i * 92, Math.round(cy), 56, 36);
        }

        // Pulsing crimson capillary below hair root
        float pulse = 4f * (float) Math.sin(timeSec * 3.8);
        int capY = 92;
        int capH = Math.round(68 + pulse);
        g.setPaint(new GradientPaint(0, capY - capH / 2f, Theme.rgb(64, 6, 18), 0, capY, Theme.rgb(188, 28, 54), true));
        g.fillRoundRect(-w, capY - capH / 2, w * 2, capH, 30, 30);
        g.setColor(Theme.rgba(255, 130, 140, 95));
        g.setStroke(Theme.STROKE_3);
        g.drawLine(-w, capY - capH / 2, w, capY - capH / 2);
        g.drawLine(-w, capY + capH / 2, w, capY + capH / 2);

        for (float[] c : capCells) {
            float cx = (((c[0] + timeSec * 0.24f) % 1.2f) - 0.1f) * w * 1.15f - w * 0.57f;
            int cr = Math.round(c[2] + pulse * 0.2f);
            SpaceModels.drawSphere(g, Math.round(cx), Math.round(capY + c[1]), cr,
                    Theme.rgb(255, 148, 160), Theme.rgb(128, 12, 32));
        }

        g.setColor(Theme.rgba(126, 62, 54, 180));
        g.fillOval(-56, -42, 112, 108);
        g.setColor(Theme.rgb(52, 32, 22));
        g.setStroke(new BasicStroke(42f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Float(0, 32, 18, -90, -110, -250));
        g.setColor(Theme.rgba(138, 92, 62, 125));
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Float(-8, 22, 8, -94, -122, -250));

        g.setFont(Theme.FONT_MONO_SM);
        g.setColor(Theme.rgba(255, 220, 225, 210));
        Theme.drawCentered(g, "Zoom IN to enter your bloodstream ↓", 0, capY + capH / 2 + 24);
    }

    private void drawVeinScene(Graphics2D g, int w, int h, float timeSec) {
        float pulse = (float) Math.sin(timeSec * 3.8) * 14f;
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(42, 3, 12), 0, 0f, Theme.rgb(172, 22, 52), true));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setStroke(Theme.STROKE_3);
        for (int i = 0; i < 6; i++) {
            float t = (i / 6f + timeSec * 0.16f) % 1f;
            float rx = (1f - t) * (w * 0.85f) + 60f;
            float ry = (1f - t) * (h * 0.62f) + 40f + pulse;
            g.setColor(new Color(255, 110, 125, Math.round(t * 72)));
            g.draw(new Ellipse2D.Float(-rx, -ry, rx * 2, ry * 2));
        }

        g.setStroke(Theme.STROKE_2);
        g.setColor(Theme.rgba(255, 180, 190, 48));
        for (int i = 0; i < 16; i++) {
            float px = (((i * 0.08f + timeSec * 0.45f) % 1.2f) - 0.1f) * w - w * 0.5f;
            float py = ((i % 7) - 3) * 58f + (float) Math.sin(timeSec * 2 + i) * 10f;
            g.drawLine(Math.round(px), Math.round(py), Math.round(px + 42), Math.round(py));
        }

        for (float[] c : rbc) {
            float px = (((c[0] + timeSec * c[2]) % 1.25f) - 0.12f);
            int x = Math.round((px - 0.5f) * (w + 180));
            int y = Math.round((c[1] - 0.5f) * 360f + (float) Math.sin(timeSec * 2.2 + c[4]) * 14f);
            int r = Math.round(c[3]);
            AffineTransform at = g.getTransform();
            g.translate(x, y);
            g.rotate(timeSec * 0.7 + c[4]);
            g.scale(1.0, 0.72f + 0.24f * (float) Math.abs(Math.sin(timeSec * 1.1 + c[4])));
            SpaceModels.drawSphere(g, 0, 0, r, Theme.rgb(255, 138, 152), Theme.rgb(96, 8, 26));
            g.setColor(Theme.rgba(64, 4, 18, 148));
            g.fillOval(-r / 2, -r / 3, r, r * 2 / 3);
            g.setColor(Theme.rgba(255, 210, 220, 72));
            g.drawOval(-r + 4, -r + 4, r * 2 - 8, r * 2 - 8);
            g.setTransform(at);
        }
    }

    private void drawDnaScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new RadialGradientPaint(0, 0, 380,
                new float[]{0f, 1f}, new Color[]{Theme.rgb(14, 46, 54), Theme.rgb(5, 10, 24)}));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setColor(Theme.rgba(82, 240, 184, 75));
        for (int i = 0; i < 16; i++) {
            float[] m = motes[i];
            float mx = (m[0] - 0.5f) * 680f;
            float my = (((m[1] - timeSec * m[2]) % 1f) + 1f) % 1f * 480f - 240f;
            g.fillOval(Math.round(mx), Math.round(my), 5, 5);
        }

        g.setStroke(Theme.STROKE_4);
        for (int i = -10; i <= 10; i++) {
            int y = i * 22;
            double ang = i * 0.48 + timeSec * 2.1;
            int x1 = (int) (Math.sin(ang) * 124);
            int x2 = -x1;
            float depth = (float) Math.cos(ang);
            g.setColor(i % 2 == 0 ? Theme.rgba(255, 207, 110, 185) : Theme.rgba(182, 138, 255, 175));
            g.drawLine(x1, y, x2, y);

            int r1 = Math.round(11 + depth * 3.5f);
            int r2 = Math.round(11 - depth * 3.5f);
            if (depth >= 0) {
                SpaceModels.drawSphere(g, x2, y, r2, Theme.CYAN, Theme.rgb(22, 82, 138));
                SpaceModels.drawSphere(g, x1, y, r1, Theme.EMER, Theme.rgb(18, 128, 98));
            } else {
                SpaceModels.drawSphere(g, x1, y, r1, Theme.EMER, Theme.rgb(18, 128, 98));
                SpaceModels.drawSphere(g, x2, y, r2, Theme.CYAN, Theme.rgb(22, 82, 138));
            }
        }
    }

    private void drawWaterScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new RadialGradientPaint(0, 0, 380,
                new float[]{0f, 1f}, new Color[]{Theme.rgb(14, 42, 74), Theme.rgb(4, 10, 24)}));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setColor(Theme.rgba(92, 225, 255, 42));
        for (int i = 0; i < 4; i++) {
            float bx = (i % 2 == 0 ? -1 : 1) * (200 + i * 38) + (float) Math.sin(timeSec + i) * 20f;
            float by = (i < 2 ? -1 : 1) * (105 + i * 18) + (float) Math.cos(timeSec * 0.8 + i) * 16f;
            g.fillOval(Math.round(bx - 16), Math.round(by - 16), 32, 32);
            g.fillOval(Math.round(bx - 30), Math.round(by - 32), 20, 20);
            g.fillOval(Math.round(bx + 10), Math.round(by - 32), 20, 20);
        }

        float vib = (float) Math.sin(timeSec * 4.5) * 6f;
        g.translate(0, (float) Math.sin(timeSec * 1.8) * 10f);

        g.setPaint(new RadialGradientPaint(0, -10, 220,
                new float[]{0f, 0.7f, 1f},
                new Color[]{Theme.rgba(92, 225, 255, 55), Theme.rgba(92, 225, 255, 16), Theme.rgba(92, 225, 255, 0)}));
        g.fillOval(-220, -230, 440, 440);

        g.setStroke(new BasicStroke(20f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.rgba(230, 245, 255, 175));
        g.drawLine(0, 24, Math.round(-108 - vib), Math.round(-72 + vib * 0.4f));
        g.drawLine(0, 24, Math.round(108 + vib), Math.round(-72 + vib * 0.4f));

        SpaceModels.drawSphere(g, 0, 24, 72, Theme.rgb(255, 128, 140), Theme.rgb(116, 16, 36));
        SpaceModels.drawSphere(g, Math.round(-108 - vib), Math.round(-72 + vib * 0.4f), 46, Theme.rgb(172, 244, 255), Theme.rgb(20, 96, 134));
        SpaceModels.drawSphere(g, Math.round(108 + vib), Math.round(-72 + vib * 0.4f), 46, Theme.rgb(172, 244, 255), Theme.rgb(20, 96, 134));
    }

    private void drawAtomScene(Graphics2D g, int w, int h, float timeSec) {
        float pulse = 18f * (float) Math.sin(timeSec * 3.0);
        g.setPaint(new RadialGradientPaint(0, 0, 210 + pulse,
                new float[]{0f, 0.4f, 1f},
                new Color[]{Theme.rgba(182, 138, 255, 95), Theme.rgba(92, 225, 255, 28), Theme.rgba(0, 0, 0, 0)}));
        g.fillOval(-240, -240, 480, 480);

        for (int i = 0; i < 3; i++) {
            AffineTransform at = g.getTransform();
            g.rotate(i * Math.PI / 3.0 + timeSec * 0.48);
            g.setColor(Theme.rgba(182, 138, 255, 145));
            g.setStroke(Theme.STROKE_3);
            g.drawOval(-182, -62, 364, 124);

            double ang = timeSec * (2.9 + i * 0.42) + i * 2.1;
            for (int t = 1; t <= 8; t++) {
                double ta = ang - t * 0.12;
                int tx = (int) (Math.cos(ta) * 182);
                int ty = (int) (Math.sin(ta) * 62);
                int tr = Math.max(2, 10 - t);
                g.setColor(new Color(92, 225, 255, 160 - t * 18));
                g.fillOval(tx - tr, ty - tr, tr * 2, tr * 2);
            }
            SpaceModels.drawSphere(g, (int) (Math.cos(ang) * 182), (int) (Math.sin(ang) * 62), 11, Color.WHITE, Theme.CYAN);
            g.setTransform(at);
        }
        SpaceModels.drawSphere(g, 0, 0, 32, Theme.rgb(255, 245, 212), Theme.CORAL);
    }

    private void drawPlaneScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(12, 34, 72), 0, h * 0.5f, Theme.rgb(64, 132, 188)));
        g.fillRect(-w, -h, w * 2, h * 2);

        for (int c = 0; c < 6; c++) {
            float cx = (((c * 240f - timeSec * (95f + c * 14f)) % 1200f) + 1200f) % 1200f - 600f;
            float cy = 90 + (c % 3) * 48;
            g.setColor(new Color(242, 248, 255, 58 + (c % 2) * 26));
            g.fillOval(Math.round(cx), Math.round(cy), 160, 48);
            g.fillOval(Math.round(cx + 38), Math.round(cy - 24), 120, 56);
        }

        g.setStroke(Theme.STROKE_2);
        g.setColor(Theme.rgba(255, 255, 255, 38));
        for (int i = 0; i < 8; i++) {
            float sx = (((i * 190f - timeSec * 360f) % 1100f) + 1100f) % 1100f - 550f;
            float sy = -180 + i * 44;
            g.drawLine(Math.round(sx), Math.round(sy), Math.round(sx + 92), Math.round(sy));
        }

        AffineTransform at = g.getTransform();
        g.translate(0, (float) Math.sin(timeSec * 2.2) * 8f);
        g.rotate(-0.10);

        g.setPaint(new GradientPaint(-42, 42, Theme.rgba(255, 255, 255, 165), -340, 42, Theme.rgba(255, 255, 255, 0)));
        g.setStroke(new BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(-42, -52, -340, -52);
        g.drawLine(-42, 52, -340, 52);

        g.setPaint(new GradientPaint(0, -130, Theme.rgb(148, 224, 255), 0, 130, Theme.rgb(46, 130, 188)));
        g.fillPolygon(new int[]{-10, -82, -36, 54}, new int[]{-10, -138, -138, -10}, 4);
        g.fillPolygon(new int[]{-10, -82, -36, 54}, new int[]{10, 138, 138, 10}, 4);
        g.fillPolygon(new int[]{-132, -182, -158, -104}, new int[]{0, -64, -64, 0}, 4);
        g.fillPolygon(new int[]{-132, -182, -158, -104}, new int[]{0, 64, 64, 0}, 4);

        g.setColor(Theme.rgb(88, 102, 128));
        g.fillRoundRect(-12, -62, 48, 20, 10, 10);
        g.fillRoundRect(-12, 42, 48, 20, 10, 10);

        g.setPaint(new GradientPaint(0, -28, Color.WHITE, 0, 28, Theme.rgb(188, 208, 232)));
        g.fillOval(-186, -28, 372, 56);
        g.setColor(Theme.rgb(32, 62, 98));
        g.fillArc(124, -18, 48, 34, 15, 110);
        g.setColor(Theme.rgba(255, 228, 148, 210));
        for (int wx = -110; wx <= 96; wx += 18) g.fillOval(wx, -6, 7, 10);

        boolean strobe = (timeSec % 1.0f) < 0.14f;
        g.setColor(strobe ? Color.WHITE : Theme.CORAL);
        g.fillOval(-76, -138, 10, 10);
        g.setColor(strobe ? Color.WHITE : Theme.EMER);
        g.fillOval(-76, 128, 10, 10);
        g.setTransform(at);
    }

    private void drawEverestScene(Graphics2D g, int w, int h, float timeSec) {
        g.setPaint(new GradientPaint(0, -h * 0.5f, Theme.rgb(9, 20, 48), 0, h * 0.5f, Theme.rgb(54, 104, 152)));
        g.fillRect(-w, -h, w * 2, h * 2);

        g.setPaint(new RadialGradientPaint(140, -140, 220,
                new float[]{0f, 0.35f, 1f},
                new Color[]{Theme.rgba(255, 240, 190, 130), Theme.rgba(255, 192, 110, 42), Theme.rgba(255, 192, 110, 0)}));
        g.fillOval(-80, -360, 440, 440);

        g.setColor(Theme.rgb(42, 64, 96));
        g.fillPolygon(new int[]{-520, -240, 40}, new int[]{210, -76, 210}, 3);
        g.fillPolygon(new int[]{80, 320, 560}, new int[]{210, -58, 210}, 3);

        g.setColor(Theme.rgb(46, 68, 98));
        g.fillPolygon(new int[]{-380, -16, 40}, new int[]{210, -160, 210}, 3);
        g.setColor(Theme.rgb(74, 104, 142));
        g.fillPolygon(new int[]{-16, 380, 40}, new int[]{-160, 210, 210}, 3);
        g.setColor(Theme.rgb(236, 246, 255));
        g.fillPolygon(new int[]{-16, 134, 42, -8, -118}, new int[]{-160, -20, 10, -38, -12}, 5);

        for (int p = 0; p < 7; p++) {
            float t = (timeSec * 0.55f + p * 0.14f) % 1f;
            float px = -12 + t * 195f;
            float py = -158 + (float) Math.sin(t * 4.5 + p) * 14f - t * 18f;
            float pr = 8 + t * 28;
            g.setColor(new Color(240, 248, 255, Math.round((1f - t) * 125)));
            g.fillOval(Math.round(px - pr), Math.round(py - pr * 0.5f), Math.round(pr * 2), Math.round(pr));
        }

        g.setColor(Theme.rgba(232, 244, 255, 72));
        for (int c = -2; c <= 2; c++) {
            float cx = (((c * 240f + timeSec * 18f) % 1050f) + 1050f) % 1050f - 525f;
            g.fillOval(Math.round(cx), 146 + Math.abs(c) * 8, 210, 42);
        }

        g.setColor(Theme.CYAN);
        g.fillRect(210, 174, 6, 36);
        g.setFont(Theme.FONT_MONO_SM);
        g.setColor(Theme.GOLD);
        g.drawString("Burj Khalifa (828 m)", 152, 226);
    }

    private void drawSatellitesScene(Graphics2D g, float timeSec) {
        g.setPaint(new RadialGradientPaint(0, 620, 630,
                new float[]{0.86f, 0.94f, 1f},
                new Color[]{Theme.rgba(92, 225, 255, 0), Theme.rgba(92, 225, 255, 118), Theme.rgba(92, 225, 255, 0)}));
        g.fillOval(-630, -10, 1260, 1260);
        SpaceModels.drawEarth(g, 0, 625, 575, timeSec, 0.35f);

        float issY = -58 + (float) Math.sin(timeSec * 1.4) * 8f;
        SpaceModels.drawIss(g, -110, Math.round(issY), 1.05f, timeSec);
        g.setFont(Theme.FONT_MONO_SM);
        g.setColor(Theme.CYAN);
        Theme.drawCentered(g, "ISS (~400 km)", -110, Math.round(issY + 62));

        float hubY = -108 + (float) Math.cos(timeSec * 1.2) * 9f;
        SpaceModels.drawHubble(g, 138, Math.round(hubY), 0.95f, timeSec);
        g.setColor(Theme.GOLD);
        Theme.drawCentered(g, "Hubble (~550 km)", 138, Math.round(hubY + 58));
    }

    private void drawEarthMoonScene(Graphics2D g, float timeSec) {
        SpaceModels.drawEarth(g, -120, 0, 62, timeSec, 1.0f);
        g.setColor(Theme.rgba(207, 217, 232, 92));
        g.setStroke(Theme.STROKE_ORBIT);
        g.drawOval(-350, -230, 460, 460);

        double ma = timeSec * 0.52;
        SpaceModels.drawMoon(g, (int) (-120 + Math.cos(ma) * 230), (int) (Math.sin(ma) * 230), 20);
    }

    private void drawSunScene(Graphics2D g, float timeSec) {
        SpaceModels.drawSun(g, 0, 0, 155, timeSec);
        g.setColor(Theme.CYAN);
        g.fillOval(215, -3, 6, 6);
        g.setFont(Theme.FONT_MONO_SM);
        g.drawString("<- Earth to scale (1/109 Sun)", 228, 4);
    }
}
