import java.awt.*;
import java.awt.image.BufferedImage;

class PowerUp {
    private int x, y;
    private PowerUpType type;
    private SpriteManager spriteManager;

    public PowerUp(int x, int y, PowerUpType type, SpriteManager spriteManager) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.spriteManager = spriteManager;
    }

    public void draw(Graphics2D g) {
        long time = System.currentTimeMillis();
        double pulseScale = 1.0 + 0.3 * Math.sin(time / 200.0);
        int size = (int) (32 * pulseScale);

        // Get appropriate sprite
        String spriteName = "health";
        switch (type) {
            case PAPER_HEALTH: spriteName = "health"; break;
            case LIGHTNING_SPEED: spriteName = "speed"; break;
            case SCISSORS_DAMAGE: spriteName = "damage"; break;
            case ROCK_SHIELD: spriteName = "shield"; break;
        }

        BufferedImage powerUpSprite = spriteManager.getSprite(spriteName);

        // Draw glowing background effect
        float alpha = 0.4f + 0.3f * (float) Math.sin(time / 300.0);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        Color glowColor = getPowerUpColor(type);
        g.setColor(glowColor.brighter());
        g.fillOval(x - size/2 - 8, y - size/2 - 8, size + 16, size + 16);

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));

        // Draw the power-up sprite
        if (powerUpSprite != null) {
            g.drawImage(powerUpSprite, x - size/2, y - size/2, size, size, null);
        } else {
            // Fallback to original drawing
            drawFallbackPowerUp(g, size);
        }
    }

    private Color getPowerUpColor(PowerUpType type) {
        switch (type) {
            case PAPER_HEALTH: return Color.RED;
            case LIGHTNING_SPEED: return Color.YELLOW;
            case SCISSORS_DAMAGE: return Color.ORANGE;
            case ROCK_SHIELD: return new Color(139, 69, 19);
            default: return Color.GRAY;
        }
    }

    private void drawFallbackPowerUp(Graphics2D g, int size) {
        Color powerUpColor = getPowerUpColor(type);
        String symbol = "?";

        switch (type) {
            case PAPER_HEALTH:
                g.setColor(powerUpColor);
                g.fillRect(x - size/2, y - size/2, size, size);
                g.setColor(Color.LIGHT_GRAY);
                g.drawRect(x - size/2, y - size/2, size, size);
                symbol = "❤";
                break;
            case LIGHTNING_SPEED:
                g.setColor(powerUpColor);
                int[] xPoints = {x - size/3, x, x - size/6, x + size/3, x, x + size/6};
                int[] yPoints = {y - size/2, y - size/6, y - size/6, y + size/2, y + size/6, y + size/6};
                g.fillPolygon(xPoints, yPoints, 6);
                g.setColor(Color.ORANGE);
                g.drawPolygon(xPoints, yPoints, 6);
                symbol = "⚡";
                break;
            case SCISSORS_DAMAGE:
                g.setColor(powerUpColor);
                g.fillOval(x - size/2, y - size/2, size, size);
                g.setColor(Color.DARK_GRAY);
                g.drawOval(x - size/2, y - size/2, size, size);
                g.setStroke(new BasicStroke(3));
                g.drawLine(x - size/4, y - size/4, x + size/4, y + size/4);
                g.drawLine(x + size/4, y - size/4, x - size/4, y + size/4);
                g.setStroke(new BasicStroke(1));
                symbol = "✂";
                break;
            case ROCK_SHIELD:
                g.setColor(powerUpColor);
                int[] rockX = {x - size/2, x - size/3, x + size/3, x + size/2, x + size/3, x - size/3};
                int[] rockY = {y - size/3, y - size/2, y - size/2, y - size/3, y + size/2, y + size/3};
                g.fillPolygon(rockX, rockY, 6);
                g.setColor(Color.BLACK);
                g.drawPolygon(rockX, rockY, 6);
                symbol = "🛡";
                break;
        }

        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        int symbolWidth = fm.stringWidth(symbol);
        g.drawString(symbol, x - symbolWidth/2, y + 5);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public PowerUpType getType() { return type; }
}
