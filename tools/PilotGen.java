import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Pilote « réaliste 512 » : rendu procédural avec relief, ombres, occlusion ambiante et reflets.
 * Chaque forme est une fonction de distance (SDF) + un profil de hauteur ; l'image finale est éclairée pixel par pixel.
 * Usage : java PilotGen <dossier-sortie>   (produit airpods.png et dj_top.png)
 */
public class PilotGen {
    static final int N = 512;

    interface Sdf { double d(double x, double y); }
    interface Prof { double p(double depth, double x, double y); }

    static class Canvas {
        float[] h = new float[N * N], r = new float[N * N], g = new float[N * N], b = new float[N * N];
        boolean wrap = false;
        int w(int v) { return wrap ? Math.floorMod(v, N) : Math.max(0, Math.min(N - 1, v)); }
        float[] spec = new float[N * N], a = new float[N * N], gr = new float[N * N], gg = new float[N * N], gb = new float[N * N];

        void fill(int rgb, double sp) {
            for (int i = 0; i < N * N; i++) { r[i] = rgb >> 16 & 255; g[i] = rgb >> 8 & 255; b[i] = rgb & 255; spec[i] = (float) sp; a[i] = 1; }
        }

        void shape(Sdf f, Prof p, double z0, int rgb, double sp) {
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
                double d = f.d(x + 0.5, y + 0.5);
                double cov = Math.max(0, Math.min(1, 0.5 - d));
                if (cov <= 0) continue;
                double top = z0 + p.p(Math.max(0, -d), x, y);
                int i = y * N + x;
                if (top + 1e-6 >= h[i] || cov < 1 && top >= h[i] - 2) {
                    h[i] = (float) (h[i] + (top - h[i]) * cov);
                    r[i] += ((rgb >> 16 & 255) - r[i]) * cov; g[i] += ((rgb >> 8 & 255) - g[i]) * cov; b[i] += ((rgb & 255) - b[i]) * cov;
                    spec[i] += (sp - spec[i]) * cov;
                    a[i] = (float) Math.max(a[i], cov);
                }
            }
        }

        /** Creux (rainure) : abaisse la hauteur et assombrit. */
        void groove(Sdf f, double depth, double bevel, int rgb) {
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
                double d = f.d(x + 0.5, y + 0.5);
                double cov = Math.max(0, Math.min(1, 0.5 - d));
                if (cov <= 0) continue;
                double t = Math.min(1, Math.max(0, -d) / bevel);
                int i = y * N + x;
                h[i] -= (float) (depth * Math.sqrt(1 - (1 - t) * (1 - t)) * cov);
                r[i] += ((rgb >> 16 & 255) - r[i]) * cov * 0.9; g[i] += ((rgb >> 8 & 255) - g[i]) * cov * 0.9; b[i] += ((rgb & 255) - b[i]) * cov * 0.9;
                spec[i] *= (float) (1 - 0.7 * cov);
            }
        }

        void glow(double cx, double cy, double rad, double R, double G, double B, double k) {
            int x0 = (int) Math.max(0, cx - rad * 3), x1 = (int) Math.min(N - 1, cx + rad * 3);
            int y0 = (int) Math.max(0, cy - rad * 3), y1 = (int) Math.min(N - 1, cy + rad * 3);
            for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
                double d2 = ((x - cx) * (x - cx) + (y - cy) * (y - cy)) / (rad * rad);
                double w = k * Math.exp(-d2 * 1.2);
                int i = y * N + x;
                gr[i] += (float) (R * w); gg[i] += (float) (G * w); gb[i] += (float) (B * w);
            }
        }

        float[] blur(float[] src, int rad) {
            float[] t = new float[N * N], o = new float[N * N];
            for (int pass = 0; pass < 2; pass++) {
                float[] in = pass == 0 ? src : o;
                for (int y = 0; y < N; y++) {
                    double s = 0; int cnt = 0;
                    for (int x = -rad; x <= rad; x++) { int xx = w(x); s += in[y * N + xx]; cnt++; }
                    for (int x = 0; x < N; x++) {
                        t[y * N + x] = (float) (s / cnt);
                        int add = w(x + rad + 1), sub = w(x - rad);
                        s += in[y * N + add] - in[y * N + sub];
                    }
                }
                for (int x = 0; x < N; x++) {
                    double s = 0; int cnt = 0;
                    for (int y = -rad; y <= rad; y++) { int yy = w(y); s += t[yy * N + x]; cnt++; }
                    for (int y = 0; y < N; y++) {
                        o[y * N + x] = (float) (s / cnt);
                        int add = w(y + rad + 1), sub = w(y - rad);
                        s += t[add * N + x] - t[sub * N + x];
                    }
                }
            }
            return o;
        }

        BufferedImage render(boolean alpha) {
            float[] hb = blur(h, 7);
            double lx = -0.45, ly = -0.55, lz = 0.70, ll = Math.sqrt(lx * lx + ly * ly + lz * lz);
            lx /= ll; ly /= ll; lz /= ll;
            double hx = lx, hy = ly, hz = lz + 1, hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
            hx /= hl; hy /= hl; hz /= hl;
            double lxy = Math.hypot(lx, ly);
            BufferedImage img = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
                int i = y * N + x;
                double gx = (h[y * N + w(x + 1)] - h[y * N + w(x - 1)]) / 2.0;
                double gy = (h[w(y + 1) * N + x] - h[w(y - 1) * N + x]) / 2.0;
                double nl = Math.sqrt(gx * gx + gy * gy + 1);
                double nx = -gx / nl, ny = -gy / nl, nz = 1 / nl;
                double diff = Math.max(0, nx * lx + ny * ly + nz * lz);
                double ao = Math.max(0.45, Math.min(1, 1 - (hb[i] - h[i]) * 0.035));
                // ombre portée douce
                double sh = 1;
                for (int k = 1; k <= 18; k++) {
                    double sx = x + lx / lxy * k * 1.6, sy = y + ly / lxy * k * 1.6;
                    if (!wrap && (sx < 0 || sy < 0 || sx >= N - 1 || sy >= N - 1)) break;
                    double hh = h[w((int) Math.floor(sy)) * N + w((int) Math.floor(sx))];
                    double ray = h[i] + k * 1.6 * (lz / lxy);
                    if (hh > ray + 0.3) { sh = 0.55; break; }
                }
                double sp = Math.pow(Math.max(0, nx * hx + ny * hy + nz * hz), 70) * spec[i] * 1.1
                        + Math.pow(Math.max(0, nx * hx + ny * hy + nz * hz), 9) * spec[i] * 0.16;
                double lit = (0.38 * ao + 0.85 * diff * sh * ao);
                double R = r[i] * lit + 255 * sp * sh + gr[i];
                double G = g[i] * lit + 255 * sp * sh + gg[i];
                double B = b[i] * lit + 255 * sp * sh + gb[i];
                int al = alpha ? (int) Math.round(Math.min(1, a[i]) * 255) : 255;
                img.setRGB(x, y, al << 24 | c(R) << 16 | c(G) << 8 | c(B));
            }
            return img;
        }
    }

    static int c(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    static double hash(int x, int y) {
        int hh = x * 374761393 + y * 668265263;
        hh = (hh ^ (hh >>> 13)) * 1274126177;
        return ((hh ^ (hh >>> 16)) & 0xFFFF) / 65535.0;
    }

    static double vnoise(double x, double y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        double a = hash(xi, yi), b = hash(xi + 1, yi), cc = hash(xi, yi + 1), d = hash(xi + 1, yi + 1);
        return a + (b - a) * fx + (cc - a) * fy + (a - b - cc + d) * fx * fy;
    }

    // ---- SDF
    static Sdf circle(double cx, double cy, double r) { return (x, y) -> Math.hypot(x - cx, y - cy) - r; }

    static Sdf rrect(double cx, double cy, double w, double h, double rad) {
        return (x, y) -> {
            double qx = Math.abs(x - cx) - (w / 2 - rad), qy = Math.abs(y - cy) - (h / 2 - rad);
            return Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - rad;
        };
    }

    static Sdf capsule(double x1, double y1, double x2, double y2, double r) {
        return (x, y) -> {
            double dx = x2 - x1, dy = y2 - y1, t = Math.max(0, Math.min(1, ((x - x1) * dx + (y - y1) * dy) / (dx * dx + dy * dy)));
            return Math.hypot(x - (x1 + dx * t), y - (y1 + dy * t)) - r;
        };
    }

    // ---- profils
    static Prof round(double height, double bevel) {
        return (d, x, y) -> { double t = Math.min(1, d / bevel); return height * Math.sqrt(1 - (1 - t) * (1 - t)); };
    }

    static Prof dome(double rad, double height) {
        return (d, x, y) -> { double t = Math.min(1, d / rad); return height * Math.sqrt(1 - (1 - t) * (1 - t)); };
    }

    // ================================================================= AirPods (objet en main)
    static BufferedImage airpods() {
        Canvas cv = new Canvas();
        int white = 0xE4E4E0;
        // boîtier
        cv.shape(rrect(256, 380, 330, 210, 74), round(62, 46), 0, white, 0.95);
        // couvercle : fente et charnière
        cv.groove(rrect(256, 340, 318, 3.2, 1.5), 5, 1.6, 0x8A8A86);
        cv.groove(rrect(256, 337, 60, 5, 2.5), 3, 2, 0xB5B5B1);
        // voyant
        cv.shape(circle(256, 372, 5.5), dome(5.5, 2), 56, 0x66FF88, 0.4);
        cv.glow(256, 372, 12, 90, 255, 130, 0.6);
        // écouteurs : tiges puis têtes
        for (int s = -1; s <= 1; s += 2) {
            double cx = 256 + s * 74;
            cv.shape(capsule(cx + s * 6, 188, cx - s * 1, 292, 16), round(16, 16), 40, white, 0.95);
            cv.shape(circle(cx, 178, 50), dome(50, 46), 36, white, 0.95);
            cv.shape(circle(cx - s * 4, 214, 9), dome(9, 2), 70, 0x2C2C2E, 0.5);       // grille haut-parleur
            cv.shape(circle(cx + s * 20, 150, 4.5), dome(4.5, 2), 80, 0x2A2A2C, 0.4);  // capteur
            cv.shape(circle(cx + s * 8, 262, 3.5), dome(3.5, 1.5), 56, 0x2A2A2C, 0.4); // micro de la tige
        }
        return cv.render(true);
    }

    // ================================================================= Table de DJ (dessus)
    static void knob(Canvas cv, double cx, double cy, double rad, double angle) {
        Prof p = (d, x, y) -> {
            double ang = Math.atan2(y - cy, x - cx);
            double base = d < 3 ? 9.0 * d / 3 : 9.0 + 0.06 * Math.min(d - 3, 12);
            double ridge = d < 6 ? 0.9 * Math.sin(ang * 36) * (1 - d / 6) : 0;
            return base + ridge;
        };
        cv.shape(circle(cx, cy, rad), p, 3, 0x161618, 0.35);
        cv.shape(circle(cx, cy, rad * 0.58), round(2.5, 2.5), 12.5, 0xA9ABB2, 0.9);          // capuchon alu
        double ca = Math.cos(angle), sa = Math.sin(angle);
        Sdf bar = (x, y) -> {
            double dx = x - cx, dy = y - cy, u = dx * ca + dy * sa, v = -dx * sa + dy * ca;
            double qx = Math.abs(u - rad * 0.56) - rad * 0.30, qy = Math.abs(v) - 1.4;
            return Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0);
        };
        cv.shape(bar, round(0.8, 0.8), 15, 0xF4F4F4, 0.2);
    }

    static void led(Canvas cv, double cx, double cy, int rgb, boolean lit) {
        int dark = ((rgb >> 16 & 255) / 5) << 16 | ((rgb >> 8 & 255) / 5) << 8 | (rgb & 255) / 5;
        cv.shape(circle(cx, cy, 5.5), dome(5.5, 3.2), 3, lit ? rgb : dark, lit ? 0.7 : 0.5);
        if (lit) cv.glow(cx, cy, 11, (rgb >> 16 & 255), (rgb >> 8 & 255), (rgb & 255), 0.55);
    }

    static BufferedImage djTop() {
        Canvas cv = new Canvas();
        cv.fill(0x232427, 0.45);
        // métal brossé du plateau
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double n = vnoise(x * 0.012, y * 1.9) * 0.6 + vnoise(x * 0.05, y * 3.4) * 0.4;
            int i = y * N + x;
            double f = 0.80 + 0.40 * n;
            cv.r[i] *= f; cv.g[i] *= f; cv.b[i] *= f;
            cv.h[i] += (float) (n * 0.8);
        }
        // plaque du mélangeur
        cv.shape(rrect(256, 256, 156, 504, 12), round(3.2, 3), 0, 0x16171A, 0.55);
        for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
            double cx = 256 + sx * 68, cy = 256 + sy * 238;
            cv.shape(circle(cx, cy, 5.5), round(2, 2), 3.2, 0x9A9CA3, 0.9);
            cv.groove(rrect(cx, cy, 8, 1.6, 0.8), 1.5, 0.8, 0x303034);
        }
        // potentiomètres : 4 rangées x 2
        double[] ky = {44, 90, 136, 182};
        double[] ang = {-0.9, 0.3, -0.2, 0.7, -0.5, 0.1, 0.9, -0.1};
        for (int row = 0; row < 4; row++) { knob(cv, 218, ky[row], 19, ang[row * 2] - 1.2); knob(cv, 294, ky[row], 19, ang[row * 2 + 1] - 1.2); }
        // vumètres à LED
        int[] cols = {0xFF3B30, 0xFF3B30, 0xFFC21A, 0xFFC21A, 0xFFC21A, 0x32D74B, 0x32D74B, 0x32D74B, 0x32D74B, 0x32D74B, 0x32D74B};
        for (int i = 0; i < cols.length; i++) {
            double y = 40 + i * 15.5;
            led(cv, 246, y, cols[i], i >= 2);
            led(cv, 266, y, cols[i], i >= 4);
        }
        // faders de voie : rainure, graduations, curseur
        for (int s = -1; s <= 1; s += 2) {
            double fx = 256 + s * 36;
            cv.groove(rrect(fx, 308, 8, 150, 4), 4, 3, 0x050506);
            for (int t = 0; t <= 10; t++) {
                double ty = 236 + t * 14.4;
                cv.shape(rrect(fx + s * 18, ty, t % 5 == 0 ? 11 : 6, 1.8, 0.8), round(0.4, 0.4), 3.2, 0xB5B7BE, 0.2);
            }
            double cy = s < 0 ? 292 : 330;
            cv.shape(rrect(fx, cy, 30, 20, 4), round(8, 4), 3.2, 0x2B2C31, 0.85);
            cv.shape(rrect(fx, cy, 24, 2.2, 1), round(0.7, 0.7), 11.2, 0xF4F4F4, 0.2);
            cv.shape(rrect(fx, cy, 30, 20, 4), (d, x, y) -> 0, 3.2, 0x2B2C31, 0.85);
        }
        // bouton central
        knob(cv, 256, 306, 14, 0.4);
        // boutons
        cv.shape(rrect(220, 410, 30, 22, 4), round(5, 3), 3.2, 0x3CFF6A, 0.6);
        cv.glow(220, 410, 20, 60, 255, 100, 0.55);
        cv.shape(rrect(292, 410, 30, 22, 4), round(5, 3), 3.2, 0x1B1C1F, 0.5);
        // crossfader
        cv.groove(rrect(256, 462, 112, 8, 4), 4, 3, 0x050506);
        for (int t = 0; t <= 8; t++) cv.shape(rrect(200 + t * 14, 482, 1.8, t % 4 == 0 ? 10 : 6, 0.8), round(0.4, 0.4), 3.2, 0xB5B7BE, 0.2);
        cv.shape(rrect(256, 462, 20, 34, 4), round(9, 4), 3.2, 0x2B2C31, 0.85);
        cv.shape(rrect(256, 462, 2.2, 26, 1), round(0.7, 0.7), 12.2, 0xF4F4F4, 0.2);
        return cv.render(false);
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        ImageIO.write(airpods(), "png", new File(out, "airpods.png"));
        ImageIO.write(djTop(), "png", new File(out, "dj_top.png"));
        System.out.println("ok");
    }
}
