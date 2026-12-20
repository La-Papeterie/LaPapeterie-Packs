import fr.lapapeterie.qualite.client.realistic.RealisticEngine;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Fabrique les packs de ressources « La Papeterie - Low / High / Very High / Ultra » à partir des mods,
 * avec la même méthode que le mod Qualité (TextureScaler + RealisticEngine), mais hors du jeu.
 *
 * java PackGen.java <dossier Repos> <dossier de sortie> [niveau...]   (niveaux : low high very_high ultra)
 */
public class PackGen {
    record Level(String key, String dir, String name, int size, double factor, String desc) {}

    static final Level[] LEVELS = {
        new Level("low", "low", "La Papeterie - Low 32x32", 32, 0.5, "Textures des mods La Papeterie en 32x32"),
        new Level("high", "high", "La Papeterie - High 128x128", 128, 2, "Textures des mods La Papeterie en 128x128"),
        new Level("very_high", "very_high", "La Papeterie - Very High 256x256", 256, 4, "Textures des mods La Papeterie en 256x256"),
        new Level("ultra", "very_high", "La Papeterie - Ultra 512x512", 512, 8, "Textures des mods La Papeterie en 512x512"),
        new Level("realiste", "realistic", "La Papeterie - Réaliste", 512, 8, "Textures réalistes 512x512 des mods La Papeterie (redessinées) + normales, reflets et lumières LabPBR"),
    };

    static final Set<String> FOLDERS = Set.of("block", "blocks", "item", "items", "entity", "particle", "vehicle", "models", "clothing");
    static final int VARIANTS = 7;

    /** Un mod : id, racine des ressources (assets/ et lapapeterie_quality/). */
    record Mod(String id, Path root, Path q) {}

    public static void main(String[] a) throws Exception {
        Path repos = Path.of(a[0]), out = Path.of(a[1]);
        Set<String> want = new HashSet<>(Arrays.asList(a).subList(2, a.length));
        List<Mod> mods = new ArrayList<>();
        try (Stream<Path> s = Files.list(repos)) {
            for (Path r : (Iterable<Path>) s.sorted()::iterator) {
                String n = r.getFileName().toString();
                if (!n.startsWith("LaPapeterie-") || !n.endsWith("-main")) continue;
                String id = n.substring(12, n.length() - 5).toLowerCase(Locale.ROOT);
                Path root = Stream.of(r.resolve("src/main/resources"), r.resolve("fabric/src/main/resources"))
                        .filter(p -> Files.isDirectory(p.resolve("assets"))).findFirst().orElse(null);
                if (root == null || id.equals("qualite")) continue;
                Path qs = Path.of("source").resolve(n.substring(12, n.length() - 5)).resolve("lapapeterie_quality");
                mods.add(new Mod(id, root, Files.isDirectory(qs) ? qs : root.resolve("lapapeterie_quality")));
            }
        }
        for (Level lv : LEVELS) {
            if (!want.isEmpty() && !want.contains(lv.key)) continue;
            Path dir = out.resolve(lv.name);
            // Le pack Réaliste porte désormais le travail des autres outils (modèles, retouches) : on ne l'efface pas sans demande.
            if (lv.key.equals("realiste") && !want.contains("realiste") && Files.exists(dir)) { System.out.println("Réaliste conservé (demander « realiste » pour le refaire)"); continue; }
            deleteTree(dir);
            AtomicInteger n = new AtomicInteger(), skipped = new AtomicInteger(), fails = new AtomicInteger();
            for (Mod m : mods) {
                if (m.id.equals("architecturecraft") && !lv.key.equals("low")) continue; // ArchitectureCraft : maximum 64x64 (seul le Low est fourni)
                build(lv, m, dir, n, skipped, fails);
            }
            writeMeta(lv, dir);
            Path zip = out.resolve(lv.name + ".zip");
            zip(dir, zip);
            System.out.printf("%s : %d fichiers, %d ignorés (trop grands), %d échecs, zip %.1f Mo%n", lv.name, n.get(), skipped.get(), fails.get(), Files.size(zip) / 1048576.0);
        }
    }

    // ------------------------------------------------------------------------------------------------ un mod, un niveau

    static void build(Level lv, Mod m, Path dir, AtomicInteger n, AtomicInteger skipped, AtomicInteger fails) throws IOException {
        Path assets = m.root.resolve("assets");
        boolean flenix = m.id.equals("flenixroads");
        boolean ultra = lv.key.equals("realiste") && !flenix; // « ultra » = moteur réaliste (pack Réaliste)
        boolean up8 = lv.key.equals("ultra") && !flenix; // FlenixRoads s'arrête à 256x256 : son Ultra = son Très haute
        double factor = flenix && (lv.key.equals("ultra") || lv.key.equals("realiste")) ? 4 : lv.factor;
        String madeDir = flenix && (lv.key.equals("ultra") || lv.key.equals("realiste")) ? "very_high" : lv.dir;
        Path made = m.q.resolve(madeDir).resolve("assets");
        boolean variantsOn = ultra || (flenix && (lv.key.equals("very_high") || lv.key.equals("ultra") || lv.key.equals("realiste")));
        // 1) tout ce que le mod fournit pour ce niveau (textures faites à la main, modèles 3D, états de blocs...)
        Set<String> provided = new HashSet<>();
        if (Files.isDirectory(made)) {
            try (Stream<Path> s = Files.walk(made)) {
                for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile)::iterator) {
                    String rel = made.relativize(p).toString().replace('\\', '/');
                    if (rel.startsWith("minecraft/")) continue;
                    String name = p.getFileName().toString();
                    boolean variant = name.matches(".*__rv[0-9][.]png");
                    if (variant && !variantsOn) continue;
                    if (up8 && !variant && rel.endsWith(".png") && !Files.exists(Path.of(p + ".mcmeta"))) {
                        byte[] big = scaled(p, 2, rel.hashCode());
                        if (big != null) { write(dir.resolve("assets").resolve(rel), big); provided.add(rel); n.incrementAndGet(); continue; }
                    }
                    copy(p, dir.resolve("assets").resolve(rel));
                    provided.add(rel);
                    n.incrementAndGet();
                }
            }
        }
        if (flenix && variantsOn) {
            Path rv = m.q.resolve("realistic").resolve("assets");
            if (Files.isDirectory(rv)) try (Stream<Path> s = Files.walk(rv)) {
                for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile)::iterator) {
                    String rel = rv.relativize(p).toString().replace('\\', '/');
                    if (!p.getFileName().toString().matches(".*__rv[0-9][.]png")) continue;
                    copy(p, dir.resolve("assets").resolve(rel));
                    provided.add(rel);
                    n.incrementAndGet();
                }
            }
        }
        // 2) les textures du mod qui n'ont pas de version faite à la main : générées
        List<Path> todo = new ArrayList<>();
        try (Stream<Path> nss = Files.list(assets)) {
            for (Path nsDir : (Iterable<Path>) nss.filter(p -> Files.isDirectory(p.resolve("textures")))::iterator) {
                String ns = nsDir.getFileName().toString();
                if (ns.equals("minecraft")) continue;
                try (Stream<Path> s = Files.walk(nsDir.resolve("textures"))) {
                    s.filter(Files::isRegularFile).forEach(todo::add);
                }
            }
        }
        todo.parallelStream().forEach(p -> {
            try {
                String rel = assets.relativize(p).toString().replace('\\', '/');
                String[] parts = rel.split("/");
                String path = rel.substring(parts[0].length() + 1);
                if (!eligible(path)) return;
                Path target = dir.resolve("assets").resolve(rel);
                if (path.endsWith(".mcmeta")) {
                    String png = rel.substring(0, rel.length() - 7);
                    if (provided.contains(png) || (!ultra && (Files.exists(dir.resolve("assets").resolve(png)) || generatedOk(lv, assets, png)))) {
                        if (!Files.exists(target)) { copy(p, target); n.incrementAndGet(); }
                    }
                    return;
                }
                if (provided.contains(rel)) return;
                boolean animated = Files.isRegularFile(p.resolveSibling(p.getFileName() + ".mcmeta"));
                byte[] bytes;
                if (ultra) {
                    bytes = animated ? null : realistic(m, p, made.resolve(parts[0]), parts[0], path, "");
                } else {
                    bytes = scaled(p, factor, path.hashCode());
                }
                if (bytes == null) { skipped.incrementAndGet(); return; }
                write(target, bytes);
                n.incrementAndGet();
                if (variantsOn && ultra && !animated && path.startsWith("textures/block") && isVaried(m.id, path)) {
                    for (int v = 1; v <= VARIANTS; v++) {
                        String vr = path.substring(0, path.length() - 4) + "__rv" + v + ".png";
                        if (provided.contains(parts[0] + "/" + vr)) continue;
                        byte[] vb = realistic(m, p, made.resolve(parts[0]), parts[0], path, "__rv" + v);
                        if (vb != null) { write(dir.resolve("assets").resolve(parts[0]).resolve(vr), vb); n.incrementAndGet(); }
                    }
                }
            } catch (Exception e) {
                fails.incrementAndGet();
                System.err.println("ECHEC " + m.id + " " + p + " : " + e);
            }
        });
    }

    static boolean eligible(String path) {
        if (!path.startsWith("textures/") || !(path.endsWith(".png") || path.endsWith(".png.mcmeta"))) return false;
        String[] parts = path.split("/");
        return parts.length >= 3 && FOLDERS.contains(parts[1]);
    }

    static boolean generatedOk(Level lv, Path assets, String pngRel) {
        try {
            BufferedImage img = ImageIO.read(assets.resolve(pngRel).toFile());
            if (img == null) return false;
            int tw = (int) Math.round(img.getWidth() * lv.factor), th = (int) Math.round(img.getHeight() * lv.factor);
            return tw >= 1 && th >= 1 && Math.max(tw, th) <= 2048;
        } catch (IOException e) {
            return false;
        }
    }

    static boolean isVaried(String modId, String path) {
        var mat = RealisticEngine.classify(modId, path, false);
        return switch (mat) { case ASPHALT, CONCRETE, BRICK, STONE -> true; default -> false; };
    }

    // ------------------------------------------------------------------------------------------------ Réaliste (Ultra)

    static byte[] realistic(Mod m, Path def, Path madeNs, String ns, String path, String variant) throws IOException {
        Path own = madeNs.resolve(path);
        if (variant.isEmpty() && Files.isRegularFile(own)) return Files.readAllBytes(own);
        Path lowP = m.q.resolve("low").resolve("assets").resolve(ns).resolve(path);
        Path from = Files.isRegularFile(lowP) ? lowP : def;
        BufferedImage img = ImageIO.read(from.toFile()), defImg = ImageIO.read(def.toFile());
        if (img == null || defImg == null) return null;
        int w = img.getWidth(), h = img.getHeight();
        int[] px = img.getRGB(0, 0, w, h, null, 0, w);
        int tw = Math.min(1024, defImg.getWidth() * 8);
        int[] o = RealisticEngine.render(px, w, h, tw, m.id, ns + "/" + path + variant);
        if (o == null) return variant.isEmpty() ? null : null;
        int th = o.length / tw;
        BufferedImage out = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, tw, th, o, 0, tw);
        return png(out);
    }

    // ------------------------------------------------------------------------------------------------ mise à l'échelle (TextureScaler)

    static byte[] scaled(Path p, double factor, long seed) throws IOException {
        BufferedImage src = ImageIO.read(p.toFile());
        if (src == null) return null;
        int w = src.getWidth(), h = src.getHeight();
        int tw = (int) Math.round(w * factor), th = (int) Math.round(h * factor);
        if (tw == w || tw < 1 || th < 1 || Math.max(tw, th) > 2048) return null;
        int[] px = src.getRGB(0, 0, w, h, null, 0, w);
        int[] o;
        if (factor < 1) o = down(px, w, h, tw, th);
        else {
            int cw = w, ch = h;
            int[] cur = px;
            while (cw < tw) { cur = scale2x(cur, cw, ch); cw *= 2; ch *= 2; }
            if (cw != tw) return null;
            detail(cur, cw, ch, (int) Math.round(factor), seed);
            o = cur;
        }
        BufferedImage out = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, tw, th, o, 0, tw);
        return png(out);
    }

    static int[] down(int[] p, int w, int h, int tw, int th) {
        boolean binary = true;
        for (int c : p) { int a = c >>> 24; if (a != 0 && a != 255) { binary = false; break; } }
        int[] o = new int[tw * th];
        for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
            int x0 = x * w / tw, x1 = Math.max(x0 + 1, (x + 1) * w / tw);
            int y0 = y * h / th, y1 = Math.max(y0 + 1, (y + 1) * h / th);
            long sa = 0, s0 = 0, s1 = 0, s2 = 0;
            int n = 0;
            for (int yy = y0; yy < y1; yy++) for (int xx = x0; xx < x1; xx++) {
                int c = p[yy * w + xx], a = c >>> 24;
                sa += a; s0 += (long) (c & 255) * a; s1 += (long) (c >> 8 & 255) * a; s2 += (long) (c >> 16 & 255) * a; n++;
            }
            int a = (int) (sa / n);
            if (sa == 0) { o[y * tw + x] = 0; continue; }
            int c0 = (int) (s0 / sa), c1 = (int) (s1 / sa), c2 = (int) (s2 / sa);
            if (binary) a = a >= 128 ? 255 : 0;
            o[y * tw + x] = a << 24 | c2 << 16 | c1 << 8 | c0;
        }
        return o;
    }

    static int[] scale2x(int[] s, int w, int h) {
        int ow = w * 2;
        int[] o = new int[ow * h * 2];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int p = s[y * w + x];
            int A = s[Math.max(y - 1, 0) * w + x], B = s[y * w + Math.min(x + 1, w - 1)];
            int C = s[y * w + Math.max(x - 1, 0)], D = s[Math.min(y + 1, h - 1) * w + x];
            int e0 = p, e1 = p, e2 = p, e3 = p;
            if (A != D && C != B) {
                if (C == A) e0 = A;
                if (A == B) e1 = B;
                if (D == C) e2 = C;
                if (B == D) e3 = D;
            }
            int i = 2 * y * ow + 2 * x;
            o[i] = e0; o[i + 1] = e1; o[i + ow] = e2; o[i + ow + 1] = e3;
        }
        return o;
    }

    static void detail(int[] p, int w, int h, int factor, long seed) {
        double fine = 0.022 + 0.008 * (Math.log(factor) / Math.log(2));
        double soft = 0.03;
        int cell = Math.max(2, factor);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = p[y * w + x];
            if ((c >>> 24) == 0) continue;
            double n = (hash(x, y, seed) - 0.5) * 2 * fine + (valueNoise(x, y, cell, w, h, seed ^ 0x9E3779B97F4A7C15L) - 0.5) * 2 * soft;
            double mul = 1 + n;
            int c0 = clamp((c & 255) * mul), c1 = clamp((c >> 8 & 255) * mul), c2 = clamp((c >> 16 & 255) * mul);
            p[y * w + x] = (c & 0xFF000000) | c2 << 16 | c1 << 8 | c0;
        }
    }

    static double valueNoise(int x, int y, int cell, int w, int h, long seed) {
        int gw = Math.max(1, w / cell), gh = Math.max(1, h / cell);
        double fx = (double) x / cell, fy = (double) y / cell;
        int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy);
        double tx = smooth(fx - x0), ty = smooth(fy - y0);
        double a = hash(Math.floorMod(x0, gw), Math.floorMod(y0, gh), seed), b = hash(Math.floorMod(x0 + 1, gw), Math.floorMod(y0, gh), seed);
        double c = hash(Math.floorMod(x0, gw), Math.floorMod(y0 + 1, gh), seed), d = hash(Math.floorMod(x0 + 1, gw), Math.floorMod(y0 + 1, gh), seed);
        return a + (b - a) * tx + (c - a) * ty + (a - b - c + d) * tx * ty;
    }

    static double smooth(double t) { return t * t * (3 - 2 * t); }

    static double hash(int x, int y, long seed) {
        long z = seed + x * 0x632BE59BD9B4E019L + y * 0x85157AF5L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53;
    }

    static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    // ------------------------------------------------------------------------------------------------ fichiers

    static byte[] png(BufferedImage img) throws IOException {
        var bo = new java.io.ByteArrayOutputStream();
        ImageIO.write(img, "png", bo);
        return bo.toByteArray();
    }

    static void write(Path p, byte[] b) throws IOException {
        Files.createDirectories(p.getParent());
        Files.write(p, b);
    }

    static void copy(Path from, Path to) throws IOException {
        Files.createDirectories(to.getParent());
        Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
    }

    static void deleteTree(Path d) throws IOException {
        if (!Files.exists(d)) return;
        try (Stream<Path> s = Files.walk(d)) {
            for (Path p : (Iterable<Path>) s.sorted(Comparator.reverseOrder())::iterator) Files.delete(p);
        }
    }

    static void writeMeta(Level lv, Path dir) throws IOException {
        Files.createDirectories(dir);
        Files.createDirectories(dir.resolve("assets/multimedia")); Files.writeString(dir.resolve("assets/multimedia/pack_level.txt"), lv.key + "\n"); Files.writeString(dir.resolve("pack.mcmeta"), "{\n  \"pack\": {\n    \"pack_format\": 15,\n    \"description\": \"" + lv.desc + "\"\n  }\n}\n");
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(0x2B3A67), 128, 128, new Color(0xC1666B)));
        g.fillRoundRect(0, 0, 128, 128, 24, 24);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.drawString("La Papeterie", 12, 40);
        g.setFont(new Font("SansSerif", Font.BOLD, 34));
        g.drawString(lv.size + "x", 12, 90);
        g.dispose();
        ImageIO.write(img, "png", dir.resolve("pack.png").toFile());
    }

    static void zip(Path dir, Path zip) throws IOException {
        Files.createDirectories(zip.getParent());
        try (OutputStream os = Files.newOutputStream(zip); ZipOutputStream z = new ZipOutputStream(os)) {
            z.setLevel(Deflater.BEST_SPEED);
            try (Stream<Path> s = Files.walk(dir)) {
                for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile).sorted()::iterator) {
                    z.putNextEntry(new ZipEntry(dir.relativize(p).toString().replace('\\', '/')));
                    Files.copy(p, z);
                    z.closeEntry();
                }
            }
        }
    }
}
