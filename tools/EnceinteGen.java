import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Enceinte Bluetooth : atlas 512x2048 (UV 0..16 ; 16 px par pixel de modèle) peint face par face d'après le modèle,
 * puis rendu logiciel de contrôle (face, trois-quarts, dos). Usage : java EnceinteGen faces.tsv sortie.png apercu.png
 */
public class EnceinteGen {
    record Face(String el, String dir, double[] uv, double[] a, double[] b, double ang, double ox, double oy) {}

    /** Point 3D (modèle) d'une face, s et t dans 0..1 (convention UV Minecraft), rotation d'élément comprise. */
    static double[] point(Face f, double s, double t) {
        double[] a = f.a, b = f.b;
        double x, y, z;
        switch (f.dir) {
            case "north" -> { x = b[0] - s * (b[0] - a[0]); y = b[1] - t * (b[1] - a[1]); z = a[2]; }
            case "south" -> { x = a[0] + s * (b[0] - a[0]); y = b[1] - t * (b[1] - a[1]); z = b[2]; }
            case "west" -> { x = a[0]; y = b[1] - t * (b[1] - a[1]); z = a[2] + s * (b[2] - a[2]); }
            case "east" -> { x = b[0]; y = b[1] - t * (b[1] - a[1]); z = b[2] - s * (b[2] - a[2]); }
            case "up" -> { x = a[0] + s * (b[0] - a[0]); y = b[1]; z = a[2] + t * (b[2] - a[2]); }
            default -> { x = a[0] + s * (b[0] - a[0]); y = a[1]; z = b[2] - t * (b[2] - a[2]); }
        }
        if (f.ang != 0) {
            double c = Math.cos(Math.toRadians(f.ang)), n = Math.sin(Math.toRadians(f.ang)), dx = x - f.ox, dy = y - f.oy;
            x = f.ox + c * dx - n * dy; y = f.oy + n * dx + c * dy;
        }
        return new double[]{x, y, z};
    }

    static double sm(double a, double b, double v) { double t = Math.max(0, Math.min(1, (v - a) / (b - a))); return t * t * (3 - 2 * t); }
    static int cl(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
    static double[] mix(double[] a, double[] b, double t) { return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t}; }
    static double[] g(double v) { return new double[]{v, v + 1, v + 4}; }

    /** Haut-parleur vu de face : p = point monde, (cx,cy) centre, rad rayon. Continu entre les 4 éléments croisés. */
    static double[] driver(double[] p, double cx, double cy, double rad, boolean tweeter) {
        double dx = cx - p[0], dy = cy - p[1];              // vu de face : droite écran = -x
        double r = Math.hypot(dx, dy) / rad, light = r < 1e-6 ? 0 : (-dx * 0.6 - dy * 0.8) / Math.hypot(dx, dy);
        light = r < 1e-6 ? 0 : (dx * -0.6 + dy * -0.8) / Math.hypot(dx, dy);
        double v;
        if (r > 0.90) v = 112 + 85 * light;                                        // collerette métal
        else if (r > 0.84) v = 14;
        else if (r > 0.66) { double k = (r - 0.75) / 0.09; v = 34 + 30 * (1 - k * k) - 26 * k * light; } // suspension caoutchouc
        else if (r > 0.34) v = 30 - 22 * light * (tweeter ? 0.6 : 1) + 8 * (r - 0.5) + 3 * Math.sin(r * 90); // membrane
        else { double hl = Math.exp(-((dx / rad - 0.10) * (dx / rad - 0.10) + (dy / rad + 0.12) * (dy / rad + 0.12)) / 0.006);
            v = 46 + 34 * light * sm(0.05, 0.34, r) + 150 * hl; }                  // dôme central
        return g(v);
    }

    static double[] color(Face f, double[] p, double s, double t, double wpx, double hpx, double n) {
        String e = f.el;
        double ex = Math.min(s, 1 - s) * wpx, ey = Math.min(t, 1 - t) * hpx, edge = sm(0, 6, Math.min(ex, ey));
        if (e.startsWith("woofer") || e.startsWith("tweeter")) {
            boolean tw = e.startsWith("tweeter");
            if (!f.dir.equals("north")) return g(22 + n * 4);
            return driver(p, 8, tw ? 10.8 : 5.5, tw ? 1.48 : 2.587, tw);
        }
        if (e.equals("grille")) {                                                   // toile tissée
            int ix = (int) Math.floor(p[0] * 16 + p[2] * 16), iy = (int) Math.floor(p[1] * 16);
            double w = (((ix >> 1) + (iy >> 1)) & 1) == 0 ? 33 : 21;
            if ((ix & 1) == 0 && (iy & 1) == 0) w += 9;
            double sheen = f.dir.equals("north") ? 10 * sm(0.0, 1.0, 1 - (s + t) / 2) : 0;
            return g((w + sheen + n * 5) * (0.55 + 0.45 * edge));
        }
        if (e.startsWith("foot")) return g((19 + n * 6) * (0.75 + 0.25 * edge));
        if (e.equals("strap")) {
            double v = 30 + ((((int) (p[0] * 16) + (int) (p[1] * 16)) & 1) == 0 ? 7 : -3) + n * 5;
            double yy = (p[1] - 13) / 0.5;
            if (f.dir.equals("south") && (Math.abs(yy - 0.2) < 0.07 || Math.abs(yy - 0.8) < 0.07) && ((int) (p[0] * 6) & 1) == 0) v = 92;
            return g(v);
        }
        if (e.startsWith("handle")) return g((96 + 60 * (1 - t) + n * 8) * (0.6 + 0.4 * edge));
        if (e.equals("top_panel")) {
            double v = 58 + 7 * Math.sin(p[2] * 37 + n * 2) + n * 8 + (f.dir.equals("up") ? 10 * (1 - s) : 0);
            return g(v * (0.7 + 0.3 * edge));
        }
        if (e.equals("led_glow")) {
            if (!f.dir.equals("north")) return new double[]{28, 80, 130};
            double k = 1 - Math.abs(t - 0.5) * 2;
            return mix(new double[]{30, 110, 200}, new double[]{190, 240, 255}, k * sm(0, 12, ex));
        }
        if (e.startsWith("btn")) {
            boolean bt = e.equals("btn_bt_glow");
            double[] base = bt ? new double[]{45, 135, 235} : g(150);
            if (!f.dir.equals("up")) return mix(g(20), base, bt ? 0.75 : 0.45);
            double dx = s - 0.5, dy = t - 0.5, r = Math.hypot(dx, dy) * 2;
            double[] c = mix(g(24), base, 1 - sm(0.82, 1.0, r));
            c = mix(c, bt ? new double[]{170, 225, 255} : g(200), Math.max(0, 0.5 - (dx + dy)) * (r < 0.8 ? 0.6 : 0));
            boolean icon = e.equals("btn_power") ? (Math.abs(r - 0.48) < 0.10 && !(dy < -0.08 && Math.abs(dx) < 0.13)) || (Math.abs(dx) < 0.07 && dy < 0 && dy > -0.32)
                    : e.equals("btn_vol") ? (Math.abs(dx) < 0.26 && Math.abs(dy) < 0.06) || (Math.abs(dy) < 0.26 && Math.abs(dx) < 0.06)
                    : Math.abs(dx) < 0.07 && Math.abs(dy) < 0.3;
            return icon ? (bt ? g(250) : g(35)) : c;
        }
        // caisse : plastique mat charbon, arêtes adoucies
        double v = 40 + n * 7 + 10 * (1 - t) - 6 * t;
        v = v * (0.72 + 0.28 * edge) + 14 * (1 - sm(1, 4, ex)) * (ex > 1 ? 1 : 0);
        if (f.dir.equals("south")) {                                                // dos : évent et port de charge
            double r = Math.hypot(p[0] - 8, p[1] - 5);
            if (r < 1.5) v = r > 1.2 ? 78 - 30 * (t - 0.6) : 10 + 8 * sm(0, 1.2, r);
            if (Math.abs(p[0] - 8) < 0.55 && Math.abs(p[1] - 2.3) < 0.2) v = 9;
        }
        return g(v);
    }

    public static void main(String[] a) throws Exception {
        List<Face> faces = new ArrayList<>();
        for (String l : Files.readAllLines(Path.of(a[0]))) {
            String[] c = l.split("\t");
            double[] d = new double[c.length];
            for (int i = 2; i < c.length; i++) d[i] = Double.parseDouble(c[i]);
            faces.add(new Face(c[0], c[1], new double[]{d[2], d[3], d[4], d[5]}, new double[]{d[6], d[7], d[8]}, new double[]{d[9], d[10], d[11]}, d[12], d[13], d[14]));
        }
        int W = 512, H = 2048;
        BufferedImage atlas = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        // les faces up/down de la caisse relisent la zone de la face avant : on peint north en dernier pour qu'elle gagne
        faces.sort(Comparator.comparingInt(f -> f.el.equals("body") && f.dir.equals("north") ? 1 : 0));
        for (Face f : faces) {
            double x0 = f.uv[0] * 32, y0 = f.uv[1] * 128, x1 = f.uv[2] * 32, y1 = f.uv[3] * 128;
            for (int y = (int) Math.round(y0); y < Math.round(y1); y++) for (int x = (int) Math.round(x0); x < Math.round(x1); x++) {
                double R = 0, G = 0, B = 0;
                double n = new Random(x * 7919L + y * 104729L).nextGaussian() * 0.5;
                for (int k = 0; k < 9; k++) {
                    double s = (x + (k % 3 + 0.5) / 3 - x0) / (x1 - x0), t = (y + (k / 3 + 0.5) / 3 - y0) / (y1 - y0);
                    double[] c = color(f, point(f, s, t), s, t, x1 - x0, y1 - y0, n);
                    R += c[0]; G += c[1]; B += c[2];
                }
                atlas.setRGB(x, y, 0xFF000000 | cl(R / 9) << 16 | cl(G / 9) << 8 | cl(B / 9));
            }
        }
        ImageIO.write(atlas, "png", new File(a[1]));
        // rendu de contrôle : face, trois-quarts haut, trois-quarts dos
        BufferedImage out = new BufferedImage(1500, 560, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gg = out.createGraphics(); gg.setColor(new Color(120, 145, 120)); gg.fillRect(0, 0, 1500, 560); gg.dispose();
        double[][] views = {{0, 0}, {35, 28}, {215, 28}};
        for (int v = 0; v < 3; v++) render(out, atlas, faces, 250 + v * 500, 285, 31, views[v][0], views[v][1]);
        ImageIO.write(out, "png", new File(a[2]));
    }

    static double[] proj(double[] p, double yaw, double pitch) {
        double x = p[0] - 8, y = p[1] - 7.5, z = p[2] - 8;
        double c = Math.cos(Math.toRadians(yaw)), s = Math.sin(Math.toRadians(yaw));
        double x1 = c * x + s * z, z1 = -s * x + c * z;
        double cp = Math.cos(Math.toRadians(pitch)), sp = Math.sin(Math.toRadians(pitch));
        double y2 = cp * y + sp * z1, z2 = -sp * y + cp * z1;
        return new double[]{-x1, -y2, z2};
    }

    static void render(BufferedImage out, BufferedImage atlas, List<Face> faces, int cx, int cy, double k, double yaw, double pitch) {
        double[] zb = new double[out.getWidth() * out.getHeight()];
        Arrays.fill(zb, 1e9);
        for (Face f : faces) {
            double[] o = proj(point(f, 0, 0), yaw, pitch), u = proj(point(f, 1, 0), yaw, pitch), w = proj(point(f, 0, 1), yaw, pitch);
            double ux = (u[0] - o[0]) * k, uy = (u[1] - o[1]) * k, wx = (w[0] - o[0]) * k, wy = (w[1] - o[1]) * k, det = ux * wy - uy * wx;
            if (det <= 1e-6) continue;                       // face arrière ou vue de chant
            double ox = cx + o[0] * k, oy = cy + o[1] * k;
            double shade = f.dir.equals("up") ? 1.0 : f.dir.equals("down") ? 0.5 : f.dir.equals("north") || f.dir.equals("south") ? 0.86 : 0.66;
            int minx = (int) Math.floor(ox + Math.min(0, ux) + Math.min(0, wx)), maxx = (int) Math.ceil(ox + Math.max(0, ux) + Math.max(0, wx));
            int miny = (int) Math.floor(oy + Math.min(0, uy) + Math.min(0, wy)), maxy = (int) Math.ceil(oy + Math.max(0, uy) + Math.max(0, wy));
            for (int y = miny; y <= maxy; y++) for (int x = minx; x <= maxx; x++) {
                double px = x + 0.5 - ox, py = y + 0.5 - oy, s = (px * wy - py * wx) / det, t = (ux * py - uy * px) / det;
                if (s < 0 || s > 1 || t < 0 || t > 1 || x < 0 || y < 0 || x >= out.getWidth() || y >= out.getHeight()) continue;
                double z = o[2] + s * (u[2] - o[2]) + t * (w[2] - o[2]);
                int i = y * out.getWidth() + x;
                if (z >= zb[i] - 1e-9) continue;
                zb[i] = z;
                int tx = (int) Math.min(atlas.getWidth() - 1, (f.uv[0] + s * (f.uv[2] - f.uv[0])) * 32);
                int ty = (int) Math.min(atlas.getHeight() - 1, (f.uv[1] + t * (f.uv[3] - f.uv[1])) * 128);
                int c = atlas.getRGB(tx, ty);
                out.setRGB(x, y, 0xFF000000 | cl((c >> 16 & 255) * shade) << 16 | cl((c >> 8 & 255) * shade) << 8 | cl((c & 255) * shade));
            }
        }
    }
}
