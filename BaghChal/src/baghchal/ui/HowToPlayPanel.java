package baghchal.ui;

import baghchal.audio.SoundManager;

import javax.swing.*;
import java.awt.*;

/**
 * Interactive, illustrated How to Play guide for Nepal's Bagh Chal.
 */
public class HowToPlayPanel extends JPanel {
    private final AssetManager assets;
    private final SoundManager sound;
    private final Runnable onBack;

    private int activeTab = 0;
    private final String[] tabs = {"Overview", "Board & Moves", "Capturing", "Win & Strategy"};
    private final StyledButton[] tabButtons = new StyledButton[4];
    private final DiagramPanel diagramPanel;
    private final JTextArea bodyText;
    private final JLabel sectionTitle;

    public HowToPlayPanel(AssetManager assets, SoundManager sound, Runnable onBack) {
        this.assets = assets;
        this.sound = sound;
        this.onBack = onBack;
        setLayout(new BorderLayout(0, 0));
        setOpaque(true);

        // Top Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(20, 28, 12, 28));

        JLabel title = new JLabel("HOW TO PLAY  —  BAGH CHAL");
        title.setFont(Theme.serif(Font.BOLD, 30f));
        title.setForeground(Theme.GOLD_BRIGHT);
        topBar.add(title, BorderLayout.WEST);

        StyledButton backBtn = new StyledButton("BACK TO MENU", StyledButton.Style.SECONDARY);
        backBtn.setPreferredSize(new Dimension(160, 40));
        backBtn.addActionListener(e -> {
            sound.play(SoundManager.Sfx.BUTTON);
            onBack.run();
        });
        topBar.add(backBtn, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Center Content Card
        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setOpaque(false);

        JPanel card = new JPanel(new BorderLayout(20, 16)) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.enableQualityHints(g);
                Theme.drawCard(g, 0, 0, getWidth(), getHeight(), 22,
                        new Color(30, 22, 24, 228), Theme.BORDER_SUBTLE, 1.5f);
                g.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(20, 26, 22, 26));
        card.setPreferredSize(new Dimension(920, 520));

        // Tab Strip
        JPanel tabStrip = new JPanel(new GridLayout(1, 4, 10, 0));
        tabStrip.setOpaque(false);
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            StyledButton b = new StyledButton(tabs[i], StyledButton.Style.SUBTLE);
            b.addActionListener(e -> {
                sound.play(SoundManager.Sfx.SELECT);
                activeTab = idx;
                updateTabContent();
            });
            tabButtons[i] = b;
            tabStrip.add(b);
        }
        card.add(tabStrip, BorderLayout.NORTH);

        // Split: Left text, Right live mini-diagram
        JPanel contentRow = new JPanel(new GridLayout(1, 2, 24, 0));
        contentRow.setOpaque(false);

        JPanel textCol = new JPanel(new BorderLayout(0, 10));
        textCol.setOpaque(false);

        sectionTitle = new JLabel();
        sectionTitle.setFont(Theme.serif(Font.BOLD, 24f));
        sectionTitle.setForeground(Theme.GOLD);
        textCol.add(sectionTitle, BorderLayout.NORTH);

        bodyText = new JTextArea();
        bodyText.setOpaque(false);
        bodyText.setEditable(false);
        bodyText.setLineWrap(true);
        bodyText.setWrapStyleWord(true);
        bodyText.setFont(Theme.sans(Font.PLAIN, 14.5f));
        bodyText.setForeground(Theme.TEXT_PRIMARY);
        JScrollPane scroll = new JScrollPane(bodyText);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        textCol.add(scroll, BorderLayout.CENTER);

        diagramPanel = new DiagramPanel();
        diagramPanel.setOpaque(false);

        contentRow.add(textCol);
        contentRow.add(diagramPanel);
        card.add(contentRow, BorderLayout.CENTER);

        centerWrap.add(card);
        add(centerWrap, BorderLayout.CENTER);

        updateTabContent();
    }

    private void updateTabContent() {
        for (int i = 0; i < tabButtons.length; i++) {
            tabButtons[i].setSelectedState(i == activeTab);
        }
        switch (activeTab) {
            case 0:
                sectionTitle.setText("Ancient Strategy Game of Nepal");
                bodyText.setText(
                        "Bagh Chal (बाघचाल, \"Moving Tigers\") is a centuries-old asymmetric strategy game originating in Nepal.\n\n" +
                        "•  One player commands 4 Tigers (starting at the four corners of the board).\n\n" +
                        "•  The other player commands 20 Goats (starting off the board in reserve).\n\n" +
                        "•  The Goats ALWAYS move first.\n\n" +
                        "•  Players take turns alternating one action per turn. There is zero luck — pure strategy!\n\n" +
                        "Tip: With perfect play from both sides, Bagh Chal is mathematically balanced."
                );
                break;
            case 1:
                sectionTitle.setText("5×5 Grid & Two Phases of Play");
                bodyText.setText(
                        "The board has 25 intersections connected by 56 lines. Pieces sit ON the intersections, never inside squares.\n\n" +
                        "Diagonal lines are drawn ONLY on alternating points (highlighted in gold). You may only move diagonally along a drawn line.\n\n" +
                        "PHASE 1 — PLACEMENT (Moves 1–20):\n" +
                        "On each turn, the Goat player places 1 new goat on any empty intersection. Already-placed goats cannot move yet. Tigers can move or capture from turn 1!\n\n" +
                        "PHASE 2 — MOVEMENT:\n" +
                        "Once all 20 goats are placed, both sides slide 1 piece per turn along a connected line to an adjacent empty point."
                );
                break;
            case 2:
                sectionTitle.setText("How Tigers Capture Goats");
                bodyText.setText(
                        "Tigers hunt goats by jumping over them in a straight line along a drawn edge — just like checkers!\n\n" +
                        "A capture is legal ONLY when:\n" +
                        "1. A goat is directly adjacent to a tiger along a drawn line.\n" +
                        "2. The intersection immediately beyond that goat (in the same straight line) is on the board.\n" +
                        "3. That landing intersection is EMPTY.\n\n" +
                        "Important Rules:\n" +
                        "•  Captured goats are permanently removed from the board.\n" +
                        "•  Capturing is OPTIONAL, never forced.\n" +
                        "•  Only ONE goat may be jumped per turn (no chains).\n" +
                        "•  Tigers can NEVER jump over another tiger.\n" +
                        "•  Goats can NEVER jump or capture."
                );
                break;
            case 3:
                sectionTitle.setText("Winning Conditions & Pro Tips");
                bodyText.setText(
                        "TIGERS WIN if they capture 5 goats total (or immobilize all goats in Phase 2).\n\n" +
                        "GOATS WIN if all 4 Tigers are completely trapped at the same time (zero legal steps or jumps available).\n\n" +
                        "DRAW occurs if the exact same board position repeats 3 times in Phase 2.\n\n" +
                        "STRATEGY FOR GOATS:\n" +
                        "•  Never leave a goat alone next to a tiger with an empty space behind it.\n" +
                        "•  Build from edges inward — edge goats can't be jumped from off-board!\n" +
                        "•  Keep goats paired in solid walls so they guard each other.\n\n" +
                        "STRATEGY FOR TIGERS:\n" +
                        "•  Control the center hub (8 connections!).\n" +
                        "•  Spread your tigers out so they can't be boxed together.\n" +
                        "•  Create double capture threats rather than chasing greedy captures into corners."
                );
                break;
        }
        bodyText.setCaretPosition(0);
        diagramPanel.repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.enableQualityHints(g);
        Theme.drawAmbientBackdrop(g, getWidth(), getHeight(), 0f);
        g.dispose();
    }

    /** Crisp illustrative mini-board diagram showing the active tab's concept. */
    private class DiagramPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.enableQualityHints(g);
            int w = getWidth();
            int h = getHeight();
            int boardSize = Math.min(w, h) - 56;
            if (boardSize < 120) {
                g.dispose();
                return;
            }
            int ox = (w - boardSize) / 2;
            int oy = (h - boardSize) / 2 - 8;
            int pad = Math.max(18, boardSize / 10);
            int inner = boardSize - pad * 2;
            float step = inner / 4f;

            // Teak mini-board frame
            Theme.drawCard(g, ox, oy, boardSize, boardSize, 18,
                    Theme.BOARD_FRAME_OUTER, Theme.GOLD_DIM, 2f);
            g.setPaint(new GradientPaint(ox + pad, oy + pad, Theme.BOARD_WOOD_LIGHT,
                    ox + boardSize - pad, oy + boardSize - pad, Theme.BOARD_WOOD_DARK));
            g.fillRoundRect(ox + pad / 2, oy + pad / 2, boardSize - pad, boardSize - pad, 12, 12);

            // Grid lines
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.BOARD_LINE_DARK);
            for (int i = 0; i < 5; i++) {
                int gx = Math.round(ox + pad + i * step);
                int gy = Math.round(oy + pad + i * step);
                g.drawLine(ox + pad, gy, ox + pad + inner, gy);
                g.drawLine(gx, oy + pad, gx, oy + pad + inner);
            }
            // Exact Alquerque diagonals
            g.drawLine(ox + pad, oy + pad, ox + pad + inner, oy + pad + inner);
            g.drawLine(ox + pad + inner, oy + pad, ox + pad, oy + pad + inner);
            g.drawLine(ox + pad + inner / 2, oy + pad, ox + pad, oy + pad + inner / 2);
            g.drawLine(ox + pad + inner / 2, oy + pad, ox + pad + inner, oy + pad + inner / 2);
            g.drawLine(ox + pad, oy + pad + inner / 2, ox + pad + inner / 2, oy + pad + inner);
            g.drawLine(ox + pad + inner, oy + pad + inner / 2, ox + pad + inner / 2, oy + pad + inner);

            int tok = Math.max(24, Math.round(step * 0.62f));

            if (activeTab == 0) {
                drawTok(g, true, 0, 0, ox, oy, pad, step, tok);
                drawTok(g, true, 0, 4, ox, oy, pad, step, tok);
                drawTok(g, true, 4, 0, ox, oy, pad, step, tok);
                drawTok(g, true, 4, 4, ox, oy, pad, step, tok);
                drawTok(g, false, 2, 2, ox, oy, pad, step, tok);
                drawTok(g, false, 0, 2, ox, oy, pad, step, tok);
                drawCaption(g, "Initial Setup: 4 Tigers in corners, Goats enter first", w / 2, oy + boardSize + 20);
            } else if (activeTab == 1) {
                // Highlight even diagonal hubs in gold
                for (int r = 0; r < 5; r++) {
                    for (int c = 0; c < 5; c++) {
                        int px = Math.round(ox + pad + c * step);
                        int py = Math.round(oy + pad + r * step);
                        if (((r + c) & 1) == 0) {
                            g.setColor(Theme.GOLD_BRIGHT);
                            g.fillOval(px - 7, py - 7, 14, 14);
                        } else {
                            g.setColor(Theme.BOARD_LINE_DARK);
                            g.fillOval(px - 4, py - 4, 8, 8);
                        }
                    }
                }
                drawTok(g, true, 2, 2, ox, oy, pad, step, tok);
                drawCaption(g, "Gold dots = 8-way / 5-way diagonal hubs", w / 2, oy + boardSize + 20);
            } else if (activeTab == 2) {
                // Illustrate diagonal jump capture from (1,1) over (2,2) to (3,3)
                int x1 = Math.round(ox + pad + 1 * step);
                int y1 = Math.round(oy + pad + 1 * step);
                int x2 = Math.round(ox + pad + 3 * step);
                int y2 = Math.round(oy + pad + 3 * step);
                g.setColor(Theme.CRIMSON_SOFT);
                g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                        1f, new float[]{7f, 6f}, 0f));
                g.drawLine(x1, y1, x2, y2);
                g.setStroke(new BasicStroke(3f));
                g.drawOval(x2 - tok / 2, y2 - tok / 2, tok, tok);
                drawTok(g, true, 1, 1, ox, oy, pad, step, tok);
                drawTok(g, false, 2, 2, ox, oy, pad, step, tok);
                drawCaption(g, "Tiger jumps adjacent Goat to empty landing spot", w / 2, oy + boardSize + 20);
            } else {
                // Illustrate trapped corner tiger
                drawTok(g, true, 0, 0, ox, oy, pad, step, tok);
                int[][] wall = {{0, 1}, {1, 0}, {1, 1}, {0, 2}, {2, 0}, {2, 2}};
                for (int[] wc : wall) {
                    drawTok(g, false, wc[0], wc[1], ox, oy, pad, step, tok);
                }
                int tx = Math.round(ox + pad);
                int ty = Math.round(oy + pad);
                g.setColor(new Color(235, 86, 74, 210));
                g.setStroke(new BasicStroke(3f));
                g.drawOval(tx - tok / 2 - 4, ty - tok / 2 - 4, tok + 8, tok + 8);
                drawCaption(g, "Boxed-in Tiger: backed goats prevent any jump!", w / 2, oy + boardSize + 20);
            }

            g.dispose();
        }

        private void drawTok(Graphics2D g, boolean tiger, int r, int c, int ox, int oy, int pad, float step, int size) {
            int cx = Math.round(ox + pad + c * step);
            int cy = Math.round(oy + pad + r * step);
            g.setColor(new Color(0, 0, 0, 85));
            g.fillOval(cx - size / 2 + 2, cy - size / 2 + 3, size, size);
            AssetManager.drawScaled(g, tiger ? assets.tigerToken : assets.goatToken, cx - size / 2, cy - size / 2, size);
        }

        private void drawCaption(Graphics2D g, String text, int cx, int cy) {
            g.setFont(Theme.sans(Font.BOLD, 12.5f));
            g.setColor(Theme.GOLD_BRIGHT);
            Theme.drawCenteredString(g, text, cx, cy);
        }
    }
}
