import javax.imageio.ImageIO; import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import java.nio.file.*; import java.util.*; import java.util.List; import java.util.stream.*;
/** Raccords entre blocs voisins.
 *  java Raccords pack repos liste.txt : note les textures dont les bords opposés jurent plus que dans le mod.
 *  java Raccords planche sortie.png a.png b.png ... : chaque texture répétée en 3x3. */
public class Raccords {
  public static void main(String[] a) throws Exception {
    if (a[0].equals("planche")) { planche(a); return; }
    Path pack = Path.of(a[0]); Map<String, Path> orig = new HashMap<>();
    for (Path d : Files.list(Path.of(a[1])).collect(Collectors.toList()))
      for (String s : new String[]{"src/main/resources/assets", "fabric/src/main/resources/assets"}) {
        Path r = d.resolve(s); if (!Files.isDirectory(r)) continue;
        for (Path p : Files.walk(r).filter(p -> p.toString().endsWith(".png")).collect(Collectors.toList())) orig.put(r.relativize(p).toString(), p);
      }
    List<String> out = new ArrayList<>(); int n = 0;
    for (Path p : Files.walk(pack).filter(p -> p.toString().endsWith(".png") && p.toString().replace('\\', '/').contains("/textures/block/")).sorted().collect(Collectors.toList())) {
      String rel = pack.relativize(p).toString(); if (rel.startsWith("electricity") || !orig.containsKey(rel)) continue;
      BufferedImage t = ImageIO.read(p.toFile()), o = ImageIO.read(orig.get(rel).toFile()); if (t.getWidth() != t.getHeight() || o.getWidth() != o.getHeight()) continue; n++;
      for (int axe = 0; axe < 2; axe++) {
        double st = saut(t, axe), so = saut(o, axe);
        if (st > 10 && st > so + 8) out.add(String.format(Locale.ROOT, "%.0f\t%.0f\t%s\t%s", st - so, st, axe == 0 ? "gauche-droite" : "haut-bas", rel.replace('\\', '/')));
      }
    }
    out.sort((x, y) -> Integer.parseInt(y.split("\t")[0]) - Integer.parseInt(x.split("\t")[0]));
    Files.write(Path.of(a[2]), out); System.out.println(n + " textures, " + out.size() + " raccords suspects");
  }
  /** écart moyen entre deux bords opposés, moyenné sur 1/32 de la largeur pour ignorer le grain */
  static double saut(BufferedImage t, int axe) {
    int w = t.getWidth(), b = Math.max(1, w / 32); double s = 0; int n = 0;
    for (int i = 0; i + b <= w; i += b) {
      double[] x = new double[3], y = new double[3];
      for (int j = 0; j < b; j++) for (int k = 0; k < b; k++) {
        int c = axe == 0 ? t.getRGB(k, i + j) : t.getRGB(i + j, k), d = axe == 0 ? t.getRGB(w - 1 - k, i + j) : t.getRGB(i + j, w - 1 - k);
        for (int q = 0; q < 3; q++) { x[q] += c >> (8 * q) & 255; y[q] += d >> (8 * q) & 255; }
      }
      for (int q = 0; q < 3; q++) s += Math.abs(x[q] - y[q]) / (b * b); n += 3;
    }
    return s / n;
  }
  static void planche(String[] a) throws Exception {
    int C = 300, W = 6, N = a.length - 2;
    BufferedImage o = new BufferedImage(W * (C + 8), ((N + W - 1) / W) * (C + 20), 1); Graphics2D g = o.createGraphics();
    g.setColor(new Color(90, 40, 110)); g.fillRect(0, 0, o.getWidth(), o.getHeight());
    for (int i = 0; i < N; i++) {
      File f = new File(a[i + 2]); BufferedImage t = ImageIO.read(f); int x = i % W * (C + 8), y = i / W * (C + 20);
      Image s = t.getScaledInstance(C / 3, C / 3, Image.SCALE_AREA_AVERAGING);
      for (int u = 0; u < 3; u++) for (int v = 0; v < 3; v++) g.drawImage(s, x + u * C / 3, y + v * C / 3, null);
      g.setColor(Color.WHITE); String n = f.getName(); g.drawString(n.length() > 45 ? n.substring(n.length() - 45) : n, x + 2, y + C + 14);
    }
    ImageIO.write(o, "png", new File(a[1]));
  }
}
