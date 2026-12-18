import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/** Refait les textures d'items des mods pour chaque pack : Low 32, High 128, Very High 256, Ultra 512, Réaliste 512.
 *  Usage : ItemGen <Repos> <sortie> . Ne touche ni aux packs publiés ni à l'instance de test. */
public class ItemGen {
    static final String[][] SRC = { // repo, chemin des assets
        {"LaPapeterie-Casino-main", "src/main/resources/assets"}, {"LaPapeterie-Economie-main", "src/main/resources/assets"},
        {"LaPapeterie-MTR-main", "src/main/resources/assets"}, {"LaPapeterie-Vehicules-main", "src/main/resources/assets"},
        {"LaPapeterie-MalisisDoors-main", "src/main/resources/assets"}, {"LaPapeterie-FlenixRoads-main", "src/main/resources/assets"},
        {"LaPapeterie-PersoManager-main", "src/main/resources/assets"}, {"LaPapeterie-Electricity-main", "src/main/resources/assets"},
        {"LaPapeterie-MultimediaAndMore-main", "fabric/src/main/resources/assets"}};
    static final String[] PACKS = {"Low 32x32", "High 128x128", "Very High 256x256", "Ultra 512x512", "Réaliste"};
    static final int[] SIZE = {32, 128, 256, 512, 512};

    public static void main(String[] a) throws Exception {
        File repos = new File(a[0]), out = new File(a[1]);
        int n = 0;
        for (String[] s : SRC) {
            File assets = new File(repos, s[0] + "/" + s[1]);
            File[] nss = assets.listFiles(File::isDirectory);
            if (nss == null) continue;
            for (File ns : nss) {
                File dir = new File(ns, "textures/item");
                List<File> pngs = new ArrayList<>(); walk(dir, pngs);
                for (File f : pngs) {
                    String rel = dir.toPath().relativize(f.toPath()).toString().replace('\\', '/');
                    BufferedImage base = ImageIO.read(f);
                    if (base == null) continue;
                    n++;
                    for (int i = 0; i < PACKS.length; i++) {
                        BufferedImage r = make(base, SIZE[i], i);
                        File o = new File(out, "La Papeterie - " + PACKS[i] + "/assets/" + ns.getName() + "/textures/item/" + rel);
                        o.getParentFile().mkdirs();
                        ImageIO.write(r, "png", o);
                    }
                }
            }
        }
        System.out.println(n + " items x " + PACKS.length + " packs");
    }

    static void walk(File d, List<File> out) { File[] l = d.listFiles(); if (l == null) return; Arrays.sort(l); for (File f : l) { if (f.isDirectory()) walk(f, out); else if (f.getName().endsWith(".png")) out.add(f); } }

    static BufferedImage argb(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics(); g.drawImage(s, 0, 0, null); g.dispose(); return o;
    }

    /** Redimensionne en alpha pré-multiplié (pas de liseré sombre sur les bords transparents). */
    static BufferedImage resize(BufferedImage s, int w, int h, boolean smooth) {
        BufferedImage src = argb(s);
        int sw = src.getWidth(), sh = src.getHeight();
        float[][] p = new float[4][sw * sh];
        for (int y = 0; y < sh; y++) for (int x = 0; x < sw; x++) {
            int c = src.getRGB(x, y), al = c >>> 24; float k = al / 255f;
            p[0][y * sw + x] = ((c >> 16) & 255) * k; p[1][y * sw + x] = ((c >> 8) & 255) * k; p[2][y * sw + x] = (c & 255) * k; p[3][y * sw + x] = al;
        }
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float fx = (x + 0.5f) * sw / w - 0.5f, fy = (y + 0.5f) * sh / h - 0.5f;
            float[] v = new float[4];
            if (w < sw) { // réduction : moyenne de zone
                int x0 = (int) Math.floor(x * (double) sw / w), x1 = Math.max(x0 + 1, (int) Math.floor((x + 1) * (double) sw / w));
                int y0 = (int) Math.floor(y * (double) sh / h), y1 = Math.max(y0 + 1, (int) Math.floor((y + 1) * (double) sh / h));
                int cnt = 0;
                for (int yy = y0; yy < y1 && yy < sh; yy++) for (int xx = x0; xx < x1 && xx < sw; xx++) { for (int c = 0; c < 4; c++) v[c] += p[c][yy * sw + xx]; cnt++; }
                for (int c = 0; c < 4; c++) v[c] /= Math.max(1, cnt);
            } else if (smooth) { // agrandissement : bicubique (Catmull-Rom)
                int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy); float tx = fx - ix, ty = fy - iy;
                float[] wx = cr(tx), wy = cr(ty);
                for (int j = 0; j < 4; j++) for (int i = 0; i < 4; i++) {
                    int xx = Math.min(sw - 1, Math.max(0, ix - 1 + i)), yy = Math.min(sh - 1, Math.max(0, iy - 1 + j));
                    float wgt = wx[i] * wy[j]; for (int c = 0; c < 4; c++) v[c] += p[c][yy * sw + xx] * wgt;
                }
            } else {
                int xx = Math.min(sw - 1, (int) (x * (double) sw / w)), yy = Math.min(sh - 1, (int) (y * (double) sh / h));
                for (int c = 0; c < 4; c++) v[c] = p[c][yy * sw + xx];
            }
            float al = Math.max(0, Math.min(255, v[3]));
            int r = 0, g = 0, b = 0;
            if (al > 0.5f) { float k = 255f / al; r = clamp(v[0] * k); g = clamp(v[1] * k); b = clamp(v[2] * k); }
            o.setRGB(x, y, ((int) al << 24) | (r << 16) | (g << 8) | b);
        }
        return o;
    }
    static float[] cr(float t) { float t2 = t * t, t3 = t2 * t; return new float[]{(-0.5f * t3 + t2 - 0.5f * t), (1.5f * t3 - 2.5f * t2 + 1), (-1.5f * t3 + 2f * t2 + 0.5f * t), (0.5f * t3 - 0.5f * t2)}; }
    static int clamp(float v) { return v < 0 ? 0 : v > 255 ? 255 : (int) (v + 0.5f); }

    /** Masque d'accentuation (renforce les contours sans halo). */
    static BufferedImage sharpen(BufferedImage s, float amount, int radius) {
        int w = s.getWidth(), h = s.getHeight();
        BufferedImage blur = boxBlur(boxBlur(s, radius), radius);
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = s.getRGB(x, y), b = blur.getRGB(x, y), al = c >>> 24;
            if (al == 0) { o.setRGB(x, y, 0); continue; }
            int r = clamp(((c >> 16) & 255) + amount * (((c >> 16) & 255) - ((b >> 16) & 255)));
            int g = clamp(((c >> 8) & 255) + amount * (((c >> 8) & 255) - ((b >> 8) & 255)));
            int bl = clamp((c & 255) + amount * ((c & 255) - (b & 255)));
            o.setRGB(x, y, (al << 24) | (r << 16) | (g << 8) | bl);
        }
        return o;
    }
    static BufferedImage boxBlur(BufferedImage s, int r) {
        int w = s.getWidth(), h = s.getHeight(); BufferedImage t = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB), o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int pass = 0; pass < 2; pass++) {
            BufferedImage in = pass == 0 ? s : t, ou = pass == 0 ? t : o;
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                float[] v = new float[4]; float tw = 0;
                for (int d = -r; d <= r; d++) { int xx = pass == 0 ? Math.min(w - 1, Math.max(0, x + d)) : x, yy = pass == 0 ? y : Math.min(h - 1, Math.max(0, y + d));
                    int c = in.getRGB(xx, yy); float al = (c >>> 24) / 255f; v[0] += ((c >> 16) & 255) * al; v[1] += ((c >> 8) & 255) * al; v[2] += (c & 255) * al; v[3] += al; tw++; }
                float al = v[3] / tw; int rr = 0, gg = 0, bb = 0; if (v[3] > 0) { rr = clamp(v[0] / v[3]); gg = clamp(v[1] / v[3]); bb = clamp(v[2] / v[3]); }
                ou.setRGB(x, y, (clamp(al * 255) << 24) | (rr << 16) | (gg << 8) | bb);
            }
        }
        return o;
    }

    static BufferedImage make(BufferedImage base, int size, int level) {
        if (level == 0) return sharpen(resize(base, size, size, false), 0.25f, 1); // Low : réduction fidèle
        BufferedImage up = resize(base, size, size, true);
        int rad = Math.max(1, size / 128);
        up = sharpen(up, level == 1 ? 0.55f : level == 2 ? 0.7f : 0.85f, rad);
        if (level == 3) return grain(up, 3, 11);
        if (level == 4) return realiste(up, size);
        return up;
    }

    static BufferedImage grain(BufferedImage s, int amp, long seed) {
        int w = s.getWidth(), h = s.getHeight(); Random rnd = new Random(seed); BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = s.getRGB(x, y), al = c >>> 24; if (al == 0) { o.setRGB(x, y, 0); continue; }
            int d = rnd.nextInt(2 * amp + 1) - amp; o.setRGB(x, y, (al << 24) | (clamp(((c >> 16) & 255) + d) << 16) | (clamp(((c >> 8) & 255) + d) << 8) | clamp((c & 255) + d)); }
        return o;
    }

    /** Réaliste : relief (biseau) tiré de la luminance, bords creusés, reflet doux, léger grain. */
    static BufferedImage realiste(BufferedImage s, int size) {
        int w = s.getWidth(), h = s.getHeight();
        float[] hm = new float[w * h]; float[] al = new float[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = s.getRGB(x, y); al[y * w + x] = (c >>> 24) / 255f;
            hm[y * w + x] = (0.3f * ((c >> 16) & 255) + 0.59f * ((c >> 8) & 255) + 0.11f * (c & 255)) / 255f * al[y * w + x]; }
        // flou léger de la carte de hauteur
        float[] hb = new float[w * h]; int r = Math.max(2, size / 96);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { float sum = 0; int cnt = 0; for (int dy = -r; dy <= r; dy += 1) for (int dx = -r; dx <= r; dx += 1) {
            int xx = Math.min(w - 1, Math.max(0, x + dx)), yy = Math.min(h - 1, Math.max(0, y + dy)); sum += hm[yy * w + xx]; cnt++; } hb[y * w + x] = sum / cnt; }
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Random rnd = new Random(5);
        float lx = -0.55f, ly = -0.65f, lz = 0.52f; float str = 2.2f * size / 64f * 0.12f;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = s.getRGB(x, y), a8 = c >>> 24; if (a8 == 0) { o.setRGB(x, y, 0); continue; }
            int xm = Math.max(0, x - 1), xp = Math.min(w - 1, x + 1), ym = Math.max(0, y - 1), yp = Math.min(h - 1, y + 1);
            float dx = (hb[y * w + xp] - hb[y * w + xm]) * str * 8, dy = (hb[yp * w + x] - hb[ym * w + x]) * str * 8;
            float nx = -dx, ny = -dy, nz = 1; float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz); nx /= nl; ny /= nl; nz /= nl;
            float diff = Math.max(0, nx * lx + ny * ly + nz * lz); float light = 0.82f + 0.38f * diff;
            float lum = hb[y * w + x]; float spec = (float) Math.pow(Math.max(0, nx * -0.3f + ny * -0.4f + nz * 0.86f), 28) * (0.10f + 0.25f * lum);
            // bord : assombrir près de la transparence
            int rr = Math.max(2, size / 128), edge = 0; for (int dd = 1; dd <= rr * 2; dd++) { int xx = Math.max(0, x - dd), yy = Math.max(0, y - dd), x2 = Math.min(w - 1, x + dd), y2 = Math.min(h - 1, y + dd);
                if (al[y * w + xx] < 0.4f || al[yy * w + x] < 0.4f || al[y * w + x2] < 0.4f || al[y2 * w + x] < 0.4f) { edge = dd; break; } }
            float eg = edge == 0 ? 1f : 0.80f + 0.20f * edge / (rr * 2f);
            float gr = (rnd.nextFloat() - 0.5f) * 0.035f;
            int R = clamp(((c >> 16) & 255) * (light * eg + gr) + spec * 255), G = clamp(((c >> 8) & 255) * (light * eg + gr) + spec * 255), B = clamp((c & 255) * (light * eg + gr) + spec * 255);
            o.setRGB(x, y, (a8 << 24) | (R << 16) | (G << 8) | B);
        }
        return o;
    }
}
