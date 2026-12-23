
package model;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.Color;
import java.awt.image.BufferedImage;

public class IconColorUtil {

    // Change icon to white
    public static ImageIcon makeWhite(Icon icon) {
        return makeColored(icon, Color.WHITE);
    }

    // Change icon to any specified colour
    public static ImageIcon makeColored(Icon icon, Color color) {

        if (icon == null) {
            return null;
        }

        int width = icon.getIconWidth();
        int height = icon.getIconHeight();

        BufferedImage original = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D g = original.createGraphics();
        icon.paintIcon(null, g, 0, 0);
        g.dispose();

        BufferedImage colored = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB
        );

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int pixel = original.getRGB(x, y);
                int alpha = (pixel >> 24) & 0xff;

                if (alpha > 0) {
                    colored.setRGB(
                            x, y,
                            (alpha << 24) | (color.getRGB() & 0xFFFFFF)
                    );
                }
            }
        }

        return new ImageIcon(colored);
    }
}
