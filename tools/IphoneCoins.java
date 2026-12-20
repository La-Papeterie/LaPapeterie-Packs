import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/** Découpe les coins du téléphone (dos, écran, plaque caméra) et le disque des objectifs : java IphoneCoins textures/item
 *  À lancer après IphoneGen (voir tools/iphone3d.py). */
public class IphoneCoins {
    public static void main(String[] a) throws Exception {
        File d = new File(a[0]);
        for (String c : new String[]{"argent", "bleu", "bordeaux", "noir", "rose"}) {
            File f = new File(d, "iphone_" + c + "_back.png");
            BufferedImage dos = ImageIO.read(f);
            ecrire(decoupe(dos, new RoundRectangle2D.Double(0, 0, 512, 1024, 208, 208)), f);
            BufferedImage p = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = p.createGraphics();
            g.drawImage(dos.getSubimage(16, 16, 256, 256).getScaledInstance(128, 128, Image.SCALE_AREA_AVERAGING), 0, 0, null);
            g.dispose();
            ecrire(decoupe(p, new RoundRectangle2D.Double(0, 0, 128, 128, 52, 52)), new File(d, "iphone_" + c + "_plate.png"));
        }
        File e = new File(d, "iphone_screen.png"), l = new File(d, "iphone_lens.png");
        ecrire(decoupe(ImageIO.read(e), new RoundRectangle2D.Double(0, 0, 512, 1024, 208, 208)), e);
        ecrire(decoupe(ImageIO.read(l), new Ellipse2D.Double(44, 44, 424, 424)), l);
    }
    static BufferedImage decoupe(BufferedImage s, Shape forme) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.fill(forme);
        g.setComposite(AlphaComposite.SrcIn);
        g.drawImage(s, 0, 0, null);
        g.dispose();
        return o;
    }
    static void ecrire(BufferedImage i, File f) throws Exception { ImageIO.write(i, "png", f); }
}
