import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Génère les textures de membrane d'enceinte (woofer et tweeter) à chaque taille, en calcul procédural
 * (pas d'agrandissement) : relief + éclairage + grain. Le rendu du mod applique la texture sur un disque
 * en projection plane : centre = centre de l'image, bord du disque = bord inscrit de l'image.
 * Usage : java SpeakerGen <dossier-sortie>
 * Produit <sortie>/<taille>/speaker_cone.png et speaker_tweeter.png pour 32, 64, 128, 256, 512 et "real" (512 réaliste).
 */
public class SpeakerGen {
    static final double LX = -0.45, LY = -0.60, LZ = 0.66;

    static double hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 144665;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
    }

    static double noise(double x, double y, int s) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = hash(xi, yi, s), b = hash(xi + 1, yi, s), c = hash(xi, yi + 1, s), d = hash(xi + 1, yi + 1, s);
        return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
    }

    // ---- profils de hauteur (continus), r normalisé 0..1
    static double hCone(double r) {
        if (r >= 0.94) return 0;
        if (r >= 0.80) { double t = (r - 0.80) / 0.14; return 0.12 * Math.sin(Math.PI * t); }
        if (r >= 0.26) return -0.30 * (0.80 - r) / 0.54 + 0.012 * Math.sin(r * Math.PI * 2 * 26);
        if (r >= 0.22) return -0.30;
        double q = r / 0.22;
        return -0.30 + 0.15 * Math.sqrt(Math.max(0, 1 - q * q));
    }

    static double hTweeter(double r) {
        if (r >= 0.86) return 0;
        if (r >= 0.66) { double t = (r - 0.66) / 0.20; return 0.07 * Math.sin(Math.PI * t) - 0.02; }
        double q = r / 0.66;
        return -0.02 + 0.22 * Math.sqrt(Math.max(0, 1 - q * q));
    }

    static double[] shade(double[] pos, boolean tw, double eps) {
        double x = pos[0], y = pos[1], r = Math.hypot(x, y);
        double dhdr = ((tw ? hTweeter(r + eps) : hCone(r + eps)) - (tw ? hTweeter(Math.max(0, r - eps)) : hCone(Math.max(0, r - eps)))) / (2 * eps);
        double gx = 0, gy = 0;
        if (r > 1e-6) { gx = dhdr * x / r; gy = dhdr * y / r; }
        double k = 3.2;
        double nx = -gx * k, ny = -gy * k, nz = 1, nl = Math.sqrt(nx * nx + ny * ny + 1);
        nx /= nl; ny /= nl; nz /= nl;
        double diff = Math.max(0, nx * LX + ny * LY + nz * LZ);
        double hx = LX, hy = LY, hz = LZ + 1, hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
        double spec = Math.pow(Math.max(0, (nx * hx + ny * hy + nz * hz) / hl), 36);
        return new double[]{diff, spec};
    }

    static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    static double[] colorCone(double x, double y, double r, int size, boolean real) {
        double ang = Math.atan2(y, x);
        double[] c;
        if (r >= 0.94) { c = new double[]{74, 78, 84}; }                                  // saladier : acier sombre
        else if (r >= 0.80) { c = new double[]{26, 26, 28}; }                             // suspension : caoutchouc
        else if (r >= 0.26) {                                                              // cône : polypropylène noir
            double streak = noise(ang * 42, r * 9, 3);
            double f = 0.86 + 0.28 * streak;
            c = new double[]{40 * f, 42 * f, 46 * f};
        } else if (r >= 0.22) { c = new double[]{12, 12, 13}; }                           // joint de colle
        else { c = new double[]{58, 61, 67}; }                                            // dôme pare-poussière
        // vis du saladier
        for (int s = 0; s < 8; s++) {
            double a = s * Math.PI / 4 + Math.PI / 8;
            double sx = Math.cos(a) * 0.975, sy = Math.sin(a) * 0.975;
            double d = Math.hypot(x - sx, y - sy);
            if (d < 0.024) { double hl = 1 - d / 0.024; c = new double[]{120 + 70 * hl, 124 + 70 * hl, 130 + 70 * hl}; }
            else if (d < 0.032) { c = new double[]{20, 20, 22}; }
        }
        return c;
    }

    static double[] colorTweeter(double x, double y, double r, int size, boolean real) {
        if (r >= 0.86) {                                                                   // face avant aluminium brossé
            double br = 0.9 + 0.2 * noise(Math.atan2(y, x) * 60, r * 4, 7);
            double[] c = {92 * br, 96 * br, 102 * br};
            for (int s = 0; s < 4; s++) {
                double a = s * Math.PI / 2 + Math.PI / 4, sx = Math.cos(a) * 0.93, sy = Math.sin(a) * 0.93;
                double d = Math.hypot(x - sx, y - sy);
                if (d < 0.035) c = new double[]{30, 30, 32};
            }
            return c;
        }
        if (r >= 0.66) return new double[]{22, 22, 24};                                    // suspension
        double weave = 0.88 + 0.12 * (((int) Math.floor(x * 46) + (int) Math.floor(y * 46)) % 2 == 0 ? 1 : 0)
                + 0.08 * (noise(x * 90, y * 90, 5) - 0.5);                                 // dôme en soie tissée
        return new double[]{46 * weave, 44 * weave, 40 * weave};
    }

    static BufferedImage render(int size, boolean tw, boolean real) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        int ss = size <= 128 ? 4 : 2;
        double eps = 0.004;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double ar = 0, ag = 0, ab = 0;
                for (int sy = 0; sy < ss; sy++) {
                    for (int sx = 0; sx < ss; sx++) {
                        double u = (px + (sx + 0.5) / ss) / size, v = (py + (sy + 0.5) / ss) / size;
                        double x = (u - 0.5) * 2, y = (v - 0.5) * 2, r = Math.hypot(x, y);
                        double[] c = tw ? colorTweeter(x, y, r, size, real) : colorCone(x, y, r, size, real);
                        double[] sh = shade(new double[]{x, y}, tw, eps);
                        double light = 0.42 + 0.95 * sh[0];
                        double R = c[0] * light + 255 * sh[1] * (real ? 0.55 : 0.42);
                        double G = c[1] * light + 255 * sh[1] * (real ? 0.55 : 0.42);
                        double B = c[2] * light + 255 * sh[1] * (real ? 0.55 : 0.42);
                        double grainAmp = real ? 7 : 3.5;
                        double gr = (hash(px * ss + sx, py * ss + sy, 11) - 0.5) * 2 * grainAmp * (size >= 128 ? 1 : 0.4);
                        ar += R + gr; ag += G + gr; ab += B + gr;
                    }
                }
                int n = ss * ss;
                img.setRGB(px, py, 0xFF000000 | (clamp(ar / n) << 16) | (clamp(ag / n) << 8) | clamp(ab / n));
            }
        }
        return img;
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        String[] names = {"32", "64", "128", "256", "512", "real"};
        for (String nm : names) {
            boolean real = nm.equals("real");
            int size = real ? 512 : Integer.parseInt(nm);
            File d = new File(out, nm);
            d.mkdirs();
            ImageIO.write(render(size, false, real), "png", new File(d, "speaker_cone.png"));
            ImageIO.write(render(size, true, real), "png", new File(d, "speaker_tweeter.png"));
            System.out.println("ok " + nm);
        }
    }
}
