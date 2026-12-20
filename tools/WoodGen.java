import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.stream.IntStream;

/** Bois des portes et trappes MalisisDoors + établi et outils ArchitectureCraft, en 512x512 : forme d'origine,
 *  veinage orienté, planches en relief, métal brossé sur les parties grises.
 *  Usage : java WoodGen <block Malisis> <textures ArchitectureCraft> <sortie> */
public class WoodGen extends PilotGen {
    static final int M = 512;

    static float[] blur(float[] a, int r) {
        float[] t = new float[M * M], o = new float[M * M];
        for (int y = 0; y < M; y++) { float s = 0; for (int k = -r; k <= r; k++) s += a[y * M + Math.max(0, k)];
            for (int x = 0; x < M; x++) { t[y * M + x] = s / (2 * r + 1); s += a[y * M + Math.min(M - 1, x + r + 1)] - a[y * M + Math.max(0, x - r)]; } }
        for (int x = 0; x < M; x++) { float s = 0; for (int k = -r; k <= r; k++) s += t[Math.max(0, k) * M + x];
            for (int y = 0; y < M; y++) { o[y * M + x] = s / (2 * r + 1); s += t[Math.min(M - 1, y + r + 1) * M + x] - t[Math.max(0, y - r) * M + x]; } }
        return o;
    }

    static BufferedImage make(BufferedImage s, boolean horizontal, boolean wood, int seed) {
        int w = s.getWidth();
        float[][] ch = new float[4][M * M];
        for (int y = 0; y < M; y++) for (int x = 0; x < M; x++) {
            int p = s.getRGB(x * w / M, y * w / M), i = y * M + x;
            float al = (p >>> 24) / 255f;
            ch[0][i] = (p >> 16 & 255) * al; ch[1][i] = (p >> 8 & 255) * al; ch[2][i] = (p & 255) * al; ch[3][i] = al;
        }
        for (int c = 0; c < 4; c++) ch[c] = blur(blur(ch[c], 3), 2);
        float[] h = new float[M * M];
        for (int i = 0; i < M * M; i++) if (ch[3][i] > 0.5) h[i] = (ch[0][i] * 0.3f + ch[1][i] * 0.6f + ch[2][i] * 0.1f) / ch[3][i] / 9f;
        h = blur(h, 3);
        BufferedImage o = new BufferedImage(M, M, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < M; y++) for (int x = 0; x < M; x++) {
            int i = y * M + x;
            double a = Math.max(0, Math.min(1, (ch[3][i] - 0.5) * 4 + 0.5));
            if (a <= 0.02) continue;
            double r = ch[0][i] / ch[3][i], g = ch[1][i] / ch[3][i], b = ch[2][i] / ch[3][i];
            boolean metal = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 14;
            double u = horizontal ? x : y, v = horizontal ? y : x;               // u = sens du fil
            double k;
            if (metal || !wood) k = 1 + (vnoise(u / 60.0, v / 1.4 + seed) - 0.5) * 0.16 + (hash(x, y) - 0.5) * 0.06;
            else {
                double warp = vnoise(u / 130.0 + seed, v / 70.0) * 34 + vnoise(u / 34.0, v / 40.0 + seed) * 7;
                double ring = 0.5 + 0.5 * Math.sin((v + warp) / 5.2);
                k = 1 - 0.20 * Math.pow(ring, 5) + (vnoise(u / 38.0, v / 2.2 + seed) - 0.5) * 0.22 + (hash(x + seed, y) - 0.5) * 0.07
                        + (vnoise(x / 110.0, y / 110.0 + seed) - 0.5) * 0.14;
                if (hash((int) u / 9 + seed, (int) v / 3) < 0.010) k *= 0.82;      // pores
            }
            double gx = h[y * M + Math.min(M - 1, x + 2)] - h[y * M + Math.max(0, x - 2)];
            double gy = h[Math.min(M - 1, y + 2) * M + x] - h[Math.max(0, y - 2) * M + x];
            k *= 1 + Math.max(-0.30, Math.min(0.30, (gx + gy) * 0.14));
            o.setRGB(x, y, (int) Math.round(a * 255) << 24 | c(r * k) << 16 | c(g * k) << 8 | c(b * k));
        }
        return o;
    }

    static void run(File in, File out, String regex, java.util.function.Predicate<String> horiz, java.util.function.Predicate<String> wood) {
        out.mkdirs();
        String[] names = in.list((d, n) -> n.matches(regex));
        IntStream.range(0, names.length).parallel().forEach(i -> {
            try { ImageIO.write(make(ImageIO.read(new File(in, names[i])), horiz.test(names[i]), wood.test(names[i]), names[i].hashCode() & 255), "png", new File(out, names[i])); }
            catch (Exception e) { throw new RuntimeException(names[i], e); }
        });
        System.out.println(names.length + " " + in.getName());
    }

    public static void main(String[] a) throws Exception {
        run(new File(a[0]), new File(a[2], "malisis"),
                "(door_(acacia|birch|dark_oak|jungle|spruce|wood)_(lower|upper|side)|trapdoor_(acacia|birch|dark_oak|jungle|spruce)|sliding_door_wood_(lower|upper|side))\\.png",
                n -> n.startsWith("trapdoor"), n -> true);
        run(new File(a[1], "block"), new File(a[2], "arch/block"), "sawbench.*\\.png", n -> true, n -> n.contains("wood"));
    }
}
