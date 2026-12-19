import javax.imageio.ImageIO;
import java.io.File;

/**
 * Matériaux réalistes 512x512 qui se raccordent sans couture (bruits périodiques) : cuir, feutre, velours, béton ciré,
 * bois, feuille d'or, glace, peinture poudrée… Chaque matériau produit une carte de relief + couleur + brillance,
 * éclairée par le moteur de PilotGen.Canvas.
 * Usage : java -cp ... MatGen <dossier-sortie>
 */
public class MatGen {
    static final int N = PilotGen.N;

    static double hs(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
    }

    /** Bruit de valeur périodique : fx x fy cellules sur la texture. */
    static double pn(double u, double v, int fx, int fy, int s) {
        double x = u * fx, y = v * fy;
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double dx = x - xi, dy = y - yi;
        dx = dx * dx * (3 - 2 * dx); dy = dy * dy * (3 - 2 * dy);
        int x0 = Math.floorMod(xi, fx), x1 = Math.floorMod(xi + 1, fx), y0 = Math.floorMod(yi, fy), y1 = Math.floorMod(yi + 1, fy);
        double a = hs(x0, y0, s), b = hs(x1, y0, s), c = hs(x0, y1, s), d = hs(x1, y1, s);
        return a + (b - a) * dx + (c - a) * dy + (a - b - c + d) * dx * dy;
    }

    static double pn(double u, double v, int f, int s) { return pn(u, v, f, f, s); }

    static double fbm(double u, double v, int f, int oct, int s) {
        double sum = 0, amp = 0.5, norm = 0;
        for (int o = 0; o < oct; o++) { sum += amp * pn(u, v, f << o, s + o * 17); norm += amp; amp *= 0.5; }
        return sum / norm;
    }

    /** Worley périodique : renvoie {F1, F2} en unités de cellule. */
    static double[] worley(double u, double v, int g, int s) {
        double x = u * g, y = v * g;
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double f1 = 9, f2 = 9;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            int cx = xi + i, cy = yi + j;
            int wx = Math.floorMod(cx, g), wy = Math.floorMod(cy, g);
            double px = cx + hs(wx, wy, s), py = cy + hs(wx, wy, s + 91);
            double d = Math.hypot(x - px, y - py);
            if (d < f1) { f2 = f1; f1 = d; } else if (d < f2) f2 = d;
        }
        return new double[]{f1, f2};
    }

    static double sstep(double a, double b, double x) { double t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

    interface Pix { void at(int i, double u, double v); }

    static PilotGen.Canvas make(Pix p) {
        PilotGen.Canvas cv = new PilotGen.Canvas();
        cv.wrap = true;
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x; cv.a[i] = 1;
            p.at(i, (x + 0.5) / N, (y + 0.5) / N);
        }
        return cv;
    }

    static void col(PilotGen.Canvas cv, int i, double r, double g, double b, double h, double sp) {
        cv.r[i] = (float) r; cv.g[i] = (float) g; cv.b[i] = (float) b; cv.h[i] = (float) h; cv.spec[i] = (float) sp;
    }

    /** Points aléatoires périodiques (pores, bulles) : applique fn(i, distance normalisée) autour de chaque point. */
    interface Dot { void at(int i, double t); }

    static void dots(PilotGen.Canvas cv, int count, double rmin, double rmax, int seed, Dot f) {
        for (int k = 0; k < count; k++) {
            double cx = hs(k, 1, seed) * N, cy = hs(k, 2, seed) * N, r = rmin + hs(k, 3, seed) * (rmax - rmin);
            for (int dy = (int) -Math.ceil(r); dy <= Math.ceil(r); dy++) for (int dx = (int) -Math.ceil(r); dx <= Math.ceil(r); dx++) {
                double d = Math.hypot(dx, dy) / r;
                if (d >= 1) continue;
                int x = Math.floorMod((int) cx + dx, N), y = Math.floorMod((int) cy + dy, N);
                f.at(y * N + x, d);
            }
        }
    }

    // ------------------------------------------------------------ matériaux
    static PilotGen.Canvas powder(int rgb, int seed) {
        double R = rgb >> 16 & 255, G = rgb >> 8 & 255, B = rgb & 255;
        return make((i, u, v) -> {
            double n = fbm(u, v, 64, 3, seed), m = fbm(u, v, 5, 2, seed + 5);
            double f = 0.86 + 0.28 * n + 0.10 * (m - 0.5);
            col(cv0, i, R * f, G * f, B * f, n * 1.1, 0.40);
        });
    }

    static PilotGen.Canvas cv0;

    static PilotGen.Canvas build(Pix p) { return make(p); }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        String[] names = {"device_body", "felt_black", "leather_black", "leather_red", "cabinet", "velvet_red", "velvet_purple",
                "gold_foil", "ice", "polished_concrete", "polished_concrete__rv1", "polished_concrete__rv2", "polished_concrete__rv3",
                "polished_concrete__rv4", "polished_concrete__rv5", "polished_concrete__rv6", "polished_concrete__rv7",
                "wood_dark", "wood_slat_dark", "wood_slat_light"};
        for (String nm : names) {
            PilotGen.Canvas cv = recipe(nm);
            ImageIO.write(cv.render(false), "png", new File(out, nm + ".png"));
            System.out.println("ok " + nm);
        }
    }

    static PilotGen.Canvas recipe(String nm) {
        PilotGen.Canvas cv = new PilotGen.Canvas();
        cv.wrap = true;
        int seed = nm.hashCode() & 0xFFFF;
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x; cv.a[i] = 1;
            double u = (x + 0.5) / N, v = (y + 0.5) / N;
            switch (nm) {
                case "device_body": {
                    double n = fbm(u, v, 64, 3, seed), m = fbm(u, v, 5, 2, seed + 5);
                    double f = 0.86 + 0.28 * n + 0.10 * (m - 0.5);
                    col(cv, i, 30 * f, 31 * f, 34 * f, n * 1.1, 0.40); break;
                }
                case "felt_black": {
                    double fine = pn(u, v, 320, seed), mid = pn(u, v, 90, seed + 3), fib = pn(u, v, 28, 220, seed + 9);
                    double f = 0.75 + 0.35 * mid + 0.2 * fib;
                    col(cv, i, 24 * f, 24 * f, 27 * f, fine * 1.3 + mid * 1.0 + fib * 0.6, 0.02); break;
                }
                case "leather_black": case "leather_red": {
                    double[] w = worley(u, v, 34, seed);
                    double crease = sstep(0.0, 0.42, w[1] - w[0]);
                    double tone = 0.88 + 0.24 * fbm(u, v, 12, 3, seed + 2);
                    double f = tone * (0.86 + 0.14 * crease);
                    boolean red = nm.endsWith("red");
                    col(cv, i, (red ? 112 : 22) * f, (red ? 22 : 22) * f, (red ? 26 : 25) * f, (red ? 0.6 : 1) * (1.7 * crease + pn(u, v, 200, seed) * 0.6 + pn(u, v, 70, seed + 1) * 0.5), red ? 0.22 : 0.5); break;
                }
                case "cabinet": {
                    double[] w = worley(u, v, 110, seed);
                    double crease = sstep(0.0, 0.2, w[1] - w[0]);
                    double f = (0.85 + 0.3 * pn(u, v, 40, seed + 4)) * (0.75 + 0.25 * crease);
                    col(cv, i, 19 * f, 19 * f, 21 * f, 1.1 * crease + pn(u, v, 300, seed) * 0.3, 0.26); break;
                }
                case "velvet_red": case "velvet_purple": {
                    boolean red = nm.endsWith("red");
                    double soft = fbm(u, v, 5, 3, seed), streak = pn(u, v, 3, 40, seed + 7), fib = pn(u, v, 260, seed + 2);
                    double f = 0.62 + 0.62 * soft + 0.18 * (streak - 0.5) + 0.10 * (fib - 0.5);
                    double[] c = red ? new double[]{122, 8, 24} : new double[]{90, 30, 134};
                    col(cv, i, c[0] * f, c[1] * f, c[2] * f, fib * 0.9, 0.05); break;
                }
                case "gold_foil": {
                    double rid = 1 - Math.abs(2 * fbm(u, v, 6, 4, seed) - 1);
                    double rid2 = 1 - Math.abs(2 * fbm(u, v, 16, 3, seed + 6) - 1);
                    double hh = rid * rid * 3 + rid2 * rid2 * 0.7;
                    double f = 0.78 + 0.34 * fbm(u, v, 3, 2, seed + 1);
                    col(cv, i, 172 * f, 142 * f, 82 * f, hh, 0.5); break;
                }
                case "ice": {
                    double n = fbm(u, v, 4, 4, seed), frost = sstep(0.5, 0.7, fbm(u, v, 6, 3, seed + 3));
                    double crack = Math.abs(2 * fbm(u, v, 7, 3, seed + 8) - 1);
                    double cr = (1 - sstep(0.0, 0.016, crack)) * sstep(0.45, 0.65, fbm(u, v, 3, 2, seed + 12));
                    double r = 190 + 45 * frost + 38 * cr, g = 224 + 20 * frost + 22 * cr, b = 244 + 8 * frost + 8 * cr;
                    double f = 0.9 + 0.12 * n;
                    col(cv, i, r * f, g * f, b * f, n * 1.2 - cr * 0.8, 0.95); break;
                }
                default:
                    if (nm.startsWith("polished_concrete")) {
                        double mott = fbm(u, v, 3, 4, seed), fine = pn(u, v, 220, seed + 1);
                        double f = 0.84 + 0.30 * mott + 0.06 * (fine - 0.5);
                        col(cv, i, 154 * f, 154 * f, 156 * f, fbm(u, v, 8, 3, seed + 2) * 1.3 + fine * 0.3, 0.55);
                    } else if (nm.equals("wood_dark")) {
                        double warp = 0.9 * fbm(u, v, 3, 3, seed) + 0.25 * pn(u, v, 14, seed + 5);
                        double ring = 0.5 + 0.5 * Math.sin(2 * Math.PI * (9 * v + warp));
                        double pore = pn(u, v, 30, 360, seed + 2);
                        double fl = pn(u, v, 4, 220, seed + 6), t = 0.35 * Math.pow(ring, 1.4) + 0.65 * fl, f = 0.9 + 0.2 * pn(u, v, 6, seed + 4);
                        double r = (50 + 46 * t) * f * (1 - 0.35 * sstep(0.7, 0.9, pore)), g = (27 + 26 * t) * f * (1 - 0.35 * sstep(0.7, 0.9, pore)), b = (15 + 14 * t) * f * (1 - 0.3 * sstep(0.7, 0.9, pore));
                        col(cv, i, r, g, b, -ring * 0.9 - sstep(0.7, 0.9, pore) * 0.8, 0.42);
                    } else { // lattes de bois
                        boolean dark = nm.endsWith("dark");
                        int planks = 4;
                        double pu = u * planks, pf = pu - Math.floor(pu);
                        int pi = (int) Math.floor(pu);
                        double edge = Math.min(pf, 1 - pf) * (N / (double) planks);
                        double warp = 0.8 * fbm(u, v, 3, 3, seed + pi * 7) + 0.2 * pn(u, v, 10, seed + 5 + pi);
                        double ring = 0.5 + 0.5 * Math.sin(2 * Math.PI * (8 * u + 0.37 * pi + warp));
                        double pore = pn(u, v, 340, 24, seed + 2 + pi);
                        double tone = 0.88 + 0.24 * hs(pi, 4, seed) + 0.12 * pn(u, v, 4, seed + 9);
                        double fl2 = pn(u, v, 220, 5, seed + 8 + pi), t = 0.4 * Math.pow(ring, 1.3) + 0.6 * fl2;
                        double[] lo = dark ? new double[]{52, 32, 20} : new double[]{186, 138, 86};
                        double[] hi = dark ? new double[]{88, 56, 34} : new double[]{224, 176, 116};
                        double gr = 1 - sstep(0, 3.0, edge), bev = sstep(2, 7, edge);
                        double pr = (1 - 0.3 * sstep(0.7, 0.9, pore)) * (0.35 + 0.65 * (1 - gr));
                        col(cv, i, (lo[0] + (hi[0] - lo[0]) * t) * tone * pr, (lo[1] + (hi[1] - lo[1]) * t) * tone * pr, (lo[2] + (hi[2] - lo[2]) * t) * tone * pr,
                                -ring * 0.7 - gr * 6 + bev * 1.2 - sstep(0.7, 0.9, pore) * 0.6, 0.38);
                    }
            }
        }
        // détails ponctuels
        if (nm.startsWith("polished_concrete")) {
            dots(cv, 420, 0.8, 2.4, nm.hashCode(), (i, t) -> { double k = 1 - t; cv.r[i] *= (float) (1 - 0.35 * k); cv.g[i] *= (float) (1 - 0.35 * k); cv.b[i] *= (float) (1 - 0.35 * k); cv.h[i] -= (float) (1.4 * k); });
        }
        if (nm.equals("ice")) {
            dots(cv, 30, 2.5, 7, 77, (i, t) -> { double k = Math.sqrt(1 - t * t); cv.h[i] += (float) (1.6 * k); cv.r[i] = (float) Math.min(255, cv.r[i] + 28 * (1 - t)); cv.g[i] = (float) Math.min(255, cv.g[i] + 24 * (1 - t)); cv.b[i] = (float) Math.min(255, cv.b[i] + 14 * (1 - t)); cv.spec[i] = 1f; });
        }
        return cv;
    }
}
