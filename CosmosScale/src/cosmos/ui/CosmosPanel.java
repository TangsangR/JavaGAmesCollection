package cosmos.ui;

import cosmos.audio.SoundEngine;
import cosmos.model.ScaleCatalog;
import cosmos.model.ScaleItem;
import cosmos.ui.HitTargets.HitCircle;
import cosmos.ui.HitTargets.HitRect;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Clean, lightweight Swing controller coordinating the 60/120 FPS animation loop,
 * Main Menu, interactive Scale Slider dragging, input handling, and modular renderers.
 */
@SuppressWarnings("serial")
public final class CosmosPanel extends JPanel implements HudOverlay.Actions, MainMenuOverlay.MenuActions {
    private static final long serialVersionUID = 1L;
    private static final float CINE_DURATION = 1.55f;

    private final AssetLibrary assets;
    private final SoundEngine sound;
    private final MicroMacroScenes scenes = new MicroMacroScenes();
    private final OrreryRenderer orrery = new OrreryRenderer();

    private boolean inMenu = true;
    private boolean orreryMode = false;
    private double logScale = 0.23; // Starts on You (1.7 m)
    private double targetLogScale = 0.23;
    private double orreryTime = 0.0;
    private double orrerySpeed = 1.0;
    private double orreryZoom = 1.0;
    private double orreryTargetZoom = 1.0;
    private double panX = 0, panY = 0;
    private boolean showOrbits = true;
    private boolean showFps = false;

    private int mouseX = -999, mouseY = -999;
    private ScaleItem hoveredBody = null;
    private String hoveredUiTag = null;

    private float cineTimer = 0f;
    private ScaleItem inspected = null;
    private boolean inspectFollowsDive = false;

    private float timeSec = 0f;
    private long lastNs = System.nanoTime();
    private int fpsFrames = 0, fpsVal = 60;
    private float fpsTimer = 0f;
    private final Timer loopTimer;

    private final float[][] stars = new float[240][4];
    // Pre-baked star colors by quantized alpha to avoid per-frame Color allocations.
    private final Color[] starColorsWarm = new Color[256];
    private final Color[] starColorsCool = new Color[256];
    private final List<HitRect> uiHits = new ArrayList<>(40);
    private final List<HitCircle> bodyHits = new ArrayList<>(24);

    // Pre-rendered opaque background (recreated only when panel size changes)
    private BufferedImage bgImage;
    private int bgW = -1;
    private int bgH = -1;

    private int dragLastX = 0, dragLastY = 0;
    private boolean dragging = false, draggingSlider = false, movedDuringDrag = false;

    public CosmosPanel(AssetLibrary assets, SoundEngine sound) {
        this.assets = assets;
        this.sound = sound;
        setDoubleBuffered(true);
        setFocusable(true);
        setBackground(Theme.BG_EDGE);

        Random rng = new Random(17);
        for (int i = 0; i < stars.length; i++) {
            stars[i][0] = rng.nextFloat();
            stars[i][1] = rng.nextFloat();
            stars[i][2] = 0.7f + rng.nextFloat() * 2.1f;
            stars[i][3] = rng.nextFloat() * 6.28f;
        }
        for (int a = 0; a < 256; a++) {
            starColorsWarm[a] = new Color(225, 238, 255, a);
            starColorsCool[a] = new Color(180, 224, 255, a);
        }

        installListeners();
        loopTimer = new Timer(8, e -> tick());
    }

    private void installListeners() {
        addMouseWheelListener(e -> {
            if (inMenu) return;
            if (!orreryMode) {
                targetLogScale = Math.max(-10.0, Math.min(9.6, targetLogScale + e.getPreciseWheelRotation() * 0.28));
            } else {
                double factor = e.getPreciseWheelRotation() > 0 ? 0.88 : 1.13;
                orreryTargetZoom = Math.max(0.45, Math.min(3.8, orreryTargetZoom * factor));
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                dragging = true;
                movedDuringDrag = false;
                dragLastX = e.getX();
                dragLastY = e.getY();

                if (!inMenu && !orreryMode) {
                    Rectangle track = HudOverlay.getSliderTrack(getWidth(), getHeight());
                    Rectangle hitZone = new Rectangle(track.x - 10, track.y - 22, track.width + 20, track.height + 44);
                    if (hitZone.contains(e.getX(), e.getY())) {
                        draggingSlider = true;
                        applySliderX(e.getX());
                        movedDuringDrag = true;
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
                draggingSlider = false;
                if (!movedDuringDrag) handleClick(e.getX(), e.getY());
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
                if (!dragging || inMenu) return;
                if (draggingSlider) {
                    applySliderX(e.getX());
                    return;
                }
                int dx = e.getX() - dragLastX;
                int dy = e.getY() - dragLastY;
                if (Math.hypot(dx, dy) > 4) movedDuringDrag = true;
                dragLastX = e.getX();
                dragLastY = e.getY();
                if (orreryMode) {
                    panX += dx;
                    panY += dy;
                } else {
                    targetLogScale = Math.max(-10.0, Math.min(9.6, targetLogScale + dy * 0.014));
                }
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_ESCAPE) {
                    if (inspected != null) {
                        onCloseInspector();
                    } else {
                        inMenu = !inMenu;
                        sound.play(SoundEngine.Sfx.TICK);
                    }
                    return;
                }
                if (inMenu || orreryMode) return;
                if (code == KeyEvent.VK_UP || code == KeyEvent.VK_EQUALS || code == KeyEvent.VK_ADD) {
                    targetLogScale = Math.max(-10.0, targetLogScale - 0.42);
                } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_MINUS || code == KeyEvent.VK_SUBTRACT) {
                    targetLogScale = Math.min(9.6, targetLogScale + 0.42);
                } else if (code == KeyEvent.VK_LEFT) {
                    onStepLayer(-1);
                } else if (code == KeyEvent.VK_RIGHT) {
                    onStepLayer(1);
                }
            }
        });
    }

    private void applySliderX(int mx) {
        Rectangle track = HudOverlay.getSliderTrack(getWidth(), getHeight());
        double frac = Math.max(0.0, Math.min(1.0, (mx - track.x) / (double) Math.max(1, track.width)));
        targetLogScale = -10.0 + frac * (9.35 - (-10.0));
        logScale = targetLogScale;
    }

    public void start() {
        lastNs = System.nanoTime();
        if (!loopTimer.isRunning()) loopTimer.start();
    }

    public void stop() {
        if (loopTimer.isRunning()) loopTimer.stop();
    }

    private void switchMode(boolean toOrrery, boolean cinematic) {
        boolean changed = (this.orreryMode != toOrrery);
        this.orreryMode = toOrrery;
        if (changed) {
            // Avoid stale hovers/hit targets when the scene changes.
            hoveredBody = null;
            hoveredUiTag = null;
            uiHits.clear();
            bodyHits.clear();
        }
        if (toOrrery && changed && cinematic) {
            cineTimer = CINE_DURATION;
            sound.play(SoundEngine.Sfx.FANFARE);
        } else if (!toOrrery && targetLogScale > 9.15) {
            targetLogScale = 9.14;
        }
    }

    private void handleClick(int mx, int my) {
        for (int i = uiHits.size() - 1; i >= 0; i--) {
            HitRect hr = uiHits.get(i);
            if (hr.rect.contains(mx, my)) {
                hr.action.run();
                return;
            }
        }
        if (inMenu) return;
        for (int i = bodyHits.size() - 1; i >= 0; i--) {
            HitCircle hc = bodyHits.get(i);
            double dx = mx - hc.x;
            double dy = my - hc.y;
            if (dx * dx + dy * dy <= (double) hc.r * hc.r) {
                inspected = hc.item;
                inspectFollowsDive = false;
                sound.play(SoundEngine.Sfx.INSPECT);
                return;
            }
        }
        if (!orreryMode) {
            inspected = nearestLayer(logScale);
            inspectFollowsDive = true;
            sound.play(SoundEngine.Sfx.INSPECT);
        }
    }

    private int nearestLayerIndex(double log) {
        int bestIdx = 0;
        double bestD = Double.MAX_VALUE;
        List<ScaleItem> layers = ScaleCatalog.DIVE_LAYERS;
        for (int i = 0; i < layers.size(); i++) {
            double d = Math.abs(layers.get(i).logScale - log);
            if (d < bestD) {
                bestD = d;
                bestIdx = i;
            } else if (i > 0) {
                // Layers are ordered; once distance starts increasing we can stop.
                // (safe because log values are monotonic)
                // but keep simple guard: only break when we're clearly past the minimum.
                if (d > bestD * 1.2) break;
            }
        }
        return bestIdx;
    }

    private ScaleItem nearestLayer(double log) {
        return ScaleCatalog.DIVE_LAYERS.get(nearestLayerIndex(log));
    }

    private void tick() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastNs) / 1_000_000_000f);
        lastNs = now;
        timeSec += dt;

        fpsFrames++;
        fpsTimer += dt;
        if (fpsTimer >= 0.5f) {
            fpsVal = Math.max(1, Math.round(fpsFrames / fpsTimer));
            fpsFrames = 0;
            fpsTimer = 0f;
        }

        if (cineTimer > 0f) cineTimer = Math.max(0f, cineTimer - dt);

        if (!inMenu) {
            if (!orreryMode) {
                double next = logScale + (targetLogScale - logScale) * Math.min(1.0, dt * 10.0);
                if (Math.abs(next - targetLogScale) < 0.0008) next = targetLogScale;
                logScale = next;
                // Keep inspector in sync with the selected dive destination so stepping
                // or scrolling immediately refreshes the info drawer instead of showing stale info.
                if (inspected != null && inspectFollowsDive) {
                    inspected = nearestLayer(targetLogScale);
                }
                if (logScale >= 9.35 && !draggingSlider) {
                    orreryTargetZoom = 1.0;
                    inspectFollowsDive = false;
                    switchMode(true, true);
                }
            } else {
                double nextZoom = orreryZoom + (orreryTargetZoom - orreryZoom) * Math.min(1.0, dt * 10.0);
                if (Math.abs(nextZoom - orreryTargetZoom) < 0.0005) nextZoom = orreryTargetZoom;
                orreryZoom = nextZoom;
                orreryTime += dt * 0.28 * orrerySpeed;
            }
        }

        repaint();
        Toolkit.getDefaultToolkit().sync();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        Theme.enableQuality(g);
        uiHits.clear();
        bodyHits.clear();

        int w = getWidth();
        int h = getHeight();

        if (bgImage == null || bgW != w || bgH != h) {
            bgW = w;
            bgH = h;
            bgImage = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
            Graphics2D bg = bgImage.createGraphics();
            Theme.enableQuality(bg);
            bg.setPaint(new RadialGradientPaint(w * 0.5f, h * 0.35f, Math.max(w, h) * 0.85f,
                    new float[]{0f, 0.55f, 1f}, new Color[]{Theme.BG_TOP, Theme.BG_MID, Theme.BG_EDGE}));
            bg.fillRect(0, 0, w, h);
            bg.dispose();
        }
        g.drawImage(bgImage, 0, 0, null);

        for (float[] s : stars) {
            float tw = 0.52f + 0.48f * (float) Math.sin(timeSec * 1.6f + s[3]);
            int a = Math.max(0, Math.min(255, Math.round(200 * tw)));
            g.setColor(s[2] > 2.2f ? starColorsCool[a] : starColorsWarm[a]);
            int d = Math.max(1, Math.round(s[2]));
            g.fillOval(Math.round(s[0] * w), Math.round(s[1] * h), d, d);
        }

        if (inMenu) {
            MainMenuOverlay.render(g, w, h, assets, timeSec, sound.isEnabled(), hoveredUiTag, uiHits, this);
        } else {
            if (!orreryMode) {
                scenes.renderDiveZoom(g, w, h, logScale, timeSec);
            } else {
                orrery.render(g, w, h, timeSec, orreryTime, orreryZoom, panX, panY, showOrbits, hoveredBody, bodyHits);
            }

            ScaleItem cur = orreryMode ? ScaleCatalog.SOLAR_SYSTEM_INFO : nearestLayer(logScale);
            HudOverlay.drawHUD(g, w, h, assets, orreryMode, logScale, cur, sound.isEnabled(),
                    showFps, fpsVal, orrerySpeed, showOrbits, draggingSlider, hoveredUiTag, uiHits, this);

            if (inspected != null) {
                HudOverlay.drawInspector(g, w, inspected, timeSec, hoveredUiTag, uiHits, this);
            }
            if (cineTimer > 0f) {
                HudOverlay.drawCinematicBanner(g, w, h, cineTimer, CINE_DURATION);
            }
        }

        updateHoverState();
        g.dispose();
    }

    private void updateHoverState() {
        hoveredUiTag = null;
        for (int i = uiHits.size() - 1; i >= 0; i--) {
            if (uiHits.get(i).rect.contains(mouseX, mouseY)) {
                hoveredUiTag = uiHits.get(i).tag;
                break;
            }
        }
        hoveredBody = null;
        if (!inMenu && hoveredUiTag == null) {
            for (int i = bodyHits.size() - 1; i >= 0; i--) {
                HitCircle hc = bodyHits.get(i);
                double dx = mouseX - hc.x;
                double dy = mouseY - hc.y;
                if (dx * dx + dy * dy <= (double) hc.r * hc.r) {
                    hoveredBody = hc.item;
                    break;
                }
            }
        }
        boolean overSlider = false;
        if (!inMenu && !orreryMode) {
            Rectangle tr = HudOverlay.getSliderTrack(getWidth(), getHeight());
            overSlider = new Rectangle(tr.x - 10, tr.y - 22, tr.width + 20, tr.height + 44).contains(mouseX, mouseY);
        }
        boolean hand = hoveredUiTag != null || hoveredBody != null || overSlider || draggingSlider;
        Cursor desired = Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR);
        if (getCursor() != desired) {
            setCursor(desired);
        }
    }

    // MainMenuOverlay.MenuActions
    @Override
    public void onStartDive() {
        inMenu = false;
        inspected = null;
        inspectFollowsDive = false;
        switchMode(false, false);
        targetLogScale = 0.23;
        logScale = 0.23;
        sound.play(SoundEngine.Sfx.CHIME);
    }

    @Override
    public void onStartOrrery() {
        inMenu = false;
        inspected = null;
        inspectFollowsDive = false;
        orreryMode = false;
        switchMode(true, true);
    }

    // HudOverlay.Actions
    @Override
    public void onInspect(ScaleItem item) {
        if (item == null) return;
        inspected = item;
        // When in dive mode, keep inspector synced to the live scale unless inspecting an orrery body.
        inspectFollowsDive = !orreryMode && nearestLayer(logScale).id.equals(item.id);
        sound.play(SoundEngine.Sfx.INSPECT);
    }

    @Override
    public void onCloseInspector() {
        inspected = null;
        inspectFollowsDive = false;
        sound.play(SoundEngine.Sfx.TICK);
    }

    @Override
    public void onSwitchMode(boolean toOrrery) {
        sound.play(SoundEngine.Sfx.TICK);
        inspectFollowsDive = false;
        if (!toOrrery) {
            // Returning to dive: show the selected dive destination, not stale solar-system info
            // or an intermediate layer the zoom animation has not reached yet.
            if (inspected == null || "solar_full".equals(inspected.id) || ScaleCatalog.ORRERY_INFO.containsKey(inspected.id)) {
                inspected = nearestLayer(targetLogScale);
                inspectFollowsDive = true;
            }
        } else {
            // Entering orrery: if the inspector was following dive state, switch to solar summary.
            if (inspected == null || !ScaleCatalog.ORRERY_INFO.containsKey(inspected.id)) {
                inspected = ScaleCatalog.SOLAR_SYSTEM_INFO;
            }
        }
        switchMode(toOrrery, false);
    }

    @Override
    public void onOpenMenu() {
        inMenu = true;
        inspected = null;
        inspectFollowsDive = false;
        sound.play(SoundEngine.Sfx.TICK);
    }

    @Override
    public void onToggleAudio() {
        sound.toggle();
    }

    @Override
    public void onToggleFps() {
        showFps = !showFps;
        sound.play(SoundEngine.Sfx.TICK);
    }

    @Override
    public void onStepLayer(int dir) {
        int idx = nearestLayerIndex(targetLogScale);
        int next = Math.max(0, Math.min(ScaleCatalog.DIVE_LAYERS.size() - 1, idx + dir));
        targetLogScale = ScaleCatalog.DIVE_LAYERS.get(next).logScale;
        if (inspected != null) {
            // Immediately refresh the open inspector to the stepped layer.
            inspected = ScaleCatalog.DIVE_LAYERS.get(next);
            inspectFollowsDive = true;
        }
        sound.play(SoundEngine.Sfx.CHIME);
    }

    @Override
    public void onSetSpeed(double speed) {
        orrerySpeed = speed;
        sound.play(SoundEngine.Sfx.TICK);
    }

    @Override
    public void onToggleOrbits() {
        showOrbits = !showOrbits;
        sound.play(SoundEngine.Sfx.TICK);
    }
}
