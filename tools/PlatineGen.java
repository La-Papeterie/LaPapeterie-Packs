import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Texture de la table DJ, 256 px (16 px = 1 unité) : java PlatineGen sortie.png
 *  Zones : platine [0,0,6,8], mixeur [6,0,10,8], métal [10,0,12,2], potard [12,0,13,1], noir [13,0,15,2]. */
public class PlatineGen {
    static Graphics2D g;
    static final int K = 16;

    public static void main(String[] a) throws Exception {
        BufferedImage o = new BufferedImage(256, 256, 2);
        g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        rect(0, 0, 6, 8, 44, 46, 52);
        // plateau, disque, sillons, étiquette, axe (centre 2,7 ; 3,3)
        rond(2.7, 3.3, 2.6, new Color(150, 154, 162));
        rond(2.7, 3.3, 2.4, new Color(14, 14, 16));
        g.setColor(new Color(52, 52, 58));
        for (double r = 1.0; r < 2.35; r += 0.17) g.drawOval(px(2.7 - r), px(3.3 - r), px(2 * r), px(2 * r));
        rond(2.7, 3.3, 0.8, new Color(200, 45, 50));
        rond(2.7, 3.3, 0.14, new Color(235, 235, 240));
        rect(0.3, 6.7, 1.4, 0.9, 30, 170, 90);      // lecture
        rect(2.0, 6.7, 1.0, 0.9, 225, 165, 40);     // cue
        rect(5.0, 4.6, 0.25, 3.0, 8, 8, 10);        // curseur de vitesse
        rect(4.8, 5.8, 0.65, 0.35, 215, 218, 225);
        // mixeur
        rect(6, 0, 4, 8, 28, 30, 36);
        for (int i = 0; i < 2; i++) {
            double x = 7.0 + i * 2;
            for (double y : new double[]{0.9, 2.2, 3.5}) rond(x, y, 0.45, new Color(90, 94, 104));
            rect(x - 0.1, 4.4, 0.2, 2.2, 6, 6, 8);
            rect(x - 0.45, 5.2, 0.9, 0.3, 215, 218, 225);
        }
        for (int i = 0; i < 8; i++) rect(7.85, 4.2 - i * 0.4, 0.3, 0.25, i > 5 ? 230 : 40, i > 5 ? 60 : 210, 70);
        rect(6.8, 7.2, 2.4, 0.18, 6, 6, 8);
        rect(7.7, 6.95, 0.4, 0.7, 215, 218, 225);
        rect(10, 0, 2, 2, 190, 193, 200);
        rect(12, 0, 1, 1, 70, 73, 80);
        rond(12.5, 0.5, 0.42, new Color(205, 208, 216));
        rect(12.45, 0.05, 0.1, 0.45, 30, 30, 34);
        rect(13, 0, 2, 2, 20, 20, 24);
        g.dispose();
        ImageIO.write(o, "png", new File(a[0]));
    }

    static int px(double v) { return (int) Math.round(v * K); }
    static void rect(double x, double y, double w, double h, int r, int v, int b) {
        g.setColor(new Color(r, v, b));
        g.fillRect(px(x), px(y), px(w), px(h));
    }
    static void rond(double x, double y, double r, Color c) {
        g.setColor(c);
        g.fillOval(px(x - r), px(y - r), px(2 * r), px(2 * r));
    }
}
