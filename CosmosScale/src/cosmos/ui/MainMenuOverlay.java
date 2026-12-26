package cosmos.ui;

import cosmos.ui.HitTargets.HitRect;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.util.List;

/**
 * Passionate, living Main Menu featuring layered cosmic nebulae, a drifting
 * shooting star, a mini orbiting solar system with flaring Sun & Voyager 1,
 * refined glowing typography, and tactile interactive buttons.
 */
public final class MainMenuOverlay {
    private MainMenuOverlay() {}

    public interface MenuActions {
        void onStartDive();
        void onStartOrrery();
        void onToggleAudio();
    }

    public static void render(Graphics2D g, int w, int h, AssetLibrary assets,
                              float timeSec, boolean audioOn, String hoveredUiTag,
                              List<HitRect> uiHits, MenuActions actions) {
        int cx = w / 2;
        int cy = h / 2;

        // 1. Deep animated nebula washes (electric cyan, warm amber, twilight violet)
        float breath = (float) Math.sin(timeSec * 0.55) * 28f;
        paintNebula(g, cx - 260, cy - 120, Math.round(360 + breath),
                Theme.rgba(42, 138, 224, 58), Theme.rgba(18, 52, 118, 18));
        paintNebula(g, cx + 290, cy + 90, Math.round(340 - breath),
                Theme.rgba(224, 142, 58, 46), Theme.rgba(118, 48, 22, 12));
        paintNebula(g, cx + 20, cy - 220, 290,
                Theme.rgba(146, 92, 232, 42), Theme.rgba(56, 26, 112, 10));

        // 2. Occasional diagonal shooting star
        float st = (timeSec * 0.28f) % 1f;
        if (st < 0.28f) {
            float k = st / 0.28f;
            int sx = Math.round(w * 0.14f + k * w * 0.42f);
            int sy = Math.round(h * 0.08f + k * h * 0.28f);
            g.setPaint(new GradientPaint(sx, sy, Theme.rgba(255, 255, 255, 220),
                    sx - 110, sy - 74, Theme.rgba(92, 225, 255, 0)));
            g.setStroke(Theme.STROKE_2_6);
            g.drawLine(sx, sy, sx - 110, sy - 74);
            SpaceModels.drawSphere(g, sx, sy, 3, Color.WHITE, Theme.CYAN);
        }

        // 3. Living miniature Solar System centerpiece rotating gently behind hero
        AffineTransform prevAt = g.getTransform();
        Graphics2D bg = g;
        bg.translate(cx, cy - 12);

        // Glowing subtle sun behind top-center halo
        SpaceModels.drawSun(bg, 0, -148, 30, timeSec);

        // Tilted cinematic orbital ellipses
        double[][] orbits = {
                {195, 118, 0.42, 0.0},
                {275, 165, -0.26, 1.9},
                {355, 212, 0.18, 3.6},
                {430, 248, -0.14, 5.1}
        };
        for (int i = 0; i < orbits.length; i++) {
            double rx = orbits[i][0];
            double ry = orbits[i][1];
            double spd = orbits[i][2];
            double ang = orbits[i][3] + timeSec * spd;

            bg.setColor(new Color(148, 206, 255, 44 - i * 6));
            bg.setStroke(Theme.STROKE_1);
            bg.draw(new Ellipse2D.Double(-rx, -ry, rx * 2, ry * 2));

            int px = (int) (Math.cos(ang) * rx);
            int py = (int) (Math.sin(ang) * ry);
            if (i == 0) {
                SpaceModels.drawEarth(bg, px, py, 16, timeSec, 1.3f);
                double ma = timeSec * 2.2;
                SpaceModels.drawMoon(bg, (int) (px + Math.cos(ma) * 26), (int) (py + Math.sin(ma) * 26), 4);
            } else if (i == 1) {
                SpaceModels.drawJupiter(bg, px, py, 20, timeSec);
            } else if (i == 2) {
                SpaceModels.drawSaturn(bg, px, py, 14);
            } else {
                SpaceModels.drawVoyager(bg, px, py, 0.72f, timeSec, true);
            }
        }
        g.setTransform(prevAt);

        // 4. Soft dark glass scrim so typography pops effortlessly
        g.setPaint(new RadialGradientPaint(cx, cy - 8, 300,
                new float[]{0f, 0.62f, 1f},
                new Color[]{Theme.rgba(5, 9, 22, 224), Theme.rgba(5, 9, 22, 165), Theme.rgba(5, 9, 22, 0)}));
        g.fillOval(cx - 300, cy - 308, 600, 600);

        // 5. Floating emblem
        if (assets.appIcon != null) {
            int bob = Math.round((float) Math.sin(timeSec * 2.2) * 5f);
            g.setPaint(new RadialGradientPaint(cx, cy - 118 + bob, 56,
                    new float[]{0f, 1f}, new Color[]{Theme.rgba(92, 225, 255, 85), Theme.rgba(92, 225, 255, 0)}));
            g.fillOval(cx - 56, cy - 174 + bob, 112, 112);
            g.drawImage(assets.appIcon, cx - 34, cy - 152 + bob, 68, 68, null);
        }

        // 6. Refined layered title lockup
        g.setFont(Theme.FONT_MENU_TITLE);
        // Subtle glow shadow
        g.setColor(Theme.rgba(92, 225, 255, 58));
        Theme.drawCentered(g, "COSMOS SCALE", cx, cy - 42);
        g.setColor(Theme.TEXT);
        Theme.drawCentered(g, "COSMOS SCALE", cx, cy - 44);

        // Thin decorative accent divider
        g.setPaint(new GradientPaint(cx - 140, cy - 22, Theme.rgba(92, 225, 255, 0),
                cx, cy - 22, Theme.rgba(255, 207, 110, 190)));
        g.setStroke(Theme.STROKE_1_2);
        g.drawLine(cx - 140, cy - 22, cx, cy - 22);
        g.setPaint(new GradientPaint(cx, cy - 22, Theme.rgba(255, 207, 110, 190),
                cx + 140, cy - 22, Theme.rgba(92, 225, 255, 0)));
        g.drawLine(cx, cy - 22, cx + 140, cy - 22);

        g.setFont(Theme.FONT_BODY);
        g.setColor(Theme.rgb(202, 222, 248));
        Theme.drawCentered(g, "Shrink to a single atom. Rise to the edge of the Solar System.", cx, cy - 2);

        // 7. Primary glowing buttons with hover lift
        boolean hDive = "menuDive".equals(hoveredUiTag);
        boolean hLive = "menuLive".equals(hoveredUiTag);
        Rectangle rDive = new Rectangle(cx - 202, cy + 28 - (hDive ? 2 : 0), 192, 52);
        Rectangle rLive = new Rectangle(cx + 10, cy + 28 - (hLive ? 2 : 0), 192, 52);

        if (hDive) {
            g.setPaint(new RadialGradientPaint(rDive.x + rDive.width / 2f, rDive.y + rDive.height / 2f, 110,
                    new float[]{0f, 1f}, new Color[]{Theme.rgba(92, 225, 255, 80), Theme.rgba(92, 225, 255, 0)}));
            g.fillOval(rDive.x - 20, rDive.y - 24, rDive.width + 40, rDive.height + 48);
        }
        Theme.drawGlass(g, rDive.x, rDive.y, rDive.width, rDive.height, 14,
                hDive ? Theme.rgba(62, 186, 232, 128) : Theme.rgba(36, 118, 168, 92),
                hDive ? Color.WHITE : Theme.CYAN);
        g.setFont(Theme.FONT_TAB);
        g.setColor(Color.WHITE);
        Theme.drawCentered(g, "Start Dive Zoom", rDive.x + rDive.width / 2, rDive.y + rDive.height / 2);
        uiHits.add(new HitRect(rDive, "menuDive", actions::onStartDive));

        if (hLive) {
            g.setPaint(new RadialGradientPaint(rLive.x + rLive.width / 2f, rLive.y + rLive.height / 2f, 110,
                    new float[]{0f, 1f}, new Color[]{Theme.rgba(255, 207, 110, 76), Theme.rgba(255, 207, 110, 0)}));
            g.fillOval(rLive.x - 20, rLive.y - 24, rLive.width + 40, rLive.height + 48);
        }
        Theme.drawGlass(g, rLive.x, rLive.y, rLive.width, rLive.height, 14,
                hLive ? Theme.rgba(214, 152, 58, 118) : Theme.rgba(148, 102, 36, 78),
                hLive ? Color.WHITE : Theme.GOLD);
        g.setFont(Theme.FONT_TAB);
        g.setColor(Color.WHITE);
        Theme.drawCentered(g, "Live Solar System", rLive.x + rLive.width / 2, rLive.y + rLive.height / 2);
        uiHits.add(new HitRect(rLive, "menuLive", actions::onStartOrrery));

        // 8. Audio toggle pill
        Rectangle rAud = new Rectangle(cx - 72, cy + 96, 144, 32);
        Theme.drawPill(g, rAud, audioOn ? "AUDIO: ON" : "AUDIO: OFF", audioOn, "menuAudio".equals(hoveredUiTag));
        uiHits.add(new HitRect(rAud, "menuAudio", actions::onToggleAudio));

        // 9. Crisp bottom status ribbon
        g.setFont(Theme.FONT_MONO_PLAIN);
        g.setColor(Theme.MUTED);
        Theme.drawCentered(g, "24 Interactive Scales  •  8 Planets & Voyager 1  •  Scroll or Drag to Explore",
                cx, h - 28);
    }

    private static void paintNebula(Graphics2D g, int cx, int cy, int r, Color inner, Color mid) {
        g.setPaint(new RadialGradientPaint(cx, cy, Math.max(20, r),
                new float[]{0f, 0.45f, 1f},
                new Color[]{inner, mid, Theme.rgba(0, 0, 0, 0)}));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
    }
}
