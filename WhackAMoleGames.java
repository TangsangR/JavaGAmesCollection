import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.Random;

public class WhackAMoleGames extends JFrame implements ActionListener {
    private int score = 0;
    private int timeLeft = 30;
    private int streak = 0;
    private int consecutiveMisses = 0;
    private int activeHole = -1;
    private boolean moleHit = false;
    private boolean isPlaying = false;

    private Timer gameTimer;
    private Timer moleTimer;
    private Random random = new Random();

    private GamePanel gamePanel;
    private JButton startButton;

    private final Point[] holes = new Point[9];

    public WhackAMoleGames() {
        setTitle("Meadow Whack-a-Mole");
        setSize(740, 650);
        setResizable(false);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Organic staggered hole layout across the meadow
        int[] rowY = { 295, 395, 500 };
        int[][] colX = {
                { 185, 370, 555 },
                { 160, 370, 580 },
                { 140, 370, 600 }
        };
        int index = 0;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                holes[index++] = new Point(colX[r][c], rowY[r]);
            }
        }

        gamePanel = new GamePanel();
        gamePanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        gamePanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isPlaying || activeHole == -1 || moleHit)
                    return;

                Point hole = holes[activeHole];
                Ellipse2D moleHitbox = new Ellipse2D.Double(hole.x - 42, hole.y - 68, 84, 85);
                if (moleHitbox.contains(e.getPoint())) {
                    streak++;
                    consecutiveMisses = 0;
                    int bonus = (streak >= 3) ? 15 : 10;
                    score += bonus;
                    moleHit = true;
                    gamePanel.repaint();
                } else {
                    // Clicked empty grass -> counts as a whiff!
                    streak = 0;
                    consecutiveMisses++;
                    gamePanel.repaint();
                }
            }
        });
        add(gamePanel, BorderLayout.CENTER);

        // Organic mossy log bottom bar
        JPanel bottomPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                GradientPaint bark = new GradientPaint(0, 0, new Color(101, 67, 43), 0, getHeight(),
                        new Color(68, 43, 26));
                g2.setPaint(bark);
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        startButton = new JButton("Start Game");
        startButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        startButton.setBackground(new Color(255, 202, 40));
        startButton.setForeground(new Color(55, 35, 20));
        startButton.setFocusPainted(false);
        startButton.addActionListener(this);
        bottomPanel.add(startButton);

        add(bottomPanel, BorderLayout.SOUTH);

        gameTimer = new Timer(1000, e -> {
            timeLeft--;
            if (timeLeft <= 0) {
                endGame();
            }
            gamePanel.repaint();
        });

        moleTimer = new Timer(520, e -> {
            // If player didn't hit the previous mole before it hid, count as missed
            if (activeHole != -1 && !moleHit) {
                streak = 0;
                consecutiveMisses++;
            }
            activeHole = random.nextInt(9);
            moleHit = false;
            gamePanel.repaint();
        });

        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == startButton) {
            startGame();
        }
    }

    private void startGame() {
        score = 0;
        timeLeft = 30;
        streak = 0;
        consecutiveMisses = 0;
        isPlaying = true;
        moleHit = false;
        activeHole = random.nextInt(9);
        startButton.setEnabled(false);
        startButton.setText("Whacking in Progress...");
        gameTimer.start();
        moleTimer.start();
        gamePanel.repaint();
    }

    private void endGame() {
        isPlaying = false;
        activeHole = -1;
        gameTimer.stop();
        moleTimer.stop();
        startButton.setEnabled(true);
        startButton.setText("Play Again");
        gamePanel.repaint();
        JOptionPane.showMessageDialog(this, "Time's Up! Final Score: " + score, "Game Over",
                JOptionPane.INFORMATION_MESSAGE);
    }

    class GamePanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // 1. Soft Sky Gradient
            GradientPaint sky = new GradientPaint(0, 0, new Color(110, 195, 255), 0, 260, new Color(225, 246, 255));
            g2.setPaint(sky);
            g2.fillRect(0, 0, w, 280);

            // 2. Warm Glowing Sun
            g2.setColor(new Color(255, 238, 130, 90));
            g2.fillOval(575, 18, 105, 105);
            g2.setColor(new Color(255, 215, 64));
            g2.fillOval(592, 35, 70, 70);

            // 3. Fluffy Puffy Clouds
            drawCloud(g2, 230, 35, 1.0);
            drawCloud(g2, 430, 60, 0.8);

            // 4. Curved Rolling Distant Hills (Path2D instead of rectangles)
            Path2D backHill = new Path2D.Double();
            backHill.moveTo(0, 240);
            backHill.curveTo(180, 140, 420, 160, w, 220);
            backHill.lineTo(w, 300);
            backHill.lineTo(0, 300);
            backHill.closePath();
            g2.setColor(new Color(129, 199, 132));
            g2.fill(backHill);

            // 5. Curved Main Meadow Field
            Path2D meadow = new Path2D.Double();
            meadow.moveTo(0, 220);
            meadow.curveTo(260, 185, 500, 245, w, 205);
            meadow.lineTo(w, h);
            meadow.lineTo(0, h);
            meadow.closePath();
            GradientPaint grass = new GradientPaint(0, 200, new Color(102, 182, 68), 0, h, new Color(62, 132, 40));
            g2.setPaint(grass);
            g2.fill(meadow);

            // 6. Organic Trees Framing Left & Right (with hanging wooden signboards)
            drawOrganicTree(g2, 55, 235, true);
            drawOrganicTree(g2, w - 55, 235, false);

            // Hanging Wooden Planks on Left Tree Branch
            drawHangingPlank(g2, 95, 95, "SCORE: " + score);
            drawHangingPlank(g2, 95, 152, "TIME: " + timeLeft + "s");

            // 7. Decorative Grass Tufts & Wildflowers
            drawGrassTuft(g2, 90, 350);
            drawGrassTuft(g2, 640, 330);
            drawGrassTuft(g2, 270, 445);
            drawGrassTuft(g2, 475, 535);

            // 8. Draw 9 Organic Dirt Burrows & Expressive Mole
            for (int i = 0; i < 9; i++) {
                Point p = holes[i];
                drawHoleAndMole(g2, p.x, p.y, i == activeHole, moleHit);
            }
        }

        private void drawCloud(Graphics2D g2, int x, int y, double scale) {
            g2.setColor(new Color(255, 255, 255, 230));
            int s50 = (int) (50 * scale);
            int s35 = (int) (35 * scale);
            int s65 = (int) (65 * scale);
            int s45 = (int) (45 * scale);
            g2.fillOval(x, y + (int) (10 * scale), s50, s35);
            g2.fillOval(x + (int) (22 * scale), y, s65, s45);
            g2.fillOval(x + (int) (55 * scale), y + (int) (10 * scale), s50, s35);
        }

        private void drawOrganicTree(Graphics2D g2, int baseX, int baseY, boolean extendBranchRight) {
            // Curved tapered trunk with roots
            Path2D trunk = new Path2D.Double();
            trunk.moveTo(baseX - 28, baseY + 12);
            trunk.quadTo(baseX - 14, baseY - 60, baseX - 16, baseY - 150);
            trunk.lineTo(baseX + 16, baseY - 150);
            trunk.quadTo(baseX + 14, baseY - 60, baseX + 28, baseY + 12);
            trunk.quadTo(baseX, baseY + 18, baseX - 28, baseY + 12);
            trunk.closePath();
            g2.setColor(new Color(109, 76, 65));
            g2.fill(trunk);

            // Thick branch extending inward to hold score signs
            if (extendBranchRight) {
                Path2D branch = new Path2D.Double();
                branch.moveTo(baseX + 10, baseY - 140);
                branch.quadTo(baseX + 90, baseY - 155, baseX + 175, baseY - 145);
                branch.quadTo(baseX + 90, baseY - 135, baseX + 10, baseY - 122);
                branch.closePath();
                g2.fill(branch);
            }

            // Layered organic leafy canopy puffs
            g2.setColor(new Color(46, 125, 50));
            g2.fillOval(baseX - 75, baseY - 220, 95, 85);
            g2.fillOval(baseX - 15, baseY - 225, 100, 90);
            g2.setColor(new Color(67, 160, 71));
            g2.fillOval(baseX - 55, baseY - 245, 110, 95);
            g2.setColor(new Color(102, 187, 106));
            g2.fillOval(baseX - 35, baseY - 230, 75, 65);
        }

        private void drawHangingPlank(Graphics2D g2, int x, int y, String text) {
            // Ropes holding the plank
            g2.setColor(new Color(194, 164, 120));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawLine(x + 22, y - 14, x + 22, y + 6);
            g2.drawLine(x + 118, y - 14, x + 118, y + 6);

            // Organic curved wooden plank (slightly warped edges, not a rigid rectangle)
            Path2D plank = new Path2D.Double();
            plank.moveTo(x + 6, y + 4);
            plank.quadTo(x + 70, y, x + 136, y + 5);
            plank.quadTo(x + 142, y + 22, x + 135, y + 40);
            plank.quadTo(x + 70, y + 44, x + 5, y + 39);
            plank.quadTo(x, y + 22, x + 6, y + 4);
            plank.closePath();
            g2.setColor(new Color(141, 90, 52));
            g2.fill(plank);
            g2.setColor(new Color(78, 52, 46));
            g2.setStroke(new BasicStroke(2.5f));
            g2.draw(plank);
            g2.setColor(new Color(255, 248, 225));
            g2.setFont(new Font("SansSerif", Font.BOLD, 16));
            g2.drawString(text, x + 20, y + 28);
        }

        private void drawGrassTuft(Graphics2D g2, int x, int y) {
            g2.setColor(new Color(56, 124, 36));
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new QuadCurve2D.Double(x, y, x - 6, y - 12, x - 12, y - 16));
            g2.draw(new QuadCurve2D.Double(x + 4, y, x + 4, y - 14, x + 3, y - 20));
            g2.draw(new QuadCurve2D.Double(x + 8, y, x + 14, y - 12, x + 19, y - 15));
        }

        private void drawHoleAndMole(Graphics2D g2, int cx, int cy, boolean hasMole, boolean isHit) {
            // Irregular organic dirt mound (overlapping ellipses)
            g2.setColor(new Color(115, 79, 64));
            g2.fillOval(cx - 60, cy - 17, 120, 42);
            g2.fillOval(cx - 52, cy - 21, 75, 36);
            g2.fillOval(cx - 18, cy - 20, 72, 38);
            // Small pebbles around burrow
            g2.setColor(new Color(158, 158, 158));
            g2.fillOval(cx - 56, cy + 12, 11, 7);
            g2.fillOval(cx + 45, cy + 10, 13, 8);
            g2.setColor(new Color(120, 120, 120));
            g2.fillOval(cx + 36, cy + 17, 8, 5);
            // Dark burrow interior
            g2.setColor(new Color(42, 25, 20));
            g2.fillOval(cx - 46, cy - 12, 92, 30);
            if (hasMole) {
                // Determine Mole Mood based on streak & misses
                // 0 = Taunting, 1 = Laughing (after misses), 2 = Scared (high streak), 3 =
                // Hit/Dizzy
                int mood = 0;
                if (isHit)
                    mood = 3;
                else if (streak >= 3)
                    mood = 2;
                else if (consecutiveMisses >= 2)
                    mood = 1;
                // Mole Body (organic dome shape)
                g2.setColor(isHit ? new Color(229, 115, 115) : new Color(156, 106, 76));
                g2.fillRoundRect(cx - 32, cy - 58, 64, 68, 55, 55);
                // Snout
                g2.setColor(new Color(235, 198, 174));
                g2.fillOval(cx - 19, cy - 31, 38, 23);
                // Pink Nose
                g2.setColor(new Color(240, 98, 146));
                g2.fillOval(cx - 7, cy - 29, 14, 10);
                // Expressions & Speech Bubbles
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (mood == 3) {
                    // HIT / DIZZY
                    g2.setColor(Color.BLACK);
                    g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                    g2.drawString("X", cx - 18, cy - 35);
                    g2.drawString("X", cx + 9, cy - 35);
                    drawSpeechBubble(g2, cx, cy - 72, streak >= 3 ? "+15 BONK!" : "+10 BONK!",
                            new Color(255, 241, 118));
                } else if (mood == 2) {
                    // SCARED (Player is on a hot streak!)
                    // Wide fearful eyes with tiny pupils
                    g2.setColor(Color.WHITE);
                    g2.fillOval(cx - 19, cy - 46, 13, 13);
                    g2.fillOval(cx + 6, cy - 46, 13, 13);
                    g2.setColor(Color.BLACK);
                    g2.fillOval(cx - 14, cy - 41, 4, 4);
                    g2.fillOval(cx + 11, cy - 41, 4, 4);
                    // Worried eyebrows
                    g2.drawLine(cx - 20, cy - 48, cx - 8, cy - 52);
                    g2.drawLine(cx + 20, cy - 48, cx + 8, cy - 52);
                    // Wavy scared mouth
                    g2.draw(new QuadCurve2D.Double(cx - 9, cy - 14, cx, cy - 20, cx + 9, cy - 14));
                    // Sweat drop
                    g2.setColor(new Color(129, 212, 250));
                    g2.fillOval(cx + 23, cy - 46, 6, 10);
                    drawSpeechBubble(g2, cx, cy - 72, "OH NO!!", new Color(255, 205, 210));
                } else if (mood == 1) {
                    // LAUGHING (Player missed multiple times!)
                    g2.setColor(Color.BLACK);
                    // Happy squinty ^ ^ eyes
                    g2.draw(new QuadCurve2D.Double(cx - 19, cy - 37, cx - 13, cy - 46, cx - 7, cy - 37));
                    g2.draw(new QuadCurve2D.Double(cx + 7, cy - 37, cx + 13, cy - 46, cx + 19, cy - 37));
                    // Open laughing mouth
                    g2.setColor(new Color(183, 28, 28));
                    g2.fillArc(cx - 11, cy - 20, 22, 14, 180, 180);
                    drawSpeechBubble(g2, cx, cy - 72, "HAHAHA!", new Color(255, 255, 255));
                } else {
                    // TAUNTING (Default smug expression)
                    g2.setColor(Color.BLACK);
                    g2.fillOval(cx - 16, cy - 43, 8, 8);
                    g2.fillOval(cx + 8, cy - 43, 8, 8);
                    // Smug angled eyebrows
                    g2.drawLine(cx - 19, cy - 48, cx - 7, cy - 44);
                    g2.drawLine(cx + 19, cy - 48, cx + 7, cy - 44);
                    // Smirking mouth + little buck tooth
                    g2.draw(new QuadCurve2D.Double(cx - 10, cy - 16, cx + 2, cy - 11, cx + 12, cy - 19));
                    g2.setColor(Color.WHITE);
                    g2.fillRect(cx + 2, cy - 15, 5, 5);
                    if (score == 0 && consecutiveMisses == 1) {
                        drawSpeechBubble(g2, cx, cy - 72, "MISSED ME!", Color.WHITE);
                    }
                }
                // Front Dirt Lip so mole emerges naturally from the hole
                g2.setColor(new Color(115, 79, 64));
                g2.fillArc(cx - 60, cy - 17, 120, 42, 180, 180);
            }
        }

        private void drawSpeechBubble(Graphics2D g2, int cx, int y, String msg, Color bg) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(msg);
            int boxW = textW + 16;
            int boxH = 22;
            int bx = cx - boxW / 2;
            g2.setColor(bg);
            g2.fillRoundRect(bx, y - boxH, boxW, boxH, 14, 14);
            g2.setColor(new Color(62, 39, 35));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(bx, y - boxH, boxW, boxH, 14, 14);
            // Little bubble tail
            Polygon tail = new Polygon(
                    new int[] { cx - 4, cx + 4, cx },
                    new int[] { y, y, y + 6 },
                    3);
            g2.setColor(bg);
            g2.fill(tail);
            g2.setColor(new Color(46, 29, 24));
            g2.drawString(msg, bx + 8, y - 6);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WhackAMoleGames::new);
    }
}