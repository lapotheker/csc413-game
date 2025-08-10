
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

class Rock {
    private double x, y, angle = 0;
    private Color color;
    private int playerId, lives = 3;
    private double health = 100;
    private int shootCooldown = 0;
    private static final double BASE_SPEED = 3.0;
    private static final int SIZE = 40;
    private TankWarsGame game;
    private SpriteManager spriteManager;

    private double speedMultiplier = 1.0;
    private double damageMultiplier = 1.0;
    private boolean hasRockShield = false;
    private int speedBoostTimer = 0;
    private int damageBoostTimer = 0;
    private int shieldTimer = 0;

    public Rock(double x, double y, Color color, int playerId, TankWarsGame game) {
        this.x = x;
        this.y = y;
        this.color = color;
        this.playerId = playerId;
        this.game = game;
    }

    public void setSpriteManager(SpriteManager spriteManager) {
        this.spriteManager = spriteManager;
    }

    public void update() {
        if (shootCooldown > 0) shootCooldown--;

        if (speedBoostTimer > 0) {
            speedBoostTimer--;
            if (speedBoostTimer == 0) {
                speedMultiplier = 1.0;
            }
        }

        if (damageBoostTimer > 0) {
            damageBoostTimer--;
            if (damageBoostTimer == 0) {
                damageMultiplier = 1.0;
            }
        }

        if (shieldTimer > 0) {
            shieldTimer--;
            if (shieldTimer == 0) {
                hasRockShield = false;
            }
        }
    }

    public void moveForward() {
        double speed = BASE_SPEED * speedMultiplier;
        double newX = x + Math.cos(Math.toRadians(angle)) * speed;
        double newY = y + Math.sin(Math.toRadians(angle)) * speed;

        if (!game.checkCollision(newX, newY, SIZE, SIZE)) {
            x = newX;
            y = newY;
        }
    }

    public void moveBackward() {
        double speed = BASE_SPEED * speedMultiplier;
        double newX = x - Math.cos(Math.toRadians(angle)) * speed;
        double newY = y - Math.sin(Math.toRadians(angle)) * speed;

        if (!game.checkCollision(newX, newY, SIZE, SIZE)) {
            x = newX;
            y = newY;
        }
    }

    public void rotateLeft() { angle -= 4; }
    public void rotateRight() { angle += 4; }

    public void shootPaper() {
        if (shootCooldown <= 0) {
            double paperX = x + SIZE/2 + Math.cos(Math.toRadians(angle)) * (SIZE/2 + 10);
            double paperY = y + SIZE/2 + Math.sin(Math.toRadians(angle)) * (SIZE/2 + 10);
            Paper paper = new Paper(paperX, paperY, angle, playerId, damageMultiplier);
            if (spriteManager != null) {
                paper.setSpriteManager(spriteManager);
            }
            game.addPaper(paper);
            shootCooldown = 25;
        }
    }

    public void takeDamage(double damage) {
        if (hasRockShield) {
            damage *= 0.3;
        }

        health -= damage;
        if (health <= 0) {
            lives--;
            health = 100;
            speedMultiplier = 1.0;
            damageMultiplier = 1.0;
            hasRockShield = false;
            speedBoostTimer = 0;
            damageBoostTimer = 0;
            shieldTimer = 0;

            Point[] spawnPoints = game.getSpawnPoints(game.getSelectedMap());
            if (playerId == 1) {
                x = spawnPoints[0].x;
                y = spawnPoints[0].y;
            } else {
                x = spawnPoints[1].x;
                y = spawnPoints[1].y;
            }
        }
    }

    public void applyPowerUp(PowerUpType type) {
        switch (type) {
            case PAPER_HEALTH:
                heal(50);
                break;
            case LIGHTNING_SPEED:
                speedMultiplier = 1.8;
                speedBoostTimer = 600;
                break;
            case SCISSORS_DAMAGE:
                damageMultiplier = 2.0;
                damageBoostTimer = 600;
                break;
            case ROCK_SHIELD:
                hasRockShield = true;
                shieldTimer = 900;
                break;
        }
    }

    public void heal(double amount) {
        health = Math.min(100, health + amount);
    }

    public boolean intersects(Object other) {
        if (other instanceof PowerUp) {
            PowerUp p = (PowerUp) other;
            return Math.abs(x + SIZE/2 - p.getX()) < 30 && Math.abs(y + SIZE/2 - p.getY()) < 30;
        }
        return false;
    }

    public void draw(Graphics2D g) {
        AffineTransform old = g.getTransform();
        g.translate(x + SIZE/2, y + SIZE/2);
        g.rotate(Math.toRadians(angle));

        BufferedImage tankSprite = spriteManager.getSprite(playerId == 1 ? "tank1" : "tank2");
        if (tankSprite != null) {
            if (speedBoostTimer > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
                g.setColor(Color.YELLOW);
                g.fillRect(-SIZE/2, -SIZE/2, SIZE, SIZE);
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            }

            g.drawImage(tankSprite, -SIZE/2, -SIZE/2, SIZE, SIZE, null);

            if (damageBoostTimer > 0) {
                g.setColor(Color.RED);
                g.setStroke(new BasicStroke(3));
                g.drawRect(SIZE/2 - 5, -4, 18, 8);
                g.setStroke(new BasicStroke(1));
            }
        } else {
            Color baseRockColor = color;
            if (speedBoostTimer > 0) {
                baseRockColor = new Color(255, 255, 0, 200);
            }

            g.setColor(baseRockColor);
            int[] xPoints = {-SIZE/2, -SIZE/3, -SIZE/4, 0, SIZE/5, SIZE/3, SIZE/2, SIZE/3, SIZE/6, 0, -SIZE/6, -SIZE/3};
            int[] yPoints = {-SIZE/5, -SIZE/2, -SIZE/3, -SIZE/2, -SIZE/3, -SIZE/4, 0, SIZE/4, SIZE/2, SIZE/3, SIZE/2, SIZE/6};
            g.fillPolygon(xPoints, yPoints, 12);

            g.fillOval(-SIZE/2 + 2, -SIZE/3, SIZE/4, SIZE/5);
            g.fillOval(SIZE/4, -SIZE/4, SIZE/3, SIZE/4);
            g.fillOval(-SIZE/4, SIZE/5, SIZE/3, SIZE/3);
            g.fillOval(SIZE/6, SIZE/4, SIZE/4, SIZE/5);

            g.setColor(baseRockColor.darker());
            g.fillOval(-12, -10, 10, 8);
            g.fillOval(6, -14, 8, 10);
            g.fillOval(-10, 6, 12, 9);
            g.fillOval(7, 4, 9, 11);
            g.fillOval(-5, -2, 6, 5);

            g.setColor(baseRockColor.darker().darker());
            g.fillOval(-8, -6, 5, 4);
            g.fillOval(8, -8, 4, 6);
            g.fillOval(-6, 8, 6, 4);
            g.fillOval(10, 8, 4, 5);
            g.fillOval(2, 0, 3, 4);

            g.setColor(baseRockColor.brighter());
            g.fillOval(-10, -8, 2, 2);
            g.fillOval(8, -10, 2, 2);
            g.fillOval(-8, 10, 2, 2);
            g.fillOval(12, 6, 2, 2);
            g.fillOval(0, -5, 2, 2);
            g.fillOval(-3, 5, 2, 2);

            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(-8, -12, -5, -8);
            g.drawLine(6, -10, 10, -6);
            g.drawLine(-6, 8, -2, 12);
            g.drawLine(8, 10, 12, 8);

            g.setStroke(new BasicStroke(2));
            g.drawPolygon(xPoints, yPoints, 12);

            g.setStroke(new BasicStroke(1));
            g.drawOval(-SIZE/2 + 2, -SIZE/3, SIZE/4, SIZE/5);
            g.drawOval(SIZE/4, -SIZE/4, SIZE/3, SIZE/4);
            g.drawOval(-SIZE/4, SIZE/5, SIZE/3, SIZE/3);
            g.drawOval(SIZE/6, SIZE/4, SIZE/4, SIZE/5);

            Color cannonColor = baseRockColor.darker();
            if (damageBoostTimer > 0) {
                cannonColor = Color.RED.darker();
            }

            g.setColor(cannonColor);
            int[] cannonX = {SIZE/2 - 6, SIZE/2 + 15, SIZE/2 + 18, SIZE/2 + 12, SIZE/2 - 3};
            int[] cannonY = {-6, -4, 0, 6, 4};
            g.fillPolygon(cannonX, cannonY, 5);

            g.setColor(cannonColor.darker());
            g.fillOval(SIZE/2 + 2, -2, 3, 2);
            g.fillOval(SIZE/2 + 8, 1, 2, 3);

            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1));
            g.drawPolygon(cannonX, cannonY, 5);

            g.setColor(baseRockColor.darker());
            g.fillOval(-SIZE/2 - 3, SIZE/3, 4, 3);
            g.fillOval(SIZE/2 - 1, SIZE/4, 3, 4);
            g.fillOval(-SIZE/3, SIZE/2 + 1, 5, 3);
            g.fillOval(SIZE/4, SIZE/2, 3, 3);
        }
        g.setTransform(old);

        if (hasRockShield) {
            BufferedImage shieldSprite = spriteManager.getSprite("shield");
            if (shieldSprite != null) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
                g.drawImage(shieldSprite, (int)x - 8, (int)y - 8, SIZE + 16, SIZE + 16, null);
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            } else {
                g.setColor(new Color(139, 69, 19, 100));
                g.fillOval((int)x - 8, (int)y - 8, SIZE + 16, SIZE + 16);
                g.setColor(new Color(160, 82, 45));
                g.setStroke(new BasicStroke(3));
                g.drawOval((int)x - 8, (int)y - 8, SIZE + 16, SIZE + 16);
                g.setStroke(new BasicStroke(1));
            }
        }

        if (speedBoostTimer > 0) {
            g.setColor(new Color(255, 255, 0, 150));
            for (int i = 0; i < 5; i++) {
                int offsetX = (int)(x - 20 - i * 8);
                int offsetY = (int)(y + SIZE/2 + (i % 2) * 10 - 5);
                g.fillPolygon(new int[]{offsetX, offsetX + 8, offsetX + 4},
                        new int[]{offsetY, offsetY, offsetY + 10}, 3);
            }
        }

        g.setColor(Color.RED);
        g.fillRect((int)x, (int)y - 15, SIZE, 5);
        g.setColor(Color.GREEN);
        int healthWidth = (int) (SIZE * (health / 100.0));
        g.fillRect((int)x, (int)y - 15, healthWidth, 5);
        g.setColor(Color.WHITE);
        g.drawRect((int)x, (int)y - 15, SIZE, 5);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public Color getColor() { return color; }
    public int getPlayerId() { return playerId; }
    public int getLives() { return lives; }
    public double getHealth() { return health; }
    public boolean hasRockShield() { return hasRockShield; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public double getDamageMultiplier() { return damageMultiplier; }
}
