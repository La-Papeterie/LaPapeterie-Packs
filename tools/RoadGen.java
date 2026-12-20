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
 * Usage : java RoadGen <block d'origine> <block du pack (liste des noms)> <sortie>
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

    /** Champ de granulats : pour chaque pixel, valeur de la pierre (0..1), proximité du bord (0 = dans le liant) et facette. */
    static final class Stones {
        final float[] tone = new float[N * N], edge = new float[N * N], facet = new float[N * N];
        Stones(int cells, int seed, int variant) {
            double cs = N / (double) cells;
            double[][] sx = new double[cells][cells], sy = new double[cells][cells], tn = new double[cells][cells];
            for (int j = 0; j < cells; j++) for (int i = 0; i < cells; i++) {
                boolean border = i < 3 || j < 3 || i >= cells - 3 || j >= cells - 3;          // bord commun à toutes les variantes
                int s = border ? seed : seed + 7919 * variant;
                sx[j][i] = (i + 0.08 + 0.84 * rnd(i, j, s)) * cs;
                sy[j][i] = (j + 0.08 + 0.84 * rnd(i, j, s + 1)) * cs;
                tn[j][i] = rnd(i, j, s + 2);
            }
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
                int ci = (int) (x / cs), cj = (int) (y / cs);
                double d1 = 1e9, d2 = 1e9, t = 0, bx = 0, by = 0;
                for (int dj = -2; dj <= 2; dj++) for (int di = -2; di <= 2; di++) {
                    int i = Math.floorMod(ci + di, cells), j = Math.floorMod(cj + dj, cells);
                    double px = sx[j][i] + (ci + di - i) * cs, py = sy[j][i] + (cj + dj - j) * cs;
                    double d = Math.hypot(x + .5 - px, y + .5 - py);
                    if (d < d1) { d2 = d1; d1 = d; t = tn[j][i]; bx = x + .5 - px; by = y + .5 - py; } else if (d < d2) d2 = d;
                }
                int k = y * N + x;
                tone[k] = (float) t;
                edge[k] = (float) Math.min(1, (d2 - d1) / 1.8);
                facet[k] = (float) Math.max(-1, Math.min(1, -(bx + by) / cs));
            }
        }
    }

    /** Sol sans joints. contrast : écart entre pierres, binder : assombrissement du liant, chips : éclats clairs. */
    static void surface(int[] out, int base, Stones s, int seed, double contrast, double binder, double chips) {
        int r = base >> 16 & 255, g = base >> 8 & 255, b = base & 255;
        double add = Math.max(0, 40 - lum(base)) * 0.35;                                  // l'asphalte noir garde son grain visible
        for (int k = 0; k < N * N; k++) {
            double t = s.tone[k], m = 1 + (t - 0.5) * 2 * contrast + s.facet[k] * contrast * 0.55;
            double lift = (t - 0.5) * 2 * contrast * 60 * (add / 14);
            if (t > 1 - chips) { m += 0.28; lift += 14; }
            if (t < chips) m -= 0.22;
            m *= 1 - binder * (1 - s.edge[k]);
            m *= 1 + (rnd(k % N, k / N, seed) - 0.5) * 0.09;
            out[k] = argb(255, r * m + lift + add * s.edge[k], g * m + lift + add * s.edge[k], b * m + lift + add * s.edge[k]);
        }
    }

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
        int[] o = new int[N * N];
        int avg = average(src);
        double th = base.startsWith("roadblock") ? -1 : threshold(src);
        if (th >= 0) return pavers(src, th, seed, variant);
        if (base.contains("concrete") || base.startsWith("sidewalk") || base.equals("streetblocks14") || base.contains("pale")) {
            surface(o, avg, new Stones(150, seed, variant), seed, 0.055, 0.04, 0.012);
            pores(o, seed + variant, 650, 0.62);
        } else if (base.contains("muddy")) {
            surface(o, avg, new Stones(96, seed, variant), seed, 0.09, 0.14, 0.02);
            if (base.contains("dried")) cracksNet(o, seed, variant);
            else puddles(o, src, avg);
            pores(o, seed + variant, 260, 0.55);
        } else if (base.contains("white") || base.contains("yellow") || base.contains("blue") || base.contains("green") || base.contains("red")) {
            surface(o, avg, new Stones(78, seed, variant), seed, 0.085, 0.16, 0.015);     // revêtement coloré
        } else if (base.contains("fine")) {
            surface(o, avg, new Stones(96, seed, variant), seed, 0.20, 0.28, 0.035);
        } else if (base.contains("light")) {
            surface(o, avg, new Stones(52, seed, variant), seed, 0.24, 0.30, 0.06);
        } else {
            surface(o, avg, new Stones(60, seed, variant), seed, 0.24, 0.32, 0.045);
        }
        return image(o);
    }

    static void pores(int[] o, int seed, int count, double dark) {
        for (int n = 0; n < count; n++) {
            int cx = (int) (rnd(n, 1, seed) * N), cy = (int) (rnd(n, 2, seed) * N);
            int rad = rnd(n, 3, seed) < 0.9 ? 1 : 3;
            for (int dy = -rad; dy <= rad; dy++) for (int dx = -rad; dx <= rad; dx++) {
                if (dx * dx + dy * dy > rad * rad) continue;
                int k = Math.floorMod(cy + dy, N) * N + Math.floorMod(cx + dx, N), p = o[k];
                double m = dy > 0 && rad > 1 ? 1.12 : dark;
                o[k] = argb(255, (p >> 16 & 255) * m, (p >> 8 & 255) * m, (p & 255) * m);
            }
        }
    }

    static void puddles(int[] o, BufferedImage src, int avg) {
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int p = src.getRGB(x * src.getWidth() / N, y * src.getHeight() / N);
            if (lum(p) > lum(0xFF000000 | avg) * 0.72) continue;
            int k = y * N + x, q = o[k];
            o[k] = argb(255, (q >> 16 & 255) * 0.55, (q >> 8 & 255) * 0.55, (q & 255) * 0.60);
        }
    }

    /** Craquelures de boue sèche : frontières de grandes cellules, un pixel clair sur la lèvre. */
    static void cracksNet(int[] o, int seed, int variant) {
        Stones big = new Stones(7, seed + 31, variant), small = new Stones(22, seed + 57, variant);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int k = y * N + x, p = o[k];
            int kx = Math.floorMod(x + (int) ((rnd(x / 6, y / 6, seed) - 0.5) * 6), N), ky = Math.floorMod(y + (int) ((rnd(x / 6, y / 6, seed + 3) - 0.5) * 6), N);
            double e = big.edge[ky * N + kx], e2 = small.edge[ky * N + kx];
            double m = e < 0.85 ? 0.42 : e2 < 0.5 && big.tone[k] > 0.45 ? 0.68 : 1;
            if (m == 1 && big.edge[Math.floorMod(ky - 3, N) * N + Math.floorMod(kx - 3, N)] < 0.85) m = 1.18;
            o[k] = argb(255, (p >> 16 & 255) * m, (p >> 8 & 255) * m, (p & 255) * m);
        }
    }

    static BufferedImage pavers(BufferedImage s, double th, int seed, int variant) {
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
        Stones grain = new Stones(120, seed, variant), sand = new Stones(170, seed + 5, variant);
        int[] o = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int k = y * N + x, l = label[(y / f) * w + x / f];
            double r, g, b, m;
            if (l == 0) {                                                    // joint : sable
                r = jr / (double) jn; g = jg / (double) jn; b = jb / (double) jn;
                m = 0.86 + (sand.tone[k] - 0.5) * 0.65 - 0.12 * (1 - sand.edge[k]);
                if (lab(label, w, f, x - 7, y - 7) != 0) m *= 0.62;          // ombre portée franche
            } else {
                r = pr / (double) pn; g = pg / (double) pn; b = pb / (double) pn;
                m = 1 + (rnd(l, seed, 9) - 0.5) * 0.22 + (grain.tone[k] - 0.5) * 0.20 + grain.facet[k] * 0.05 - 0.10 * (1 - grain.edge[k]);
                if (grain.tone[k] > 0.975) m += 0.22;
                if (grain.tone[k] < 0.02) m -= 0.28;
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

    /** Peinture routière : aplat franc, granulats visibles dessous, quelques éclats nets. */
    static BufferedImage paint(BufferedImage src, Stones st, int seed) {
        BufferedImage m = raster(vector(mask(src, p -> p >>> 24 > 127), src.getWidth()));
        int col = average(src);
        double boost = lum(col) > 180 ? 1.01 : 1.04;
        int[] o = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int k = y * N + x, a = m.getRGB(x, y) >>> 24;
            if (a == 0) continue;
            double v = boost * (1 + (st.tone[k] - 0.5) * 0.13 + st.facet[k] * 0.045 - 0.14 * (1 - st.edge[k])) + (rnd(x, y, seed) - 0.5) * 0.04;
            boolean rim = x > 2 && y > 2 && x < N - 3 && y < N - 3 && (m.getRGB(x - 3, y) >>> 24 < 128 || m.getRGB(x + 3, y) >>> 24 < 128 || m.getRGB(x, y - 3) >>> 24 < 128 || m.getRGB(x, y + 3) >>> 24 < 128);
            if (rim) v *= 0.86;
            if (st.tone[k] < 0.007 && st.edge[k] > 0.3) a = 0;                        // éclat : on voit la route
            o[k] = argb(a, (col >> 16 & 255) * v, (col >> 8 & 255) * v, (col & 255) * v);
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
    static BufferedImage kerb(BufferedImage src, Stones st, int seed) {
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
                v = top * (1 + (st.tone[k] - 0.5) * 0.17 + st.facet[k] * 0.05 - 0.08 * (1 - st.edge[k]));
                if (st.tone[k] < 0.02) v *= 0.70;
                if (!at(light, w, f, x - 5, y) || !at(light, w, f, x, y - 5)) v *= 1.22;
                else if (!at(light, w, f, x + 5, y) || !at(light, w, f, x, y + 5)) v *= 0.72;
            } else {
                v = groove * (1 + (st.tone[k] - 0.5) * 0.5);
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
        Stones paintStones = new Stones(72, 11, 0), kerbStones = new Stones(130, 23, 0);
        IntStream.range(0, names.length).parallel().forEach(i -> {
            String name = names[i], base = name.replace(".png", "").replaceAll("__rv\\d+$", "");
            int variant = name.contains("__rv") ? Integer.parseInt(name.replaceAll(".*__rv(\\d+)\\.png", "$1")) : 0;
            try {
                File f = new File(in, base + ".png");
                if (!f.exists()) { System.out.println("sans original : " + name); return; }
                BufferedImage s = ImageIO.read(f), o;
                int seed = base.hashCode() & 0xFFFF;
                if (base.equals("blank")) o = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
                else if (base.startsWith("crack")) o = crack(s, seed);
                else if (base.startsWith("kerboverlay")) o = kerb(s, kerbStones, seed);
                else if (base.matches("(lineblock|doublelineblock|iconblock|iconletters).*")) o = paint(s, paintStones, seed);
                else o = ground(base, s, seed, variant);
                ImageIO.write(o, "png", new File(out, name));
            } catch (Exception e) { throw new RuntimeException(name, e); }
        });
        System.out.println(names.length + " textures");
    }
}
