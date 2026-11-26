package pe.viaresiliente.desktop;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/** Converts the supplied black-on-white JPEG into a transparent white mark. */
final class LogoAsset {
    private LogoAsset() {}

    static BufferedImage whiteOnTransparent() {
        try (InputStream stream = LogoAsset.class.getResourceAsStream("/assets/logo_horizontal.jpeg")) {
            if (stream == null) return null;
            BufferedImage source = ImageIO.read(stream);
            if (source == null) return null;
            BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++) {
                int rgb = source.getRGB(x, y);
                int r = (rgb >>> 16) & 255, g = (rgb >>> 8) & 255, b = rgb & 255;
                int luminance = (r * 299 + g * 587 + b * 114) / 1000;
                // Discard near-white JPEG compression noise and preserve antialiased edges.
                int alpha = luminance >= 245 ? 0 : Math.min(255, (245 - luminance) * 255 / 235);
                result.setRGB(x, y, (alpha << 24) | 0x00ffffff);
            }
            return result;
        } catch (IOException error) {
            return null;
        }
    }
}
