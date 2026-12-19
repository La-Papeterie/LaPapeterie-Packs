import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * CD des platines DJ (dj_cd.png) : disque sur fond transparent, centré (centre image = axe de rotation),
 * bord inscrit dans l'image, trou central transparent. Calcul procédural à chaque taille, comme SpeakerGen.
 * Usage : java DiscGen <sortie>  ->  <sortie>/{32,64,128,256,512,real}/dj_cd.png
 */
public class DiscGen {
    static double sm(double a, double b, double x) { double t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

    /** {r,g,b,alpha} ; r = rayon 0..1 (bord), th = angle. */
    static double[] color(double r, double th, boolean real) {
        if (r > 0.985 || r < 0.125) return new double[]{0, 0, 0, 0};
        if (r < 0.375) {                                   // moyeu : plastique clair + anneaux
            double v = 186;
            if (r < 0.155) v = 232;                        // lèvre du trou
            else if (r > 0.25 && r < 0.285) v = 226;       // anneau de gerbage
            else if (r > 0.285 && r < 0.30) v = 140;
            v += 22 * Math.cos(2 * (th + 0.8));
            if (r > 0.35) v = 222 + 24 * Math.cos(2 * (th + 0.8));
            return new double[]{v - 4, v, v + 5, 1};
        }
        // zone gravée : argent + reflets irisés en deux lobes opposés
        double lobe = Math.pow(Math.abs(Math.cos(th + 0.75)), 6), lobe2 = Math.pow(Math.abs(Math.cos(th - 0.55)), 16);
        double base = 166 + 46 * Math.cos(2 * (th + 0.75)) + 14 * (r - 0.65);
        double hue = ((th + 0.75) / Math.PI * 2.0 + r * 1.4) % 1.0;
        if (hue < 0) hue += 1;
        int rgb = Color.HSBtoRGB((float) hue, real ? 0.55f : 0.65f, 1f);
        double k = (real ? 0.55 : 0.65) * Math.max(lobe, lobe2 * 0.8);
        double R = base * (1 - k) + (rgb >> 16 & 255) * k, G = base * (1 - k) + (rgb >> 8 & 255) * k, B = base * (1 - k) + (rgb & 255) * k;
        double spec = 70 * Math.pow(Math.abs(Math.cos(th + 0.75)), 40);
        double groove = (real ? 5 : 3) * Math.sin(r * 260) + 9 * sm(0.006, 0.0, Math.abs(r - 0.60)) + 9 * sm(0.006, 0.0, Math.abs(r - 0.78));
        R += spec + groove; G += spec + groove; B += spec + groove;
        if (r > 0.955) { double e = 120 + 110 * Math.abs(Math.cos(th + 0.75)); R = e - 6; G = e; B = e + 8; }  // tranche
        return new double[]{R, G, B, 1};
    }

    static int cl(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    static BufferedImage render(int n, boolean real) {
        BufferedImage im = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        int ss = n <= 128 ? 6 : 3;
        for (int py = 0; py < n; py++) for (int px = 0; px < n; px++) {
            double R = 0, G = 0, B = 0, A = 0;
            for (int sy = 0; sy < ss; sy++) for (int sx = 0; sx < ss; sx++) {
                double x = ((px + (sx + 0.5) / ss) / n - 0.5) * 2, y = ((py + (sy + 0.5) / ss) / n - 0.5) * 2;
                double[] c = color(Math.hypot(x, y), Math.atan2(y, x), real);
                R += c[0] * c[3]; G += c[1] * c[3]; B += c[2] * c[3]; A += c[3];
            }
            if (A > 0) im.setRGB(px, py, cl(255 * A / (ss * ss)) << 24 | cl(R / A) << 16 | cl(G / A) << 8 | cl(B / A));
        }
        return im;
    }

    public static void main(String[] a) throws Exception {
        for (String nm : new String[]{"32", "64", "128", "256", "512", "real"}) {
            boolean real = nm.equals("real");
            File d = new File(a[0], nm);
            d.mkdirs();
            ImageIO.write(render(real ? 512 : Integer.parseInt(nm), real), "png", new File(d, "dj_cd.png"));
        }
    }
}
