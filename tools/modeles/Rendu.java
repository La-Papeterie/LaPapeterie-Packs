import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/** Rendu de modèles (quads préparés par lib.py) : une ligne par bloc = avant (face, dos) puis après (face, dos).
 *  Usage : Rendu liste.txt sortie.png — liste : "# titre" puis "A|B texture x y z u v (x4) ombre". */
public class Rendu {
    static final int C = 300;
    static final Map<String, BufferedImage> TEX = new HashMap<>();

    public static void main(String[] a) throws Exception {
        List<String> titles = new ArrayList<>();
        List<List<String[]>> blocks = new ArrayList<>();
        for (String s : Files.readAllLines(Path.of(a[0]))) {
            if (s.startsWith("# ")) { titles.add(s.substring(2)); blocks.add(new ArrayList<>()); }
            else blocks.get(blocks.size() - 1).add(s.split("\t"));
        }
        BufferedImage o = new BufferedImage(C * 4 + 20, C * blocks.size(), 1);
        int[] px = new int[o.getWidth() * o.getHeight()];
        Arrays.fill(px, 0x3A3E46);
        double[] zb = new double[px.length];
        Arrays.fill(zb, 1e18);
        for (int b = 0; b < blocks.size(); b++) {
            double[] lo = {1e9, 1e9, 1e9}, hi = {-1e9, -1e9, -1e9};
            for (String[] q : blocks.get(b)) for (int i = 0; i < 4; i++) for (int k = 0; k < 3; k++) {
                double v = Double.parseDouble(q[2 + i * 5 + k]);
                lo[k] = Math.min(lo[k], v); hi[k] = Math.max(hi[k], v);
            }
            double size = Math.sqrt(sq(hi[0] - lo[0]) + sq(hi[1] - lo[1]) + sq(hi[2] - lo[2]));
            for (String[] q : blocks.get(b)) for (int view = 0; view < 2; view++) {
                int ox = (q[0].equals("A") ? 0 : C * 2 + 20) + view * C, oy = b * C;
                double[] d = norm(view == 0 ? new double[]{1, -0.65, 1.25} : new double[]{-1, -0.65, -1.25});
                double[] r = norm(new double[]{-d[2], 0, d[0]}), u = {r[1] * d[2] - r[2] * d[1], r[2] * d[0] - r[0] * d[2], r[0] * d[1] - r[1] * d[0]};
                double[][] p = new double[4][];
                for (int i = 0; i < 4; i++) {
                    double[] v = new double[3];
                    for (int k = 0; k < 3; k++) v[k] = Double.parseDouble(q[2 + i * 5 + k]) - (lo[k] + hi[k]) / 2;
                    p[i] = new double[]{ox + C / 2.0 + dot(v, r) * C * 0.94 / size, oy + C / 2.0 - dot(v, u) * C * 0.94 / size, dot(v, d),
                            Double.parseDouble(q[5 + i * 5]), Double.parseDouble(q[6 + i * 5])};
                }
                BufferedImage t = TEX.get(q[1]);
                if (t == null) TEX.put(q[1], t = ImageIO.read(new File(q[1])));
                double shade = Double.parseDouble(q[22]);
                tri(px, zb, o.getWidth(), ox, oy, p[0], p[1], p[2], t, shade);
                tri(px, zb, o.getWidth(), ox, oy, p[0], p[2], p[3], t, shade);
            }
        }
        o.setRGB(0, 0, o.getWidth(), o.getHeight(), px, 0, o.getWidth());
        Graphics2D g = o.createGraphics();
        g.setColor(Color.WHITE);
        for (int b = 0; b < blocks.size(); b++) {
            g.drawString(titles.get(b) + " : avant", 6, b * C + 14);
            g.drawString("après", C * 2 + 26, b * C + 14);
        }
        ImageIO.write(o, "png", new File(a[1]));
    }

    static void tri(int[] px, double[] zb, int W, int ox, int oy, double[] a, double[] b, double[] c, BufferedImage t, double shade) {
        double den = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1]);
        if (Math.abs(den) < 1e-9) return;
        for (int y = (int) Math.max(oy, Math.min(a[1], Math.min(b[1], c[1]))); y <= Math.min(oy + C - 1, Math.max(a[1], Math.max(b[1], c[1]))); y++)
            for (int x = (int) Math.max(ox, Math.min(a[0], Math.min(b[0], c[0]))); x <= Math.min(ox + C - 1, Math.max(a[0], Math.max(b[0], c[0]))); x++) {
                double l0 = ((b[1] - c[1]) * (x + .5 - c[0]) + (c[0] - b[0]) * (y + .5 - c[1])) / den;
                double l1 = ((c[1] - a[1]) * (x + .5 - c[0]) + (a[0] - c[0]) * (y + .5 - c[1])) / den, l2 = 1 - l0 - l1;
                if (l0 < -1e-4 || l1 < -1e-4 || l2 < -1e-4) continue;
                double z = l0 * a[2] + l1 * b[2] + l2 * c[2];
                if (z >= zb[y * W + x]) continue;
                double u = (l0 * a[3] + l1 * b[3] + l2 * c[3]) / 16, v = (l0 * a[4] + l1 * b[4] + l2 * c[4]) / 16;
                int col = t.getRGB(clamp((int) (u * t.getWidth()), t.getWidth()), clamp((int) (v * (t.getHeight() % t.getWidth() == 0 && t.getHeight() / t.getWidth() > 2 ? t.getWidth() : t.getHeight())), t.getHeight()));
                if (col >>> 24 < 100) continue;
                zb[y * W + x] = z;
                px[y * W + x] = (int) ((col >> 16 & 255) * shade) << 16 | (int) ((col >> 8 & 255) * shade) << 8 | (int) ((col & 255) * shade);
            }
    }
    static int clamp(int v, int n) { return Math.max(0, Math.min(n - 1, v)); }
    static double sq(double v) { return v * v; }
    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double[] norm(double[] v) { double l = Math.sqrt(dot(v, v)); return new double[]{v[0] / l, v[1] / l, v[2] / l}; }
}
