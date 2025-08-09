import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

class Explosion {
    private double x, y;
    private int frame = 0;
    private static final int MAX_FRAMES = 30;
    private Random random = new Random();
    private List<Particle> particles;
    private SpriteManager spriteManager;

    public Explosion(double x, double y, SpriteManager spriteManager) {
        this.x = x;
        this.y = y;
        this.spriteManager = spriteManager;
        this.particles = new ArrayList<>();

        for (int i = 0; i < 25; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double speed = 2 + random.nextDouble() * 5;
            particles.add(new Particle(x, y, angle, speed));
        }
    }

    public void update() {
        frame++;
        for (Particle particle : particles) {
            particle.update();
        }
    }

    public boolean isFinished() {
        return frame >= MAX_FRAMES;
    }

    public double getX() { return x; }
    public double getY() { return y; }

    public void draw(Graphics2D g) {
        float alpha = 1.0f - (float) frame / MAX_FRAMES;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));

        // Try to use explosion sprite
        BufferedImage explosionSprite = spriteManager.getSprite("explosion");
        int size = (int) (50 * (1.0 - (double) frame / MAX_FRAMES));

        if (explosionSprite != null && frame < 15) {
            // Scale the explosion sprite based on frame
            double scale = 1.0 + ((double) frame / 15.0);
            int scaledSize = (int) (size * scale);
            g.drawImage(explosionSprite, (int) x - scaledSize/2, (int) y - scaledSize/2,
                    scaledSize, scaledSize, null);
        } else {
            // Fallback explosion effect
            g.setColor(new Color(139, 69, 19));
            g.fillOval((int) x - size / 2, (int) y - size / 2, size, size);
            g.setColor(new Color(160, 82, 45));
            g.fillOval((int) x - size / 3, (int) y - size / 3, size / 3 * 2, size / 3 * 2);
        }

        // Draw particles
        for (Particle particle : particles) {
            particle.draw(g);
        }

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }

    private class Particle {
        private double x, y, vx, vy;
        private Color color;
        private int size;

        public Particle(double x, double y, double angle, double speed) {
            this.x = x;
            this.y = y;
            this.vx = Math.cos(angle) * speed;
            this.vy = Math.sin(angle) * speed;
            this.size = 2 + random.nextInt(4);

            Color[] colors = {
                    new Color(139, 69, 19),
                    new Color(160, 82, 45),
                    new Color(101, 67, 33),
                    new Color(205, 133, 63),
                    new Color(255, 140, 0),  // Added more vibrant colors
                    new Color(255, 69, 0)
            };
            this.color = colors[random.nextInt(colors.length)];
        }

        public void update() {
            x += vx;
            y += vy;
            vx *= 0.95;
            vy *= 0.95;
            vy += 0.1; // Gravity effect
        }

        public void draw(Graphics2D g) {
            g.setColor(color);
            if (size > 3) {
                int[] xPoints = {(int) x - size / 2, (int) x, (int) x + size / 2, (int) x};
                int[] yPoints = {(int) y, (int) y - size / 2, (int) y, (int) y + size / 2};
                g.fillPolygon(xPoints, yPoints, 4);
            } else {
                g.fillOval((int) x - size / 2, (int) y - size / 2, size, size);
            }
        }
    }
}