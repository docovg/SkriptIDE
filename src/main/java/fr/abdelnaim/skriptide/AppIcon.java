package fr.abdelnaim.skriptide;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public final class AppIcon {

    private static final Image SOURCE = loadSource();

    private AppIcon() {
    }

    public static List<Image> windowIcons() {
        return List.of(
                scaledImage(16),
                scaledImage(32),
                scaledImage(64),
                scaledImage(128),
                scaledImage(256)
        );
    }

    public static ImageIcon aboutIcon() {
        return new ImageIcon(scaledImage(128));
    }

    public static ImageIcon welcomeIcon() {
        return new ImageIcon(scaledImage(156));
    }

    private static Image scaledImage(int size) {
        return SOURCE.getScaledInstance(size, size, Image.SCALE_SMOOTH);
    }

    private static Image loadSource() {
        try (InputStream stream = AppIcon.class.getResourceAsStream("/logo.png")) {
            if (stream == null) {
                throw new IllegalStateException("La ressource /logo.png est absente.");
            }
            return ImageIO.read(stream);
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de charger le logo.", exception);
        }
    }
}
