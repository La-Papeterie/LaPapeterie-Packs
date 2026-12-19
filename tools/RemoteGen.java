import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Télécommande 512x512 : façade dans x 0..192 (uv 0..6 x 0..16, texels carrés), reste uni #171717. Coordonnées en px du 256. */
public class RemoteGen {
    static Graphics2D g;

    static void button(Shape s, Color c) {
        Rectangle2D b = s.getBounds2D();
        AffineTransform t = g.getTransform();
        g.translate(0, 1.3); g.setColor(new Color(0, 0, 0, 150)); g.fill(s); g.setTransform(t);
        g.setStroke(new BasicStroke(1.4f)); g.setColor(new Color(6, 6, 8)); g.draw(s);
        g.setPaint(new GradientPaint(0, (float) b.getMinY(), shade(c, 26), 0, (float) b.getMaxY(), shade(c, -22))); g.fill(s);
        Shape old = g.getClip(); g.clip(s);
        g.setColor(new Color(255, 255, 255, 60)); g.translate(0, 0.9); g.draw(s); g.setTransform(t);
        g.setClip(old);
    }

    static Color shade(Color c, int d) {
        return new Color(Math.max(0, Math.min(255, c.getRed() + d)), Math.max(0, Math.min(255, c.getGreen() + d)), Math.max(0, Math.min(255, c.getBlue() + d)));
    }

    static void key(double x, double y, double w, double h, Color c) { button(new RoundRectangle2D.Double(x, y, w, h, 7, 7), c); }

    static void text(String s, double cx, double cy, int size, Color c) {
        g.setFont(new Font("Segoe UI", Font.BOLD, size));
        FontMetrics m = g.getFontMetrics();
        g.setColor(c); g.drawString(s, (float) (cx - m.stringWidth(s) / 2.0), (float) (cy + size * 0.36));
    }

    static void tri(double cx, double cy, double dx, double dy, double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(cx + dx * r, cy + dy * r); p.lineTo(cx - dx * r * 0.7 - dy * r, cy - dy * r * 0.7 + dx * r); p.lineTo(cx - dx * r * 0.7 + dy * r, cy - dy * r * 0.7 - dx * r); p.closePath();
        g.setColor(new Color(235, 237, 240)); g.fill(p);
    }

    public static void main(String[] a) throws Exception {
        BufferedImage im = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(new Color(0x17, 0x17, 0x17)); g.fillRect(0, 0, 512, 512);
        g.scale(2, 2);
        Color white = new Color(238, 240, 244), dark = new Color(50, 52, 58), grey = new Color(78, 81, 88);
        // coque : aluminium anodisé, chanfrein
        g.setPaint(new LinearGradientPaint(0, 0, 96, 0, new float[]{0f, 0.06f, 0.35f, 0.92f, 1f},
                new Color[]{new Color(23, 23, 23), new Color(52, 54, 58), new Color(33, 34, 37), new Color(24, 25, 27), new Color(23, 23, 23)}));
        g.fill(new Rectangle2D.Double(0, 0, 96, 256));
        java.util.Random rnd = new java.util.Random(7);
        for (int i = 0; i < 5000; i++) { g.setColor(new Color(255, 255, 255, rnd.nextInt(14))); g.fill(new Rectangle2D.Double(rnd.nextDouble() * 96, rnd.nextDouble() * 256, 0.5, 1.5)); }
        g.setColor(new Color(8, 8, 9)); g.fill(new RoundRectangle2D.Double(40, 3, 16, 3, 3, 3));               // émetteur infrarouge
        button(new Ellipse2D.Double(8, 8, 16, 16), new Color(205, 45, 45));
        g.setColor(white); g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(12, 12.5, 8, 8, 125, 290, Arc2D.OPEN)); g.draw(new Line2D.Double(16, 11, 16, 15.5));
        key(72, 8, 16, 16, grey);
        g.setColor(white); Path2D h = new Path2D.Double(); h.moveTo(75, 16); h.lineTo(80, 11.5); h.lineTo(85, 16); h.lineTo(83.5, 16); h.lineTo(83.5, 21); h.lineTo(76.5, 21); h.lineTo(76.5, 16); h.closePath(); g.fill(h);
        String[] nums = {"1", "2", "3", "4", "5", "6", "7", "8", "9"};
        for (int i = 0; i < 9; i++) { double x = 12 + (i % 3) * 25, y = 31 + (i / 3) * 18; key(x, y, 22, 15, dark); text(nums[i], x + 11, y + 7.5, 11, white); }
        key(37, 86, 22, 15, dark); text("0", 48, 93.5, 11, white);
        key(62, 86, 22, 15, new Color(30, 106, 196));
        g.setColor(white); g.setStroke(new BasicStroke(1f)); g.draw(new RoundRectangle2D.Double(66, 89.5, 14, 8, 2, 2));
        for (int i = 0; i < 4; i++) { g.fill(new Rectangle2D.Double(68 + i * 2.9, 91.3, 1.4, 1.4)); }
        g.fill(new Rectangle2D.Double(69, 94.5, 8, 1.3));
        // croix directionnelle
        button(new Ellipse2D.Double(14, 102, 68, 65), new Color(38, 40, 45));
        key(37, 104, 22, 16, grey); tri(48, 112, 0, -1, 4);
        key(17, 126, 18, 17, grey); tri(26, 134.5, -1, 0, 4);
        key(61, 126, 18, 17, grey); tri(70, 134.5, 1, 0, 4);
        key(37, 148, 22, 16, grey); tri(48, 156, 0, 1, 4);
        button(new Ellipse2D.Double(36, 122.5, 24, 24), new Color(112, 116, 124)); text("OK", 48, 134.5, 10, white);
        // retour, lecture, muet
        for (int i = 0; i < 3; i++) key(8 + i * 28, 170, 24, 15, dark);
        g.setColor(white); g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(14, 177.5, 26, 177.5)); g.draw(new Line2D.Double(14, 177.5, 18, 174)); g.draw(new Line2D.Double(14, 177.5, 18, 181));
        tri(46, 177.5, 1, 0, 3.6); g.fill(new Rectangle2D.Double(50.5, 173.5, 2, 8));
        g.fill(new Rectangle2D.Double(71, 175.5, 3, 4)); Path2D sp = new Path2D.Double(); sp.moveTo(73, 175.5); sp.lineTo(78, 172.5); sp.lineTo(78, 182.5); sp.lineTo(73, 179.5); sp.closePath(); g.fill(sp);
        g.draw(new Line2D.Double(80, 175.5, 83.5, 179.5)); g.draw(new Line2D.Double(83.5, 175.5, 80, 179.5));
        key(8, 188, 38, 16, dark); text("VOL+", 27, 196, 10, white);
        key(50, 188, 38, 16, dark); text("VOL-", 69, 196, 10, white);
        key(8, 210, 39, 14, new Color(214, 16, 32)); text("PAPEFLIX", 27.5, 217, 7, white);
        key(50, 210, 39, 14, new Color(234, 235, 238)); text("YouTube", 69.5, 217, 8, new Color(200, 20, 20));
        key(8, 227, 39, 14, new Color(140, 66, 235)); text("Twitch", 27.5, 234, 8, white);
        key(50, 227, 39, 14, new Color(24, 100, 200)); text("Accueil", 69.5, 234, 8, white);
        text("CINEMATV", 48, 249, 7, new Color(150, 153, 160));
        g.dispose();
        ImageIO.write(im, "png", new File(a[0]));
    }
}
