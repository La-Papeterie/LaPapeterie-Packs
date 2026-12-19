import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Cartes Multimédia en 512x512 (items « generated » : même emprise que l'original 64x64). */
public class CardGen extends PilotGen {
    static String SRC;

    static double[] bbox(String n) throws Exception {
        BufferedImage m = ImageIO.read(new File(SRC, n + ".png"));
        int x0 = 99, y0 = 99, x1 = -1, y1 = -1;
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if ((m.getRGB(x, y) >>> 24) > 20) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y); }
        return new double[]{x0 * 8, y0 * 8, (x1 + 1) * 8, (y1 + 1) * 8};
    }

    static BufferedImage newPrint() { return new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB); }

    static Graphics2D gfx(BufferedImage p) {
        Graphics2D g = p.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g;
    }

    static Font font(String n, int st, double sz) {
        Font f = new Font(n, st, 10);
        if (f.getFamily().equalsIgnoreCase("Dialog")) f = new Font(Font.SANS_SERIF, st, 10);
        return f.deriveFont((float) sz);
    }

    /** Applique l'impression sur la couleur du canevas (là où la carte existe). */
    static void applyPrint(Canvas cv, BufferedImage pr) {
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int p = pr.getRGB(x, y), i = y * N + x;
            double al = (p >>> 24) / 255.0 * Math.min(1, cv.a[i] * 1.0);
            if (al <= 0 || cv.a[i] < 0.5) continue;
            cv.r[i] += ((p >> 16 & 255) - cv.r[i]) * al; cv.g[i] += ((p >> 8 & 255) - cv.g[i]) * al; cv.b[i] += ((p & 255) - cv.b[i]) * al;
        }
    }

    /** Relief + couleur à partir d'un masque (gaufrage, lettres en relief). */
    static void emboss(Canvas cv, BufferedImage mask, double height, int rgb, double sp) {
        float[] m = new float[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) m[y * N + x] = (mask.getRGB(x, y) >>> 24) / 255f;
        float[] b = cv.blur(m, 2);
        for (int i = 0; i < N * N; i++) {
            if (cv.a[i] < 0.5) continue;
            cv.h[i] += (float) (b[i] * height);
            double k = m[i];
            cv.r[i] += ((rgb >> 16 & 255) - cv.r[i]) * k; cv.g[i] += ((rgb >> 8 & 255) - cv.g[i]) * k; cv.b[i] += ((rgb & 255) - cv.b[i]) * k;
            cv.spec[i] += (sp - cv.spec[i]) * k;
        }
    }

    static void grain(Canvas cv, double hAmp, double cAmp, double fiber) {
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x;
            double g = hash(x, y) - 0.5, f = vnoise(x / 1.5, y / 30.0) - 0.5, v = vnoise(x / 60.0, y / 60.0) - 0.5;
            cv.h[i] += (float) (g * hAmp + f * fiber);
            double k = 1 + g * cAmp + f * fiber * 0.03 + v * 0.03;
            cv.r[i] *= (float) k; cv.g[i] *= (float) k; cv.b[i] *= (float) k;
        }
    }

    static void guilloche(Graphics2D g, double x0, double y0, double x1, double y1, Color c, double amp, double freq, int n, double ph) {
        Shape old = g.getClip();
        g.setStroke(new BasicStroke(1.3f));
        g.setColor(c);
        for (int k = 0; k < n; k++) {
            Path2D p = new Path2D.Double();
            for (double x = x0; x <= x1; x += 3) {
                double y = y0 + (y1 - y0) * k / (double) n + amp * Math.sin(x * freq + k * 0.35 + ph) + amp * 0.5 * Math.sin(x * freq * 2.3 - k * 0.2);
                if (x == x0) p.moveTo(x, y); else p.lineTo(x, y);
            }
            g.draw(p);
        }
        g.setClip(old);
    }

    static void photo(Graphics2D g, double x, double y, double w, double h) {
        Shape old = g.getClip();
        g.setClip(new Rectangle2D.Double(x, y, w, h));
        g.setPaint(new GradientPaint((float) x, (float) y, new Color(170, 186, 200), (float) x, (float) (y + h), new Color(112, 132, 150)));
        g.fill(new Rectangle2D.Double(x, y, w, h));
        double cx = x + w / 2;
        g.setColor(new Color(40, 52, 82)); g.fill(new Ellipse2D.Double(cx - w * 0.46, y + h * 0.66, w * 0.92, h * 0.7));
        g.setColor(new Color(214, 170, 138)); g.fill(new RoundRectangle2D.Double(cx - w * 0.10, y + h * 0.52, w * 0.20, h * 0.20, 8, 8));
        g.setPaint(new GradientPaint((float) (cx - w * 0.2), 0, new Color(236, 190, 156), (float) (cx + w * 0.2), 0, new Color(205, 156, 124)));
        g.fill(new Ellipse2D.Double(cx - w * 0.2, y + h * 0.22, w * 0.4, h * 0.38));
        g.setColor(new Color(64, 42, 28)); g.fill(new Arc2D.Double(cx - w * 0.22, y + h * 0.17, w * 0.44, h * 0.30, 0, 180, Arc2D.CHORD));
        g.setColor(new Color(60, 40, 30, 200)); g.fill(new Ellipse2D.Double(cx - w * 0.115, y + h * 0.38, w * 0.06, h * 0.025)); g.fill(new Ellipse2D.Double(cx + w * 0.055, y + h * 0.38, w * 0.06, h * 0.025));
        g.setColor(new Color(150, 90, 80, 180)); g.fill(new Ellipse2D.Double(cx - w * 0.06, y + h * 0.505, w * 0.12, h * 0.02));
        g.setPaint(new RadialGradientPaint((float) cx, (float) (y + h / 2), (float) (h * 0.8), new float[]{0.55f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 70)}));
        g.fill(new Rectangle2D.Double(x, y, w, h));
        g.setClip(old);
    }

    static void flag(Graphics2D g, double x, double y, double w, double h) {
        g.setColor(new Color(0, 35, 149)); g.fill(new Rectangle2D.Double(x, y, w / 3, h));
        g.setColor(new Color(250, 250, 250)); g.fill(new Rectangle2D.Double(x + w / 3, y, w / 3, h));
        g.setColor(new Color(237, 41, 57)); g.fill(new Rectangle2D.Double(x + 2 * w / 3, y, w / 3, h));
        g.setColor(new Color(0, 0, 0, 60)); g.setStroke(new BasicStroke(1.2f)); g.draw(new Rectangle2D.Double(x, y, w, h));
    }

    // ------------------------------------------------------------ carte d'identité / permis
    static BufferedImage idCard(double[] b, boolean permis) {
        double x0 = b[0], y0 = b[1], w = b[2] - b[0], h = b[3] - b[1];
        Canvas cv = new Canvas();
        int base = permis ? 0xF1CBD6 : 0xCFE0F2;
        cv.shape(rrect(x0 + w / 2, y0 + h / 2, w, h, 26), round(9, 9), 0, base, 0.6);
        grain(cv, 0.25, 0.02, 0);
        // hologramme (relief brillant)
        double hx = x0 + w * 0.86, hy = y0 + h * (permis ? 0.52 : 0.70);
        cv.shape(new Sdf() { public double d(double x, double y) { return Math.hypot((x - hx) / 1.6, y - hy) - 26; } }, round(2.5, 6), 9, 0xD8D8E8, 0.95);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setClip(new RoundRectangle2D.Double(x0 + 3, y0 + 3, w - 6, h - 6, 24, 24));
        Color gl = permis ? new Color(214, 120, 150, 70) : new Color(90, 130, 190, 80);
        guilloche(g, x0, y0, x0 + w, y0 + h, gl, 9, 0.045, 38, 0);
        guilloche(g, x0, y0 + h, x0 + w, y0, new Color(255, 255, 255, 80), 7, 0.06, 26, 1.7);
        g.setPaint(new GradientPaint((float) x0, (float) y0, new Color(255, 255, 255, 120), (float) (x0 + w), (float) (y0 + h), new Color(255, 255, 255, 0)));
        g.fill(new Rectangle2D.Double(x0, y0, w, h));
        g.setClip(null);
        Color ink = new Color(34, 44, 70), lab = new Color(92, 104, 130);
        flag(g, x0 + 16, y0 + 14, 40, 26);
        g.setColor(lab); g.setFont(font("Segoe UI Semibold", Font.PLAIN, 12)); g.drawString("RÉPUBLIQUE FRANÇAISE", (float) (x0 + 64), (float) (y0 + 25));
        g.setColor(ink); g.setFont(font("Segoe UI Black", Font.PLAIN, 21));
        g.drawString(permis ? "PERMIS DE CONDUIRE" : "CARTE NATIONALE D'IDENTITÉ", (float) (x0 + 64), (float) (y0 + 47));
        double px = x0 + 18, py = y0 + 62, pw = w * 0.27, ph = h - 62 - 22;
        photo(g, px, py, pw, ph);
        g.setColor(new Color(255, 255, 255, 120)); g.setStroke(new BasicStroke(1.5f)); g.draw(new Rectangle2D.Double(px, py, pw, ph));
        photo(g, px + pw * 0.62, py + ph * 0.62, pw * 0.34, ph * 0.34);
        double tx = px + pw + 22, ty = py + 14, lh = (ph - 6) / 5.0;
        String[][] f = permis
                ? new String[][]{{"1. NOM", ""}, {"2. PRÉNOM", ""}, {"3. NÉ(E) LE", ""}, {"4a DÉLIVRÉ LE", ""}, {"5. N°", ""}}
                : new String[][]{{"NOM", ""}, {"PRÉNOM(S)", ""}, {"NÉ(E) LE", ""}, {"SEXE   TAILLE", ""}, {"N°", ""}};
        for (int i = 0; i < 5; i++) {
            double yy = ty + i * lh;
            g.setColor(lab); g.setFont(font("Segoe UI", Font.PLAIN, 14)); g.drawString(f[i][0], (float) tx, (float) yy);
            g.setColor(new Color(34, 44, 70, 70)); g.setStroke(new BasicStroke(1.2f)); g.draw(new Line2D.Double(tx, yy + 19, tx + w * 0.5, yy + 19));
        }
        if (permis) {
            g.setColor(ink); g.setFont(font("Segoe UI Black", Font.PLAIN, 28)); g.drawString("A  B", (float) (x0 + w - 108), (float) (y0 + h - 22));
        }
        g.setColor(new Color(34, 44, 70, 150)); g.setFont(font("Consolas", Font.PLAIN, 10));
        g.drawString("IDFRA<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<", (float) (x0 + 18), (float) (y0 + h - 8));
        g.dispose();
        applyPrint(cv, pr);
        return cv.render(true);
    }

    // ------------------------------------------------------------ carte d'abonnement
    static BufferedImage subscription(double[] b) {
        double x0 = b[0], y0 = b[1], w = b[2] - b[0], h = b[3] - b[1], cx = x0 + w / 2, cy = y0 + h / 2;
        Canvas cv = new Canvas();
        cv.shape(rrect(cx, cy, w, h, 28), round(8, 8), 0, 0xC9A24B, 0.9);
        cv.shape(rrect(cx, cy, w - 44, h - 44, 16), round(2, 6), 8, 0x15151B, 0.55);
        grain(cv, 0.2, 0.02, 0.3);
        // puce EMV
        double chx = x0 + w * 0.17, chy = y0 + h * 0.37, cw = 78, ch = 60;
        cv.shape(rrect(chx, chy, cw, ch, 12), round(3, 6), 12, 0xD9B45A, 0.95);
        for (double dx : new double[]{-cw / 6, cw / 6}) cv.groove(rrect(chx + dx, chy, 2.5, ch - 8, 1), 2, 1, 0x7A6128);
        for (double dy : new double[]{-ch / 6, ch / 6}) cv.groove(rrect(chx, chy + dy, cw - 8, 2.5, 1), 2, 1, 0x7A6128);
        cv.groove(rrect(chx, chy, 22, 20, 4), 2, 1, 0x7A6128);
        // numéro gaufré
        BufferedImage m = newPrint();
        Graphics2D g = gfx(m);
        g.setColor(Color.WHITE); g.setFont(font("Segoe UI Black", Font.PLAIN, 46));
        g.drawString("ABONNEMENT", (float) (x0 + 34), (float) (y0 + h * 0.78));
        g.setFont(font("Segoe UI Semibold", Font.PLAIN, 20)); g.drawString("CARTE D'ABONNÉ", (float) (x0 + w - 200), (float) (y0 + 52));
        // contactless
        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int k = 1; k <= 4; k++) g.draw(new Arc2D.Double(x0 + w * 0.34 - k * 9, chy - k * 9, k * 18, k * 18, -45, 90, Arc2D.OPEN));
        g.dispose();
        emboss(cv, m, 4, 0xE2C268, 0.9);
        return cv.render(true);
    }

    // ------------------------------------------------------------ billet d'entrée
    static BufferedImage ticket(double[] b) {
        double x0 = b[0], y0 = b[1], w = b[2] - b[0], h = b[3] - b[1], cx = x0 + w / 2, cy = y0 + h / 2;
        double xp = x0 + w * 0.76, x1 = x0 + w;
        Canvas cv = new Canvas();
        Sdf rr = rrect(cx, cy, w, h, 10);
        Sdf notch = (x, y) -> Math.min(Math.min(Math.hypot(x - x0, y - cy) - 30, Math.hypot(x - x1, y - cy) - 30),
                Math.min(Math.hypot(x - xp, y - y0) - 15, Math.hypot(x - xp, y - (y0 + h)) - 15));
        cv.shape((x, y) -> Math.max(rr.d(x, y), -notch.d(x, y)), round(3, 4), 0, 0xF2D14C, 0.2);
        grain(cv, 0.5, 0.05, 1.2);
        for (double y = y0 + 30; y < y0 + h - 22; y += 19) cv.groove(circle(xp, y, 5), 3, 2, 0xA68A1C);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setColor(new Color(178, 36, 36, 220)); g.setStroke(new BasicStroke(3f));
        g.draw(new RoundRectangle2D.Double(x0 + 22, y0 + 20, xp - x0 - 36, h - 40, 14, 14));
        g.setColor(new Color(150, 28, 28)); g.setFont(font("Impact", Font.PLAIN, 74)); g.drawString("ENTRÉE", (float) (x0 + 46), (float) (y0 + h * 0.52));
        g.setColor(new Color(90, 60, 20)); g.setFont(font("Segoe UI Semibold", Font.PLAIN, 20)); g.drawString("ADMIT ONE · 1 PERS.", (float) (x0 + 48), (float) (y0 + h * 0.66));
        g.setFont(font("Consolas", Font.PLAIN, 17)); g.drawString("LIBRE · N° 004217", (float) (x0 + 48), (float) (y0 + h * 0.80));
        // talon : code-barres
        g.setColor(new Color(40, 30, 20, 235));
        double bx = xp + 26;
        for (int k = 0; bx < x1 - 24; k++) { double bw = 2 + (k * 7 % 5); g.fill(new Rectangle2D.Double(bx, y0 + 30, bw, h - 100)); bx += bw + 2 + (k * 3 % 3); }
        g.setFont(font("Consolas", Font.PLAIN, 14)); g.drawString("004217", (float) (xp + 36), (float) (y0 + h - 38));
        g.dispose();
        applyPrint(cv, pr);
        return cv.render(true);
    }

    // ------------------------------------------------------------ carte SIM
    static BufferedImage sim(double[] b) {
        double x0 = b[0], y0 = b[1], w = b[2] - b[0], h = b[3] - b[1], cx = x0 + w / 2, cy = y0 + h / 2, cut = 40;
        Canvas cv = new Canvas();
        Sdf rr = rrect(cx, cy, w, h, 14), xr = (x, y) -> ((x - (x0 + w)) + (y0 - y) + cut) / Math.sqrt(2);
        cv.shape((x, y) -> Math.max(rr.d(x, y), xr.d(x, y)), round(6, 6), 0, 0xE9E9E4, 0.45);
        grain(cv, 0.25, 0.02, 0);
        double chx = cx + w * 0.02, chy = cy + h * 0.02, cw = w * 0.6, ch = h * 0.6;
        cv.shape(rrect(chx, chy, cw, ch, 24), round(2.5, 5), 8, 0xD5AE55, 0.95);
        double[] vx = {-cw / 6, cw / 6};
        for (double dx : vx) cv.groove(rrect(chx + dx, chy + ch * 0.17, 2.6, ch * 0.66, 1), 2.2, 1, 0x6E5622);
        cv.groove(rrect(chx, chy + ch * 0.17, cw - 6, 2.6, 1), 2.2, 1, 0x6E5622);
        cv.groove(rrect(chx, chy - ch * 0.17, cw - 6, 2.6, 1), 2.2, 1, 0x6E5622);
        cv.groove(rrect(chx, chy + ch / 2 - 14, 2.6, 26, 1), 2.2, 1, 0x6E5622);
        cv.groove(rrect(chx, chy - ch / 2 + 14, 2.6, 26, 1), 2.2, 1, 0x6E5622);
        cv.groove(rrect(chx, chy, cw * 0.30, ch * 0.26, 6), 2.2, 1, 0x6E5622);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setColor(new Color(110, 112, 118)); g.setFont(font("Segoe UI Black", Font.PLAIN, 22)); g.drawString("SIM", (float) (x0 + 16), (float) (y0 + 34));
        g.setFont(font("Consolas", Font.PLAIN, 12)); g.drawString("8933 1501 2345 6789", (float) (x0 + 12), (float) (y0 + h - 8));
        g.dispose();
        applyPrint(cv, pr);
        return cv.render(true);
    }

    public static void main(String[] a) throws Exception {
        SRC = a[1];
        File out = new File(a[0]); out.mkdirs();
        ImageIO.write(idCard(bbox("carte_identite"), false), "png", new File(out, "carte_identite.png"));
        ImageIO.write(idCard(bbox("permis_conduire"), true), "png", new File(out, "permis_conduire.png"));
        ImageIO.write(subscription(bbox("subscription_card")), "png", new File(out, "subscription_card.png"));
        ImageIO.write(ticket(bbox("entry_ticket")), "png", new File(out, "entry_ticket.png"));
        ImageIO.write(sim(bbox("sim_card")), "png", new File(out, "sim_card.png"));
        System.out.println("ok");
    }
}
