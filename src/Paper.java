import java.awt.*;
import java.awt.geom.AffineTransform;

class Paper {
    private double x, y, vx, vy;
    private int owner;
    private double damage;
    private static final double BASE_SPEED = 10.0;
    private SpriteManager spriteManager;

    public Paper(double x, double y, double angle, int owner, double damageMultiplier) {
        this.x = x;
        this.y = y;
        this.owner = owner;
        this.damage = 25 * damageMultiplier;
        this.vx = Math.cos(Math.toRadians(angle)) * BASE_SPEED;
        this.vy = Math.sin(Math.toRadians(angle)) * BASE_SPEED;
    }

    public void setSpriteManager(SpriteManager spriteManager) {
        this.spriteManager = spriteManager;
    }

    public void update() {
        x += vx;
        y += vy;
    }

    public boolean isOutOfBounds(int worldWidth, int worldHeight) {
        return x < 0 || x > worldWidth || y < 0 || y > worldHeight;
    }

    public boolean intersects(Object other) {
        if (other instanceof Wall) {
            Wall w = (Wall) other;
            return x >= w.getX() && x <= w.getX() + 50 && y >= w.getY() && y <= w.getY() + 50;
        } else if (other instanceof Rock) {
            Rock r = (Rock) other;
            return x >= r.getX() && x <= r.getX() + 40 && y >= r.getY() && y <= r.getY() + 40;
        }
        return false;
    }

    public void draw(Graphics2D g) {
        AffineTransform old = g.getTransform();
        g.translate(x, y);
        g.rotate(Math.atan2(vy, vx));

        // Enhanced bullet visual with damage indication
        if (damage > 25) {
            g.setColor(Color.WHITE);
            g.fillRect(-8, -6, 16, 12);
            g.setColor(Color.RED);
            g.setStroke(new BasicStroke(2));
            g.drawRect(-8, -6, 16, 12);

            // Add glowing effect for enhanced bullets
            g.setColor(new Color(255, 255, 0, 100));
            g.fillRect(-10, -8, 20, 16);

            g.setColor(Color.RED);
            g.drawLine(-8, -2, -4, 2);
            g.drawLine(-4, -2, 0, 2);
            g.drawLine(0, -2, 4, 2);
            g.drawLine(4, -2, 8, 2);
        } else {
            g.setColor(Color.WHITE);
            g.fillRect(-6, -4, 12, 8);
            g.setColor(Color.LIGHT_GRAY);
            g.drawRect(-6, -4, 12, 8);
            g.drawLine(-4, -2, 4, -2);
            g.drawLine(-4, 0, 4, 0);
            g.drawLine(-4, 2, 4, 2);
        }

        g.setStroke(new BasicStroke(1));
        g.setTransform(old);
    }

    public int getOwner() { return owner; }
    public double getDamage() { return damage; }
    public double getX() { return x; }
    public double getY() { return y; }
}