import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Icônes MTR (connecteurs de rails), Véhicules et Économie en 512x512. Usage : java IconGen <sortie> */
public class IconGen extends ToolGen {
    static final int STEEL = 0xB9BEC6, DARK = 0x26282D, BLACK = 0x141519;

    static void line(Canvas cv, double x1, double y1, double x2, double y2, double r, double z, int rgb, double sp) {
        cv.shape(capsule(x1, y1, x2, y2, r), round(r * 0.9, r * 0.8), z, rgb, sp);
    }
    static void box(Canvas cv, double x, double y, double w, double h, double rad, double z, int rgb, double sp, double height) {
        cv.shape(rrect(x + w / 2, y + h / 2, w, h, rad), round(height, Math.max(3, height * 0.8)), z, rgb, sp);
    }
    static void text(Graphics2D g, String s, String f, int style, double size, double cx, double y, Color c) {
        g.setFont(font(f, style, size)); g.setColor(c);
        g.drawString(s, (float) (cx - g.getFontMetrics().stringWidth(s) / 2.0), (float) y);
    }

    static BufferedImage rail(int speed, int col, boolean oneWay, boolean selected) {
        Canvas cv = new Canvas();
        // traverses puis rails, en diagonale
        for (int k = 0; k < 6; k++) {
            double cx = 175 + k * 56, cy = 175 + k * 56;
            line(cv, cx - 58, cy + 58, cx + 58, cy - 58, 14, 0, col, 0.3);
        }
        for (int side : new int[]{-1, 1}) {
            double o = side * 29;
            line(cv, 140 + o, 140 - o, 478 + o, 478 - o, 10, 14, STEEL, 0.95);
            line(cv, 140 + o, 140 - o, 478 + o, 478 - o, 4, 24, 0xE9ECF2, 1);
        }
        grain(cv, 1.5, 0.07, 0.4);
        cv.shape(circle(136, 136, 126), round(16, 12), 20, 0x1B1C20, 0.7);
        cv.shape(circle(136, 136, 108), dome(108, 16), 36, selected ? 0x3BA6E8 : col, 0.6);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        int lum = (col >> 16 & 255) + (col >> 8 & 255) + (col & 255);
        String s = speed > 0 ? String.valueOf(speed) : "✔";
        text(g, s, speed > 0 ? "Arial" : "Segoe UI Symbol", Font.BOLD, s.length() > 3 ? 78 : s.length() > 1 ? 96 : 130, 136, speed > 0 ? 136 + (s.length() > 3 ? 28 : 34) : 182, lum > 560 ? new Color(30, 30, 34) : Color.WHITE);
        g.dispose();
        applyPrint(cv, pr);
        if (oneWay) {
            Sdf arrow = poly(new double[]{268, 296, 368, 394, 402, 298, 324}, new double[]{296, 268, 340, 314, 402, 394, 368});
            cv.shape(arrow, round(14, 9), 34, 0xF4F5F7, 0.8);
        }
        return cv.render(true);
    }

    static BufferedImage radar() {
        Canvas cv = new Canvas();
        for (int[] leg : new int[][]{{150, 490}, {256, 470}, {362, 490}}) {
            line(cv, 256, 320, leg[0], leg[1], 9, 0, 0x6E737C, 0.9);
            cv.shape(circle(leg[0], leg[1], 13), dome(13, 9), 6, BLACK, 0.3);
        }
        box(cv, 236, 268, 40, 70, 8, 6, DARK, 0.5, 12);
        box(cv, 40, 60, 432, 222, 26, 10, 0x3A3E46, 0.45, 26);
        box(cv, 56, 76, 400, 190, 16, 30, 0x2E3138, 0.35, 8);
        grain(cv, 0.8, 0.06, 0);
        double[][] lens = {{146, 166, 72}, {282, 130, 34}};
        for (double[] l : lens) {
            cv.shape(circle(l[0], l[1], l[2]), round(14, 10), 34, 0x565B65, 0.9);
            cv.shape(circle(l[0], l[1], l[2] * 0.74), round(5, 5), 44, BLACK, 0.8);
            cv.shape(circle(l[0], l[1], l[2] * 0.56), dome(l[2] * 0.56, 12), 45, 0x14294A, 1);
            paint(cv, circle(l[0] - l[2] * 0.2, l[1] - l[2] * 0.2, l[2] * 0.13), 0xCFE6FF, 1, 0.85);
            paint(cv, circle(l[0] + l[2] * 0.2, l[1] + l[2] * 0.22, l[2] * 0.06), 0x9B7BE0, 1, 0.7);
        }
        box(cv, 348, 96, 82, 78, 8, 36, 0xC9D2DA, 1, 10);                                    // flash
        for (int k = 1; k < 5; k++) cv.groove(capsule(354, 96 + k * 15.5, 424, 96 + k * 15.5, 1.5), 3, 1.5, 0x8D98A4);
        box(cv, 270, 190, 108, 58, 6, 36, 0x0B0B0D, 0.9, 5);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        text(g, "87", "Consolas", Font.BOLD, 52, 324, 237, new Color(255, 60, 45));
        text(g, "km/h", "Arial", Font.PLAIN, 15, 356, 258, new Color(200, 204, 212));
        g.dispose();
        applyPrint(cv, pr);
        cv.shape(circle(404, 220, 11), dome(11, 9), 40, 0xE83A30, 1);
        cv.shape(circle(434, 220, 11), dome(11, 9), 40, 0x37D46A, 1);
        for (int[] v : new int[][]{{74, 94}, {438, 94}, {74, 248}, {438, 248}}) cv.shape(circle(v[0], v[1], 7), dome(7, 5), 38, STEEL, 0.9);
        return cv.render(true);
    }

    static BufferedImage carteGrise() {
        Canvas cv = new Canvas();
        box(cv, 46, 26, 420, 462, 14, 0, 0xEAE7DC, 0.12, 6);
        grain(cv, 0.6, 0.045, 0.6);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        guilloche(g, 56, 40, 456, 476, new Color(190, 90, 110, 45), 9, 0.03, 26, 3);
        g.setColor(new Color(36, 60, 150)); g.fillRect(70, 48, 22, 58);
        g.setColor(Color.WHITE); g.fillRect(92, 48, 22, 58);
        g.setColor(new Color(200, 40, 45)); g.fillRect(114, 48, 22, 58);
        Color ink = new Color(30, 30, 40);
        text(g, "RÉPUBLIQUE FRANÇAISE", "Arial", Font.BOLD, 20, 296, 68, ink);
        text(g, "CERTIFICAT D'IMMATRICULATION", "Arial", Font.BOLD, 17, 296, 98, ink);
        g.setColor(new Color(0, 45, 140)); g.fillRect(70, 126, 40, 70); g.fillRect(400, 126, 40, 70);
        g.setColor(Color.WHITE); g.fillRect(110, 126, 290, 70);
        g.setColor(ink); g.setStroke(new BasicStroke(3f)); g.drawRect(70, 126, 370, 70);
        text(g, "F", "Arial", Font.BOLD, 26, 90, 188, Color.WHITE);
        text(g, "AB-123-CD", "Arial", Font.BOLD, 52, 255, 180, ink);
        String[] codes = {"A", "B", "C.1", "C.3", "D.1", "E", "F.1", "J", "P.3", "S.1"};
        for (int k = 0; k < codes.length; k++) {
            int x = k % 2 == 0 ? 72 : 262, y = 236 + (k / 2) * 40;
            g.setFont(font("Arial", Font.BOLD, 19)); g.setColor(ink); g.drawString(codes[k], x, y);
            g.setStroke(new BasicStroke(5f)); g.setColor(new Color(70, 70, 82)); g.drawLine(x + 46, y - 5, x + 80 + (k * 37) % 90, y - 5);
        }
        g.setColor(new Color(110, 40, 140, 150)); g.setStroke(new BasicStroke(5f)); g.draw(new Ellipse2D.Double(352, 400, 76, 76)); g.draw(new Ellipse2D.Double(364, 412, 52, 52));
        g.setColor(new Color(25, 40, 120)); g.setStroke(new BasicStroke(3f));
        g.draw(new CubicCurve2D.Double(230, 462, 280, 410, 300, 490, 380, 432));
        g.setFont(font("Consolas", Font.PLAIN, 16)); g.setColor(ink); g.drawString("CRFRAAB123CD<<<<<<<<", 70, 470);
        g.dispose();
        applyPrint(cv, pr);
        cv.groove(capsule(46, 330, 466, 330, 1.5), 3, 1.5, 0xC9C5B8);                        // pli
        return cv.render(true);
    }

    static BufferedImage totem() {
        Canvas cv = new Canvas();
        box(cv, 70, 30, 62, 470, 12, 0, 0x6B625A, 0.6, 24);
        box(cv, 116, 30, 326, 345, 20, 8, 0x33363D, 0.4, 24);
        box(cv, 66, 24, 58, 350, 12, 24, 0xF0A017, 0.55, 18);
        box(cv, 162, 62, 236, 38, 16, 30, 0xEDEEF0, 0.4, 7);
        box(cv, 150, 122, 260, 34, 10, 30, 0xF2A81D, 0.5, 7);
        grain(cv, 0.8, 0.05, 0);
        BufferedImage pr;
        String[][] fuel = {{"SP95", "1.78"}, {"GAZOLE", "1.69"}, {"SP98", "1.86"}};
        for (int k = 0; k < 3; k++) {
            int y = 180 + k * 62;
            box(cv, 140, y, 150, 44, 8, 30, 0xC93A31, 0.5, 8);
            box(cv, 296, y, 126, 44, 8, 30, 0x0C0D0F, 0.9, 5);
        }
        pr = newPrint();
        Graphics2D g = gfx(pr);
        text(g, "STATION", "Arial", Font.BOLD, 28, 280, 91, new Color(30, 30, 36));
        text(g, "CARBURANTS", "Arial", Font.BOLD, 22, 280, 147, new Color(40, 28, 6));
        for (int k = 0; k < 3; k++) {
            text(g, fuel[k][0], "Arial", Font.BOLD, 26, 215, 212 + k * 62, Color.WHITE);
            text(g, fuel[k][1], "Consolas", Font.BOLD, 34, 359, 214 + k * 62, new Color(255, 190, 60));
        }
        g.dispose();
        applyPrint(cv, pr);
        return cv.render(true);
    }

    static BufferedImage liaison() {
        Canvas cv = new Canvas();
        line(cv, 70, 450, 280, 232, 17, 6, 0xE08A14, 0.55);
        for (int k = 0; k < 11; k++) { double t = 0.08 + k * 0.08, x = 70 + 210 * t, y = 450 - 218 * t; cv.groove(capsule(x - 14, y - 13, x + 14, y + 13, 3), 5, 3, 0x9C5A08); }
        cv.shape(rrect(62, 458, 56, 56, 10), round(16, 12), 12, 0x1F9C52, 0.6);
        Sdf loop = (x, y) -> Math.abs(rrect(372, 142, 150, 150, 46).d(x, y)) - 17;
        cv.shape(loop, round(20, 15), 8, STEEL, 0.95);
        line(cv, 272, 240, 320, 194, 20, 16, 0x8D929B, 0.9);
        cv.shape(circle(296, 217, 9), dome(9, 7), 36, 0xE9ECF2, 1);
        grain(cv, 1.2, 0.05, 0.3);
        return cv.render(true);
    }

    static BufferedImage banque() {
        Canvas cv = new Canvas();
        box(cv, 32, 110, 448, 284, 24, 0, 0x1F4FA8, 0.7, 8);
        grain(cv, 0.5, 0.035, 0);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setClip(new RoundRectangle2D.Double(38, 116, 436, 272, 38, 38));
        g.setPaint(new GradientPaint(32, 110, new Color(70, 140, 235, 150), 480, 394, new Color(6, 18, 70, 200)));
        g.fillRect(32, 110, 448, 284);
        guilloche(g, 40, 130, 472, 380, new Color(170, 210, 255, 55), 16, 0.02, 18, 1);
        text(g, "BANQUE", "Arial", Font.BOLD, 40, 372, 164, Color.WHITE);
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.setColor(Color.WHITE);
        for (int k = 0; k < 3; k++) g.draw(new Arc2D.Double(138 - k * 2 + k * 16, 208 - k * 9, 30 + k * 4, 44 + k * 18, -55, 110, Arc2D.OPEN));
        g.setFont(font("Consolas", Font.BOLD, 34)); g.drawString("•••• •••• •••• 0042", 66, 318);
        g.setFont(font("Consolas", Font.BOLD, 26)); g.drawString("12/29", 66, 362);
        g.setPaint(new LinearGradientPaint(388, 312, 448, 368, new float[]{0f, .5f, 1f}, new Color[]{new Color(175, 228, 232), new Color(228, 192, 238), new Color(244, 232, 182)}));
        g.fill(new RoundRectangle2D.Double(386, 316, 66, 46, 12, 12));
        g.dispose();
        applyPrint(cv, pr);
        box(cv, 66, 188, 66, 52, 10, 10, 0xD9B45A, 1, 7);
        cv.groove(capsule(66, 214, 132, 214, 1.5), 3, 1.5, 0x8A6B22);
        for (int x : new int[]{88, 110}) cv.groove(capsule(x, 188, x, 240, 1.5), 3, 1.5, 0x8A6B22);
        return cv.render(true);
    }

    static BufferedImage cle() {
        Canvas cv = new Canvas();
        line(cv, 214, 298, 420, 92, 15, 10, 0xC9CED6, 0.95);
        for (int k = 0; k < 4; k++) { double x = 300 + k * 26, y = 212 - k * 26; cv.shape(rot(rrect(x + 16, y + 14, 26, 18, 4), x + 16, y + 14, -Math.PI / 4), round(8, 6), 10, 0xAEB4BE, 0.9); }
        line(cv, 70, 442, 196, 316, 32, 8, 0x17181C, 0.25);
        for (int k = 0; k < 6; k++) { double x = 84 + k * 19, y = 428 - k * 19; cv.groove(capsule(x - 20, y - 20, x + 20, y + 20, 2.5), 5, 2.5, 0x050506); }
        line(cv, 196, 316, 232, 280, 36, 12, 0xD5A83E, 1);
        cv.shape(circle(420, 92, 52), round(20, 16), 14, 0x2B2E34, 0.5);
        cv.shape(circle(420, 92, 20), dome(20, 16), 34, 0x2FD07A, 1);
        grain(cv, 1.0, 0.05, 0.3);
        return cv.render(true);
    }

    // ArchitectureCraft : même emprise que les originaux 32x32 (x16)
    static BufferedImage chisel() {
        Canvas cv = new Canvas();
        cv.shape(poly(new double[]{38, 92, 288, 244}, new double[]{92, 40, 236, 282}), round(16, 10), 6, STEEL, 0.95);
        line(cv, 70, 76, 248, 254, 5, 20, 0xE9ECF2, 1);
        line(cv, 262, 262, 290, 290, 40, 12, 0x8D929B, 0.9);
        line(cv, 300, 300, 440, 440, 40, 8, 0xA9560C, 0.35);
        for (int k = -1; k <= 1; k++) cv.groove(capsule(306 + k * 20, 306 - k * 20, 430 + k * 20, 430 - k * 20, 2), 3, 2, 0x6E3404);
        cv.shape(circle(440, 440, 40), dome(40, 18), 14, 0x8A4408, 0.4);
        grain(cv, 1.2, 0.06, 0.4);
        return cv.render(true);
    }

    static BufferedImage hammer() {
        Canvas cv = new Canvas();
        line(cv, 222, 150, 222, 480, 38, 0, 0xB05E10, 0.35);
        for (int k = -1; k <= 1; k++) cv.groove(capsule(222 + k * 18, 170, 222 + k * 18, 470, 2), 3, 2, 0x7A3D06);
        box(cv, 12, 18, 96, 108, 12, 10, STEEL, 0.95, 24);
        box(cv, 96, 36, 70, 72, 6, 8, 0x7E838C, 0.8, 16);
        box(cv, 148, 14, 210, 116, 18, 14, STEEL, 0.95, 30);
        cv.shape(poly(new double[]{340, 438, 500, 505, 470, 420, 340}, new double[]{20, 48, 130, 210, 190, 128, 124}), round(22, 16), 14, 0xA4A9B2, 0.95);
        cv.shape(circle(222, 72, 20), dome(20, 8), 44, 0x5E636C, 0.8);
        grain(cv, 1.2, 0.06, 0.4);
        return cv.render(true);
    }

    static BufferedImage pulley() {
        Canvas cv = new Canvas();
        cv.shape(circle(256, 256, 184), round(28, 20), 0, 0x8A4608, 0.5);
        cv.shape((x, y) -> Math.abs(Math.hypot(x - 256, y - 256) - 150) - 22, round(18, 14), 20, 0x9C520C, 0.55);
        cv.groove((x, y) -> Math.abs(Math.hypot(x - 256, y - 256) - 176) - 4, 8, 4, 0x4A2402);
        for (int k = 0; k < 4; k++) paint(cv, circle(256 + 74 * Math.cos(k * Math.PI / 2 + Math.PI / 4), 256 + 74 * Math.sin(k * Math.PI / 2 + Math.PI / 4), 38), 0xF07D08, 0.4, 1);
        cv.shape(circle(256, 256, 56), round(20, 14), 30, 0x767B84, 0.9);
        cv.shape(circle(256, 256, 20), dome(20, 10), 52, 0x2A2C31, 0.6);
        grain(cv, 1.2, 0.07, 0.4);
        return cv.render(true);
    }

    static BufferedImage sawblade() {
        Canvas cv = new Canvas();
        int n = 12;
        double[] xs = new double[n * 3], ys = new double[n * 3];
        for (int i = 0; i < n; i++) {
            double[][] t = {{0, 148}, {0.15, 200}, {0.75, 156}};
            for (int j = 0; j < 3; j++) { double an = (i + t[j][0]) * 2 * Math.PI / n; xs[i * 3 + j] = 256 + t[j][1] * Math.cos(an); ys[i * 3 + j] = 256 + t[j][1] * Math.sin(an); }
        }
        cv.shape(poly(xs, ys), round(8, 7), 0, 0xC9CDD4, 0.95);
        cv.groove((x, y) -> Math.abs(Math.hypot(x - 256, y - 256) - 108) - 2, 3, 2, 0x8A8F98);
        cv.shape(circle(256, 256, 52), round(8, 8), 8, 0xA9AEB6, 0.9);
        cv.shape(rrect(256, 256, 40, 40, 4), round(4, 3), 18, 0x3A3D44, 0.4);
        grain(cv, 1.0, 0.04, 0.4);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {          // brossage circulaire
            int i = y * N + x; double d = Math.hypot(x - 256, y - 256), a = Math.atan2(y - 256, x - 256);
            double k = 1 + 0.16 * Math.cos(2 * a + 1.2) + (vnoise(d / 1.8, a * 2) - 0.5) * 0.12;
            cv.r[i] *= (float) k; cv.g[i] *= (float) k; cv.b[i] *= (float) k;
        }
        return cv.render(true);
    }

    // FlenixRoads : outils de voirie
    static BufferedImage wrench() {
        Canvas cv = new Canvas();
        cv.shape(poly(new double[]{214, 340, 380, 268}, new double[]{150, 150, 400, 400}), round(22, 16), 4, 0xA8161A, 0.55);
        box(cv, 160, 82, 290, 118, 34, 12, 0xA8161A, 0.55, 34);
        box(cv, 70, 84, 120, 112, 24, 14, 0x1D1E22, 0.4, 30);
        box(cv, 32, 106, 52, 62, 8, 10, 0xC4C8CF, 0.95, 18);
        box(cv, 258, 376, 188, 78, 16, 16, 0x1D1E22, 0.4, 24);
        box(cv, 232, 228, 34, 72, 14, 30, 0x17181B, 0.3, 14);
        for (int k = 0; k < 5; k++) cv.groove(capsule(92 + k * 18, 100, 92 + k * 18, 180, 3), 5, 2.5, 0x08080A);
        box(cv, 300, 124, 110, 34, 8, 40, 0xE8E8EA, 0.6, 5);
        grain(cv, 0.8, 0.05, 0.2);
        return cv.render(true);
    }

    static BufferedImage drill() {
        Canvas cv = new Canvas();
        line(cv, 256, 270, 256, 486, 15, 0, 0x34363C, 0.8);
        cv.shape(poly(new double[]{238, 274, 256}, new double[]{476, 476, 510}), round(8, 7), 4, 0x8D929B, 0.95);
        line(cv, 60, 66, 452, 66, 17, 6, 0x24262B, 0.5);
        line(cv, 40, 66, 126, 66, 23, 12, 0x101114, 0.25);
        line(cv, 386, 66, 472, 66, 23, 12, 0x101114, 0.25);
        line(cv, 214, 24, 298, 24, 10, 8, 0x4A4D55, 0.8); line(cv, 214, 24, 214, 70, 10, 8, 0x4A4D55, 0.8); line(cv, 298, 24, 298, 70, 10, 8, 0x4A4D55, 0.8);
        box(cv, 206, 60, 100, 78, 14, 16, 0x3A3D44, 0.6, 28);
        box(cv, 196, 130, 120, 112, 24, 18, 0xF2BE0C, 0.6, 46);
        box(cv, 206, 236, 100, 56, 12, 16, 0x1B1C20, 0.4, 26);
        box(cv, 222, 290, 68, 22, 5, 14, 0xC4C8CF, 0.95, 10);
        for (int k = 0; k < 3; k++) cv.groove(capsule(216, 158 + k * 28, 296, 158 + k * 28, 3), 5, 2.5, 0x9A7400);
        grain(cv, 0.8, 0.05, 0.2);
        return cv.render(true);
    }

    static BufferedImage cutter() {
        Canvas cv = new Canvas();
        line(cv, 28, 484, 290, 222, 24, 4, 0x17181C, 0.35);
        for (int k = 0; k < 7; k++) { double x = 40 + k * 17, y = 472 - k * 17; cv.groove(capsule(x - 16, y - 16, x + 16, y + 16, 2.5), 5, 2.5, 0x050506); }
        line(cv, 268, 244, 312, 200, 30, 10, 0xA4A9B2, 0.9);
        cv.shape(poly(new double[]{290, 290, 408, 508, 508, 392}, new double[]{222, 130, 8, 8, 108, 222}), round(12, 9), 12, 0x565A63, 0.85);
        cv.groove(capsule(312, 134, 414, 30, 3), 4, 3, 0x2C2F35);
        line(cv, 394, 216, 502, 108, 5, 24, 0xE1E5EC, 1);
        cv.shape(circle(352, 168, 14), dome(14, 10), 26, 0xC4C8CF, 1);
        grain(cv, 1.2, 0.07, 0.35);
        return cv.render(true);
    }

    static BufferedImage fragments() {
        Canvas cv = new Canvas();
        double[][] c = {{214, 72, 34}, {356, 108, 42}, {108, 186, 38}, {478, 196, 36}, {50, 276, 34}, {292, 270, 46}, {172, 368, 40}, {452, 376, 44}, {332, 452, 38}};
        for (int i = 0; i < c.length; i++) {
            int n = 6 + i % 3;
            double[] xs = new double[n], ys = new double[n];
            for (int k = 0; k < n; k++) { double a = k * 2 * Math.PI / n + i, r = c[i][2] * (0.62 + 0.5 * hash(i * 17 + k, 3)); xs[k] = c[i][0] + r * Math.cos(a); ys[k] = c[i][1] + r * Math.sin(a) * 0.82; }
            cv.shape(poly(xs, ys), round(18, 14), 2, i % 2 == 0 ? 0x55575C : 0x686A70, 0.4);
        }
        grain(cv, 3.5, 0.28, 0.1);
        return cv.render(true);
    }

    static void save(BufferedImage i, String mod, String name, String out) throws Exception {
        File d = new File(out, mod); d.mkdirs();
        ImageIO.write(i, "png", new File(d, name + ".png"));
    }

    public static void main(String[] a) throws Exception {
        String o = a[0];
        int[][] rails = {{1000, 0xE4E4E6}, {350, 0xD62A2A}, {400, 0xCE2FA8}, {500, 0x35AA3C}, {600, 0xF0920F}, {800, 0x3A3A40}};
        for (int[] r : rails) {
            save(rail(r[0], r[1], false, false), "mtr", "rail_connector_" + r[0], o);
            save(rail(r[0], r[1], true, false), "mtr", "rail_connector_" + r[0] + "_one_way", o);
        }
        save(rail(0, 0x8E9298, false, true), "mtr", "rail_connector_selected", o);
        save(radar(), "vehicules", "radar_mobile", o);
        save(carteGrise(), "vehicules", "carte_grise", o);
        save(totem(), "vehicules", "totem_prix", o);
        save(liaison(), "vehicules", "outil_liaison", o);
        save(banque(), "economie", "carte_bancaire", o);
        save(cle(), "economie", "cle_gerant", o);
        save(chisel(), "arch", "chisel", o);
        save(hammer(), "arch", "hammer", o);
        save(pulley(), "arch", "large_pulley", o);
        save(sawblade(), "arch", "sawblade", o);
        save(wrench(), "flenix", "impact_wrench", o);
        save(drill(), "flenix", "pneumatic_drill", o);
        save(cutter(), "flenix", "tarmac_cutter", o);
        save(fragments(), "flenix", "tarmac_fragments", o);
        System.out.println("ok");
    }
}
