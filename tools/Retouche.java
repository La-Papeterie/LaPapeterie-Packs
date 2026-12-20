import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;

/** Avant/après la retouche ComfyUI (voir comfy_retouche.py) : prep, post (taille, alpha, raccords, zones gardées), planche. */
public class Retouche {
    static BufferedImage argb(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), 2);
        int[] p = s.getRGB(0, 0, s.getWidth(), s.getHeight(), null, 0, s.getWidth());
        o.setRGB(0, 0, s.getWidth(), s.getHeight(), p, 0, s.getWidth());
        return o;
    }
    static BufferedImage read(String f) throws IOException { return argb(ImageIO.read(new File(f))); }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("prep")) prep(a[1], a[2]);
        else if (a[0].equals("post")) post(a[1], a[2], a[3], a[4], a.length > 5 ? a[5] : "");
        else planche(a);
    }

    /** Fond transparent : couleur des bords étirée de quelques pixels puis gris, au lieu du noir. */
    static void prep(String in, String out) throws IOException {
        BufferedImage s = read(in);
        int w = s.getWidth(), h = s.getHeight();
        int[] p = s.getRGB(0, 0, w, h, null, 0, w);
        boolean[] full = new boolean[w * h];
        for (int i = 0; i < p.length; i++) full[i] = p[i] >>> 24 > 127;
        for (int it = 0; it < 6; it++) {
            boolean[] next = full.clone();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int k = y * w + x;
                if (full[k]) continue;
                int j = x > 0 && full[k - 1] ? k - 1 : x < w - 1 && full[k + 1] ? k + 1 : y > 0 && full[k - w] ? k - w : y < h - 1 && full[k + w] ? k + w : -1;
                if (j >= 0) { p[k] = p[j]; next[k] = true; }
            }
            full = next;
        }
        for (int i = 0; i < p.length; i++) p[i] = 0xFF000000 | (full[i] ? p[i] : 0x808080);
        BufferedImage o = new BufferedImage(w, h, 1);
        o.setRGB(0, 0, w, h, p, 0, w);
        ImageIO.write(o, "png", new File(out));
    }

    static BufferedImage resize(BufferedImage s, int w, int h) {
        if (s.getWidth() == w && s.getHeight() == h) return s;
        BufferedImage o = new BufferedImage(w, h, 2);
        Graphics2D g = o.createGraphics();
        g.drawImage(s.getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        g.dispose();
        return o;
    }

    /** keep : "x,y,l,h;..." en fractions 0..1, zones reprises de l'original (textes, chiffres). */
    static void post(String orig, String ai, String out, String flags, String keep) throws IOException {
        BufferedImage o = read(orig);
        int w = o.getWidth(), h = o.getHeight();
        BufferedImage r = resize(read(ai), w, h);
        int[] po = o.getRGB(0, 0, w, h, null, 0, w), pr = r.getRGB(0, 0, w, h, null, 0, w), q = pr.clone();
        if (flags.contains("c")) for (double[] off = {0}; off[0] == 0; off[0] = 1) {
            double sum = 0; int n = 0;
            for (int i = 0; i < q.length; i++) if (po[i] >>> 24 > 127) { sum += lum(po[i]) - lum(pr[i]); n++; }
            double lift = sum / Math.max(1, n);                          // même luminosité moyenne que l'original
        for (int i = 0; i < q.length; i++) {      // teintes d'origine, matière de l'IA
            double d = lum(pr[i]) - lum(po[i]) + lift;
            int v = 0xFF000000;
            for (int c = 0; c < 24; c += 8) v |= (int) Math.max(0, Math.min(255, (po[i] >> c & 255) + d)) << c;
            q[i] = pr[i] = v;
        }
        }
        if (flags.contains("t")) for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            // bords remplacés par le milieu de l'image (continu d'un bloc à l'autre)
            double ex = Math.min(x + .5, w - x - .5) / (w * 0.16), ey = Math.min(y + .5, h - y - .5) / (h * 0.16);
            double t = Math.max(0, Math.min(1, Math.min(ex, ey)));
            if (t < 1) q[y * w + x] = mix(pr[((y + h / 2) % h) * w + (x + w / 2) % w], pr[y * w + x], t * t * (3 - 2 * t));
        }
        for (String box : keep.split(";")) {
            if (box.isEmpty()) continue;
            String[] c = box.split(",");
            int x0 = (int) (Double.parseDouble(c[0]) * w), y0 = (int) (Double.parseDouble(c[1]) * h);
            int x1 = x0 + (int) (Double.parseDouble(c[2]) * w), y1 = y0 + (int) (Double.parseDouble(c[3]) * h);
            for (int y = Math.max(0, y0); y < Math.min(h, y1); y++) for (int x = Math.max(0, x0); x < Math.min(w, x1); x++) {
                double t = Math.min(1, Math.min(Math.min(x - x0, x1 - 1 - x), Math.min(y - y0, y1 - 1 - y)) / 3.0);
                q[y * w + x] = mix(q[y * w + x], po[y * w + x], t);
            }
        }
        for (int i = 0; i < q.length; i++) {
            int al = po[i] >>> 24;
            q[i] = al == 255 ? q[i] | 0xFF000000 : al == 0 ? po[i] : (po[i] & 0xFF000000) | (al > 200 ? q[i] & 0xFFFFFF : po[i] & 0xFFFFFF);
        }
        BufferedImage res = new BufferedImage(w, h, 2);
        res.setRGB(0, 0, w, h, q, 0, w);
        ImageIO.write(res, "png", new File(out));
    }

    static double lum(int c) { return 0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255); }

    static int mix(int a, int b, double t) {
        int v = 0xFF000000;
        for (int s = 0; s < 24; s += 8) v |= (int) Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return v;
    }

    /** planche sortie liste.txt ; chaque ligne "avant|après|nom". 3 paires par ligne. */
    static void planche(String[] a) throws IOException {
        java.util.List<String> l = java.nio.file.Files.readAllLines(new File(a[2]).toPath());
        int c = l.size() > 60 ? 160 : 256, cols = l.size() > 60 ? 5 : 3, cw = c * 2 + 24, ch = c + 22;
        BufferedImage o = new BufferedImage(cols * cw, (l.size() + cols - 1) / cols * ch, 1);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setColor(new Color(58, 62, 70));
        g.fillRect(0, 0, o.getWidth(), o.getHeight());
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        for (int i = 0; i < l.size(); i++) {
            String[] p = l.get(i).split("\\|");
            int x = i % cols * cw, y = i / cols * ch;
            for (int k = 0; k < 2; k++) {
                BufferedImage m = read(p[k]);
                double f = Math.min((double) c / m.getWidth(), (double) c / m.getHeight());
                g.drawImage(m, x + k * c, y, (int) (m.getWidth() * f), (int) (m.getHeight() * f), null);
            }
            g.setColor(Color.WHITE);
            g.drawString(p[2], x + 3, y + c + 15);
        }
        ImageIO.write(o, "png", new File(a[1]));
    }
}
