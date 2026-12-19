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

    // carte d'Europe simplifiée, coordonnées -1..1
    // {longitude, latitude}
    static final double[][][] EUROPE = {
        {{-9,37},{-9,43},{-2,43.5},{-1,46},{-4.5,48.5},{-1.5,49.7},{2,51},{5,53},{8,54},{8,57},{10,57.5},{11,54.5},{14,54},{19,54.5},{21,57},{24,59},{30,60},{32,55},{32,47},{29,45},{28,41.5},{24,40.5},{23,37},{21,39},{19,42},{13,45.5},{16,42},{18.5,40},{16,38},{15.5,40},{11,42.5},{9,44.3},{3,43.2},{0,40},{-2,36.7},{-6,36}},
        {{5,59},{5,62},{11,65},{15,68},{20,70},{28,71},{31,69},{29,66},{30,62},{22,60},{22,65},{18,63},{18,59},{14,55.5},{11,59},{8,58}},
        {{-5,50},{1,51},{1.7,52.7},{-1,54.5},{-2,57.5},{-5,58.5},{-6,56},{-3,54},{-5,53},{-3,52},{-5,51.5}},
        {{-10,52},{-6,52},{-6,55},{-8,55.3},{-10,54}}};

    static Shape europe(double cx, double cy, double r) {
        Path2D p = new Path2D.Double();
        for (double[][] poly : EUROPE) { for (int i = 0; i < poly.length; i++) { double x = cx + r * (poly[i][0] - 10) / 24, y = cy - r * (poly[i][1] - 53) / 19; if (i == 0) p.moveTo(x, y); else p.lineTo(x, y); } p.closePath(); }
        return p;
    }

    static void centeredText(Graphics2D g, String s, double cx, double y) {
        g.drawString(s, (float) (cx - g.getFontMetrics().stringWidth(s) / 2.0), (float) y);
    }

    /** Face commune des pièces en euro. edge : 0 lisse, 1 gorge (2c), 2 cannelée fine, 3 sept encoches (20c), 4 festons (10c/50c), 5 cannelures interrompues (1 €). */
    static BufferedImage coin(double[] bb, String label, int outer, int inner, int edge) {
        double cx = (bb[0] + bb[2]) / 2, cy = (bb[1] + bb[3]) / 2, R = (bb[2] - bb[0]) / 2;
        boolean bi = inner != outer, big = bi, small = label.equals("5") && outer == COPPER || (label.equals("1") || label.equals("2")) && !bi;
        Canvas cv = new Canvas();
        Sdf disc = (x, y) -> {
            double d = Math.hypot(x - cx, y - cy) - R, a = Math.atan2(y - cy, x - cx) + Math.PI / 2;
            if (edge == 3) { double st = 2 * Math.PI / 7, m = a - st * Math.floor(a / st + 0.5); d += 9 * Math.exp(-m * m / 0.0025); }
            if (edge == 4) d += 2.2 * (0.5 + 0.5 * Math.cos(a * 50));
            return d;
        };
        cv.shape(disc, round(14, 12), 0, outer, 0.85);
        if (edge == 2 || edge == 5) for (int k = 0; k < 130; k++) {
            if (edge == 5 && (k / 11) % 2 == 1) continue;
            double a = k * Math.PI * 2 / 130;
            cv.groove(capsule(cx + (R - 6) * Math.cos(a), cy + (R - 6) * Math.sin(a), cx + R * Math.cos(a), cy + R * Math.sin(a), 1.4), 3, 1.4, mix(outer, 0, 0.45));
        }
        if (edge == 1) cv.groove((x, y) -> Math.abs(Math.hypot(x - cx, y - cy) - (R - 4)) - 1.5, 4, 1.5, mix(outer, 0, 0.5));
        cv.groove((x, y) -> Math.abs(Math.hypot(x - cx, y - cy) - (R - 12)) - 2, 3, 2, mix(outer, 0, 0.3));
        double ri = R * (bi ? 0.70 : 0.90);
        if (bi) {
            cv.shape(circle(cx, cy, ri), round(5, 6), 15, inner, 0.85);
            cv.groove((x, y) -> Math.abs(Math.hypot(x - cx, y - cy) - ri - 2) - 2, 4, 2, 0x4A4230);
        }
        metal(cv, cx, cy, bi ? ri : 0, R);
        if (bi) metal(cv, cx, cy, 0, ri);
        double base = bi ? 16 : 10;
        // motifs de fond : lignes et carte (ou globe)
        BufferedImage map = newPrint();
        Graphics2D g = gfx(map);
        g.setColor(Color.WHITE);
        double mr = bi ? ri * 0.92 : R * 0.72;
        if (small) {                                                                            // 1/2/5 c : globe
            double gx = cx + R * 0.30, gy = cy + R * 0.14, gr = R * 0.40;
            g.setStroke(new BasicStroke(3f));
            g.draw(new Ellipse2D.Double(gx - gr, gy - gr, 2 * gr, 2 * gr));
            for (double k : new double[]{0.35, 0.7}) { g.draw(new Ellipse2D.Double(gx - gr * k, gy - gr, 2 * gr * k, 2 * gr)); g.draw(new Arc2D.Double(gx - gr, gy - gr * k * 0.6, 2 * gr, 2 * gr * k * 0.6, 180, 180, Arc2D.OPEN)); }
            g.fill(europe(gx - gr * 0.05, gy - gr * 0.32, gr * 0.55));
        } else g.fill(europe(cx + (bi ? ri * 0.34 : R * 0.32), cy + R * 0.02, mr * (bi ? 0.82 : 0.66)));
        g.dispose();
        emboss(cv, map, 3, mix(inner, 0xFFFFFF, 0.04), 0.9);
        // étoiles : 12, aux extrémités des lignes (à droite sur 1/2 €, sur l'anneau sinon)
        double rs = bi ? (R - 12 + ri) / 2 : R * 0.79;
        for (int k = 0; k < 12; k++) {
            double a = bi ? k * Math.PI / 6 + Math.PI / 12 : small ? (k < 6 ? -2.55 + k * 0.30 : 0.50 + (k - 6) * 0.30) : (k < 6 ? -2.02 + k * 0.16 : 1.22 + (k - 6) * 0.16);
            cv.shape(star(cx + rs * Math.cos(a), cy + rs * Math.sin(a), R * (bi ? 0.066 : 0.055)), round(5, 4), base, mix(outer, 0xFFFFFF, 0.16), 0.9);
        }
        BufferedImage m = newPrint();
        g = gfx(m);
        g.setColor(Color.WHITE);
        double nx = cx - R * (bi ? 0.27 : 0.25), fs = R * (label.length() > 1 ? 0.74 : bi ? 0.92 : 1.0);
        g.setFont(font("Arial", Font.BOLD, fs));
        centeredText(g, label, nx, cy + fs * (bi ? 0.20 : 0.22));
        g.setFont(font("Arial", Font.BOLD, R * 0.155));
        if (bi) centeredText(g, "EURO", nx, cy + R * 0.40);
        else { centeredText(g, "EURO", nx, cy + R * 0.42); centeredText(g, "CENT", nx, cy + R * 0.58); }
        if (bi) { g.setStroke(new BasicStroke(2.5f)); for (int k = 0; k < 6; k++) { double x = cx + ri * (0.06 + k * 0.045); g.draw(new Line2D.Double(x, cy - ri * 0.80 + k * 3, x, cy - ri * 0.62)); g.draw(new Line2D.Double(x, cy + ri * 0.62, x, cy + ri * 0.80 - k * 3)); } }
        g.dispose();
        emboss(cv, m, 6, mix(inner, 0xFFFFFF, 0.14), 0.92);
        return cv.render(true);
    }

    // ------------------------------------------------------------ billets (série Europe) : fenêtres et portails
    static void window(Graphics2D g, int value, double x, double y, double w, double h, Color ink, Color fill) {
        Shape opening;
        Path2D p = new Path2D.Double();
        double cx = x + w / 2;
        if (value == 5) {                                   // classique : colonnes et fronton
            p.moveTo(x, y + h * 0.26); p.lineTo(cx, y); p.lineTo(x + w, y + h * 0.26); p.closePath();
            g.setColor(fill); g.fill(p); g.setColor(ink); g.draw(p);
            g.draw(new Rectangle2D.Double(x, y + h * 0.28, w, h * 0.07));
            for (int k = 0; k < 4; k++) { double px = x + w * 0.05 + k * w * 0.27; g.setColor(fill); g.fill(new Rectangle2D.Double(px, y + h * 0.37, w * 0.09, h * 0.57)); g.setColor(ink); g.draw(new Rectangle2D.Double(px, y + h * 0.37, w * 0.09, h * 0.57)); g.draw(new Line2D.Double(px + w * 0.045, y + h * 0.4, px + w * 0.045, y + h * 0.9)); }
            g.draw(new Rectangle2D.Double(x - w * 0.04, y + h * 0.95, w * 1.08, h * 0.05));
            return;
        }
        if (value == 10) {                                  // roman : arcs en plein cintre emboîtés
            for (int k = 0; k < 4; k++) {
                double i = k * w * 0.085;
                Path2D q = new Path2D.Double();
                q.moveTo(x + i, y + h); q.lineTo(x + i, y + w / 2); q.append(new Arc2D.Double(x + i, y + i, w - 2 * i, w - 2 * i, 180, -180, Arc2D.OPEN), true); q.lineTo(x + w - i, y + h);
                g.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue(), 60)); g.fill(q); g.setColor(ink); g.draw(q);
            }
            return;
        }
        if (value == 20) {                                  // gothique : ogives et rosace
            p.moveTo(x, y + h); p.lineTo(x, y + h * 0.42); p.quadTo(x + w * 0.05, y + h * 0.10, cx, y); p.quadTo(x + w * 0.95, y + h * 0.10, x + w, y + h * 0.42); p.lineTo(x + w, y + h); p.closePath();
            g.setColor(fill); g.fill(p); g.setColor(ink); g.draw(p);
            g.draw(new Ellipse2D.Double(cx - w * 0.16, y + h * 0.17, w * 0.32, w * 0.32));
            for (int k = 0; k < 6; k++) { double a = k * Math.PI / 3; g.draw(new Line2D.Double(cx, y + h * 0.17 + w * 0.16, cx + w * 0.16 * Math.cos(a), y + h * 0.17 + w * 0.16 + w * 0.16 * Math.sin(a))); }
            for (double l : new double[]{x + w * 0.10, cx + w * 0.04}) { Path2D q = new Path2D.Double(); q.moveTo(l, y + h); q.lineTo(l, y + h * 0.60); q.quadTo(l, y + h * 0.50, l + w * 0.18, y + h * 0.44); q.quadTo(l + w * 0.36, y + h * 0.50, l + w * 0.36, y + h * 0.60); q.lineTo(l + w * 0.36, y + h); g.draw(q); }
            return;
        }
        if (value == 50 || value == 100) {                  // Renaissance / baroque
            g.setColor(fill); g.fill(new Rectangle2D.Double(x + w * 0.16, y + h * 0.28, w * 0.68, h * 0.72));
            g.setColor(ink);
            for (double px : new double[]{x, x + w * 0.87}) { g.draw(new Rectangle2D.Double(px, y + h * 0.26, w * 0.13, h * 0.74)); g.draw(new Line2D.Double(px + w * 0.065, y + h * 0.32, px + w * 0.065, y + h * 0.95)); g.draw(new Rectangle2D.Double(px - 3, y + h * 0.22, w * 0.13 + 6, h * 0.05)); }
            opening = new RoundRectangle2D.Double(x + w * 0.24, y + h * 0.40, w * 0.52, h * 0.60, value == 100 ? w * 0.5 : 6, value == 100 ? w * 0.5 : 6);
            g.draw(opening); g.draw(new Line2D.Double(cx, y + h * 0.40, cx, y + h)); g.draw(new Line2D.Double(x + w * 0.24, y + h * 0.66, x + w * 0.76, y + h * 0.66));
            if (value == 50) { p.moveTo(x + w * 0.10, y + h * 0.20); p.lineTo(cx, y); p.lineTo(x + w * 0.90, y + h * 0.20); p.closePath(); g.draw(p); }
            else { g.draw(new Arc2D.Double(x + w * 0.10, y + h * 0.03, w * 0.40, h * 0.34, 60, 120, Arc2D.OPEN)); g.draw(new Arc2D.Double(x + w * 0.50, y + h * 0.03, w * 0.40, h * 0.34, 0, 120, Arc2D.OPEN)); g.draw(new Ellipse2D.Double(cx - w * 0.09, y, w * 0.18, h * 0.17)); }
            return;
        }
        // 200 : fer et verre ; 500 : façade moderne
        if (value == 200) { p.moveTo(x, y + h); p.lineTo(x, y + w / 2); p.append(new Arc2D.Double(x, y, w, w, 180, -180, Arc2D.OPEN), true); p.lineTo(x + w, y + h); p.closePath(); }
        else { p.moveTo(x, y + h); p.lineTo(x, y + h * 0.16); p.quadTo(cx, y - h * 0.06, x + w, y + h * 0.04); p.lineTo(x + w, y + h); p.closePath(); }
        g.setColor(fill); g.fill(p); g.setColor(ink); g.draw(p);
        Shape old = g.getClip(); g.clip(p);
        for (double t = x + w * 0.14; t < x + w; t += w * 0.14) g.draw(new Line2D.Double(t, y - 10, t, y + h));
        for (double t = y + h * 0.18; t < y + h; t += h * 0.16) g.draw(new Line2D.Double(x, t, x + w, t));
        if (value == 200) for (int k = 1; k < 6; k++) { double a = Math.PI + k * Math.PI / 6; g.draw(new Line2D.Double(cx, y + w / 2, cx + w * Math.cos(a), y + w / 2 + w * Math.sin(a))); }
        g.setClip(old);
    }

    static BufferedImage bill(double[] b, int value, int col) {
        double x0 = b[0], y0 = b[1], w = b[2] - b[0], h = b[3] - b[1];
        Canvas cv = new Canvas();
        cv.shape(rrect(x0 + w / 2, y0 + h / 2, w, h, 5), round(2, 3), 0, mix(col, 0xFFFFFF, 0.66), 0.10);
        grain(cv, 0.55, 0.04, 0.9);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setClip(new Rectangle2D.Double(x0 + 3, y0 + 3, w - 6, h - 6));
        Color mid = new Color(col), ink = new Color(mix(col, 0x000000, 0.52)), pale = new Color(mix(col, 0xFFFFFF, 0.42));
        g.setPaint(new GradientPaint((float) x0, (float) y0, new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 130), (float) (x0 + w), (float) (y0 + h), new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 15)));
        g.fill(new Rectangle2D.Double(x0, y0, w, h));
        guilloche(g, x0, y0, x0 + w, y0 + h, new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 75), 9, 0.035, 30, value);
        guilloche(g, x0, y0 + h, x0 + w, y0, new Color(255, 255, 255, 105), 5, 0.06, 22, value * 0.7);
        // carte d'Europe en fond
        g.setColor(new Color(mid.getRed(), mid.getGreen(), mid.getBlue(), 55)); g.fill(europe(x0 + w * 0.66, y0 + h * 0.52, h * 0.50));
        g.setStroke(new BasicStroke(2.4f));
        window(g, value, x0 + w * 0.40, y0 + h * 0.20, w * 0.25, h * 0.70, ink, pale);
        // drapeau européen et légende
        g.setColor(new Color(24, 54, 150)); g.fill(new Rectangle2D.Double(x0 + 16, y0 + 16, 54, 37));
        for (int k = 0; k < 12; k++) { double a = k * Math.PI / 6; Sdf st = null; double sx = x0 + 43 + 13 * Math.cos(a), sy = y0 + 34.5 + 13 * Math.sin(a);
            Path2D sp = new Path2D.Double(); for (int i = 0; i < 10; i++) { double t = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? 3.8 : 1.6; if (i == 0) sp.moveTo(sx + rr * Math.cos(t), sy + rr * Math.sin(t)); else sp.lineTo(sx + rr * Math.cos(t), sy + rr * Math.sin(t)); } sp.closePath(); g.setColor(new Color(255, 214, 40)); g.fill(sp); }
        g.setColor(ink); g.setFont(font("Segoe UI Semibold", Font.PLAIN, 11)); g.drawString("BCE ECB ЕЦБ EZB EKP", (float) (x0 + 78), (float) (y0 + 26));
        g.setFont(font("Arial", Font.BOLD, 24)); g.drawString("EURO", (float) (x0 + 16), (float) (y0 + 82));
        g.setFont(font("Arial", Font.BOLD, 15)); g.drawString("ΕΥΡΩ  ЕВРО", (float) (x0 + 16), (float) (y0 + 100));
        String s = String.valueOf(value);
        double fs = s.length() > 2 ? 70 : 96;
        g.setFont(font("Arial", Font.BOLD, fs));
        g.setPaint(new GradientPaint((float) x0, (float) (y0 + h - 90), new Color(mix(col, 0x0E5A40, 0.5)), (float) x0, (float) (y0 + h - 16), ink));
        g.drawString(s, (float) (x0 + 14), (float) (y0 + h - 18));
        g.setColor(ink); g.setFont(font("Arial", Font.BOLD, 30)); g.drawString(s, (float) (x0 + w * 0.73 - g.getFontMetrics().stringWidth(s) - 6), (float) (y0 + 40));
        g.setFont(font("Consolas", Font.PLAIN, 13)); g.drawString("PA" + (4821370000L + value), (float) (x0 + w * 0.56), (float) (y0 + h - 9));
        // bande holographique : portrait d'Europe, fenêtre, valeur
        double hx = x0 + w * 0.75, hw = 52;
        g.setPaint(new LinearGradientPaint((float) hx, (float) y0, (float) (hx + hw), (float) (y0 + h * 0.5), new float[]{0f, .25f, .5f, .75f, 1f},
                new Color[]{new Color(212, 216, 224), new Color(175, 228, 232), new Color(228, 192, 238), new Color(244, 232, 182), new Color(198, 204, 214)}, MultipleGradientPaint.CycleMethod.REFLECT));
        g.fill(new Rectangle2D.Double(hx, y0, hw, h));
        g.setColor(new Color(90, 95, 115, 190));
        double px = hx + hw / 2, py = y0 + 48;
        Path2D head = new Path2D.Double(); head.moveTo(px - 9, py + 24); head.curveTo(px - 7, py + 12, px - 17, py + 6, px - 13, py - 6); head.curveTo(px - 12, py - 22, px + 14, py - 22, px + 13, py - 4); head.lineTo(px + 17, py + 6); head.lineTo(px + 10, py + 8); head.curveTo(px + 11, py + 18, px + 5, py + 17, px + 2, py + 16); head.lineTo(px + 6, py + 24); head.closePath(); g.fill(head);
        g.setFont(font("Arial", Font.BOLD, 18)); centeredText(g, s, px, y0 + h * 0.62); centeredText(g, "€", px, y0 + h * 0.86);
        // filigrane à droite
        g.setColor(new Color(255, 255, 255, 150)); g.fill(new Rectangle2D.Double(x0 + w * 0.875, y0 + h * 0.16, w * 0.11, h * 0.66));
        g.setColor(new Color(ink.getRed(), ink.getGreen(), ink.getBlue(), 55)); g.setFont(font("Arial", Font.BOLD, 26)); centeredText(g, s, x0 + w * 0.93, y0 + h * 0.56);
        // repères tactiles
        g.setColor(ink); g.setStroke(new BasicStroke(3f));
        for (int k = 0; k < 9; k++) g.draw(new Line2D.Double(x0 + w - 9, y0 + 40 + k * 21, x0 + w - 3, y0 + 34 + k * 21));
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
        ImageIO.write(coin(bbox("piece_1_centime"), "1", COPPER, COPPER, 0), "png", new File(eco, "piece_1_centime.png"));
        ImageIO.write(coin(bbox("piece_2_centimes"), "2", COPPER, COPPER, 1), "png", new File(eco, "piece_2_centimes.png"));
        ImageIO.write(coin(bbox("piece_5_centimes"), "5", COPPER, COPPER, 0), "png", new File(eco, "piece_5_centimes.png"));
        ImageIO.write(coin(bbox("piece_10_centimes"), "10", GOLD, GOLD, 4), "png", new File(eco, "piece_10_centimes.png"));
        ImageIO.write(coin(bbox("piece_20_centimes"), "20", GOLD, GOLD, 3), "png", new File(eco, "piece_20_centimes.png"));
        ImageIO.write(coin(bbox("piece_50_centimes"), "50", GOLD, GOLD, 4), "png", new File(eco, "piece_50_centimes.png"));
        ImageIO.write(coin(bbox("piece_1_euro"), "1", GOLD, SILVER, 5), "png", new File(eco, "piece_1_euro.png"));
        ImageIO.write(coin(bbox("piece_2_euros"), "2", SILVER, GOLD, 2), "png", new File(eco, "piece_2_euros.png"));
        int[][] bills = {{5, 0x8E9A88}, {10, 0xC4515A}, {20, 0x4C78B8}, {50, 0xD9822F}, {100, 0x4E9A5C}, {200, 0xC9A53A}, {500, 0x8A5CA8}};
        for (int[] v : bills) ImageIO.write(bill(bbox("billet_" + v[0] + "_euros"), v[0], v[1]), "png", new File(eco, "billet_" + v[0] + "_euros.png"));
        SRC = a[1];
        for (int v : new int[]{1, 5, 10, 25, 50, 100, 500, 1000})
            ImageIO.write(chip(ImageIO.read(new File(SRC, "jeton_" + v + ".png")), bbox("jeton_" + v), v), "png", new File(cas, "jeton_" + v + ".png"));
        System.out.println("ok");
    }
}
