import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/** LED Multimédia 512x512 : dalle LED (lueur douce sous verre fumé) et tube néon (profil sur l'épaisseur). */
public class LedGen extends PilotGen {
    static BufferedImage floor() {
        Canvas cv = new Canvas();
        cv.fill(0x2A2C31, 0.3);
        cv.shape(rrect(256, 256, 488, 488, 10), round(5, 5), 0, 0x131418, 0.55);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x;
            double edge = Math.min(Math.min(x, y), Math.min(N - 1 - x, N - 1 - y));
            if (edge < 14) continue;
            double dx = ((x - 14) % 60.5) - 30.25, dy = ((y - 14) % 60.5) - 30.25, d2 = dx * dx + dy * dy;
            double k = Math.exp(-d2 / 260.0), core = Math.exp(-d2 / 30.0), n = (hash(x, y) - 0.5) * 3;
            cv.r[i] += (float) (34 * k + 30 * core + n); cv.g[i] += (float) (38 * k + 34 * core + n); cv.b[i] += (float) (50 * k + 42 * core + n);
        }
        return cv.render(false);
    }

    static BufferedImage neon() {
        BufferedImage im = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            // rangées visibles du modèle : faces avant/arrière v 13,8-15,2 (centre 464 px), dessus/dessous 7,2-8,8 (centre 256 px)
            double d = Math.min(Math.abs(y + 0.5 - 464), Math.abs(y + 0.5 - 256));
            double core = Math.exp(-d * d / 90.0), halo = Math.exp(-d * d / 420.0);
            double cap = Math.min(1, Math.min(x, N - 1 - x) / 14.0), n = (hash(x, y) - 0.5) * 4;
            double r = 150 + 85 * halo + 20 * core, g = 30 + 90 * halo + 125 * core, b = 100 + 85 * halo + 60 * core;
            double k = 0.3 + 0.7 * cap;
            im.setRGB(x, y, 255 << 24 | c(r * k + n) << 16 | c(g * k + n) << 8 | c(b * k + n));
        }
        return im;
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]); out.mkdirs();
        ImageIO.write(floor(), "png", new File(out, "led_floor.png"));
        ImageIO.write(neon(), "png", new File(out, "neon_tube.png"));
    }
}
