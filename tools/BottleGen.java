import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;

/** Bouteilles du bar (déplié 64x64 -> 512) et microphone (64x256 -> 512x2048). Usage : java BottleGen <items Multimédia> <sortie> */
public class BottleGen extends CardGen {
    static int px(BufferedImage s, int x, int y) { return s.getRGB(x, y); }
    static Color col(int argb) { return new Color(argb, true); }
    static Color shade(int argb, double k) {
        return new Color(c((argb >> 16 & 255) * k), c((argb >> 8 & 255) * k), c((argb & 255) * k), argb >>> 24);
    }

    /** Verre : même teinte que l'original, reflets cylindriques périodiques. */
    static void glass(BufferedImage o, int x0, int y0, int w, int h, int argb, double period, double phase) {
        for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) {
            double t = ((x - x0) / period + phase) % 1.0;
            double k = 0.82 + 0.20 * Math.cos((t - 0.5) * 2 * Math.PI) * -1;
            double gl = 150 * Math.exp(-Math.pow((t - 0.30) / 0.028, 2)) + 60 * Math.exp(-Math.pow((t - 0.72) / 0.012, 2));
            k *= 1 + (hash(x, y) - 0.5) * 0.04 + (vnoise(x / 40.0, y / 90.0) - 0.5) * 0.10;
            o.setRGB(x, y, argb & 0xFF000000 | c((argb >> 16 & 255) * k + gl) << 16 | c((argb >> 8 & 255) * k + gl) << 8 | c((argb & 255) * k + gl));
        }
    }

    static BufferedImage bottle(BufferedImage s, String name, boolean empty) {
        BufferedImage o = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        int liquid = px(s, 2, 1), neck = px(s, 33, 2), band = px(s, 36, 12), cap = px(s, 50, 2), disc = px(s, 49, 17);
        glass(o, 0, 0, 256, 384, liquid, 128, 0);
        glass(o, 256, 0, 128, 256, neck, 64, 0.1);
        Graphics2D g = gfx(o);
        // étiquette papier
        int bg = px(s, 1, 22), top = 22, bot = 22;
        while (top > 1 && px(s, 1, top - 1) == bg) top--;
        while (bot < 46 && px(s, 1, bot + 1) == bg) bot++;
        int edge = px(s, 1, top - 1);
        int ly = (top - 1) * 8, lh = (bot - top + 3) * 8;
        g.setColor(col(bg)); g.fillRect(0, ly, 256, lh);
        g.setColor(col(edge)); g.fillRect(0, ly, 256, 8); g.fillRect(0, ly + lh - 8, 256, 8);
        AffineTransform tr = g.getTransform();
        g.translate(128, ly + lh / 2.0); g.scale(Math.min(1, (lh - 16) / 170.0), Math.min(1, (lh - 16) / 170.0)); g.translate(-128, -192);
        int lum = (bg >> 16 & 255) + (bg >> 8 & 255) + (bg & 255);
        Color ink = lum > 450 ? shade(edge == bg || ((edge >> 16 & 255) + (edge >> 8 & 255) + (edge & 255)) > 450 ? 0xFF33261A : edge, 0.85) : new Color(252, 248, 236);
        Color gold = new Color(196, 160, 82);
        g.setColor(gold); g.setStroke(new BasicStroke(2.5f)); g.draw(new RoundRectangle2D.Double(66, 114, 124, 156, 14, 14));
        g.setColor(ink);
        String[] words = name.split("\\|");
        g.fill(new Ellipse2D.Double(118, 124, 20, 20));
        g.setColor(gold); g.fill(new Ellipse2D.Double(122, 128, 12, 12));
        g.setColor(ink);
        for (int i = 0; i < words.length; i++) {
            double size = 36;
            Font f = font("Georgia", Font.BOLD, size);
            while (g.getFontMetrics(f).stringWidth(words[i]) > 114) f = font("Georgia", Font.BOLD, --size);
            g.setFont(f);
            g.drawString(words[i], (float) (128 - g.getFontMetrics().stringWidth(words[i]) / 2.0), (float) (words.length == 1 ? 196 : 180 + i * 36));
        }
        g.setStroke(new BasicStroke(2f)); g.drawLine(84, 230, 172, 230);
        g.setFont(font("Georgia", Font.ITALIC, 15));
        g.drawString("La Papeterie", (float) (128 - g.getFontMetrics().stringWidth("La Papeterie") / 2.0), 250);
        g.setTransform(tr);
        // collerette du goulot
        if (band != neck) {
            g.setColor(col(band)); g.fillRect(256, 80, 128, 62);
            g.setColor(gold); g.fillRect(256, 80, 128, 4); g.fillRect(256, 138, 128, 4);
        }
        // capsule striée
        for (int x = 384; x < 512; x++) {
            double r = 0.80 + 0.35 * Math.abs(Math.sin((x - 384) * Math.PI / 12.8)) + ((x - 384) % 64 < 10 ? 0.22 : 0);
            g.setColor(shade(cap, r)); g.fillRect(x, 0, 1, 128);
        }
        g.setColor(shade(cap, 1.35)); g.fillRect(384, 0, 128, 7); g.setColor(shade(cap, 0.55)); g.fillRect(384, 112, 128, 5);
        // dessus / fond
        g.setColor(col(px(s, 62, 18))); g.fillRect(384, 128, 128, 128);
        g.setPaint(new RadialGradientPaint(432, 176, 86, new float[]{0f, 0.55f, 1f}, new Color[]{shade(disc, 1.45), col(disc), shade(disc, 0.65)}));
        g.fill(new Ellipse2D.Double(392, 136, 112, 112));
        g.setColor(shade(disc, 1.3)); g.setStroke(new BasicStroke(4f)); g.draw(new Ellipse2D.Double(408, 152, 80, 80));
        g.dispose();
        // grain du papier
        for (int y = ly + 8; y < ly + lh - 8; y++) for (int x = 0; x < 256; x++) {
            int p = o.getRGB(x, y);
            double k = 1 + (hash(x + 7, y) - 0.5) * 0.06 + (vnoise(x / 7.0, y / 7.0) - 0.5) * 0.05 - 0.14 * Math.pow(Math.sin((x - 128) * Math.PI / 256), 2);
            o.setRGB(x, y, p & 0xFF000000 | c((p >> 16 & 255) * k) << 16 | c((p >> 8 & 255) * k) << 8 | c((p & 255) * k));
        }
        return o;
    }

    /** Micro : même déplié, métal brossé sur le corps, maille sur les parties claires, voyant bleu lumineux. */
    static BufferedImage mic(BufferedImage s) {
        int w = 512, h = 2048;
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int p = s.getRGB(x / 8, y / 8);
            if (p >>> 24 == 0) continue;
            int r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
            double fx = (x % 8 + 0.5) / 8, fy = (y % 8 + 0.5) / 8, k = 1;
            boolean blue = b > r + 60, light = (r + g + b) > 300;
            if (blue) k = 1.0 + 0.5 * Math.sin(Math.PI * fy);
            else {
                k += (hash(x / 6, y) - 0.5) * 0.14 + 0.22 * Math.exp(-Math.pow((fy - 0.3) / 0.16, 2)) - 0.10 * fy;
                if (light) k += ((x + y) % 6 < 2 || (x - y + 6000) % 6 < 2) ? 0.16 : -0.14;
                if (fx < 0.08) k -= 0.10;
            }
            o.setRGB(x, y, p & 0xFF000000 | c(r * k) << 16 | c(g * k) << 8 | c(b * k));
        }
        return o;
    }

    public static void main(String[] a) throws Exception {
        File in = new File(a[0]), out = new File(a[1], "drink");
        out.mkdirs();
        Map<String, String> names = Map.ofEntries(Map.entry("biere", "BIÈRE"), Map.entry("champagne", "CHAMPAGNE"), Map.entry("cola", "COLA"),
                Map.entry("grenadine", "SIROP|GRENADINE"), Map.entry("jus_orange", "JUS|D'ORANGE"), Map.entry("jus_pomme", "JUS DE|POMME"),
                Map.entry("limonade", "LIMONADE"), Map.entry("pastis", "PASTIS"), Map.entry("rhum", "RHUM"), Map.entry("soda_orange", "SODA|ORANGE"),
                Map.entry("vodka", "VODKA"), Map.entry("whisky", "WHISKY|N°7"));
        int n = 0;
        for (var e : names.entrySet()) for (String suf : new String[]{"", "_empty"}) {
            String f = "bottle_" + e.getKey() + suf + ".png";
            ImageIO.write(bottle(ImageIO.read(new File(in, "drink/" + f)), e.getValue(), !suf.isEmpty()), "png", new File(out, f));
            n++;
        }
        ImageIO.write(mic(ImageIO.read(new File(in, "microphone.png"))), "png", new File(a[1], "microphone.png"));
        System.out.println(n + " bouteilles + micro");
    }
}
