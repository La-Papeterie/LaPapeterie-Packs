import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.stream.IntStream;

/** Marquages routiers FlenixRoads : masque 64x64 d'origine -> peinture 256x256 aux bords lissés (sans escaliers), grainée et usée.
 *  Les bords de tuile sont prolongés pour que les lignes restent continues. Usage : java RoadGen <block d'origine> <sortie> */
public class RoadGen extends PilotGen {
    static final int M = 256;

    static float[] blur(float[] a, int r) {
        float[] t = new float[M * M], o = new float[M * M];
        for (int y = 0; y < M; y++) for (int x = 0; x < M; x++) { float s = 0; for (int k = -r; k <= r; k++) s += a[y * M + Math.max(0, Math.min(M - 1, x + k))]; t[y * M + x] = s / (2 * r + 1); }
        for (int y = 0; y < M; y++) for (int x = 0; x < M; x++) { float s = 0; for (int k = -r; k <= r; k++) s += t[Math.max(0, Math.min(M - 1, y + k)) * M + x]; o[y * M + x] = s / (2 * r + 1); }
        return o;
    }

    static BufferedImage make(BufferedImage s, int seed) {
        int w = s.getWidth();
        float[] m = new float[M * M];
        int[] col = new int[w * w];
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {
            int best = 0; double bd = 1e9;
            for (int dy = -3; dy <= 3; dy++) for (int dx = -3; dx <= 3; dx++) {
                int u = x + dx, v = y + dy;
                if (u < 0 || v < 0 || u >= w || v >= w) continue;
                int p = s.getRGB(u, v);
                if (p >>> 24 > 127 && dx * dx + dy * dy < bd) { bd = dx * dx + dy * dy; best = p; }
            }
            col[y * w + x] = best;
        }
        for (int y = 0; y < M; y++) for (int x = 0; x < M; x++) m[y * M + x] = s.getRGB(x * w / M, y * w / M) >>> 24 > 127 ? 1 : 0;
        m = blur(blur(blur(m, 4), 4), 2);
        BufferedImage o = new BufferedImage(M, M, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < M; y++) for (int x = 0; x < M; x++) {
            double a = Math.max(0, Math.min(1, (m[y * M + x] - 0.45) * 3.2 + 0.5));
            if (a <= 0.02) continue;
            int p = col[(y * w / M) * w + x * w / M];
            double wear = vnoise((x + seed) / 9.0, y / 9.0), g = hash(x + seed, y);
            double k = 0.95 + (g - 0.5) * 0.14 + (vnoise(x / 3.0, (y + seed) / 3.0) - 0.5) * 0.10 - (wear > 0.68 ? (wear - 0.68) * 0.6 : 0);
            if (a < 0.9) k *= 0.90;
            if (g < 0.035 && wear > 0.55) a *= 0.35;                          // éclats de peinture
            o.setRGB(x, y, (int) Math.round(a * 248) << 24 | c((p >> 16 & 255) * k) << 16 | c((p >> 8 & 255) * k) << 8 | c((p & 255) * k));
        }
        return o;
    }

    public static void main(String[] a) throws Exception {
        File in = new File(a[0]), out = new File(a[1]);
        out.mkdirs();
        String[] names = in.list((d, n) -> n.matches("(lineblock|doublelineblock|iconblock|iconletters).*\\.png"));
        IntStream.range(0, names.length).parallel().forEach(i -> {
            try {
                BufferedImage s = ImageIO.read(new File(in, names[i]));
                ImageIO.write(make(s, names[i].hashCode() & 511), "png", new File(out, names[i]));
            } catch (Exception e) { throw new RuntimeException(names[i], e); }
        });
        System.out.println(names.length + " marquages");
    }
}
