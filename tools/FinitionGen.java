import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/** Matières refaites après la revue (à lancer après les autres générateurs) : java FinitionGen assets
 *  Garde la taille de chaque texture : métal sombre, chrome, miroirs, cuir noir, gaine. */
public class FinitionGen {
    interface F { int[] rgb(double u, double v, double grain, double brosse); }

    public static void main(String[] a) throws Exception {
        // métal thermolaqué : uni, grain très fin
        ecrire(a[0] + "/lapapeterie_mtr/textures/block/metal_fonce.png", (u, v, g, b) -> gris(59 + g * 4, 4));
        // chrome : dégradé vertical doux, brossé, sans bande en biais
        ecrire(a[0] + "/multimedia/textures/block/chrome.png", (u, v, g, b) -> gris(178 + 48 * Math.cos(u * 2 * Math.PI) + b * 7 + g * 3, 6));
        ecrire(a[0] + "/multimedia/textures/block/mirror.png", (u, v, g, b) -> gris(213 + 4 * Math.cos(v * 2 * Math.PI) + 3 * Math.cos((u - .3) * 2 * Math.PI) + g * 2, 10));
        ecrire(a[0] + "/multimedia/textures/block/mirror_glass.png", (u, v, g, b) -> gris(40 + 3 * Math.cos(v * 2 * Math.PI) + 2 * Math.cos((u - .3) * 2 * Math.PI) + g * 2, 6));
        // cuir : grain bosselé peu contrasté, sans points blancs
        ecrire(a[0] + "/multimedia/textures/block/leather_black.png", (u, v, g, b) -> gris(30 + 9 * bosses(u * 46, v * 46, 46) + g * 3, 2));
        // gaine galvanisée : tôle unie, joints horizontaux emboutis
        ecrire(a[0] + "/multimedia/textures/block/duct.png", (u, v, g, b) -> {
            double j = (v * 4) % 1;
            double joint = j < .05 ? 34 : j < .09 ? -38 : 0;
            return gris(158 + 16 * Math.sin(u * Math.PI) + 9 * bosses(u * 7, v * 7, 7) + g * 4 + joint, 3);
        });
        // velours : uni, à peine nuancé (pas de taches qui se répètent d'un bloc à l'autre)
        ecrire(a[0] + "/multimedia/textures/block/velvet_red.png", (u, v, g, b) -> teinte(116, 9, 24, 1 + .05 * bosses(u * 24, v * 24, 24) + .07 * g + .03 * b));
        ecrire(a[0] + "/multimedia/textures/block/velvet_purple.png", (u, v, g, b) -> teinte(84, 29, 126, 1 + .05 * bosses(u * 24, v * 24, 24) + .07 * g + .03 * b));
        // grille : mailles en biais, régulières d'un bord à l'autre
        ecrire(a[0] + "/multimedia/textures/block/metal_grille.png", (u, v, g, b) -> gris(58 + 36 * Math.max(0, Math.cos((u + v) * 32 * 2 * Math.PI)) + g * 4, 6));
        // alu des structures : brossé, sans marche de luminosité entre deux blocs
        ecrire(a[0] + "/multimedia/textures/block/truss_alu.png", (u, v, g, b) -> gris(196 + 14 * Math.cos(u * 8 * Math.PI) + b * 8 + g * 3 - ((u * 4) % 1 < .03 ? 45 : 0), 6));
    }

    static int[] teinte(int r, int v, int b, double f) { return new int[]{(int) (r * f), (int) (v * f), (int) (b * f)}; }

    static int[] gris(double l, int bleu) { return new int[]{(int) l, (int) l + bleu / 3, (int) l + bleu}; }

    /** bruit lissé entre -1 et 1 */
    static double bosses(double x, double y, int n) {
        int i = (int) x, j = (int) y;
        double fx = x - i, fy = y - j;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        return lerp(lerp(h(i, j), h((i + 1) % n, j), fx), lerp(h(i, (j + 1) % n), h((i + 1) % n, (j + 1) % n), fx), fy);
    }
    static double h(int i, int j) { return new Random(i * 73856093L ^ j * 19349663L).nextDouble() * 2 - 1; }
    static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    static void ecrire(String chemin, F f) throws Exception {
        BufferedImage in = ImageIO.read(new File(chemin));
        int w = in.getWidth(), h = in.getHeight();
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(chemin.substring(chemin.lastIndexOf('/')).hashCode());
        double[] col = new double[w];
        for (int x = 0; x < w; x++) col[x] = r.nextGaussian() * .6 + (x > 0 ? col[x - 1] * .4 : 0);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int[] c = f.rgb((x + .5) / w, (y + .5) / h, r.nextGaussian() * .5, col[x]);
                o.setRGB(x, y, 0xFF000000 | b(c[0]) << 16 | b(c[1]) << 8 | b(c[2]));
            }
        ImageIO.write(o, "png", new File(chemin));
        System.out.println(chemin.substring(chemin.lastIndexOf('/') + 1) + " " + w);
    }
    static int b(int v) { return Math.max(0, Math.min(255, v)); }
}
