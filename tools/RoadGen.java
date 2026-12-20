import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import java.util.stream.IntStream;

/**
 * FlenixRoads en 512x512, redessiné de zéro : seule la mise en page vient des 64x64 d'origine.
 * Sols : granulats individuels (Voronoï sur tore, donc sans couture ; les variantes __rv partagent leurs bords).
 * Marquages et fissures : contours vectorisés puis remplis à bords francs. Pavés : joints et chanfreins nets.
 * Usage : java RoadGen <block d'origine> <block du pack (noms)> <sortie> <matières ComfyUI> [regex]
 */
public class RoadGen {
    static final int N = 512;

    static double rnd(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }
    static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
    static double lum(int p) { return (p >> 16 & 255) * 0.3 + (p >> 8 & 255) * 0.6 + (p & 255) * 0.1; }
    static int argb(double a, double r, double g, double b) { return clamp(a) << 24 | clamp(r) << 16 | clamp(g) << 8 | clamp(b); }

    /** Matière photographique générée (ComfyUI), aplanie, raccordable, réduite à 512 ; v = luminance / moyenne. */
    static final class Mat {
        static final int W = 736, O = 128;
        final float[] v = new float[N * N];
        Mat(File f, int margin, int ox, int oy, boolean turn) throws Exception {
            BufferedImage s = ImageIO.read(f);
            int n = W + O, max = s.getWidth() - margin - n;
            double[] a = new double[n * n];
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                int u = Math.min(margin + ox, max) + x, w = Math.min(margin + oy, max) + y;
                a[y * n + x] = lum(turn ? s.getRGB(w, u) : s.getRGB(u, w));
            }
            double[] low = box(a, n, 40);                                        // aplanit éclairage et trame
            double mean = 0; for (double d : a) mean += d; mean /= a.length;
            for (int i = 0; i < a.length; i++) a[i] = (a[i] - low[i]) / mean + 1;
            double[] h = quilt(a, n, n), t = quilt(transpose(h, W, n), n, W);     // coutures de moindre coût
            double[] q = transpose(t, W, W);
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {           // réduction 736 -> 512 par surface
                double k = W / (double) N, sum = 0, area = 0;
                for (int j = (int) (y * k); j < (y + 1) * k; j++) for (int i = (int) (x * k); i < (x + 1) * k; i++) {
                    double c = (Math.min(i + 1, (x + 1) * k) - Math.max(i, x * k)) * (Math.min(j + 1, (y + 1) * k) - Math.max(j, y * k));
                    sum += q[Math.min(W - 1, j) * W + Math.min(W - 1, i)] * c; area += c;
                }
                v[y * N + x] = (float) (sum / area);
            }
        }
        static double[] box(double[] a, int n, int r) {
            double[] t = new double[n * n], o = new double[n * n];
            for (int y = 0; y < n; y++) { double s = 0; for (int k = -r; k <= r; k++) s += a[y * n + Math.max(0, k)];
                for (int x = 0; x < n; x++) { t[y * n + x] = s / (2 * r + 1); s += a[y * n + Math.min(n - 1, x + r + 1)] - a[y * n + Math.max(0, x - r)]; } }
            for (int x = 0; x < n; x++) { double s = 0; for (int k = -r; k <= r; k++) s += t[Math.max(0, k) * n + x];
                for (int y = 0; y < n; y++) { o[y * n + x] = s / (2 * r + 1); s += t[Math.min(n - 1, y + r + 1) * n + x] - t[Math.max(0, y - r) * n + x]; } }
            return o;
        }
        /** a : largeur w = W + O, hauteur h. Rend une image de largeur W qui boucle horizontalement. */
        static double[] quilt(double[] a, int w, int h) {
            double[][] cost = new double[h][O];
            for (int y = 0; y < h; y++) for (int x = 0; x < O; x++) {
                double d = a[y * w + x] - a[y * w + x + W];
                cost[y][x] = d * d + (y == 0 ? 0 : Math.min(cost[y - 1][x], Math.min(cost[y - 1][Math.max(0, x - 1)], cost[y - 1][Math.min(O - 1, x + 1)])));
            }
            int[] at = new int[h];
            for (int y = h - 1; y >= 0; y--) {
                int best = y == h - 1 ? 0 : at[y + 1];
                int lo = y == h - 1 ? 0 : Math.max(0, at[y + 1] - 1), hi = y == h - 1 ? O - 1 : Math.min(O - 1, at[y + 1] + 1);
                for (int x = lo; x <= hi; x++) if (cost[y][x] < cost[y][best]) best = x;
                at[y] = best;
            }
            double[] o = new double[W * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < W; x++) {
                double m = x >= O ? 1 : Math.max(0, Math.min(1, (x - at[y]) / 3.0 + 0.5));
                o[y * W + x] = m >= 1 ? a[y * w + x] : a[y * w + x] * m + a[y * w + x + W] * (1 - m);
            }
            return o;
        }
        static double[] transpose(double[] a, int w, int h) {
            double[] o = new double[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) o[x * h + y] = a[y * w + x];
            return o;
        }
    }

    static final Map<String, Mat[]> MATS = new HashMap<>();
    static File matDir;
    /** La matière et, pour les variantes, un autre cadrage inséré à l'intérieur (les bords restent communs). */
    static float[] mat(String name, int variant) {
        Mat[] m;
        synchronized (MATS) {
            m = MATS.computeIfAbsent(name, k -> {
                try {
                    File f = new File(matDir, k + ".png");
                    int mg = k.equals("peinture") || k.equals("brique") ? 80 : 8;
                    return new Mat[]{new Mat(f, mg, 0, 0, false), new Mat(f, mg, 80, 40, true)};
                } catch (Exception e) { throw new RuntimeException(e); }
            });
        }
        if (variant == 0) return m[0].v;
        float[] o = new float[N * N];
        int sx = variant * 173 % N, sy = variant * 311 % N;
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double d = Math.min(Math.min(x, N - 1 - x), Math.min(y, N - 1 - y)) + wave(x, y, variant) * 40;
            double k = Math.max(0, Math.min(1, (d - 56) / 10));
            o[y * N + x] = (float) (m[0].v[y * N + x] * (1 - k) + m[1].v[Math.floorMod(y + sy, N) * N + Math.floorMod(x + sx, N)] * k);
        }
        return o;
    }

    static int tint(int col, double v) { return argb(255, (col >> 16 & 255) * v, (col >> 8 & 255) * v, (col & 255) * v); }

    static int average(BufferedImage s) {
        long r = 0, g = 0, b = 0, n = 0;
        for (int y = 0; y < s.getHeight(); y++) for (int x = 0; x < s.getWidth(); x++) {
            int p = s.getRGB(x, y);
            if (p >>> 24 < 128) continue;
            r += p >> 16 & 255; g += p >> 8 & 255; b += p & 255; n++;
        }
        return n == 0 ? 0 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    /** Seuil entre deux tons de l'original (joint/pavé, rainure/bordure), ou -1 si la texture est unie. */
    static double threshold(BufferedImage s) {
        double[] l = new double[s.getWidth() * s.getHeight()];
        int n = 0;
        for (int y = 0; y < s.getHeight(); y++) for (int x = 0; x < s.getWidth(); x++) if (s.getRGB(x, y) >>> 24 > 127) l[n++] = lum(s.getRGB(x, y));
        Arrays.sort(l, 0, n);
        double lo = l[n / 20], hi = l[n * 19 / 20];
        return hi - lo < 28 ? -1 : lo + (hi - lo) * 0.34;
    }

    static BufferedImage image(int[] px) {
        BufferedImage o = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        o.setRGB(0, 0, N, N, px, 0, N);
        return o;
    }

    // ------------------------------------------------------------ sols
    static BufferedImage ground(String base, BufferedImage src, int seed, int variant) {
        int avg = average(src);
        double th = base.startsWith("roadblock") ? -1 : threshold(src);
        if (th >= 0) return pavers(base, src, th, seed, variant);
        String m = base.contains("dried") ? "terre" : base.contains("muddy") ? "terre"
                : base.contains("concrete") || base.contains("pale") ? "beton"
                : base.startsWith("sidewalk") || base.equals("streetblocks14") ? "granit" : "asphalte";
        double gain = m.equals("asphalte") ? (lum(avg) > 150 ? 0.35 : base.contains("light") ? 1.0 : 0.75) : m.equals("terre") ? 1.0 : 0.8;
        float[] v = mat(m, variant);
        int[] o = new int[N * N];
        for (int k = 0; k < N * N; k++) o[k] = tint(avg, 1 + (v[k] - 1) * gain);
        if (base.contains("muddy") && !base.contains("dried")) puddles(o, src, avg);
        return image(o);
    }

    static void puddles(int[] o, BufferedImage src, int avg) {
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int p = src.getRGB(x * src.getWidth() / N, y * src.getHeight() / N);
            if (lum(p) > lum(0xFF000000 | avg) * 0.72) continue;
            int k = y * N + x, q = o[k];
            o[k] = argb(255, (q >> 16 & 255) * 0.55, (q >> 8 & 255) * 0.55, (q & 255) * 0.60);
        }
    }

    static BufferedImage pavers(String base, BufferedImage s, double th, int seed, int variant) {
        int w = s.getWidth(), f = N / w;
        boolean[] raw = mask(s, p -> lum(p) >= th), brick = new boolean[w * w];
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {                 // vote 3x3 : bords droits, sans dents
            int c = 0;
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) if (raw[Math.floorMod(y + dy, w) * w + Math.floorMod(x + dx, w)]) c++;
            brick[y * w + x] = c >= 5;
        }
        int[] label = new int[w * w];
        int next = 0;
        long[] sum = new long[w * w + 1];
        int[] cnt = new int[w * w + 1];
        long jr = 0, jg = 0, jb = 0, jn = 0, pr = 0, pg = 0, pb = 0, pn = 0;
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {
            int p = s.getRGB(x, y);
            if (!brick[y * w + x]) { jr += p >> 16 & 255; jg += p >> 8 & 255; jb += p & 255; jn++; continue; }
            pr += p >> 16 & 255; pg += p >> 8 & 255; pb += p & 255; pn++;
            if (label[y * w + x] != 0) continue;
            next++;
            ArrayDeque<int[]> q = new ArrayDeque<>();
            q.add(new int[]{x, y}); label[y * w + x] = next;
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int u = Math.floorMod(c[0] + d[0], w), v = Math.floorMod(c[1] + d[1], w);      // pavés à cheval sur deux tuiles
                    if (label[v * w + u] == 0 && brick[v * w + u]) { label[v * w + u] = next; q.add(new int[]{u, v}); }
                }
            }
        }
        boolean clay = pr > pb * 1.25;
        float[] stone = mat(clay ? "brique" : "granit", 0), sand = mat("sable", 0);
        int[] o = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int k = y * N + x, l = label[(y / f) * w + x / f];
            double r, g, b, m;
            if (l == 0) {                                                    // joint : sable
                r = jr / (double) jn; g = jg / (double) jn; b = jb / (double) jn;
                m = 1 + (sand[k] - 1) * 0.75;
                if (lab(label, w, f, x - 7, y - 7) != 0) m *= 0.62;          // ombre portée franche
            } else {
                r = pr / (double) pn; g = pg / (double) pn; b = pb / (double) pn;
                int kk = Math.floorMod(y + l * 197 + variant * 61, N) * N + Math.floorMod(x + l * 131 + variant * 89, N);   // un morceau par pavé
                m = 1 + (rnd(l, seed, 9) - 0.5) * 0.22 + (stone[kk] - 1) * (clay ? 0.9 : 0.75);
                int t = 0, u = 0;
                for (int d = 1; d <= 8 && t == 0; d++) if (lab(label, w, f, x - d, y) == 0 || lab(label, w, f, x, y - d) == 0) t = d;
                for (int d = 1; d <= 8 && u == 0; d++) if (lab(label, w, f, x + d, y) == 0 || lab(label, w, f, x, y + d) == 0) u = d;
                if (t != 0 && (u == 0 || t <= u)) m *= 1.24; else if (u != 0) m *= 0.68;
                if ((t != 0 && t <= 2) || (u != 0 && u <= 2)) m *= t != 0 && t <= 2 ? 1.08 : 0.85;
            }
            o[k] = argb(255, r * m, g * m, b * m);
        }
        return image(o);
    }
    static int lab(int[] l, int w, int f, int x, int y) { return l[Math.floorMod(y, N) / f * w + Math.floorMod(x, N) / f]; }

    // ------------------------------------------------------------ vectorisation des masques
    static boolean on(boolean[] m, int w, int x, int y) { return x >= 0 && y >= 0 && x < w && y < w && m[y * w + x]; }

    /** Contours des pixels pleins, simplifiés (les escaliers deviennent des obliques droites), en coordonnées 512. */
    static Area vector(boolean[] m, int w) {
        Map<Integer, List<Integer>> next = new HashMap<>();
        int W = w + 1;
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {
            if (!m[y * w + x]) continue;
            if (!on(m, w, x, y - 1)) next.computeIfAbsent(y * W + x, k -> new ArrayList<>()).add(y * W + x + 1);
            if (!on(m, w, x + 1, y)) next.computeIfAbsent(y * W + x + 1, k -> new ArrayList<>()).add((y + 1) * W + x + 1);
            if (!on(m, w, x, y + 1)) next.computeIfAbsent((y + 1) * W + x + 1, k -> new ArrayList<>()).add((y + 1) * W + x);
            if (!on(m, w, x - 1, y)) next.computeIfAbsent((y + 1) * W + x, k -> new ArrayList<>()).add(y * W + x);
        }
        Path2D path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        double f = N / (double) w;
        while (!next.isEmpty()) {
            int start = next.keySet().iterator().next(), cur = start;
            List<int[]> loop = new ArrayList<>();
            do {
                List<Integer> out = next.get(cur);
                if (out == null) break;
                int to = out.remove(out.size() - 1);
                if (out.isEmpty()) next.remove(cur);
                loop.add(new int[]{cur % W * 2, cur / W * 2});          // coordonnées doublées : milieux entiers
                cur = to;
            } while (cur != start);
            if (loop.size() < 3) continue;
            loop = destair(loop, w);
            int n = loop.size();
            boolean[] keep = new boolean[n];
            List<Integer> anchors = new ArrayList<>();
            for (int i = 0; i < n; i++) { int[] p = loop.get(i); if (p[0] == 0 || p[1] == 0 || p[0] == 2 * w || p[1] == 2 * w) anchors.add(i); }   // bords de tuile conservés
            if (anchors.size() < 2) {
                int a = 0, far = 0; double best = -1;
                if (!anchors.isEmpty()) a = anchors.get(0);
                for (int i = 0; i < n; i++) { double d = Math.hypot(loop.get(i)[0] - loop.get(a)[0], loop.get(i)[1] - loop.get(a)[1]); if (d > best) { best = d; far = i; } }
                anchors = new ArrayList<>(List.of(Math.min(a, far), Math.max(a, far)));
            }
            for (int i = 0; i < anchors.size(); i++) {
                int a = anchors.get(i), b = anchors.get((i + 1) % anchors.size());
                keep[a] = keep[b] = true;
                simplify(loop, keep, a, b <= a ? b + n : b, 1.9);
            }
            boolean first = true;
            for (int i = 0; i < n; i++) if (keep[i]) {
                if (first) path.moveTo(loop.get(i)[0] * f / 2, loop.get(i)[1] * f / 2); else path.lineTo(loop.get(i)[0] * f / 2, loop.get(i)[1] * f / 2);
                first = false;
            }
            path.closePath();
        }
        Area area = new Area(path);
        for (int y = 0; y < w - 1; y++) for (int x = 0; x < w - 1; x++) {            // pixels reliés par un coin : trait continu
            boolean a = m[y * w + x], b = m[y * w + x + 1], c = m[(y + 1) * w + x], d = m[(y + 1) * w + x + 1];
            Path2D q = new Path2D.Double();
            if (a && d && !b && !c && (thick(m, w, x, y) || thick(m, w, x + 1, y + 1))) continue;
            if (b && c && !a && !d && (thick(m, w, x + 1, y) || thick(m, w, x, y + 1))) continue;
            if (a && d && !b && !c) { q.moveTo((x + 1) * f, y * f); q.lineTo((x + 2) * f, (y + 1) * f); q.lineTo((x + 1) * f, (y + 2) * f); q.lineTo(x * f, (y + 1) * f); }
            else if (b && c && !a && !d) { q.moveTo((x + 1) * f, y * f); q.lineTo((x + 2) * f, (y + 1) * f); q.lineTo((x + 1) * f, (y + 2) * f); q.lineTo(x * f, (y + 1) * f); }
            else continue;
            q.closePath(); area.add(new Area(q));
        }
        return area;
    }

    static List<int[]> destair(List<int[]> unit, int w) {
        int n = unit.size();
        List<int[]> c = new ArrayList<>();                                            // sommets (changements de direction)
        for (int i = 0; i < n; i++) {
            int[] a = unit.get((i + n - 1) % n), p = unit.get(i), b = unit.get((i + 1) % n);
            if ((p[0] - a[0]) * (b[1] - p[1]) != (p[1] - a[1]) * (b[0] - p[0])) c.add(p);
        }
        int m = c.size();
        int[] turn = new int[m];
        for (int i = 0; i < m; i++) {
            int[] a = c.get((i + m - 1) % m), p = c.get(i), b = c.get((i + 1) % m);
            turn[i] = Integer.signum((p[0] - a[0]) * (b[1] - p[1]) - (p[1] - a[1]) * (b[0] - p[0]));
        }
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            int[] p = c.get(i), q = c.get((i + 1) % m);
            int len = (Math.abs(q[0] - p[0]) + Math.abs(q[1] - p[1])) / 2;
            boolean edge = p[0] == q[0] && (p[0] == 0 || p[0] == 2 * w) || p[1] == q[1] && (p[1] == 0 || p[1] == 2 * w);
            if (len <= 4 && !edge && turn[i] != turn[(i + 1) % m]) add(out, new int[]{(p[0] + q[0]) / 2, (p[1] + q[1]) / 2});
            else { add(out, p); add(out, q); }
        }
        if (out.size() > 1 && Arrays.equals(out.get(0), out.get(out.size() - 1))) out.remove(out.size() - 1);
        return out;
    }
    static void add(List<int[]> l, int[] p) { if (l.isEmpty() || !Arrays.equals(l.get(l.size() - 1), p)) l.add(p); }

    static boolean thick(boolean[] m, int w, int x, int y) {
        for (int dy = -1; dy <= 0; dy++) for (int dx = -1; dx <= 0; dx++)
            if (on(m, w, x + dx, y + dy) && on(m, w, x + dx + 1, y + dy) && on(m, w, x + dx, y + dy + 1) && on(m, w, x + dx + 1, y + dy + 1)) return true;
        return false;
    }

    static void simplify(List<int[]> l, boolean[] keep, int a, int b, double eps) {
        if (b - a < 2) return;
        int n = l.size();
        int[] p = l.get(a % n), q = l.get(b % n);
        double dx = q[0] - p[0], dy = q[1] - p[1], len = Math.hypot(dx, dy), best = 0;
        int at = -1;
        for (int i = a + 1; i < b; i++) {
            int[] c = l.get(i % n);
            double d = len == 0 ? Math.hypot(c[0] - p[0], c[1] - p[1]) : Math.abs(dx * (c[1] - p[1]) - dy * (c[0] - p[0])) / len;
            if (d > best) { best = d; at = i; }
        }
        if (best <= eps) return;
        keep[at % n] = true;
        simplify(l, keep, a, at, eps);
        simplify(l, keep, at, b, eps);
    }

    static BufferedImage raster(Area a) {
        BufferedImage i = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = i.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.WHITE); g.fill(a); g.dispose();
        return i;
    }

    static boolean[] mask(BufferedImage s, java.util.function.IntPredicate p) {
        int w = s.getWidth();
        boolean[] m = new boolean[w * w];
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) m[y * w + x] = p.test(s.getRGB(x, y));
        return m;
    }

    /** Peinture routière : contours francs, matière de peinture épaisse, usure là où les granulats affleurent. */
    static BufferedImage paint(BufferedImage src, int seed) {
        BufferedImage m = raster(vector(mask(src, p -> p >>> 24 > 127), src.getWidth()));
        int col = average(src);
        float[] v = mat("peinture", 0), road = mat("asphalte", 0);
        int[] o = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int k = y * N + x, a = m.getRGB(x, y) >>> 24;
            if (a == 0) continue;
            double t = 1 + (v[k] - 1) * 1.3 + (road[k] - 1) * 0.10;
            boolean rim = x > 2 && y > 2 && x < N - 3 && y < N - 3 && (m.getRGB(x - 3, y) >>> 24 < 128 || m.getRGB(x + 3, y) >>> 24 < 128 || m.getRGB(x, y - 3) >>> 24 < 128 || m.getRGB(x, y + 3) >>> 24 < 128);
            if (rim) t *= 0.86;
            double wear = road[k] - 1.0 + (wave(x / 6, y / 6, seed) * 0.8);
            if (wear > 0.76) a = a * 3 / 5;                                          // granulats qui affleurent
            o[k] = argb(a, (col >> 16 & 255) * t, (col >> 8 & 255) * t, (col & 255) * t);
        }
        return image(o);
    }

    static double wave(int x, int y, int seed) {
        double fx = x / 9.0, fy = y / 9.0;
        int i = (int) fx, j = (int) fy;
        double tx = fx - i, ty = fy - j;
        return (rnd(i, j, seed) * (1 - tx) + rnd(i + 1, j, seed) * tx) * (1 - ty) + (rnd(i, j + 1, seed) * (1 - tx) + rnd(i + 1, j + 1, seed) * tx) * ty - 0.5;
    }

    static BufferedImage crack(BufferedImage src, int seed) {
        BufferedImage m = raster(vector(mask(src, p -> p >>> 24 > 60), src.getWidth()));
        int[] o = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            // bords dentelés : petit déplacement par blocs de 4 px, nul au bord de la tuile
            boolean in = x > 9 && y > 9 && x < N - 10 && y < N - 10;
            int u = in ? x + (int) Math.round(wave(x, y, seed) * 7) : x, v = in ? y + (int) Math.round(wave(x, y, seed + 1) * 7) : y;
            int a = m.getRGB(u, v) >>> 24;
            boolean core = a > 0 && m.getRGB(Math.max(0, u - 3), Math.max(0, v - 3)) >>> 24 > 0 && m.getRGB(Math.min(N - 1, u + 3), Math.min(N - 1, v + 3)) >>> 24 > 0;
            if (core) o[y * N + x] = argb(a * 0.96, 14, 13, 13);
            else if (a > 0) o[y * N + x] = argb(a * 0.45, 40, 38, 36);
        }
        return image(o);
    }

    /** Bordure : béton et rainure à bords droits, arêtes marquées. */
    static BufferedImage kerb(BufferedImage src, int seed) {
        int w = src.getWidth(), f = N / w;
        double th = threshold(src);
        boolean[] solid = mask(src, p -> p >>> 24 > 127), light = mask(src, p -> p >>> 24 > 127 && (th < 0 || lum(p) >= th));
        long lr = 0, ln = 0, dr = 0, dn = 0;
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {
            if (!solid[y * w + x]) continue;
            if (light[y * w + x]) { lr += (long) lum(src.getRGB(x, y)); ln++; } else { dr += (long) lum(src.getRGB(x, y)); dn++; }
        }
        double top = ln == 0 ? 150 : lr / (double) ln, groove = dn == 0 ? 55 : dr / (double) dn;
        int[] o = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int k = y * N + x, i = (y / f) * w + x / f;
            if (!solid[i]) continue;
            double v;
            if (light[i]) {
                v = top * (1 + (mat("granit", 0)[k] - 1) * 0.75);
                if (!at(light, w, f, x - 5, y) || !at(light, w, f, x, y - 5)) v *= 1.22;
                else if (!at(light, w, f, x + 5, y) || !at(light, w, f, x, y + 5)) v *= 0.72;
            } else {
                v = groove * (1 + (mat("sable", 0)[k] - 1) * 0.6);
                if (at(light, w, f, x - 8, y - 8)) v *= 0.6;
            }
            o[k] = argb(255, v, v, v * 1.005);
        }
        return image(o);
    }
    static boolean at(boolean[] m, int w, int f, int x, int y) {
        if (x < 0 || y < 0 || x >= N || y >= N) return true;                          // pas d'arête au raccord
        return m[(y / f) * w + x / f];
    }

    public static void main(String[] a) throws Exception {
        File in = new File(a[0]), out = new File(a[2]);
        out.mkdirs();
        String[] names = new File(a[1]).list((d, n) -> n.endsWith(".png"));
        matDir = new File(a[3]);
        if (a.length > 4) names = Arrays.stream(names).filter(n -> n.matches(a[4])).toArray(String[]::new);
        String[] list = names;
        IntStream.range(0, list.length).parallel().forEach(i -> {
            String name = list[i], base = name.replace(".png", "").replaceAll("__rv\\d+$", "");
            int variant = name.contains("__rv") ? Integer.parseInt(name.replaceAll(".*__rv(\\d+)\\.png", "$1")) : 0;
            try {
                File f = new File(in, base + ".png");
                if (!f.exists()) { System.out.println("sans original : " + name); return; }
                BufferedImage s = ImageIO.read(f), o;
                int seed = base.hashCode() & 0xFFFF;
                if (base.equals("blank")) o = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
                else if (base.startsWith("crack")) o = crack(s, seed);
                else if (base.startsWith("kerboverlay")) o = kerb(s, seed);
                else if (base.matches("(lineblock|doublelineblock|iconblock|iconletters).*")) o = paint(s, seed);
                else o = ground(base, s, seed, variant);
                ImageIO.write(o, "png", new File(out, name));
            } catch (Exception e) { throw new RuntimeException(name, e); }
        });
        System.out.println(list.length + " textures");
    }
}
