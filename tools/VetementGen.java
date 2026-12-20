import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

/** Vêtements PersoManager : couleurs et logos actuels + grain de matière ComfyUI, ombrage par face, coutures.
 *  Usage : VetementGen originaux(textures) sortie(textures) matieres [regex]  |  VetementGen planche orig nouv sortie.png */
public class VetementGen {
    static final int N = 1024, K = 16;                        // K pixels par pixel de skin

    public static void main(String[] a) throws Exception {
        if (a[0].equals("planche")) { planche(a); return; }
        File in = new File(a[0]), out = new File(a[1]);
        new File(out, "clothing").mkdirs();
        new File(out, "item").mkdirs();
        int n = 0;
        for (String dir : new String[]{"clothing", "item"}) for (File f : new File(in, dir).listFiles()) {
            String name = f.getName();
            if (!name.endsWith(".png") || name.startsWith("_") || a.length > 3 && !name.matches(a[3])) continue;
            BufferedImage s = ImageIO.read(f);
            boolean skin = dir.equals("clothing");
            String id = name.replaceAll("\\.png$", "").replaceAll("_slim$", "");
            String kind = id.endsWith("_d") ? "d" : id.endsWith("_t") ? "t" : "";
            id = id.replaceAll("_[dt]$", "");
            BufferedImage o = render(s, id, kind, skin, name.endsWith("_slim.png"), a[2]);
            ImageIO.write(o, "png", new File(new File(out, dir), name));
            n++;
        }
        System.out.println(n + " textures");
    }

    /** matière, force du grain */
    static Object[] material(String id) {
        String[][] t = {
            {"baskets|ballerines|talons|chaussures|mocassins|bottines|bottes|rangers", "cuir", "11"},
            {"sandales|tongs|casque", "cuir", "6"},
            {"veste_cuir", "cuir", "16"},
            {"paille", "paille", "22"},
            {"bonnet|pull", "maille", "17"},
            {"jean|jupe_jean", "jean", "16"},
            {"doudoune|impermeable|parka|veste_tech|jogging_tech|veste_survet|veste_volta", "nylon", "9"},
            {"manteau|beret|chapeau|blazer|veste_costume|pantalon_costume|cardigan", "laine", "12"},
            {"sweat|jogging|short_volta", "molleton", "12"},
            {"polo", "pique", "13"},
            {"lin", "lin", "14"},
            {"chemise|robe|jupe|bandana", "popeline", "9"},
            {"tshirt|crop|debardeur|legging", "jersey", "9"},
            {"adidos|veste_lezard", "maillesport", "10"}};
        for (String[] r : t) if (java.util.regex.Pattern.compile(r[0]).matcher(id).find()) return new Object[]{r[1], Double.parseDouble(r[2])};
        return new Object[]{"toile", 12.0};
    }

    static final Map<String, float[]> CACHE = new HashMap<>();

    /** Grain de matière raccordable, T x T, centré sur 0, écart type 1. */
    static float[] grain(String dir, String name, int T) throws Exception {
        float[] g = CACHE.get(name + T);
        if (g != null) return g;
        BufferedImage src = ImageIO.read(new File(dir, name + ".png")), s = new BufferedImage(T, T, 1);
        Graphics2D h = s.createGraphics();
        h.drawImage(src.getScaledInstance(T, T, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        h.dispose();
        float[] l = new float[T * T];
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) l[y * T + x] = (float) lum(s.getRGB(x, y));
        float[] b = blur(l, T, 10);                            // on retire l'éclairage d'ensemble
        for (int i = 0; i < l.length; i++) l[i] -= b[i];
        g = new float[T * T];
        double sq = 0;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {   // raccord : bords remplacés par le milieu
            double e = Math.min(Math.min(x + .5, T - x - .5), Math.min(y + .5, T - y - .5)) / (T * 0.16);
            double t = Math.max(0, Math.min(1, e)), c = l[((y + T / 2) % T) * T + (x + T / 2) % T];
            g[y * T + x] = (float) (c * (1 - t) + l[y * T + x] * t);
            sq += g[y * T + x] * g[y * T + x];
        }
        float sd = (float) Math.sqrt(sq / g.length) + 1e-3f;
        for (int i = 0; i < g.length; i++) g[i] /= sd;
        CACHE.put(name + T, g);
        return g;
    }

    static float[] blur(float[] v, int T, int r) {
        float[] a = new float[v.length], b = new float[v.length];
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) { float s = 0; for (int d = -r; d <= r; d++) s += v[y * T + Math.floorMod(x + d, T)]; a[y * T + x] = s / (2 * r + 1); }
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) { float s = 0; for (int d = -r; d <= r; d++) s += a[Math.floorMod(y + d, T) * T + x]; b[y * T + x] = s / (2 * r + 1); }
        return b;
    }

    static double lum(int c) { return 0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255); }

    /** Médiane 3x3 sur les pixels opaques : efface le bruit du rendu automatique, garde les bords. */
    static int[] median(int[] p, int w, int h) {
        int[] o = p.clone();
        int[][] ch = new int[3][9];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int k = y * w + x;
            if (p[k] >>> 24 == 0) continue;
            int n = 0;
            for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
                int xx = x + i, yy = y + j;
                if (xx < 0 || yy < 0 || xx >= w || yy >= h || p[yy * w + xx] >>> 24 == 0) continue;
                for (int c = 0; c < 3; c++) ch[c][n] = p[yy * w + xx] >> (16 - 8 * c) & 255;
                n++;
            }
            for (int c = 0; c < 3; c++) Arrays.sort(ch[c], 0, n);
            int v = p[k] & 0xFF000000 | ch[0][n / 2] << 16 | ch[1][n / 2] << 8 | ch[2][n / 2];
            if (Math.abs(lum(v) - lum(p[k])) < 22) o[k] = v;          // seul le bruit est lissé : logos et motifs intacts
        }
        return o;
    }

    /** Reflets blancs trop forts ramenés vers la couleur du vêtement. */
    static void soften(int[] p) {
        List<Integer> l = new ArrayList<>();
        for (int c : p) if (c >>> 24 != 0) l.add(c);
        if (l.isEmpty()) return;
        l.sort(Comparator.comparingDouble(VetementGen::lum));
        int mid = l.get(l.size() / 2);
        for (int i = 0; i < p.length; i++) if (p[i] >>> 24 != 0 && lum(p[i]) > lum(mid)) {
            int v = p[i] & 0xFF000000;
            for (int s = 0; s < 24; s += 8) v |= (int) ((mid >> s & 255) * 0.7 + (p[i] >> s & 255) * 0.3) << s;
            p[i] = v;
        }
    }

    /** Faces du patron de skin : {x, y, largeur, hauteur} en pixels de skin, couches de base et dessus. */
    static List<int[]> faces(boolean slim) {
        int a = slim ? 3 : 4;
        int[][] boxes = {{0, 0, 8, 8, 8}, {32, 0, 8, 8, 8}, {16, 16, 8, 12, 4}, {16, 32, 8, 12, 4}, {40, 16, a, 12, 4}, {40, 32, a, 12, 4},
                {32, 48, a, 12, 4}, {48, 48, a, 12, 4}, {0, 16, 4, 12, 4}, {0, 32, 4, 12, 4}, {16, 48, 4, 12, 4}, {0, 48, 4, 12, 4}};
        List<int[]> l = new ArrayList<>();
        for (int[] b : boxes) {
            int u = b[0], v = b[1], w = b[2], h = b[3], d = b[4];
            l.add(new int[]{u + d, v, w, d}); l.add(new int[]{u + d + w, v, w, d});
            l.add(new int[]{u, v + d, d, h}); l.add(new int[]{u + d, v + d, w, h});
            l.add(new int[]{u + d + w, v + d, d, h}); l.add(new int[]{u + 2 * d + w, v + d, w, h});
        }
        return l;
    }

    static BufferedImage render(BufferedImage s, String id, String kind, boolean skin, boolean slim, String mats) throws Exception {
        int sw = s.getWidth(), sh = s.getHeight(), w = skin ? N : sw, h = skin ? N * sh / sw : sh;
        int[] p = s.getRGB(0, 0, sw, sh, null, 0, sw);
        if (!kind.equals("d")) p = median(median(p, sw, sh), sw, sh);
        if (id.matches("(doudoune|impermeable).*") && !kind.equals("d")) soften(p);
        BufferedImage m = new BufferedImage(sw, sh, 1);        // couleurs seules, fond = couleur voisine, pour agrandir sans liseré
        int[] rgb = p.clone();
        for (int it = 0; it < 3; it++) {
            int[] c = rgb.clone();
            for (int i = 0; i < rgb.length; i++) if (c[i] >>> 24 == 0)
                for (int j : new int[]{i - 1, i + 1, i - sw, i + sw}) if (j >= 0 && j < c.length && c[j] >>> 24 != 0) { rgb[i] = c[j]; break; }
        }
        m.setRGB(0, 0, sw, sh, rgb, 0, sw);
        BufferedImage up = new BufferedImage(w, h, 1);
        Graphics2D g = up.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(m, 0, 0, w, h, null);
        g.dispose();
        int[] q = up.getRGB(0, 0, w, h, null, 0, w);
        float[] shade = new float[w * h];
        if (!kind.equals("d")) {
            Object[] mat = material(id);
            int T = skin ? 256 : 192;
            float[] gr = grain(mats, (String) mat[0], T);
            double amp = (double) mat[1] * (kind.equals("t") ? 0.9 : 1);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                double fold = (noise(x / 90.0, y / 46.0) - 0.5) * (skin ? 14 : 8);        // plis doux
                shade[y * w + x] = (float) (gr[(y % T) * T + x % T] * amp + fold);
            }
        }
        if (skin) for (int[] f : faces(slim)) {                  // bords des faces assombris : volume
            int x0 = f[0] * K, y0 = f[1] * K, fw = f[2] * K, fh = f[3] * K;
            for (int y = 0; y < fh && y0 + y < h; y++) for (int x = 0; x < fw && x0 + x < w; x++) {
                double ex = Math.min(x, fw - 1 - x) / (double) K, ey = Math.min(y, fh - 1 - y) / (double) K;
                shade[(y0 + y) * w + x0 + x] -= (float) (30 * Math.max(0, 1 - ex / 1.2) + 16 * Math.max(0, 1 - ey / 1.0));
            }
        }
        double dark = id.contains("hawai") && !kind.equals("t") ? 0.84 : 1;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int k = y * w + x, al = s.getRGB(x * sw / w, y * sh / h) >>> 24;
            int c = q[k], v = al << 24;
            for (int sft = 0; sft < 24; sft += 8) v |= (int) Math.max(0, Math.min(255, (c >> sft & 255) * dark + shade[k])) << sft;
            q[k] = al == 0 ? 0 : v;
        }
        BufferedImage o = new BufferedImage(w, h, 2);
        o.setRGB(0, 0, w, h, q, 0, w);
        if (skin && !kind.equals("d")) details(o, id);
        if (kind.equals("d") && id.matches("(doudoune|impermeable).*")) for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = o.getRGB(x, y);
            if (c >>> 24 != 0 && lum(c) > 170) o.setRGB(x, y, c & 0xFFFFFF | 90 << 24);       // reflets discrets
        }
        return o;
    }

    static double noise(double x, double y) {
        int i = (int) x, j = (int) y;
        double tx = x - i, ty = y - j;
        tx = tx * tx * (3 - 2 * tx); ty = ty * ty * (3 - 2 * ty);
        return (rnd(i, j) * (1 - tx) + rnd(i + 1, j) * tx) * (1 - ty) + (rnd(i, j + 1) * (1 - tx) + rnd(i + 1, j + 1) * tx) * ty;
    }
    static double rnd(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ (h >>> 13)) * 1274126177; return ((h ^ (h >>> 16)) & 0xffff) / 65535.0; }

    /** Coutures, boutons, fermeture éclair, rivets, col : seulement là où le vêtement est opaque. */
    static void details(BufferedImage o, String id) {
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setComposite(AlphaComposite.SrcAtop);
        boolean shoes = id.matches(".*(baskets|talons|chaussures|mocassins|bott|rangers|sandales|tongs|ballerines).*");
        boolean hat = id.matches(".*(bonnet|casquette|chapeau|beret|bob|casque).*");
        boolean legs = id.matches("(jean|jogging|pantalon|chino|cargo|short|legging)_.*");
        boolean jean = id.startsWith("jean") || id.equals("jupe_jean") || id.equals("veste_jean");
        BasicStroke stitch = new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{7, 5}, 0);
        Color thread = jean ? new Color(208, 150, 66, 200) : new Color(255, 255, 255, 55);
        if (!shoes && !hat) {
            g.setStroke(stitch);
            if (legs) for (int x : new int[]{4, 8, 20, 24}) {                    // devant des jambes
                int y = x < 16 ? 20 : 52;
                g.setColor(new Color(0, 0, 0, 80)); g.drawLine(x * K + 8, y * K, x * K + 8, (y + 12) * K);
                g.setColor(thread); g.drawLine(x * K + 14, y * K, x * K + 14, (y + 12) * K);
            } else {
                g.setColor(thread);
                g.drawLine(20 * K, 31 * K + 6, 28 * K, 31 * K + 6); g.drawLine(32 * K, 31 * K + 6, 40 * K, 31 * K + 6);      // ourlet
            }
        }
        int cx = 24 * K, top = 20 * K;
        if (id.matches("(chemise|polo|blazer|veste_jean|veste_costume|cardigan|manteau).*")) {
            int n = id.startsWith("polo") ? 3 : 5;
            g.setStroke(new BasicStroke(2));
            g.setColor(new Color(0, 0, 0, 70)); g.drawLine(cx - 12, top + 20, cx - 12, top + (n == 3 ? 80 : 190)); g.drawLine(cx + 12, top + 20, cx + 12, top + (n == 3 ? 80 : 190));
            for (int i = 0; i < n; i++) {
                int by = top + 26 + i * (n == 3 ? 24 : 36);
                g.setColor(new Color(0, 0, 0, 110)); g.fillOval(cx - 5, by - 3, 12, 12);
                g.setColor(new Color(224, 220, 208)); g.fillOval(cx - 6, by - 6, 12, 12);
                g.setColor(new Color(90, 86, 80)); g.fillRect(cx - 3, by - 1, 2, 2); g.fillRect(cx + 1, by - 1, 2, 2);
            }
            for (int d = -1; d <= 1; d += 2) {                                   // col
                Polygon c = new Polygon(new int[]{cx + d * 4, cx + d * 44, cx + d * 28}, new int[]{top + 18, top + 2, top + 30}, 3);
                g.setColor(new Color(255, 255, 255, 34)); g.fillPolygon(c);
                g.setColor(new Color(0, 0, 0, 120)); g.drawPolygon(c);
            }
        } else if (id.matches("(doudoune|parka|impermeable|veste_tech|veste_survet|veste_volta|veste_adidos|veste_lezard|veste_cuir).*")) {
            g.setColor(new Color(0, 0, 0, 150)); g.fillRect(cx - 4, top, 8, 12 * K);
            g.setColor(new Color(196, 198, 204));
            for (int y = top; y < top + 12 * K; y += 6) g.fillRect(cx - 3 + (y / 6 % 2) * 3, y, 3, 4);
            g.fillRoundRect(cx - 5, top + 14, 10, 20, 5, 5);
        }
        if (jean && legs) {
            for (int x : new int[]{4 * K + 12, 8 * K - 12}) { g.setColor(new Color(130, 84, 40)); g.fillOval(x - 4, 20 * K + 14, 8, 8); g.setColor(new Color(235, 190, 120)); g.fillOval(x - 2, 20 * K + 15, 3, 3); }
            g.setStroke(stitch); g.setColor(thread); g.drawArc(4 * K - 6, 20 * K - 20, 34, 52, 270, 90); g.drawArc(8 * K - 28, 20 * K - 20, 34, 52, 180, 90);
        }
        g.dispose();
    }

    // ------------------------------------------------------------------ Aperçu porté
    static void part(Graphics2D g, BufferedImage t, int dx, int dy, int u, int v, int w, int h) {
        int k = 9, f = t.getWidth() / 64;
        g.drawImage(t, dx * k, dy * k, (dx + w) * k, (dy + h) * k, u * f, v * f, (u + w) * f, (v + h) * f, null);
    }

    static void body(Graphics2D g, BufferedImage t, boolean back) {
        g.setColor(new Color(176, 132, 104));
        g.fillRect(36, 0, 72, 72); g.fillRect(0, 72, 144, 108); g.fillRect(36, 180, 72, 108);
        int[][] front = {{4, 0, 8, 8, 8, 8, 40, 8}, {4, 8, 20, 20, 8, 12, 20, 36}, {0, 8, 44, 20, 4, 12, 44, 36}, {12, 8, 36, 52, 4, 12, 52, 52}, {4, 20, 4, 20, 4, 12, 4, 36}, {8, 20, 20, 52, 4, 12, 4, 52}};
        int[][] rear = {{4, 0, 24, 8, 8, 8, 56, 8}, {4, 8, 32, 20, 8, 12, 32, 36}, {0, 8, 44, 52, 4, 12, 60, 52}, {12, 8, 52, 20, 4, 12, 52, 36}, {4, 20, 28, 52, 4, 12, 12, 52}, {8, 20, 12, 20, 4, 12, 12, 36}};
        for (int[] a : back ? rear : front) { part(g, t, a[0], a[1], a[2], a[3], a[4], a[5]); part(g, t, a[0], a[1], a[6], a[7], a[4], a[5]); }
    }

    /** Comme en jeu : un vêtement de base utilise <id>.png (les calques _t/_d servent aux déclinaisons teintes). */
    static BufferedImage worn(File dir, String id) throws Exception {
        return ImageIO.read(new File(dir, id + ".png"));
    }

    static void planche(String[] a) throws Exception {
        String[] ids = {"chemise_carreaux", "chemise_jean", "chemise_hawai", "polo_lezard_marine", "tshirt_volta", "pull_noel", "sweat_urbain", "doudoune_rouge",
                "veste_cuir", "robe_fleurie", "jean_bleu", "jogging_gris", "baskets_montantes", "rangers", "casquette_noire", "bonnet_nordik"};
        int cw = 660, ch = 330;
        BufferedImage o = new BufferedImage(cw * 2, ch * 8, 1);
        Graphics2D g = o.createGraphics();
        g.setColor(new Color(44, 46, 52)); g.fillRect(0, 0, o.getWidth(), o.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        for (int i = 0; i < ids.length; i++) {
            int x = i % 2 * cw, y = i / 2 * ch;
            g.setColor(Color.WHITE); g.drawString(ids[i] + "   (avant | après face, dos)", x + 12, y + 20);
            for (int k = 0; k < 3; k++) {
                BufferedImage t = worn(new File(k == 0 ? a[1] : a[2], "clothing"), ids[i]);
                Graphics2D h = (Graphics2D) g.create();
                h.translate(x + 20 + k * 200 + (k > 0 ? 40 : 0), y + 32);
                body(h, t, k == 2);
                h.dispose();
            }
        }
        ImageIO.write(o, "png", new File(a[3]));
    }
}
