import fr.lapapeterie.qualite.client.realistic.RealisticEngine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Pack « La Papeterie - Réaliste » : cartes LabPBR (_n normales + AO, _s spéculaire + émission) calculées d'après
 * les textures du pack Ultra 512x512, pour les mods La Papeterie. À poser AU-DESSUS de Ultra (et du pack Réaliste PBR 512x
 * qui couvre le jeu de base). Lumières, écrans et LED brillent grâce au canal alpha de _s (émission).
 *
 * java RealisteGen <pack Ultra (dossier)> <sortie (dossier)>
 */
public class RealisteGen {
    // matière -> {lissage (smoothness), F0 (0-229 diélectrique, 230-255 métal), porosité}
    static int[] params(RealisticEngine.Material m) {
        return switch (m) {
            case METAL -> new int[]{190, 235, 0};
            case GLASS -> new int[]{245, 10, 0};
            case PLASTIC -> new int[]{170, 12, 0};
            case ASPHALT -> new int[]{40, 6, 40};
            case CONCRETE -> new int[]{70, 8, 30};
            case BRICK -> new int[]{55, 8, 40};
            case STONE -> new int[]{85, 10, 30};
            case WOOD -> new int[]{95, 8, 25};
            case FABRIC, CURTAIN -> new int[]{15, 4, 50};
            case LEATHER -> new int[]{80, 6, 20};
            case PAINT -> new int[]{140, 10, 5};
            case SCREEN -> new int[]{235, 12, 0};
            default -> new int[]{90, 8, 20};
        };
    }

    static final java.util.regex.Pattern LIGHT = java.util.regex.Pattern.compile(
            "(led|lamp|lamppost|lampadaire|light|lumi|neon|feu|signal|phare|projecteur|spot|ampoule|torch|glow|enseigne|sign_on|ecran|screen|display|tv|monitor|panel_on|clignot|gyro|beacon)");
    static final java.util.regex.Pattern NOT_LIGHT = java.util.regex.Pattern.compile("(light_?gray|lightgray|light_blue|light_gr|flight|slight|plight)");

    public static void main(String[] a) throws Exception {
        Path ultra = Path.of(a[0]).resolve("assets"), out = Path.of(a[1]);
        AtomicInteger n = new AtomicInteger(), lights = new AtomicInteger();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> s = Files.walk(ultra)) {
            s.filter(p -> p.toString().endsWith(".png")).forEach(files::add);
        }
        files.removeIf(p -> p.toString().endsWith("_n.png") || p.toString().endsWith("_s.png"));
        files.parallelStream().forEach(p -> {
            try {
                String rel = ultra.relativize(p).toString().replace('\\', '/');
                String[] parts = rel.split("/");
                if (parts.length < 4 || !parts[1].equals("textures")) return;
                String folder = parts[2];
                if (!(folder.equals("block") || folder.equals("blocks") || folder.equals("entity"))) return;
                if (rel.contains("__rv")) { /* les variantes ont aussi leurs cartes */ }
                if (Files.exists(Path.of(p + ".mcmeta"))) return; // animées : cartes à la taille d'une image, ignorées
                BufferedImage img = ImageIO.read(p.toFile());
                if (img == null || img.getWidth() < 32 || img.getWidth() != img.getHeight() && img.getHeight() % img.getWidth() != 0) return;
                String modId = parts[0];
                String name = p.getFileName().toString().replace(".png", "").toLowerCase(Locale.ROOT);
                var mat = RealisticEngine.classify(modId, "textures/" + rel.substring(parts[0].length() + "/textures/".length()), false);
                boolean emissive = LIGHT.matcher(name).find() && !NOT_LIGHT.matcher(name).find();
                int w = img.getWidth(), h = img.getHeight();
                int[] px = img.getRGB(0, 0, w, h, null, 0, w);
                int[] prm = params(mat);
                // hauteur = luminance lissée
                float[] hgt = new float[w * h];
                for (int i = 0; i < px.length; i++) {
                    int c = px[i];
                    hgt[i] = (0.299f * (c >> 16 & 255) + 0.587f * (c >> 8 & 255) + 0.114f * (c & 255)) / 255f;
                }
                float[] sm = blur(hgt, w, h);
                float strength = switch (mat) {
                    case ASPHALT, CONCRETE, STONE, BRICK -> 3.2f;
                    case WOOD, LEATHER -> 2.2f;
                    case FABRIC, CURTAIN -> 1.4f;
                    case METAL -> 1.6f;
                    case GLASS, SCREEN, PLASTIC, PAINT -> 0.5f;
                    default -> 1.5f;
                };
                strength *= w / 512f > 1 ? 1 : 1;
                BufferedImage nrm = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                BufferedImage spec = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                boolean anyLight = false;
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                    int i = y * w + x;
                    int c = px[i];
                    int alpha = c >>> 24;
                    float dx = (sm[y * w + (x + 1) % w] - sm[y * w + (x + w - 1) % w]) * strength;
                    float dy = (sm[((y + 1) % h) * w + x] - sm[((y + h - 1) % h) * w + x]) * strength;
                    float nx = -dx, ny = -dy, nz = 1f;
                    float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    nx /= len; ny /= len;
                    float ao = 0.78f + 0.22f * Math.min(1f, Math.max(0f, (hgt[i] - sm[i]) * 6f + 0.6f));
                    int R = (int) ((nx * 0.5f + 0.5f) * 255), G = (int) ((ny * 0.5f + 0.5f) * 255), B = (int) (ao * 255);
                    nrm.setRGB(x, y, alpha << 24 | R << 16 | G << 8 | B); // alpha de la texture ; hauteur : 255 = aucune
                    // spéculaire : lissage, F0, porosité, émission
                    int lum = (int) (hgt[i] * 255);
                    int smooth = prm[0], f0 = prm[1], por = prm[2];
                    if (mat == RealisticEngine.Material.ASPHALT || mat == RealisticEngine.Material.CONCRETE || mat == RealisticEngine.Material.STONE)
                        smooth = Math.min(255, smooth + (int) ((1f - hgt[i]) * 25)); // creux plus lisses (humidité)
                    int emit = 255; // 255 = pas d'émission
                    boolean screen = mat == RealisticEngine.Material.SCREEN;
                    if (alpha > 8 && (emissive || screen) && lum > (screen ? 40 : 150)) {
                        emit = Math.min(254, (int) (lum * (screen ? 1.0f : 0.95f)));
                        anyLight = true;
                    }
                    int sa = emit;
                    spec.setRGB(x, y, sa << 24 | (smooth << 16) | (f0 << 8) | por);
                }
                if (emissive || screen(mat)) lights.addAndGet(anyLight ? 1 : 0);
                Path base = out.resolve("assets").resolve(rel.substring(0, rel.length() - 4));
                Files.createDirectories(base.getParent());
                ImageIO.write(nrm, "png", Path.of(base + "_n.png").toFile());
                ImageIO.write(spec, "png", Path.of(base + "_s.png").toFile());
                n.addAndGet(2);
            } catch (Exception e) {
                System.err.println("ECHEC " + p + " : " + e);
            }
        });
        Files.writeString(out.resolve("pack.mcmeta"), "{\n  \"pack\": {\n    \"pack_format\": 15,\n    \"description\": \"La Papeterie - Réaliste : textures et modèles 3D 512x512 des mods, avec effets LabPBR (Iris)\"\n  }\n}\n");
        BufferedImage icon = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        var g = icon.createGraphics();
        g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x101820), 128, 128, new java.awt.Color(0xFFB347)));
        g.fillRoundRect(0, 0, 128, 128, 24, 24);
        g.setColor(java.awt.Color.WHITE);
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 20));
        g.drawString("La Papeterie", 12, 40);
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 26));
        g.drawString("Réaliste", 12, 90);
        g.dispose();
        ImageIO.write(icon, "png", out.resolve("pack.png").toFile());
        Path zip = out.resolveSibling(out.getFileName() + ".zip");
        try (var os = Files.newOutputStream(zip); ZipOutputStream z = new ZipOutputStream(os)) {
            z.setLevel(Deflater.BEST_SPEED);
            try (Stream<Path> s = Files.walk(out)) {
                for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile).sorted()::iterator) {
                    z.putNextEntry(new ZipEntry(out.relativize(p).toString().replace('\\', '/')));
                    Files.copy(p, z);
                    z.closeEntry();
                }
            }
        }
        System.out.printf("%s : %d cartes, %d textures lumineuses, zip %.1f Mo%n", out.getFileName(), n.get(), lights.get(), Files.size(zip) / 1048576.0);
    }

    static boolean screen(RealisticEngine.Material m) { return m == RealisticEngine.Material.SCREEN; }

    static float[] blur(float[] s, int w, int h) {
        float[] o = new float[s.length];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float t = 0;
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++)
                t += s[((y + dy + h) % h) * w + (x + dx + w) % w];
            o[y * w + x] = t / 9f;
        }
        return o;
    }

    static void deleteTree(Path d) throws java.io.IOException {
        if (!Files.exists(d)) return;
        try (Stream<Path> s = Files.walk(d)) {
            for (Path p : (Iterable<Path>) s.sorted(Comparator.reverseOrder())::iterator) Files.delete(p);
        }
    }
}
