package baghchal.ui;

import java.awt.*;

/**
 * Lightweight particle used for capture bursts, landing ripples, ambient embers, and victory confetti.
 */
public final class Particle {
    public float x, y;
    public float vx, vy;
    public float size;
    public float life;
    public float maxLife;
    public float gravity;
    public Color color;
    public boolean isRing;

    public Particle(float x, float y, float vx, float vy, float size, float maxLife,
                    float gravity, Color color, boolean isRing) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.size = size;
        this.life = maxLife;
        this.maxLife = maxLife;
        this.gravity = gravity;
        this.color = color;
        this.isRing = isRing;
    }

    public boolean update(float dt) {
        life -= dt;
        if (life <= 0f) return false;
        x += vx * dt;
        y += vy * dt;
        vy += gravity * dt;
        if (isRing) {
            size += 120f * dt;
        }
        return true;
    }

    public void draw(Graphics2D g) {
        float t = Math.max(0f, Math.min(1f, life / maxLife));
        int alpha = Math.round(t * color.getAlpha());
        Color c = new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
        g.setColor(c);
        if (isRing) {
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(Math.max(1f, 3.5f * t)));
            int d = Math.round(size);
            g.drawOval(Math.round(x - size / 2f), Math.round(y - size / 2f), d, d);
            g.setStroke(old);
        } else {
            float s = size * (0.45f + 0.55f * t);
            g.fillOval(Math.round(x - s / 2f), Math.round(y - s / 2f), Math.max(2, Math.round(s)), Math.max(2, Math.round(s)));
        }
    }
}
