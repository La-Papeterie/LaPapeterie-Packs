import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/** Texture de la sonnette (atlas 16x16 unités, 256 px) : java SonnetteGen sortie.png (depuis Packs/, après python tools/comfy_sonnette.py)
 *  Zones : platine alu brossé [0,0,8,14], bouton [8,0,12,4], anneau [12,0,16,4], porte-nom [8,4,16,7],
 *  tranche sombre [8,8,12,12], vis [12,8,14,10]. */
public class SonnetteGen {
    static final int K = 16;
    static Graphics2D g;
    static final Random R = new Random(7);

    public static void main(String[] a) throws Exception {
        BufferedImage o = new BufferedImage(256, 256, 2);
        g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.drawImage(ImageIO.read(new File("source/comfy_tissus/inox.png")), 0, 0, 8 * K, 14 * K, 0, 0, 512, 896, null);
        brosse(12, 0, 4, 4, 122);
        brosse(8, 8, 4, 4, 96);
        rond(8, 0, 4, new Color(255, 236, 170), new Color(146, 108, 38));
        g.setColor(new Color(232, 228, 214));
        g.fillRect(8 * K, 4 * K, 8 * K, 3 * K);
        g.setColor(new Color(40, 42, 46));
        g.setFont(new Font("Arial", Font.BOLD, 20));
        FontMetrics f = g.getFontMetrics();
        g.drawString("SONNETTE", 12 * K - f.stringWidth("SONNETTE") / 2, 5 * K + K / 2 + f.getAscent() / 2 - 2);
        rond(12, 8, 2, new Color(200, 202, 206), new Color(90, 92, 96));
        g.setColor(new Color(50, 52, 56));
        g.setStroke(new BasicStroke(4));
        g.drawLine(12 * K + 9, 9 * K, 14 * K - 9, 9 * K);
        g.dispose();
        ImageIO.write(o, "png", new File(a[0]));
    }

    static void brosse(int x, int y, int w, int h, int base) {
        for (int j = y * K; j < (y + h) * K; j++) {
            int trait = R.nextInt(15) - 7;
            for (int i = x * K; i < (x + w) * K; i++) {
                int v = base + trait + R.nextInt(5) - 2 + (int) (14 * Math.sin((i - x * K) * 2.6 / (w * K)));
                g.setColor(new Color(v, v + 1, v + 4));
                g.fillRect(i, j, 1, 1);
            }
        }
    }

    static void rond(int x, int y, int d, Color clair, Color sombre) {
        brosse(x, y, d, d, 150);
        g.setPaint(new RadialGradientPaint(x * K + d * K * 0.38f, y * K + d * K * 0.35f, d * K * 0.75f, new float[]{0, 1}, new Color[]{clair, sombre}));
        g.fillRect(x * K, y * K, d * K, d * K);
    }
}
