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
        String m = base.contains("dried") ? "terre" : base.contains("muddy") ? "sable"
                : base.contains("concrete") || base.contains("pale") ? "beton"
                : base.startsWith("sidewalk") || base.equals("streetblocks14") ? "granit" : "asphalte";
        double gain = m.equals("asphalte") ? (lum(avg) > 150 ? 0.35 : base.contains("light") ? 1.0 : 0.75) : m.equals("terre") ? 1.0 : base.contains("muddy") ? 0.45 : 0.8;
        float[] v = mat(m, variant);
        int[] o = new int[N * N];
        for (int k = 0; k < N * N; k++) o[k] = tint(avg, 1 + (v[k] - 1) * gain);
        if (base.contains("muddy") && !base.contains("dried")) puddles(o, variant);
        return image(o);
    }

    /** Boue humide : flaques lisses et luisantes, propres à chaque variante à l'intérieur du bloc. */
    static void puddles(int[] o, int variant) {
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double edge = Math.min(Math.min(x, N - 1 - x), Math.min(y, N - 1 - y)) / 80.0;
            double n = water(x, y, 0);
            if (variant > 0) n += (water(x, y, variant) - n) * Math.min(1, edge);
            double w = Math.max(0, Math.min(1, (n - 0.56) * 22));
            if (w <= 0) continue;
            int k = y * N + x, q = o[k];
            double shine = Math.max(0, 1 - Math.abs(n - 0.575) * 70) * 34;           // liseré brillant au bord
            double r = 40, g = 27, b = 17;
            o[k] = argb(255, (q >> 16 & 255) * (1 - w * 0.85) + r * w * 0.85 + shine, (q >> 8 & 255) * (1 - w * 0.85) + g * w * 0.85 + shine, (q & 255) * (1 - w * 0.85) + b * w * 0.85 + shine);
        }
    }
    static double water(int x, int y, int seed) {
        double v = 0, a = 0.67;
        for (int cells : new int[]{4, 9}) {
            double fx = x * cells / (double) N, fy = y * cells / (double) N;
            int i = (int) fx, j = (int) fy;
            double tx = fx - i, ty = fy - j;
            tx = tx * tx * (3 - 2 * tx); ty = ty * ty * (3 - 2 * ty);
            int i1 = (i + 1) % cells, j1 = (j + 1) % cells, s = seed * 31 + cells;
            v += a * ((rnd(i, j, s) * (1 - tx) + rnd(i1, j, s) * tx) * (1 - ty) + (rnd(i, j1, s) * (1 - tx) + rnd(i1, j1, s) * tx) * ty);
            a = 0.33;
        }
        return v;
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

    /** Contours lisses à bords francs : masque agrandi x4, traits d'un pixel reliés, escaliers lissés, vrais angles gardés. */
    static Area vector(boolean[] src, int sw) {
        int F = 4, w = sw * F;
        boolean[] m = new boolean[w * w];
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) m[y * w + x] = src[(y / F) * sw + x / F];
        for (int y = 0; y < sw; y++) for (int x = 0; x < sw; x++) {                    // traits d'un pixel : épaissis
            if (!src[y * sw + x] || thick(src, sw, x, y)) continue;
            for (int j = Math.max(0, y * F - 2); j < Math.min(w, (y + 1) * F + 2); j++)
                for (int i = Math.max(0, x * F - 2); i < Math.min(w, (x + 1) * F + 2); i++) m[j * w + i] = true;
        }
        for (int y = 0; y < sw - 1; y++) for (int x = 0; x < sw - 1; x++) {
            boolean a = src[y * sw + x], b = src[y * sw + x + 1], c = src[(y + 1) * sw + x], d = src[(y + 1) * sw + x + 1];
            boolean main = a && d && !b && !c && !(thick(src, sw, x, y) && thick(src, sw, x + 1, y + 1));
            boolean anti = b && c && !a && !d && !(thick(src, sw, x + 1, y) && thick(src, sw, x, y + 1));
            if (!main && !anti) continue;
            int cx = (x + 1) * F, cy = (y + 1) * F;                                  // losange au point de contact
            for (int j = -F; j < F; j++) for (int i = -F; i < F; i++) if (Math.abs(i + .5) + Math.abs(j + .5) <= F) m[(cy + j) * w + cx + i] = true;
        }
        Map<Integer, List<Integer>> next = new HashMap<>();
        int V = w + 1;
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {
            if (!m[y * w + x]) continue;
            if (!on(m, w, x, y - 1)) next.computeIfAbsent(y * V + x, k -> new ArrayList<>()).add(y * V + x + 1);
            if (!on(m, w, x + 1, y)) next.computeIfAbsent(y * V + x + 1, k -> new ArrayList<>()).add((y + 1) * V + x + 1);
            if (!on(m, w, x, y + 1)) next.computeIfAbsent((y + 1) * V + x + 1, k -> new ArrayList<>()).add((y + 1) * V + x);
            if (!on(m, w, x - 1, y)) next.computeIfAbsent((y + 1) * V + x, k -> new ArrayList<>()).add(y * V + x);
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
                loop.add(new int[]{cur % V, cur / V});
                cur = to;
            } while (cur != start);
            int n = loop.size();
            if (n < 8) continue;
            boolean[] fixed = new boolean[n];
            for (int i = 0; i < n; i++) {
                int[] p = loop.get(i);
                if (p[0] == 0 || p[0] == w) fixed[i] = true;                          // bords de tuile : raccord intact
                if (p[1] == 0 || p[1] == w) fixed[i] = true;
                if (run(loop, i, -1) >= 3 * F && run(loop, i, 1) >= 3 * F && turns(loop, i)) fixed[i] = true;
            }
            double[] px = new double[n], py = new double[n];
            for (int i = 0; i < n; i++) { px[i] = loop.get(i)[0]; py[i] = loop.get(i)[1]; }
            for (int it = 0; it < 90; it++) {                                       // lissage (écart type ~1,7 pixel d'origine)
                double[] qx = px.clone(), qy = py.clone();
                for (int i = 0; i < n; i++) if (!fixed[i]) {
                    int a = (i + n - 1) % n, b = (i + 1) % n;
                    qx[i] = (px[a] + 2 * px[i] + px[b]) / 4; qy[i] = (py[a] + 2 * py[i] + py[b]) / 4;
                }
                px = qx; py = qy;
            }
            List<int[]> sm = new ArrayList<>();                                     // puis droites : efface l'ondulation restante
            for (int i = 0; i < n; i++) sm.add(new int[]{(int) Math.round(px[i] * 16), (int) Math.round(py[i] * 16)});
            boolean[] keep = new boolean[n];
            List<Integer> anchors = new ArrayList<>();
            for (int i = 0; i < n; i++) if (fixed[i]) anchors.add(i);
            if (anchors.size() < 2) {
                int a = anchors.isEmpty() ? 0 : anchors.get(0), far = a; double best = -1;
                for (int i = 0; i < n; i++) { double d = Math.hypot(px[i] - px[a], py[i] - py[a]); if (d > best) { best = d; far = i; } }
                anchors = new ArrayList<>(List.of(Math.min(a, far), Math.max(a, far)));
            }
            for (int i = 0; i < anchors.size(); i++) {
                int a = anchors.get(i), b = anchors.get((i + 1) % anchors.size());
                keep[a] = keep[b] = true;
                simplify(sm, keep, a, b <= a ? b + n : b, 3.0 * 16);
            }
            List<double[]> poly = new ArrayList<>();
            for (int i = 0; i < n; i++) if (keep[i]) poly.add(new double[]{px[i] * f, py[i] * f});
            for (int it = 0; it < 3; it++) poly = chaikin(poly);
            for (int i = 0; i < poly.size(); i++) if (i == 0) path.moveTo(poly.get(i)[0], poly.get(i)[1]); else path.lineTo(poly.get(i)[0], poly.get(i)[1]);
            path.closePath();
        }
        return new Area(path);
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

    static List<double[]> chaikin(List<double[]> l) {
        int n = l.size();
        List<double[]> o = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double[] a = l.get((i + n - 1) % n), p = l.get(i), b = l.get((i + 1) % n);
            double ux = p[0] - a[0], uy = p[1] - a[1], vx = b[0] - p[0], vy = b[1] - p[1];
            double turn = Math.abs(Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy));
            boolean edge = p[0] < 1 || p[1] < 1 || p[0] > N - 1 || p[1] > N - 1;
            if (turn > 1.05 || edge) { o.add(p); continue; }                        // plus de 60° : angle voulu
            o.add(new double[]{p[0] - ux * 0.25, p[1] - uy * 0.25});
            o.add(new double[]{p[0] + vx * 0.25, p[1] + vy * 0.25});
        }
        return o;
    }

    static boolean turns(List<int[]> l, int i) {
        int n = l.size();
        int[] a = l.get((i + n - 1) % n), p = l.get(i), b = l.get((i + 1) % n);
        return (p[0] - a[0]) * (b[1] - p[1]) != (p[1] - a[1]) * (b[0] - p[0]);
    }

    /** Longueur du segment droit partant du sommet i dans le sens d. */
    static int run(List<int[]> l, int i, int d) {
        int n = l.size(), k = 1;
        while (k < 64 && !turns(l, Math.floorMod(i + d * k, n))) k++;
        return k;
    }

    static boolean thick(boolean[] m, int w, int x, int y) {
        for (int dy = -1; dy <= 0; dy++) for (int dx = -1; dx <= 0; dx++)
            if (on(m, w, x + dx, y + dy) && on(m, w, x + dx + 1, y + dy) && on(m, w, x + dx, y + dy + 1) && on(m, w, x + dx + 1, y + dy + 1)) return true;
        return false;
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
        return paint(src, raster(vector(mask(src, p -> p >>> 24 > 127), src.getWidth())), seed);
    }
    /** Lignes : les diagonales sont lissées par un flou qui boucle sur les bords (droites d'un bloc à l'autre). */
    static BufferedImage lines(BufferedImage src, int seed) {
        int w = src.getWidth(), k = N / w, changes = 0, painted = 0;
        boolean[] m = mask(src, p -> p >>> 24 > 127);
        for (int y = 1; y < w; y++) {                        // en diagonale, le début du trait bouge une ligne sur deux
            int a = -1, b = -1;
            for (int x = 0; x < w; x++) { if (a < 0 && m[(y - 1) * w + x]) a = x; if (b < 0 && m[y * w + x]) b = x; }
            if (b >= 0) painted++;
            if (a >= 0 && b >= 0 && a != b && Math.abs(a - b) <= 2) changes++;
        }
        if (changes < 8 || changes * 3 < painted) return paint(src, seed);
        int r = 3 * k;
        double[] g = new double[2 * r + 1];
        double sum = 0;
        for (int i = -r; i <= r; i++) sum += g[i + r] = Math.exp(-i * i / (0.72 * k * k));
        double[] h = new double[N * N], v = new double[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++)
            for (int i = -r; i <= r; i++) if (m[(y / k) * w + Math.floorMod(x + i, N) / k]) h[y * N + x] += g[i + r] / sum;
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++)
            for (int i = -r; i <= r; i++) v[y * N + x] += h[Math.floorMod(y + i, N) * N + x] * g[i + r] / sum;
        int[] o = new int[N * N];
        for (int i = 0; i < o.length; i++) o[i] = clamp(((v[i] - 0.5) * 14 + 0.5) * 255) << 24 | 0xFFFFFF;
        return paint(src, image(o), seed);
    }
    static BufferedImage paint(BufferedImage src, BufferedImage m, int seed) {
        int col = average(src);
        int cr = col >> 16 & 255, cg = col >> 8 & 255, cb = col & 255;
        if (cr > 150 && cg > 150 && cb < 110) col = 0xD6AC2C;                       // jaune routier, moins criard
        else if (lum(col) > 180) col = 0xDCDBD4;                                     // blanc légèrement cassé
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

    static final String[] WORDS = {"STOP", "BUS", "TAXI", "LIVRAISON"}, SPEEDS = {"20", "30", "50"};
    /** Mots et vitesses : vraie police étirée dans l'emprise du dessin de base (_0, _4...), puis tournée comme lui. */
    static BufferedImage lettering(File in, String base, int seed) throws Exception {
        int id = Integer.parseInt(base.substring(base.indexOf('_') + 1)), turn = id % 4;
        BufferedImage ref = ImageIO.read(new File(in, base.substring(0, base.indexOf('_') + 1) + (id - turn) + ".png"));
        int w = ref.getWidth(), x0 = w, y0 = w, x1 = 0, y1 = 0;
        for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) if (ref.getRGB(x, y) >>> 24 > 127) {
            x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x + 1); y1 = Math.max(y1, y + 1);
        }
        String text = (base.startsWith("markingword") ? WORDS : SPEEDS)[id / 4];
        double f = N / (double) w;
        java.awt.font.GlyphVector g = new Font("Arial", Font.BOLD, 200).createGlyphVector(
                new java.awt.font.FontRenderContext(null, true, true), text);
        Rectangle2D b = g.getOutline().getBounds2D();
        AffineTransform t = new AffineTransform();
        t.quadrantRotate(turn, N / 2.0, N / 2.0);                                      // horaire à l'écran
        t.translate(x0 * f, y0 * f);
        t.scale((x1 - x0) * f / b.getWidth(), (y1 - y0) * f / b.getHeight());
        t.translate(-b.getX(), -b.getY());
        return paint(ref, raster(new Area(t.createTransformedShape(g.getOutline()))), seed);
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
                else if (base.startsWith("markingword") || base.startsWith("markingspeed") && !base.matches("markingspeed_1[2-5]")) o = lettering(in, base, seed);
                else if (base.matches("(lineblock|doublelineblock).*")) o = lines(s, seed);
                else if (base.matches("(lineblock|doublelineblock|iconblock|iconletters|marking).*")) o = paint(s, seed);
                else o = ground(base, s, seed, variant);
                ImageIO.write(o, "png", new File(out, name));
            } catch (Exception e) { throw new RuntimeException(name, e); }
        });
        System.out.println(list.length + " textures");
    }
}
