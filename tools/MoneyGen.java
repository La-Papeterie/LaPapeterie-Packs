import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Pièces et billets (Économie), jetons (Casino), 512x512, même emprise que les originaux 64x64.
 *  Usage : java MoneyGen <items Economie> <items Casino> <sortie> */
public class MoneyGen extends ToolGen {
    static final int COPPER = 0xC9774A, GOLD = 0xD3AE4E, SILVER = 0xC4C8CE;

    static Sdf star(double cx, double cy, double r) {
        double[] xs = new double[10], ys = new double[10];
        for (int i = 0; i < 10; i++) { double a = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? r : r * 0.45; xs[i] = cx + rr * Math.cos(a); ys[i] = cy + rr * Math.sin(a); }
        return poly(xs, ys);
    }

    /** Reflets anisotropes et grain d'un métal frappé, sur le disque de rayon r. */
    static void metal(Canvas cv, double cx, double cy, double r0, double r1) {
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double d = Math.hypot(x - cx, y - cy);
            if (d < r0 || d > r1) continue;
            int i = y * N + x;
            double a = Math.atan2(y - cy, x - cx);
            double k = 1 + 0.13 * Math.cos(2 * (a + 0.85)) + 0.05 * Math.cos(4 * a + 1) + (hash(x, y) - 0.5) * 0.07 + (vnoise(d / 2.2, a * 3) - 0.5) * 0.07;
            cv.r[i] *= (float) k; cv.g[i] *= (float) k; cv.b[i] *= (float) k;
        }
    }

    static BufferedImage coin(double[] bb, String label, int outer, int inner, int scallops) {
        double cx = (bb[0] + bb[2]) / 2, cy = (bb[1] + bb[3]) / 2, R = (bb[2] - bb[0]) / 2;
        Canvas cv = new Canvas();
        Sdf disc = (x, y) -> {
            double d = Math.hypot(x - cx, y - cy) - R;
            if (scallops > 0) { double a = Math.atan2(y - cy, x - cx) + Math.PI / 2, st = 2 * Math.PI / scallops, m = a - st * Math.floor(a / st + 0.5); d += 9 * Math.exp(-m * m / 0.003); }
            return d;
        };
        cv.shape(disc, round(14, 12), 0, outer, 0.85);
        if (scallops == 0) for (int k = 0; k < 110; k++) {                                   // tranche cannelée
            double a = k * Math.PI * 2 / 110;
            cv.groove(capsule(cx + (R - 7) * Math.cos(a), cy + (R - 7) * Math.sin(a), cx + R * Math.cos(a), cy + R * Math.sin(a), 1.6), 3, 1.5, mix(outer, 0, 0.45));
        }
        cv.groove((x, y) -> Math.abs(Math.hypot(x - cx, y - cy) - (R - 13)) - 2.5, 3, 2.5, mix(outer, 0, 0.35));
        boolean bi = inner != outer;
        double ri = R * (bi ? 0.68 : 0.78);
        cv.shape(circle(cx, cy, ri), round(6, 8), bi ? 15 : 9, inner, 0.85);
        if (bi) cv.groove((x, y) -> Math.abs(Math.hypot(x - cx, y - cy) - ri - 2) - 2, 4, 2, 0x4A4230);
        metal(cv, cx, cy, ri, R); metal(cv, cx, cy, 0, ri);
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6, rr = (R - 13 + ri) / 2 + (bi ? 0 : 3);
            cv.shape(star(cx + rr * Math.cos(a), cy + rr * Math.sin(a), R * 0.062), round(5, 5), bi ? 14 : 12, mix(outer, 0xFFFFFF, 0.18), 0.9);
        }
        BufferedImage m = newPrint();
        Graphics2D g = gfx(m);
        g.setColor(Color.WHITE);
        double fs = R * (label.length() > 1 ? 0.62 : 0.86);
        g.setFont(font("Georgia", Font.BOLD, fs));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(label, (float) (cx - ri * 0.30 - fm.stringWidth(label) / 2.0), (float) (cy + fs * 0.27));
        // carte d'Europe stylisée
        double[][] eu = {{.05, -.62}, {.30, -.68}, {.34, -.40}, {.62, -.46}, {.70, -.12}, {.52, .02}, {.66, .30}, {.46, .36}, {.52, .62}, {.34, .50}, {.30, .28}, {.12, .50}, {-.02, .42}, {.12, .12}, {.00, -.06}, {.22, -.22}, {.12, -.34}};
        Path2D p = new Path2D.Double();
        for (int i = 0; i < eu.length; i++) { double x = cx + ri * (eu[i][0] * 0.82 + 0.10), y = cy + ri * eu[i][1] * 0.95; if (i == 0) p.moveTo(x, y); else p.lineTo(x, y); }
        p.closePath();
        g.setColor(new Color(255, 255, 255, 120)); g.fill(p);
        g.setColor(Color.WHITE); g.setFont(font("Georgia", Font.PLAIN, R * 0.13));
        String unit = label.equals("1") || label.equals("2") && bi ? "EURO" : "CENT";
        g.drawString(unit, (float) (cx - ri * 0.62), (float) (cy + ri * 0.64));
        g.dispose();
        emboss(cv, m, 6, mix(inner, 0xFFFFFF, 0.10), 0.92);
        return cv.render(true);
    }

    static BufferedImage bill(double[] b, int value, int col) {
        double x0 = b[0], y0 = b[1], w = b[2] - b[0], h = b[3] - b[1];
        Canvas cv = new Canvas();
        cv.shape(rrect(x0 + w / 2, y0 + h / 2, w, h, 8), round(3, 4), 0, mix(col, 0xFFFFFF, 0.62), 0.12);
        grain(cv, 0.55, 0.04, 0.9);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setClip(new Rectangle2D.Double(x0 + 4, y0 + 4, w - 8, h - 8));
        Color ink = new Color(mix(col, 0x000000, 0.55)), mid = new Color(col);
        g.setPaint(new GradientPaint((float) x0, 0, new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 90), (float) (x0 + w * 0.7), 0, new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 20)));
        g.fill(new Rectangle2D.Double(x0, y0, w, h));
        guilloche(g, x0, y0, x0 + w, y0 + h, new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 90), 10, 0.035, 34, value);
        guilloche(g, x0, y0 + h, x0 + w, y0, new Color(255, 255, 255, 110), 6, 0.06, 24, value * 0.7);
        // arches
        g.setStroke(new BasicStroke(7f));
        for (int k = 0; k < 3; k++) {
            double ax = x0 + w * (0.36 + k * 0.11), aw = w * 0.085, top = y0 + h * (0.30 + 0.09 * k);
            Path2D p = new Path2D.Double();
            p.moveTo(ax, y0 + h * 0.86); p.lineTo(ax, top + aw / 2); p.append(new Arc2D.Double(ax, top, aw, aw, 180, -180, Arc2D.OPEN), true); p.lineTo(ax + aw, y0 + h * 0.86);
            g.setColor(new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 75)); g.fill(p);
            g.setColor(new Color(ink.getRed(), ink.getGreen(), ink.getBlue(), 190)); g.draw(p);
        }
        // drapeau européen
        g.setColor(new Color(24, 54, 150)); g.fill(new Rectangle2D.Double(x0 + 20, y0 + 20, 76, 52));
        g.setColor(new Color(255, 214, 40));
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6, sx = x0 + 58 + 18 * Math.cos(a), sy = y0 + 46 + 18 * Math.sin(a);
            g.fill(new Ellipse2D.Double(sx - 3, sy - 3, 6, 6));
        }
        g.setColor(ink); g.setFont(font("Segoe UI Black", Font.PLAIN, 26)); g.drawString("EURO ΕΥΡΩ", (float) (x0 + 110), (float) (y0 + 58));
        g.setFont(font("Georgia", Font.BOLD, 100)); g.drawString(String.valueOf(value), (float) (x0 + 24), (float) (y0 + h - 22));
        g.setFont(font("Georgia", Font.BOLD, 44)); String s = String.valueOf(value);
        g.drawString(s, (float) (x0 + w * 0.70 - g.getFontMetrics().stringWidth(s)), (float) (y0 + 60));
        g.setFont(font("Consolas", Font.PLAIN, 15)); g.drawString("X" + (48213700 + value) + "915", (float) (x0 + w * 0.42), (float) (y0 + h - 14));
        // bande holographique et filigrane
        double hx = x0 + w * 0.74;
        g.setPaint(new LinearGradientPaint((float) hx, (float) y0, (float) (hx + 46), (float) (y0 + h * 0.55), new float[]{0f, .25f, .5f, .75f, 1f},
                new Color[]{new Color(210, 215, 225), new Color(170, 230, 235), new Color(230, 190, 240), new Color(245, 235, 180), new Color(200, 205, 215)}, MultipleGradientPaint.CycleMethod.REFLECT));
        g.fill(new Rectangle2D.Double(hx, y0, 46, h));
        g.setColor(new Color(255, 255, 255, 210)); g.fill(new Ellipse2D.Double(hx + 5, y0 + 36, 36, 36));
        g.setColor(ink); g.setFont(font("Georgia", Font.BOLD, 19)); g.drawString("€", (float) (hx + 17), (float) (y0 + 61));
        g.setColor(new Color(255, 255, 255, 120)); g.fill(new Ellipse2D.Double(x0 + w * 0.83, y0 + h * 0.28, w * 0.13, h * 0.46));
        g.setColor(new Color(ink.getRed(), ink.getGreen(), ink.getBlue(), 60)); g.setFont(font("Georgia", Font.BOLD, 30)); g.drawString(s, (float) (x0 + w * 0.85), (float) (y0 + h * 0.56));
        g.setClip(null);
        g.setColor(ink); g.setStroke(new BasicStroke(3f)); g.draw(new Rectangle2D.Double(x0 + 4, y0 + 4, w - 8, h - 8));
        g.dispose();
        applyPrint(cv, pr);
        return cv.render(true);
    }

    static BufferedImage chip(BufferedImage src, double[] bb, int value) {
        double cx = (bb[0] + bb[2]) / 2, cy = (bb[1] + bb[3]) / 2, R = (bb[2] - bb[0]) / 2;
        int ox = (int) cx / 8, oy = (int) cy / 8;
        int base = src.getRGB(ox, oy - (int) (R * 0.62 / 8)) & 0xFFFFFF, inlay = src.getRGB(ox, oy) & 0xFFFFFF;
        // couleur dominante de l'anneau (les inserts ne sont pas au sommet)
        int lum = (base >> 16 & 255) + (base >> 8 & 255) + (base & 255);
        int insert = value == 1 ? 0xC81E1E : 0xF2F2EE;
        Canvas cv = new Canvas();
        cv.shape(circle(cx, cy, R), round(12, 14), 0, base, 0.45);
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + (value == 1 ? Math.PI / 3 * 0.0 : 0);
            paint(cv, (x, y) -> {
                double d = Math.hypot(x - cx, y - cy), an = Math.atan2(y - cy, x - cx) - a; an = Math.atan2(Math.sin(an), Math.cos(an));
                return Math.max(Math.max(Math.abs(an) * d - R * 0.13, d - R + 2), R * 0.64 - d);
            }, insert, 0.45, 1);
        }
        grain(cv, 0.6, 0.05, 0);
        cv.groove((x, y) -> Math.abs(Math.hypot(x - cx, y - cy) - R * 0.62) - 3, 5, 3, mix(base, 0, 0.3));
        cv.shape(circle(cx, cy, R * 0.55), round(3, 5), 14, inlay, 0.35);
        cv.groove((x, y) -> Math.abs(Math.hypot(x - cx, y - cy) - R * 0.49) - 2, 3, 2, 0xC9A23E);
        for (int k = 0; k < 24; k++) {
            double a = (k + 0.5) * Math.PI / 12;
            cv.shape(circle(cx + R * 0.585 * Math.cos(a), cy + R * 0.585 * Math.sin(a), 4.5), dome(4.5, 3), 15, mix(base, lum > 400 ? 0 : 0xFFFFFF, 0.35), 0.6);
        }
        BufferedImage m = newPrint();
        Graphics2D g = gfx(m);
        g.setColor(Color.WHITE);
        String s = String.valueOf(value);
        g.setFont(font("Georgia", Font.BOLD, R * (s.length() > 3 ? 0.34 : s.length() > 2 ? 0.42 : 0.55)));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (float) (cx - fm.stringWidth(s) / 2.0), (float) (cy + fm.getAscent() * 0.36));
        g.dispose();
        int il = (inlay >> 16 & 255) + (inlay >> 8 & 255) + (inlay & 255);
        emboss(cv, m, 3, il > 400 ? 0x2A2A2E : 0xE8D48A, 0.7);
        return cv.render(true);
    }

    public static void main(String[] a) throws Exception {
        File eco = new File(a[2], "economie"), cas = new File(a[2], "casino");
        eco.mkdirs(); cas.mkdirs();
        SRC = a[0];
        for (String[] c : new String[][]{{"piece_1_centime", "1"}, {"piece_2_centimes", "2"}, {"piece_5_centimes", "5"}})
            ImageIO.write(coin(bbox(c[0]), c[1], COPPER, COPPER, 0), "png", new File(eco, c[0] + ".png"));
        for (String[] c : new String[][]{{"piece_10_centimes", "10"}, {"piece_20_centimes", "20"}, {"piece_50_centimes", "50"}})
            ImageIO.write(coin(bbox(c[0]), c[1], GOLD, GOLD, c[1].equals("20") ? 7 : 0), "png", new File(eco, c[0] + ".png"));
        ImageIO.write(coin(bbox("piece_1_euro"), "1", SILVER, GOLD, 0), "png", new File(eco, "piece_1_euro.png"));
        ImageIO.write(coin(bbox("piece_2_euros"), "2", GOLD, SILVER, 0), "png", new File(eco, "piece_2_euros.png"));
        int[][] bills = {{5, 0x8E9A88}, {10, 0xC4515A}, {20, 0x4C78B8}, {50, 0xD9822F}, {100, 0x4E9A5C}, {200, 0xC9A53A}, {500, 0x8A5CA8}};
        for (int[] v : bills) ImageIO.write(bill(bbox("billet_" + v[0] + "_euros"), v[0], v[1]), "png", new File(eco, "billet_" + v[0] + "_euros.png"));
        SRC = a[1];
        for (int v : new int[]{1, 5, 10, 25, 50, 100, 500, 1000})
            ImageIO.write(chip(ImageIO.read(new File(SRC, "jeton_" + v + ".png")), bbox("jeton_" + v), v), "png", new File(cas, "jeton_" + v + ".png"));
        System.out.println("ok");
    }
}
