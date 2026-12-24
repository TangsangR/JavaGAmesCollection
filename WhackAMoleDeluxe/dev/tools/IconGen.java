import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Dev tool: generates icon.ico (256x256, PNG-compressed ICO) used by jpackage
 * for the native .exe launcher. Run from dev/ after compiling:
 *   javac -d out tools/IconGen.java
 *   java -cp out IconGen icon/icon.ico
 */
public class IconGen {
    public static void main(String[] args) throws Exception {
        int size = 256;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Rounded green meadow background
        g.setColor(new Color(67, 160, 71));
        g.fillRoundRect(8, 8, 240, 240, 56, 56);
        g.setColor(new Color(46, 125, 50));
        g.setStroke(new BasicStroke(8f));
        g.drawRoundRect(12, 12, 232, 232, 52, 52);

        // Dirt mound + dark burrow
        g.setColor(new Color(115, 79, 64));
        g.fillOval(44, 148, 168, 76);
        g.setColor(new Color(42, 25, 20));
        g.fillOval(62, 156, 132, 48);

        // Mole head popping out
        g.setColor(new Color(156, 106, 76));
        g.fillRoundRect(88, 58, 80, 116, 62, 62);
        g.setColor(new Color(235, 198, 174));
        g.fillOval(104, 122, 48, 30);
        g.setColor(new Color(240, 98, 146));
        g.fillOval(118, 124, 20, 14);
        g.setColor(Color.BLACK);
        g.fillOval(101, 92, 15, 17);
        g.fillOval(140, 92, 15, 17);
        g.setColor(Color.WHITE);
        g.fillOval(104, 94, 6, 7);
        g.fillOval(143, 94, 6, 7);
        // Buck tooth smile
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new QuadCurve2D.Double(112, 142, 128, 152, 144, 142));
        g.setColor(Color.WHITE);
        g.fillRect(124, 140, 9, 9);

        // Golden star badge
        g.setColor(new Color(255, 202, 40));
        Polygon star = new Polygon();
        for (int i = 0; i < 10; i++) {
            double ang = Math.PI / 5 * i - Math.PI / 2;
            double rad = (i % 2 == 0) ? 26 : 12;
            star.addPoint((int) (196 + rad * Math.cos(ang)), (int) (60 + rad * Math.sin(ang)));
        }
        g.fillPolygon(star);
        g.setColor(new Color(202, 140, 10));
        g.setStroke(new BasicStroke(3f));
        g.drawPolygon(star);

        g.dispose();

        // Wrap the PNG in an ICO container (Vista+ supports PNG icons)
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(img, "png", png);
        byte[] d = png.toByteArray();

        ByteBuffer buf = ByteBuffer.allocate(22 + d.length).order(ByteOrder.LITTLE_ENDIAN);
        buf.putShort((short) 0);          // reserved
        buf.putShort((short) 1);          // type: icon
        buf.putShort((short) 1);          // image count
        buf.put((byte) 0);                // width 256 -> 0
        buf.put((byte) 0);                // height 256 -> 0
        buf.put((byte) 0);                // color count
        buf.put((byte) 0);                // reserved
        buf.putShort((short) 1);          // planes
        buf.putShort((short) 32);         // bits per pixel
        buf.putInt(d.length);             // image size
        buf.putInt(22);                   // image offset
        buf.put(d);

        String out = args.length > 0 ? args[0] : "icon/icon.ico";
        Files.write(Paths.get(out), buf.array());
        System.out.println("Wrote " + out + " (" + (22 + d.length) + " bytes)");
    }
}
