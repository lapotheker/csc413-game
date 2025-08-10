import java.awt.*;

public abstract class GameObject {
    protected double x, y;
    protected int width, height;
    protected SpriteManager spriteManager;

    public abstract void update();
    public abstract void draw(Graphics2D g);
    public abstract Rectangle getBounds();

    public boolean intersects(GameObject other) {
        return getBounds().intersects(other.getBounds());
    }
}
