import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Agrandit une texture au plus proche voisin : java Agrandir source.png sortie.png taille */
public class Agrandir {
    public static void main(String[] a) throws Exception {
        int n = Integer.parseInt(a[2]);
        BufferedImage o = new BufferedImage(n, n, 2);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(ImageIO.read(new File(a[0])), 0, 0, n, n, null);
        g.dispose();
        new File(a[1]).getAbsoluteFile().getParentFile().mkdirs();
        ImageIO.write(o, "png", new File(a[1]));
    }
}
