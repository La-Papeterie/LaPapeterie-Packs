import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** iPhone 512x1024 : dos (5 couleurs), tranche, écran, lentille. Texels carrés (64x128 d'origine, 8 px par texel). */
public class IphoneGen extends PilotGen {
    static final int H = 1024;
    static final String[] NAMES = {"argent", "bleu", "bordeaux", "noir", "rose"};
    static final int[] BACK = {0xDCDCDA, 0x3A5F8E, 0x6B1C28, 0x2B2B2D, 0xEAB8C0};
    static final int[] FRAME = {0xC8C9CB, 0x4C6280, 0x5E2A31, 0x3B3C3F, 0xD6B2B6};

    static Sdf sh(Sdf f, int yo) { return (x, y) -> f.d(x, y + yo); }
    static Sdf rr(double cx, double cy, double w, double h, double r, int yo) { return sh(rrect(cx, cy, w, h, r), yo); }
    static Sdf ci(double cx, double cy, double r, int yo) { return sh(circle(cx, cy, r), yo); }

    static int mix(int a, int b, double t) {
        return c((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t) << 16 | c((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t) << 8 | c((a & 255) * (1 - t) + (b & 255) * t);
    }

    // ------------------------------------------------------------ dos
    static void backScene(Canvas cv, int back, int frame, int yo) {
        cv.fill(mix(back, 0, 0.4), 0);
        int dark = mix(back, 0x000000, 0.35), plateCol = mix(back, 0xFFFFFF, 0.05);
        // verre dépoli : grain fin + légère variation
        cv.shape(rr(256, 512, 512, H, 104, yo), round(12, 26), 2, back, 0.22);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x, gy = y + yo;
            double g = hash(x, gy) - 0.5, v = vnoise(x / 40.0, gy / 40.0) - 0.5;
            cv.h[i] += (float) (g * 0.25);
            double k = 1 + g * 0.02 + v * 0.05 - (gy / (double) H - 0.5) * 0.05;
            cv.r[i] *= (float) k; cv.g[i] *= (float) k; cv.b[i] *= (float) k;
        }
        // logo de l'OS (OsUpdate.java, step 2) : disque r14, creux r6 en (+6,-8), tige 5x7 ; échelle 3.4
        final double K = 3.4, LX = 256, LY = 575;
        Sdf logo = sh((x, y) -> {
            double px = (x - LX) / K, py = (y - LY) / K;
            double disc = Math.hypot(px, py) - 14, bite = Math.hypot(px - 6, py + 8) - 6;
            double body = Math.max(disc, -bite);
            double stem = Math.max(Math.abs(px - 0.5) - 2.5, Math.abs(py + 18.5) - 3.5);
            return Math.min(body, stem) * K;
        }, yo);
        cv.groove(sh((x, y) -> logo.d(x, y + yo) - 3, yo), 2, 2, dark);
        cv.shape(logo, round(5, 10), 14, mix(back, 0xFFFFFF, 0.45), 0.95);
        // bloc caméra : cadre métal + verre brillant
        cv.shape(rr(144, 144, 256, 256, 52, yo), round(16, 8), 12, frame, 0.9);
        cv.shape(rr(144, 144, 232, 232, 40, yo), round(6, 8), 22, mix(back, 0x000000, 0.12), 0.95);
        // logements des 3 objectifs (les lentilles sont des éléments du modèle)
        double[][] L = {{85, 82}, {85, 199}, {195, 140}};
        for (double[] l : L) {
            cv.groove(ci(l[0], l[1], 56, yo), 5, 5, 0x0A0A0C);
        }
        // flash, micro
        cv.shape(ci(205, 62, 15, yo), dome(15, 3), 24, 0x1A1A1A, 0.6);
        cv.shape(ci(205, 62, 9, yo), dome(9, 2), 27, 0xFFE9A8, 0.7);
        cv.glow(205, 62 - yo, 14, 255, 220, 140, 0.35);
        cv.shape(ci(205, 226, 11, yo), dome(11, 2), 24, 0x101012, 0.5);
        cv.shape(ci(60, 236, 4, yo), dome(4, 1), 24, 0x0A0A0A, 0.4);
    }

    static BufferedImage back(int idx) {
        BufferedImage out = new BufferedImage(N, H, BufferedImage.TYPE_INT_ARGB);
        int[][] win = {{0, 0, 384}, {256, 384, 640}, {512, 640, 1024}};
        for (int[] w : win) {
            Canvas cv = new Canvas();
            backScene(cv, BACK[idx], FRAME[idx], w[0]);
            BufferedImage im = cv.render(false);
            for (int y = w[1]; y < w[2]; y++) for (int x = 0; x < N; x++) out.setRGB(x, y, im.getRGB(x, y - w[0]));
        }
        return out;
    }

    // ------------------------------------------------------------ tranche (aluminium satiné, profil arrondi)
    static BufferedImage side(int idx) {
        Canvas cv = new Canvas();
        int f = FRAME[idx];
        cv.fill(f, 0.5);
        cv.shape(rrect(256, 256, 512, 512, 230), round(40, 230), 0, f, 0.9);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x;
            double g = hash(x, y) - 0.5, s = vnoise(x / 3.0, y / 90.0) - 0.5;
            cv.h[i] += (float) (g * 0.1);
            double k = 1 + g * 0.02 + s * 0.06;
            cv.r[i] *= (float) k; cv.g[i] *= (float) k; cv.b[i] *= (float) k;
        }
        return cv.render(false);
    }

    // ------------------------------------------------------------ lentille
    static BufferedImage lens() {
        Canvas cv = new Canvas();
        cv.fill(0x2A2B2E, 0.3);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x;
            double s = vnoise(x / 2.0, y / 40.0) - 0.5;
            double k = 1 + s * 0.12;
            cv.r[i] *= (float) k; cv.g[i] *= (float) k; cv.b[i] *= (float) k;
        }
        cv.shape(circle(256, 256, 208), round(26, 26), 4, 0x8C8F95, 0.95);      // bague chromée
        cv.groove(sh((x, y) -> Math.abs(Math.hypot(x - 256, y - 256) - 168) - 3, 0), 6, 2, 0x35363A);
        cv.groove(circle(256, 256, 162), 14, 40, 0x05070D);
        cv.groove(sh((x, y) -> Math.abs(Math.hypot(x - 256, y - 256) - 110) - 2, 0), 3, 2, 0x10182A);
        cv.groove(sh((x, y) -> Math.abs(Math.hypot(x - 256, y - 256) - 60) - 2, 0), 3, 2, 0x10182A);
        cv.glow(215, 205, 46, 70, 100, 220, 0.9);   // reflet traitement antireflet bleu
        cv.glow(305, 315, 38, 150, 60, 190, 0.5);   // reflet violet
        cv.glow(256, 256, 70, 20, 30, 60, 0.6);
        cv.shape(circle(196, 190, 14), dome(14, 2), 36, 0xDCE6FF, 0.9);
        cv.glow(196, 190, 18, 200, 220, 255, 0.5);
        return cv.render(false);
    }

    // ------------------------------------------------------------ écran (écran de verrouillage)
    static Font font(String n, int st, int sz) {
        Font f = new Font(n, st, sz);
        return f.getFamily().equalsIgnoreCase("Dialog") ? new Font(Font.SANS_SERIF, st, sz) : f;
    }

    static BufferedImage screen() {
        int W = N;
        BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        // fond de verre noir
        Graphics2D g = im.createGraphics();
        g.setColor(new Color(6, 6, 8)); g.fillRect(0, 0, W, H);
        // fond d'écran : dégradé + nuages
        int[] st = {0x2A1B5E, 0x5A2C78, 0x9B4A80, 0xE8826A, 0xF6A56E};
        double[] ps = {0, 0.28, 0.55, 0.82, 1};
        int bz = 14;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            Sdf d = rrect(256, 512, W - 2 * bz, H - 2 * bz, 90);
            double cov = Math.max(0, Math.min(1, 0.5 - d.d(x + .5, y + .5)));
            if (cov <= 0) continue;
            double t = y / (double) (H - 1);
            int k = 0; while (k < 3 && t > ps[k + 1]) k++;
            double u = (t - ps[k]) / (ps[k + 1] - ps[k]); u = u * u * (3 - 2 * u);
            int col = mix(st[k], st[k + 1], u);
            double cl = vnoise(x / 120.0, y / 120.0) * 0.55 + vnoise(x / 50.0, y / 50.0) * 0.3 + vnoise(x / 20.0, y / 20.0) * 0.15 - 0.5;
            col = mix(col, cl > 0 ? 0xFFC8D8 : 0x1A0E3A, Math.min(0.3, Math.abs(cl) * 0.55));
            int bg = im.getRGB(x, y);
            im.setRGB(x, y, 255 << 24 | mix(bg & 0xFFFFFF, col, cov));
        }
        g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        // Dynamic Island
        g.setColor(Color.BLACK); g.fill(new RoundRectangle2D.Double(256 - 100, 36, 200, 58, 58, 58));
        g.setColor(new Color(14, 18, 36)); g.fill(new Ellipse2D.Double(256 + 56, 53, 24, 24));
        g.setColor(new Color(40, 60, 130, 200)); g.fill(new Ellipse2D.Double(256 + 62, 59, 12, 12));
        g.setColor(new Color(200, 220, 255, 200)); g.fill(new Ellipse2D.Double(256 + 64, 61, 3.5, 3.5));
        // date + heure
        g.setColor(new Color(255, 255, 255, 215));
        g.setFont(font("Segoe UI Semibold", Font.PLAIN, 36));
        centered(g, "lundi 4 décembre", 256, 190);
        g.setColor(new Color(255, 255, 255, 240));
        g.setFont(font("Segoe UI Light", Font.PLAIN, 220));
        centered(g, "12:30", 256, 400);
        // boutons lampe / appareil photo
        for (int s = 0; s < 2; s++) {
            double cx = s == 0 ? 96 : 416, cy = 880;
            g.setColor(new Color(20, 14, 30, 110)); g.fill(new Ellipse2D.Double(cx - 46, cy - 46, 92, 92));
            g.setColor(new Color(255, 255, 255, 40)); g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(cx - 46, cy - 46, 92, 92));
            g.setColor(new Color(255, 255, 255, 235));
            if (s == 0) { // lampe torche
                g.fill(new RoundRectangle2D.Double(cx - 14, cy - 24, 28, 14, 6, 6));
                Path2D p = new Path2D.Double(); p.moveTo(cx - 14, cy - 12); p.lineTo(cx + 14, cy - 12); p.lineTo(cx + 9, cy - 2); p.lineTo(cx - 9, cy - 2); p.closePath(); g.fill(p);
                g.fill(new RoundRectangle2D.Double(cx - 9, cy - 2, 18, 28, 6, 6));
            } else { // appareil photo
                g.fill(new RoundRectangle2D.Double(cx - 28, cy - 16, 56, 38, 10, 10));
                g.fill(new RoundRectangle2D.Double(cx - 12, cy - 24, 24, 10, 4, 4));
                g.setColor(new Color(60, 40, 80, 220)); g.fill(new Ellipse2D.Double(cx - 13, cy - 8, 26, 26));
                g.setColor(new Color(255, 255, 255, 235)); g.fill(new Ellipse2D.Double(cx - 8, cy - 3, 16, 16));
            }
        }
        // barre d'accueil
        g.setColor(new Color(255, 255, 255, 235)); g.fill(new RoundRectangle2D.Double(256 - 150, 978, 300, 11, 11, 11));
        // reflets du verre
        Polygon gl = new Polygon(new int[]{0, 330, 0}, new int[]{0, 0, 520}, 3);
        g.setClip(new RoundRectangle2D.Double(0, 0, W, H, 104, 104));
        g.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 46), 160, 160, new Color(255, 255, 255, 0)));
        g.fill(gl);
        g.setPaint(new GradientPaint(W, H, new Color(255, 255, 255, 18), W - 120, H - 160, new Color(255, 255, 255, 0)));
        g.fill(new Polygon(new int[]{W, W, 140}, new int[]{H, 300, H}, 3));
        g.setClip(null);
        g.setColor(new Color(255, 255, 255, 38)); g.setStroke(new BasicStroke(3f));
        g.draw(new RoundRectangle2D.Double(bz - 2, bz - 2, W - 2 * bz + 4, H - 2 * bz + 4, 94, 94));
        g.dispose();
        return im;
    }

    static void centered(Graphics2D g, String s, double cx, double y) {
        FontMetrics m = g.getFontMetrics();
        g.drawString(s, (float) (cx - m.stringWidth(s) / 2.0), (float) y);
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]); out.mkdirs();
        ImageIO.write(screen(), "png", new File(out, "iphone_screen.png"));
        ImageIO.write(lens(), "png", new File(out, "iphone_lens.png"));
        for (int i = 0; i < 5; i++) {
            ImageIO.write(back(i), "png", new File(out, "iphone_" + NAMES[i] + "_back.png"));
            ImageIO.write(side(i), "png", new File(out, "iphone_" + NAMES[i] + "_side.png"));
            System.out.println(NAMES[i]);
        }
    }
}
