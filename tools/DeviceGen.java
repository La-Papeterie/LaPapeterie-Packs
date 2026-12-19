import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Imprimante et stroboscope (textures 512). Les faces étirent la texture : on dessine dans l'espace texture. */
public class DeviceGen extends CardGen {
    static Canvas plastic(int rgb) {
        Canvas cv = new Canvas();
        cv.fill(rgb, 0.3);
        cv.shape(rrect(256, 256, 508, 508, 14), round(6, 12), 0, rgb, 0.3);
        grain(cv, 0.35, 0.025, 0);
        return cv;
    }

    static void led(Canvas cv, double x, double y, int rgb) {
        cv.shape(rrect(x, y, 16, 26, 8), round(4, 7), 8, rgb, 0.8);
        cv.glow(x, y, 22, (rgb >> 16 & 255) * 0.35, (rgb >> 8 & 255) * 0.35, (rgb & 255) * 0.35, 0.6);
    }

    /** Façade 12x6 : hauteur étirée x2. */
    static BufferedImage body() {
        Canvas cv = plastic(0xDFDFDC);
        // bandeau de commande
        cv.shape(rrect(256, 132, 470, 170, 16), round(3, 5), 6, 0x2A2C30, 0.7);
        cv.shape(rrect(382, 130, 150, 120, 8), round(2, 3), 10, 0x0A0C10, 0.95);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setPaint(new GradientPaint(312, 76, new Color(80, 180, 235), 452, 184, new Color(30, 100, 170)));
        g.fillRect(314, 78, 136, 104);
        g.setColor(Color.WHITE);
        g.scale(1, 2);
        g.setFont(font("Segoe UI Semibold", Font.PLAIN, 22)); g.drawString("PRÊTE", 344, 68);
        g.dispose();
        applyPrint(cv, pr);
        cv.glow(382, 130, 70, 25, 70, 110, 0.35);
        for (int k = 0; k < 3; k++) cv.shape(rrect(76 + k * 52, 108, 34, 56, 17), round(7, 14), 8, 0x54575E, 0.8);
        led(cv, 76, 178, 0x3BE07A); led(cv, 128, 178, 0xE09A2B);
        // fente de sortie et bac
        cv.groove(rrect(256, 330, 400, 46, 14), 22, 14, 0x050506);
        cv.shape(rrect(256, 392, 372, 46, 14), round(10, 18), 6, 0xC9C9C6, 0.4);
        cv.groove(rrect(256, 450, 470, 5, 2), 4, 2, 0x8D8D8A);
        return cv.render(false);
    }

    static BufferedImage side() {
        Canvas cv = plastic(0xD9D9D6);
        for (int k = 0; k < 9; k++) cv.groove(rrect(256, 130 + k * 22, 250, 9, 4), 9, 4, 0x55555A);
        cv.groove(rrect(256, 432, 510, 5, 2), 4, 2, 0x8D8D8A);
        cv.groove(rrect(256, 56, 510, 5, 2), 4, 2, 0x8D8D8A);
        return cv.render(false);
    }

    /** Dessus 12x10 : couvercle du scanner et charnière. */
    static BufferedImage top() {
        Canvas cv = plastic(0xD6D6D3);
        cv.shape(rrect(256, 220, 450, 372, 26), round(12, 16), 8, 0xCFCFCC, 0.45);
        cv.groove(rrect(256, 82, 440, 6, 3), 5, 3, 0x7D7D7A);
        for (int s = -1; s <= 1; s += 2) cv.shape(rrect(256 + s * 150, 58, 90, 34, 10), round(7, 10), 24, 0x3A3C41, 0.6);
        cv.groove(rrect(256, 404, 120, 18, 9), 8, 8, 0x8D8D8A);
        cv.groove(rrect(256, 470, 500, 4, 2), 3, 2, 0x8D8D8A);
        return cv.render(false);
    }

    static BufferedImage paper() {
        Canvas cv = new Canvas();
        cv.fill(0xF4F3EE, 0.08);
        grain(cv, 0.45, 0.02, 1.0);
        BufferedImage pr = newPrint();
        Graphics2D g = gfx(pr);
        g.setColor(new Color(40, 42, 52, 200));
        int[] w = {230, 366, 312, 322, 384, 232, 274, 350, 240, 352, 352, 230, 230, 298};
        for (int k = 0; k < w.length; k++) for (int x = 56; x < 56 + w[k]; ) { int len = 14 + (int) (hash(x, k) * 34); g.fillRect(x, 58 + k * 30, Math.min(len, 56 + w[k] - x), k % 5 == 0 ? 10 : 7); x += len + 9; }
        g.dispose();
        applyPrint(cv, pr);
        return cv.render(false);
    }

    /** 4 barrettes xénon : réflecteur à facettes + tube. */
    static BufferedImage strobeFace() {
        Canvas cv = new Canvas();
        cv.fill(0x141518, 0.4);
        grain(cv, 0.3, 0.05, 0);
        int[] cy = {72, 186, 302, 418};
        for (int c : cy) {
            cv.shape(rrect(256, c, 462, 92, 16), round(8, 8), 0, 0x3A3C42, 0.8);
            cv.shape(rrect(256, c, 440, 72, 10), round(2, 3), 10, 0xAEB4BD, 0.95);
            for (int x = 46; x < 470; x += 17) cv.groove(rrect(x, c, 5, 68, 2), 3, 2.5, 0x7C838E);
            cv.shape(capsule(62, c, 450, c, 11), round(11, 11), 14, 0xF2F5FA, 0.95);
            for (int x = 90; x <= 430; x += 42) cv.glow(x, c, 26, 34, 38, 46, 0.6);
            for (int x : new int[]{52, 460}) cv.shape(circle(x, c, 9), dome(9, 5), 24, 0xB8914A, 0.9);
        }
        return cv.render(false);
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]); out.mkdirs();
        ImageIO.write(body(), "png", new File(out, "printer_body.png"));
        ImageIO.write(side(), "png", new File(out, "printer_side.png"));
        ImageIO.write(top(), "png", new File(out, "printer_top.png"));
        ImageIO.write(paper(), "png", new File(out, "printer_paper.png"));
        ImageIO.write(strobeFace(), "png", new File(out, "strobe_face.png"));
    }
}
