
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class SpriteManager {
    private Map<String, BufferedImage> sprites;

    public SpriteManager() {
        sprites = new HashMap<>();
    }

    public void loadSprites() {
        try {
            createFallbackSprites();
        } catch (Exception e) {
            System.err.println("Error loading sprites: " + e.getMessage());
            createFallbackSprites();
        }
    }

    private void createFallbackSprites() {
        sprites.put("tank1", createColoredSprite(40, 40, new Color(102, 51, 0)));
        sprites.put("tank2", createColoredSprite(40, 40, new Color(64, 64, 64)));
        sprites.put("health", createColoredSprite(32, 32, Color.RED));
        sprites.put("speed", createColoredSprite(32, 32, Color.YELLOW));
        sprites.put("damage", createColoredSprite(32, 32, Color.ORANGE));
        sprites.put("shield", createColoredSprite(32, 32, Color.BLUE));
        sprites.put("explosion", createColoredSprite(64, 64, Color.ORANGE));
        sprites.put("wall_stone", createColoredSprite(50, 50, Color.GRAY));
        sprites.put("wall_wood", createColoredSprite(50, 50, new Color(139, 69, 19)));
    }

    private BufferedImage createColoredSprite(int width, int height, Color color) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }

    public BufferedImage getSprite(String name) {
        return sprites.getOrDefault(name, createColoredSprite(32, 32, Color.MAGENTA));
    }
}
