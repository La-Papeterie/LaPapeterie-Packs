import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Outils « handheld » Multimédia en 512x512 (bâton diagonal bas-gauche -> tête haut-droite). 1 unité d'item = 32 px. */
public class ToolGen extends CardGen {
    static final double U = 32;

    static Sdf poly(double[] xs, double[] ys) {
        return (x, y) -> {
            double best = 1e9; boolean in = false; int n = xs.length;
            for (int i = 0, j = n - 1; i < n; j = i++) {
                double ax = xs[j], ay = ys[j], bx = xs[i], by = ys[i], dx = bx - ax, dy = by - ay;
                double t = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
                best = Math.min(best, Math.hypot(x - ax - dx * t, y - ay - dy * t));
                if ((ys[i] > y) != (ys[j] > y) && x < (xs[j] - xs[i]) * (y - ys[i]) / (ys[j] - ys[i]) + xs[i]) in = !in;
            }
            return in ? -best : best;
        };
    }

    static Sdf rot(Sdf f, double cx, double cy, double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return (x, y) -> { double dx = x - cx, dy = y - cy; return f.d(cx + dx * c + dy * s, cy - dx * s + dy * c); };
    }

    static Sdf band(double x1, double y1, double x2, double y2, double r, double t0, double t1) {
        double len = Math.hypot(x2 - x1, y2 - y1), ux = (x2 - x1) / len, uy = (y2 - y1) / len;
        return (x, y) -> {
            double al = (x - x1) * ux + (y - y1) * uy, pe = -(x - x1) * uy + (y - y1) * ux;
            return Math.max(Math.abs(al - (t0 + t1) / 2) - (t1 - t0) / 2, Math.abs(pe) - r);
        };
    }

    static void paint(Canvas cv, Sdf f, int rgb, double sp, double k) {
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double cov = Math.max(0, Math.min(1, 0.5 - f.d(x + .5, y + .5))) * k;
            if (cov <= 0) continue;
            int i = y * N + x;
            cv.r[i] += ((rgb >> 16 & 255) - cv.r[i]) * cov; cv.g[i] += ((rgb >> 8 & 255) - cv.g[i]) * cov; cv.b[i] += ((rgb & 255) - cv.b[i]) * cov;
            cv.spec[i] += (sp - cv.spec[i]) * cov;
        }
    }

    /** Bâton de bois : tube + veinage le long de l'axe. */
    static void woodStick(Canvas cv, double x1, double y1, double x2, double y2, double r) {
        cv.shape(capsule(x1, y1, x2, y2, r), round(r, r), 0, 0x8A5A2E, 0.35);
        double len = Math.hypot(x2 - x1, y2 - y1), ux = (x2 - x1) / len, uy = (y2 - y1) / len;
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double al = (x - x1) * ux + (y - y1) * uy, pe = -(x - x1) * uy + (y - y1) * ux;
            if (al < -r || al > len + r || Math.abs(pe) > r) continue;
            int i = y * N + x;
            if (cv.a[i] < 0.5) continue;
            double v = vnoise(pe / 2.5, al / 55.0) * 0.6 + vnoise(pe / 1.2, al / 14.0) * 0.4 - 0.5;
            double k = 1 + v * 0.55;
            cv.r[i] *= (float) k; cv.g[i] *= (float) (k * 0.98); cv.b[i] *= (float) (k * 0.95);
            cv.h[i] += (float) (v * 0.8);
        }
    }

    /** Tige métallique sombre avec stries de prise. */
    static void metalRod(Canvas cv, double x1, double y1, double x2, double y2, double r, int rgb, int rings) {
        cv.shape(capsule(x1, y1, x2, y2, r), round(r, r), 0, rgb, 0.65);
        double len = Math.hypot(x2 - x1, y2 - y1);
        for (int k = 0; k < rings; k++) {
            double t = 20 + k * 13;
            if (t > len * 0.5) break;
            cv.groove(band(x1, y1, x2, y2, r, t, t + 4), 2.5, 1.5, mix(rgb, 0, 0.6));
        }
    }

    static int mix(int a, int b, double t) {
        return c((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t) << 16 | c((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t) << 8 | c((a & 255) * (1 - t) + (b & 255) * t);
    }

    // ------------------------------------------------------------ config_tool
    static BufferedImage config() {
        Canvas cv = new Canvas();
        metalRod(cv, 22, 494, 316, 214, 26, 0x2E3036, 9);
        cv.shape(rrect(394, 134, 190, 190, 28), round(16, 20), 4, 0x16171B, 0.7);
        cv.shape(rrect(394, 134, 154, 154, 14), round(2, 3), 22, 0x060607, 0.9);
        int[][] col = {{0xE8222B, 0xF28A1E, 0xF6D31B, 0x3CC447}, {0x23A6EA, 0x9B45E0, 0x2D6FF0, 0xF28A1E}, {0xF6D31B, 0x3CC447, 0x23A6EA, 0x9B45E0}, {0xE8222B, 0xF28A1E, 0xF6D31B, 0x3CC447}};
        for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) {
            double cx = 394 + (c - 1.5) * 36, cy = 134 + (r - 1.5) * 36;
            int rgb = col[r][c];
            cv.shape(rrect(cx, cy, 30, 30, 6), round(5, 6), 24, rgb, 0.8);
            cv.glow(cx, cy, 20, (rgb >> 16 & 255) * 0.5, (rgb >> 8 & 255) * 0.5, (rgb & 255) * 0.5, 0.55);
        }
        return cv.render(true);
    }

    // ------------------------------------------------------------ sound_tool
    static BufferedImage sound() {
        Canvas cv = new Canvas();
        metalRod(cv, 80, 456, 262, 296, 20, 0x30333B, 7);
        cv.shape(rrect(345, 205, 164, 198, 20), round(18, 14), 4, 0x6B7584, 0.7);
        cv.shape(rrect(345, 205, 128, 162, 14), round(3, 4), 26, 0x4B5260, 0.6);
        cv.groove(circle(345, 205, 54), 12, 22, 0x0E1014);
        cv.shape(circle(345, 205, 36), dome(36, 12), 18, 0x555A68, 0.8);
        cv.shape(circle(345, 205, 11), dome(11, 5), 26, 0x5A5F6C, 0.95);
        for (int k = 0; k < 3; k++) { final double rr0 = 44 + k * 4; cv.groove((x, y) -> Math.abs(Math.hypot(x - 345, y - 205) - rr0) - 0.8, 1.5, 1, 0x050608); }
        for (double[] sc : new double[][]{{-52, -78}, {52, -78}, {-52, 78}, {52, 78}})
            cv.shape(circle(345 + sc[0] * 1.15, 205 + sc[1] * 1.12, 5), dome(5, 2), 28, 0x9AA3B2, 0.9);
        for (double R : new double[]{104, 138}) {
            Sdf arc = (x, y) -> {
                double ang = Math.atan2(y - 205, x - 345);
                if (Math.abs(ang) <= 0.66) return Math.abs(Math.hypot(x - 345, y - 205) - R) - 6.5;
                double a = Math.signum(ang) * 0.66;
                return Math.hypot(x - (345 + R * Math.cos(a)), y - (205 + R * Math.sin(a))) - 6.5;
            };
            cv.shape(arc, round(6, 6), 10, 0x45BDF5, 0.7);
            for (int k = -4; k <= 4; k++) { double a = k * 0.16; cv.glow(345 + R * Math.cos(a), 205 + R * Math.sin(a), 12, 40, 150, 240, 0.35); }
        }
        return cv.render(true);
    }

    // ------------------------------------------------------------ outil_voirie
    static BufferedImage voirie() {
        Canvas cv = new Canvas();
        woodStick(cv, 76, 462, 286, 262, 14);
        cv.shape(rrect(368, 266, 190, 32, 6), round(10, 8), 0, 0x1B1B1D, 0.3);
        Sdf cone = poly(new double[]{296, 440, 382, 354}, new double[]{254, 254, 34, 34});
        cv.shape(cone, round(48, 75), 8, 0xF0641E, 0.45);
        for (double[] b : new double[][]{{112, 142}, {182, 216}}) {
            Sdf bd = (x, y) -> Math.max(cone.d(x, y) + 1.5, Math.abs(y - (b[0] + b[1]) / 2) - (b[1] - b[0]) / 2);
            paint(cv, bd, 0xF2F2EE, 0.8, 1);
        }
        paint(cv, (x, y) -> Math.max(cone.d(x, y) + 1.5, Math.abs(y - 246) - 8), 0xB84C16, 0.4, 0.6);
        return cv.render(true);
    }

    // ------------------------------------------------------------ outil_adresse
    static BufferedImage adresse() {
        Canvas cv = new Canvas();
        woodStick(cv, 76, 462, 290, 250, 14);
        double a = -0.17, cx = 360, cy = 160;
        cv.shape(rot(rrect(cx, cy, 232, 158, 16), cx, cy, a), round(10, 8), 6, 0xECECEA, 0.8);
        cv.shape(rot(rrect(cx, cy, 196, 122, 10), cx, cy, a), round(2, 3), 24, 0x0C3283, 0.4);
        { Sdf fr = rot(rrect(cx, cy, 208, 134, 12), cx, cy, a); cv.groove((x, y) -> Math.abs(fr.d(x, y)) - 1.5, 2, 1.2, 0xC9CFDD); }
        for (double[] s : new double[][]{{-92, -56}, {92, -56}, {-92, 56}, {92, 56}}) {
            double c = Math.cos(a), sn = Math.sin(a);
            cv.shape(circle(cx + s[0] * c - s[1] * sn, cy + s[0] * sn + s[1] * c, 6), dome(6, 3), 16, 0xB8BCC6, 0.95);
        }
        BufferedImage m = newPrint();
        Graphics2D g = gfx(m);
        g.setColor(Color.WHITE); g.setFont(font("Arial Black", Font.PLAIN, 104));
        g.rotate(a, cx, cy);
        FontMetrics fm = g.getFontMetrics();
        g.drawString("12", (float) (cx - fm.stringWidth("12") / 2.0), (float) (cy + 37));
        g.dispose();
        emboss(cv, m, 4, 0xF4F4F4, 0.85);
        return cv.render(true);
    }

    // ------------------------------------------------------------ zone_meteo
    static BufferedImage meteo() {
        Canvas cv = new Canvas();
        woodStick(cv, 76, 478, 330, 222, 13);
        cv.shape(band(76, 478, 330, 222, 13, 262, 282), round(18, 10), 3, 0xD4A93A, 0.95);
        double sx = 350, sy = 160;
        for (int k = 0; k < 8; k++) {
            double an = k * Math.PI / 4;
            cv.shape(capsule(sx + 76 * Math.cos(an), sy + 76 * Math.sin(an), sx + 106 * Math.cos(an), sy + 106 * Math.sin(an), 7), round(7, 7), 4, 0xFFC93A, 0.6);
        }
        cv.shape(circle(sx, sy, 58), dome(58, 40), 8, 0xFFB61A, 0.7);
        cv.shape(circle(sx - 8, sy - 8, 40), dome(40, 12), 36, 0xFFDD55, 0.6);
        cv.glow(sx, sy, 80, 255, 170, 30, 0.45);
        Sdf cloud = (x, y) -> Math.min(Math.min(Math.hypot(x - 366, y - 236) - 42, Math.hypot(x - 420, y - 244) - 34),
                Math.min(Math.hypot(x - 330, y - 266) - 28, Math.min(Math.hypot(x - 462, y - 270) - 28,
                        Math.max(Math.abs(x - 396) - 66, Math.abs(y - 272) - 26))));
        cv.shape(cloud, round(34, 30), 70, 0xF3F7FC, 0.35);
        paint(cv, (x, y) -> cloud.d(x, y) + 3, 0xE4ECF6, 0.3, 0.0);
        return cv.render(true);
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]); out.mkdirs();
        ImageIO.write(config(), "png", new File(out, "config_tool.png"));
        ImageIO.write(sound(), "png", new File(out, "sound_tool.png"));
        ImageIO.write(voirie(), "png", new File(out, "outil_voirie.png"));
        ImageIO.write(adresse(), "png", new File(out, "outil_adresse.png"));
        ImageIO.write(meteo(), "png", new File(out, "zone_meteo.png"));
        System.out.println("ok");
    }
}
