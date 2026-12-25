package baghchal.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Custom animated Swing button matching the Royal Himalayan heritage aesthetic.
 */
public class StyledButton extends JButton {
    public enum Style {
        PRIMARY,    // Gold fill, dark text
        SECONDARY,  // Dark wood/crimson card, gold border
        SUBTLE,     // Minimal dark surface
        DANGER      // Crimson accent
    }

    private Style style;
    private float hoverProgress = 0f;
    private boolean hovered = false;
    private boolean pressed = false;
    private boolean selectedState = false;
    private final Timer animTimer;

    public StyledButton(String text, Style style) {
        super(text);
        this.style = style;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.sans(Font.BOLD, 14f));
        setForeground(style == Style.PRIMARY ? new Color(28, 18, 10) : Theme.TEXT_PRIMARY);
        setMargin(new Insets(10, 20, 10, 20));

        animTimer = new Timer(16, e -> {
            float target = hovered ? 1f : 0f;
            hoverProgress += (target - hoverProgress) * 0.22f;
            if (Math.abs(target - hoverProgress) < 0.02f) {
                hoverProgress = target;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (!isEnabled()) return;
                hovered = true;
                if (!animTimer.isRunning()) animTimer.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                pressed = false;
                if (!animTimer.isRunning()) animTimer.start();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    pressed = true;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    public void setSelectedState(boolean sel) {
        this.selectedState = sel;
        repaint();
    }

    public boolean isSelectedState() {
        return selectedState;
    }

    public void setStyle(Style s) {
        this.style = s;
        setForeground(s == Style.PRIMARY ? new Color(28, 18, 10) : Theme.TEXT_PRIMARY);
        repaint();
    }

    private Color lerp(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t)
        );
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.enableQualityHints(g);

        int w = getWidth();
        int h = getHeight();
        int offsetY = pressed ? 1 : 0;
        int arc = Math.min(16, h / 2);

        Color bg;
        Color border;
        Color textCol;

        if (!isEnabled()) {
            bg = new Color(36, 32, 34, 150);
            border = new Color(80, 70, 62, 100);
            textCol = Theme.TEXT_MUTED;
        } else if (style == Style.PRIMARY) {
            bg = lerp(Theme.GOLD, Theme.GOLD_BRIGHT, hoverProgress);
            border = Theme.GOLD_BRIGHT;
            textCol = new Color(28, 18, 10);
        } else if (style == Style.DANGER) {
            bg = lerp(new Color(140, 34, 32, 230), Theme.CRIMSON, hoverProgress);
            border = Theme.CRIMSON_SOFT;
            textCol = Theme.TEXT_PRIMARY;
        } else if (style == Style.SUBTLE) {
            Color base = selectedState ? new Color(92, 66, 34, 230) : new Color(42, 34, 35, 200);
            Color hov = selectedState ? new Color(118, 84, 40, 240) : new Color(64, 50, 48, 225);
            bg = lerp(base, hov, hoverProgress);
            border = selectedState ? Theme.GOLD : lerp(Theme.BORDER_SUBTLE, Theme.GOLD_DIM, hoverProgress);
            textCol = selectedState ? Theme.GOLD_BRIGHT : Theme.TEXT_PRIMARY;
        } else {
            Color base = selectedState ? new Color(88, 52, 30, 235) : Theme.CARD_BG;
            Color hov = selectedState ? new Color(112, 66, 36, 245) : Theme.CARD_HOVER;
            bg = lerp(base, hov, hoverProgress);
            border = selectedState ? Theme.GOLD_BRIGHT : lerp(Theme.GOLD_DIM, Theme.GOLD_BRIGHT, hoverProgress);
            textCol = selectedState ? Theme.GOLD_BRIGHT : Theme.TEXT_PRIMARY;
        }

        if (style == Style.PRIMARY && isEnabled() && hoverProgress > 0.05f) {
            g.setColor(new Color(224, 179, 86, Math.round(65 * hoverProgress)));
            g.fillRoundRect(0, 1, w, h - 2, arc + 4, arc + 4);
        }

        g.setColor(new Color(0, 0, 0, 80));
        g.fillRoundRect(2, 4, w - 4, h - 6, arc, arc);

        g.setColor(bg);
        g.fillRoundRect(2, 1 + offsetY, w - 4, h - 5, arc, arc);

        g.setStroke(new BasicStroke(selectedState ? 2.0f : 1.3f));
        g.setColor(border);
        g.drawRoundRect(2, 1 + offsetY, w - 4, h - 5, arc, arc);

        g.setFont(getFont());
        g.setColor(textCol);
        Theme.drawCenteredString(g, getText(), w / 2, (h - 2) / 2 + offsetY);

        g.dispose();
    }
}
