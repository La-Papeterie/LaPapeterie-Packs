import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** hair.png du pack (niveaux de gris, teinté par le mod) : mèches ComfyUI verticales, même luminosité moyenne que l'original.
 *  Usage : CheveuxGen hair_original.png matiere.png sortie.png */
public class CheveuxGen {
    public static void main(String[] a) throws Exception {
        int N = 1024;
        BufferedImage ref = ImageIO.read(new File(a[0])), src = ImageIO.read(new File(a[1]));
        double mean = 0;
        for (int y = 0; y < ref.getHeight(); y++) for (int x = 0; x < ref.getWidth(); x++) mean += lum(ref.getRGB(x, y));
        mean /= ref.getWidth() * ref.getHeight();
        // les boîtes lisent le coin haut-gauche (16 px de texture = 1 pixel de skin) : matière répétée 2 x 2 pour des mèches fines
        BufferedImage s = new BufferedImage(N, N, 1);
        Graphics2D g = s.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int T = N / 2;
        for (int j = 0; j < 2; j++) for (int i = 0; i < 2; i++)     // miroir : raccord invisible
            g.drawImage(src, (i + i % 2) * T, (j + j % 2) * T, (i + 1 - i % 2) * T, (j + 1 - j % 2) * T, 0, 0, src.getWidth(), src.getHeight(), null);
        g.dispose();
        double m = 0, sq = 0;
        double[] l = new double[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) { l[y * N + x] = lum(s.getRGB(x, y)); m += l[y * N + x]; }
        m /= N * N;
        for (double v : l) sq += (v - m) * (v - m);
        double sd = Math.sqrt(sq / (N * N)) + 1e-3;
        BufferedImage o = new BufferedImage(N, N, 2);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double v = mean + (l[y * N + x] - m) / sd * 34;
            v += 16 * Math.sin(x * 0.19 + 2.2 * Math.sin(y * 0.012)) * Math.sin(x * 0.071 + 1.3);   // mèches groupées
            v += 26 * Math.exp(-Math.pow((y % 256 - 70) / 26.0, 2));            // reflet en bandeau
            int c = (int) Math.max(40, Math.min(255, v));
            o.setRGB(x, y, 0xFF000000 | c << 16 | c << 8 | c);
        }
        ImageIO.write(o, "png", new File(a[2]));
    }
    static double lum(int c) { return 0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255); }
}
