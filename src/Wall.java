import java.awt.*;

public class Wall {
    private int x, y, width, height;
    private boolean unbreakable;
    private SpriteManager spriteManager;

    public Wall(int x, int y, int w, int h, boolean unbreakable) {
        this.x = x;
        this.y = y;
        this.width = w;
        this.height = h;
        this.unbreakable = unbreakable;
    }

    public void setSpriteManager(SpriteManager spriteManager) {
        this.spriteManager = spriteManager;
    }

    public void draw(Graphics2D g) {
        if (unbreakable) {
            g.setColor(new Color(105, 105, 105));
            g.fillRect(x, y, width, height);
            g.setColor(new Color(169, 169, 169));
            g.fillRect(x + 2, y + 2, width - 4, height - 4);
            g.setColor(new Color(69, 69, 69));
            g.fillRect(x + 4, y + 4, width - 8, height - 8);
        } else {
            g.setColor(new Color(160, 82, 45));
            g.fillRect(x, y, width, height);
            g.setColor(new Color(210, 180, 140));
            g.fillRect(x + 3, y + 3, width - 6, height - 6);
            g.setColor(new Color(139, 69, 19));
            g.fillOval(x + 8, y + 8, 8, 6);
            g.fillOval(x + 25, y + 15, 10, 8);
            g.fillOval(x + 15, y + 30, 12, 9);
            g.fillOval(x + 35, y + 35, 7, 7);
        }

        g.setColor(Color.BLACK);
        g.drawRect(x, y, width, height);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public boolean isUnbreakable() { return unbreakable; }
}
