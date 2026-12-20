package model;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

public class IconColorUtil {

    public static ImageIcon makeWhite(Icon icon) {

        int width = icon.getIconWidth();
        int height = icon.getIconHeight();

        BufferedImage original = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D g = original.createGraphics();
        icon.paintIcon(null, g, 0, 0);
        g.dispose();

        BufferedImage whiteImage = new BufferedImage(
                width, height, BufferedImage.TYPE_INT_ARGB
        );

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int pixel = original.getRGB(x, y);
                int alpha = (pixel >> 24) & 0xff;

                if (alpha > 0) {
                    whiteImage.setRGB(
                            x, y, (alpha << 24) | 0xFFFFFF
                    );
                }
            }
        }

        return new ImageIcon(whiteImage);
    }
}
