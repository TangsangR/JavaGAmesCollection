package cosmos.ui;

import cosmos.model.ScaleCatalog;
import cosmos.model.ScaleItem;
import cosmos.ui.HitTargets.HitRect;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Renders the clean glass HUD, smooth HTML-style interactive Scale Slider bar
 * (with draggable knob, landmark ticks, and < / > steppers), orrery speed bar,
 * live animated Inspector drawer, and cinematic transition banner.
 */
public final class HudOverlay {
    private static final Color TICK_MAJOR = Theme.rgba(200, 220, 245, 95);
    private static final Color TICK_MINOR = Theme.rgba(200, 220, 245, 48);
    private static final Color CHIP_BG = Theme.rgba(14, 22, 42, 232);
    private static final Color STATS_BG = Theme.rgba(255, 255, 255, 14);
    private static final Color FACT_TEXT = Theme.rgb(220, 232, 248);
    private static final Color INSPECTOR_BORDER = Theme.rgba(92, 225, 255, 96);
    private static final Set<String> LANDMARK_IDS = new HashSet<>(java.util.Arrays.asList(
            "atom", "dna", "vein", "ants", "spider", "fish", "dog", "snake",
            "yard", "house", "whale", "plane", "everest", "atmosphere", "earth", "sun"));

    // Human-ratio strings are constant per size; cache to avoid repeated formatting.
    private static final Map<Double, String> RATIO_CACHE = new HashMap<>(64);

    private HudOverlay() {}

    private static String ratioText(ScaleItem item) {
        String s = RATIO_CACHE.get(item.sizeMeters);
        if (s == null) {
            s = ScaleItem.humanRatioText(item.sizeMeters);
            RATIO_CACHE.put(item.sizeMeters, s);
        }
        return s;
    }

    public interface Actions {
        void onInspect(ScaleItem item);
        void onCloseInspector();
        void onSwitchMode(boolean toOrrery);
        void onOpenMenu();
        void onToggleAudio();
        void onToggleFps();
        void onStepLayer(int dir);
        void onSetSpeed(double speed);
        void onToggleOrbits();
    }

    /** Computes the slider track rectangle consistently for both rendering & drag hit-testing. */
    public static Rectangle getSliderTrack(int w, int h) {
        int barW = Math.min(820, Math.max(320, w - 180));
        int x = (w - barW) / 2;
        int y = h - 56;
        return new Rectangle(x, y, barW, 8);
    }

    public static void drawHUD(Graphics2D g, int w, int h, AssetLibrary assets,
                               boolean orreryMode, double logScale, ScaleItem cur, boolean audioOn,
                               boolean showFps, int fpsVal, double orrerySpeed, boolean showOrbits,
                               boolean draggingSlider, String hoveredUiTag,
                               List<HitRect> uiHits, Actions actions) {
        final ScaleItem display = (cur == null) ? ScaleCatalog.SOLAR_SYSTEM_INFO : cur;
        // Top-left Brand badge
        Theme.drawGlass(g, 16, 14, 192, 44, 14, Theme.GLASS, Theme.BORDER);
        if (assets.appIcon != null) g.drawImage(assets.appIcon, 26, 22, 28, 28, null);
        g.setFont(Theme.FONT_BRAND);
        g.setColor(Theme.CYAN);
        g.drawString("COSMOS SCALE", 64, 41);

        // Telemetry / Info card separated below brand
        Rectangle telRect = new Rectangle(16, 82, 192, 70);
        boolean telHov = "tel".equals(hoveredUiTag);
        Theme.drawGlass(g, telRect.x, telRect.y, telRect.width, telRect.height, 14, Theme.GLASS,
                telHov ? Theme.CYAN : Theme.BORDER);
        g.setFont(Theme.FONT_LABEL_BOLD);
        g.setColor(display.accent);
        g.drawString(display.name.toUpperCase(), telRect.x + 14, telRect.y + 22);
        g.setFont(Theme.FONT_MONO_LG);
        g.setColor(Theme.TEXT);
        g.drawString(display.displaySize, telRect.x + 14, telRect.y + 44);
        g.setFont(Theme.FONT_MONO_TINY);
        g.setColor(telHov ? Theme.CYAN : Theme.MUTED);
        g.drawString("Click for info ->", telRect.x + 14, telRect.y + 60);
        uiHits.add(new HitRect(telRect, "tel", () -> actions.onInspect(display)));

        // Top-center Mode Switcher
        int swW = 286, swX = w / 2 - swW / 2;
        Theme.drawGlass(g, swX, 14, swW, 44, 14, Theme.GLASS, Theme.BORDER);
        Rectangle rDive = new Rectangle(swX + 5, 19, 118, 34);
        Rectangle rLive = new Rectangle(swX + 127, 19, 154, 34);
        Theme.drawTab(g, rDive, "Dive Zoom", !orreryMode);
        Theme.drawTab(g, rLive, "Live Solar System", orreryMode);
        uiHits.add(new HitRect(rDive, "tabDive", () -> actions.onSwitchMode(false)));
        uiHits.add(new HitRect(rLive, "tabLive", () -> actions.onSwitchMode(true)));

        // Top-right Menu, Audio & FPS pills
        Rectangle rMenu  = new Rectangle(w - 252, 14, 66, 40);
        Rectangle rAudio = new Rectangle(w - 178, 14, 96, 40);
        Rectangle rFps   = new Rectangle(w - 74, 14, 58, 40);
        Theme.drawPill(g, rMenu, "MENU", false, "menu".equals(hoveredUiTag));
        Theme.drawPill(g, rAudio, audioOn ? "AUDIO ON" : "AUDIO OFF", audioOn, "audio".equals(hoveredUiTag));
        Theme.drawPill(g, rFps, "FPS", showFps, "fps".equals(hoveredUiTag));
        uiHits.add(new HitRect(rMenu, "menu", actions::onOpenMenu));
        uiHits.add(new HitRect(rAudio, "audio", actions::onToggleAudio));
        uiHits.add(new HitRect(rFps, "fps", actions::onToggleFps));

        if (!orreryMode) {
            drawScaleSliderBar(g, w, h, logScale, display, draggingSlider, hoveredUiTag, uiHits, actions);
        } else {
            drawOrreryControls(g, w, h, orrerySpeed, showOrbits, hoveredUiTag, uiHits, actions);
        }

        if (showFps) {
            g.setFont(Theme.FONT_MONO_MD);
            g.setColor(fpsVal >= 55 ? Theme.EMER : Theme.GOLD);
            g.drawString(fpsVal + " FPS", 18, h - 18);
        }
    }

    /** Sleek HTML-style continuous scale slider with landmark ticks & < / > steppers. */
    private static void drawScaleSliderBar(Graphics2D g, int w, int h, double logScale,
                                           ScaleItem cur, boolean draggingSlider,
                                           String hoveredUiTag, List<HitRect> uiHits, Actions actions) {
        Rectangle track = getSliderTrack(w, h);
        int glassX = track.x - 52;
        int glassW = track.width + 104;
        int glassY = track.y - 34;
        int glassH = 68;
        Theme.drawGlass(g, glassX, glassY, glassW, glassH, 16, Theme.GLASS, Theme.BORDER);

        // Prev / Next stepper buttons
        Rectangle rPrev = new Rectangle(glassX + 10, track.y - 12, 32, 32);
        Rectangle rNext = new Rectangle(glassX + glassW - 42, track.y - 12, 32, 32);
        Theme.drawPill(g, rPrev, "<", false, "prev".equals(hoveredUiTag));
        Theme.drawPill(g, rNext, ">", false, "next".equals(hoveredUiTag));
        uiHits.add(new HitRect(rPrev, "prev", () -> actions.onStepLayer(-1)));
        uiHits.add(new HitRect(rNext, "next", () -> actions.onStepLayer(1)));

        double minLog = -10.0;
        double maxLog = 9.35;
        double frac = Math.max(0.0, Math.min(1.0, (logScale - minLog) / (maxLog - minLog)));
        int knobX = track.x + (int) Math.round(frac * track.width);

        // Track background + glowing progress fill
        g.setColor(Theme.rgba(255, 255, 255, 36));
        g.fillRoundRect(track.x, track.y, track.width, track.height, 8, 8);
        g.setPaint(new GradientPaint(track.x, track.y, Theme.VIOLET, knobX, track.y, Theme.CYAN));
        g.fillRoundRect(track.x, track.y, Math.max(4, knobX - track.x), track.height, 8, 8);

        // Clean spaced landmark ticks below track (zero jumbling!)
        g.setFont(Theme.FONT_MONO_KEY);
        for (ScaleItem s : ScaleCatalog.DIVE_LAYERS) {
            double lf = (s.logScale - minLog) / (maxLog - minLog);
            int tx = track.x + (int) Math.round(lf * track.width);
            if (LANDMARK_IDS.contains(s.id)) {
                g.setColor(cur.id.equals(s.id) ? s.accent : TICK_MAJOR);
                g.fillRect(tx - 1, track.y + track.height + 3, 2, 6);
                String lbl = s.quickLabel != null ? s.quickLabel : s.name;
                if (track.width >= 560 || s.id.equals("atom") || s.id.equals("yard") || s.id.equals("earth") || s.id.equals("sun")) {
                    Theme.drawCentered(g, lbl, tx, track.y + track.height + 18);
                }
            } else {
                g.setColor(TICK_MINOR);
                g.fillRect(tx, track.y + track.height + 3, 1, 4);
            }
        }

        // Active glowing readout chip floating right above the knob
        String badge = cur.name + "  •  " + cur.displaySize;
        g.setFont(Theme.FONT_MONO_XS);
        int bw = g.getFontMetrics().stringWidth(badge) + 18;
        int bx = Math.max(track.x, Math.min(track.x + track.width - bw, knobX - bw / 2));
        int by = track.y - 26;
        g.setColor(CHIP_BG);
        g.fillRoundRect(bx, by, bw, 19, 8, 8);
        g.setColor(cur.accent);
        g.setStroke(Theme.STROKE_1);
        g.drawRoundRect(bx, by, bw, 19, 8, 8);
        Theme.drawCentered(g, badge, bx + bw / 2, by + 9);

        // Draggable glowing knob
        int kr = draggingSlider ? 11 : 9;
        g.setPaint(new RadialGradientPaint(knobX, track.y + 4, kr + 9,
                new float[]{0f, 1f}, new Color[]{Theme.rgba(92, 225, 255, 130), Theme.rgba(92, 225, 255, 0)}));
        g.fillOval(knobX - kr - 9, track.y + 4 - kr - 9, (kr + 9) * 2, (kr + 9) * 2);
        SpaceModels.drawSphere(g, knobX, track.y + 4, kr, Color.WHITE, Theme.CYAN);
    }

    private static void drawOrreryControls(Graphics2D g, int w, int h, double orrerySpeed,
                                           boolean showOrbits, String hoveredUiTag,
                                           List<HitRect> uiHits, Actions actions) {
        int oy = h - 42, ox = w / 2 - 220;
        Theme.drawGlass(g, ox - 12, oy - 7, 452, 42, 13, Theme.GLASS, Theme.BORDER);
        double[] spds = {0, 1, 10, 50, 200};
        String[] lbls = {"Pause", "1x", "10x", "50x", "200x"};
        for (int i = 0; i < spds.length; i++) {
            final double sp = spds[i];
            String tag = "spd_" + i;
            Rectangle r = new Rectangle(ox + i * 62, oy, 56, 28);
            Theme.drawPill(g, r, lbls[i], Math.abs(orrerySpeed - sp) < 0.01, tag.equals(hoveredUiTag));
            uiHits.add(new HitRect(r, tag, () -> actions.onSetSpeed(sp)));
        }
        Rectangle rOrb = new Rectangle(ox + 320, oy, 108, 28);
        Theme.drawPill(g, rOrb, showOrbits ? "Traces: ON" : "Traces: OFF", showOrbits, "orb".equals(hoveredUiTag));
        uiHits.add(new HitRect(rOrb, "orb", actions::onToggleOrbits));
    }

    public static void drawInspector(Graphics2D g, int w, ScaleItem inspected, float timeSec,
                                     String hoveredUiTag, List<HitRect> uiHits, Actions actions) {
        int iw = 324, ih = 390;
        int ix = w - iw - 18, iy = 82;
        Theme.drawGlass(g, ix, iy, iw, ih, 18, Theme.GLASS_HI, INSPECTOR_BORDER);

        Rectangle rClose = new Rectangle(ix + iw - 38, iy + 12, 26, 26);
        Theme.drawPill(g, rClose, "X", false, "closeInsp".equals(hoveredUiTag));
        uiHits.add(new HitRect(rClose, "closeInsp", actions::onCloseInspector));

        g.setFont(Theme.FONT_MONO_XS);
        g.setColor(Theme.CYAN);
        g.drawString(inspected.category.toUpperCase(), ix + 18, iy + 28);
        g.setFont(Theme.FONT_TITLE_LG);
        g.setColor(inspected.accent);
        g.drawString(inspected.name, ix + 18, iy + 52);

        int px = ix + 18, py = iy + 66, pw = iw - 36, ph = 116;
        Theme.drawGlass(g, px, py, pw, ph, 12, Theme.rgba(4, 7, 16, 225), Theme.BORDER);
        Shape prevClip = g.getClip();
        g.clip(new RoundRectangle2D.Float(px + 2, py + 2, pw - 4, ph - 4, 10, 10));
        int mx = px + pw / 2, my = py + ph / 2;
        switch (inspected.id) {
            case "earth": SpaceModels.drawEarth(g, mx, my, 42, timeSec, 1.3f); break;
            case "jupiter": SpaceModels.drawJupiter(g, mx, my, 42, timeSec); break;
            case "saturn": SpaceModels.drawSaturn(g, mx, my, 26); break;
            case "uranus": SpaceModels.drawUranus(g, mx, my, 24); break;
            case "sun": SpaceModels.drawSun(g, mx, my, 32, timeSec); break;
            case "earth_moon":
            case "ceres":
            case "pluto": SpaceModels.drawMoon(g, mx, my, 34); break;
            case "voyager": SpaceModels.drawVoyager(g, mx, my + 4, 1.25f, timeSec, true); break;
            case "jwst_craft": SpaceModels.drawJwst(g, mx, my + 12, 0.62f, timeSec); break;
            case "satellites": SpaceModels.drawIss(g, mx, my, 1.1f, timeSec); break;
            case "ants": MicroMacroScenes.drawDetailedAnt(g, mx - 8, my + 4, 1, 0, true, 1.9f, timeSec); break;
            case "spider": NatureScenes.drawDetailedSpider(g, mx, my + 4, 0.72f, timeSec); break;
            case "fish": NatureScenes.drawTropicalFish(g, mx, my, 1.15f, Theme.CYAN, Theme.rgb(26, 112, 168), timeSec); break;
            case "vein":
                SpaceModels.drawSphere(g, mx, my, 34, Theme.rgb(255, 138, 152), Theme.rgb(96, 8, 26));
                g.setColor(Theme.rgba(64, 4, 18, 150));
                g.fillOval(mx - 18, my - 12, 36, 24);
                break;
            default:
                SpaceModels.drawSphere(g, mx, my, 34, Color.WHITE, inspected.accent);
                break;
        }
        g.setClip(prevClip);

        int sy = iy + 194;
        for (int i = 0; i < Math.min(4, inspected.stats.length); i++) {
            int col = i % 2, row = i / 2;
            int bx = ix + 18 + col * 147, by = sy + row * 44;
            Theme.drawGlass(g, bx, by, 141, 38, 10, STATS_BG, Theme.BORDER);
            g.setFont(Theme.FONT_MONO_KEY);
            g.setColor(Theme.MUTED);
            g.drawString(inspected.stats[i][0].toUpperCase(), bx + 8, by + 13);
            g.setFont(Theme.FONT_MONO_SM);
            g.setColor(Theme.TEXT);
            g.drawString(inspected.stats[i][1], bx + 8, by + 29);
        }

        g.setFont(Theme.FONT_MONO_XS);
        g.setColor(Theme.GOLD);
        g.drawString(ratioText(inspected), ix + 18, iy + 298);

        g.setFont(Theme.FONT_BODY);
        g.setColor(FACT_TEXT);
        Theme.drawWrappedText(g, inspected.fact, ix + 18, iy + 320, iw - 36, 16);
    }

    public static void drawCinematicBanner(Graphics2D g, int w, int h, float cineTimer, float duration) {
        float t = cineTimer / duration;
        float alpha = t > 0.8f ? (1f - t) / 0.2f : Math.min(1f, t / 0.35f);
        Composite prevComp = g.getComposite();
        Graphics2D gg = g;
        gg.setComposite(Theme.alphaComposite(alpha));
        gg.setColor(Theme.rgba(4, 8, 20, 210));
        gg.fillRect(0, 0, w, h);
        gg.setFont(Theme.FONT_MONO_MD);
        gg.setColor(Theme.CYAN);
        Theme.drawCentered(gg, "ENTERING DEEP SPACE", w / 2, h / 2 - 36);
        gg.setFont(Theme.FONT_BANNER);
        gg.setColor(Theme.GOLD);
        Theme.drawCentered(gg, "PRESENTING LIVE SOLAR SYSTEM", w / 2, h / 2 + 4);
        gg.setFont(Theme.FONT_MONO_MD);
        gg.setColor(Theme.MUTED);
        Theme.drawCentered(gg, "8 Planets  •  Asteroid Belt  •  Comets  •  Voyager 1", w / 2, h / 2 + 38);
        g.setComposite(prevComp);
    }
}
