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

    // Power-up effects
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

        // Draw tank sprite
        BufferedImage tankSprite = spriteManager.getSprite(playerId == 1 ? "tank1" : "tank2");
        if (tankSprite != null) {
            // Apply color tinting if speed boost is active
            if (speedBoostTimer > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
                g.setColor(Color.YELLOW);
                g.fillRect(-SIZE/2, -SIZE/2, SIZE, SIZE);
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            }

            g.drawImage(tankSprite, -SIZE/2, -SIZE/2, SIZE, SIZE, null);

            // Draw cannon enhancement for damage boost
            if (damageBoostTimer > 0) {
                g.setColor(Color.RED);
                g.setStroke(new BasicStroke(3));
                g.drawRect(SIZE/2 - 5, -4, 18, 8);
                g.setStroke(new BasicStroke(1));
            }
        } else {
            // Fallback to original drawing code
            Color rockColor = color;
            if (speedBoostTimer > 0) {
                rockColor = new Color(255, 255, 0, 200);
            }

            g.setColor(rockColor);
            int[] xPoints = {-SIZE/2, -SIZE/3, SIZE/3, SIZE/2, SIZE/3, -SIZE/3};
            int[] yPoints = {-SIZE/3, -SIZE/2, -SIZE/2, -SIZE/3, SIZE/2, SIZE/3};
            g.fillPolygon(xPoints, yPoints, 6);

            g.setColor(rockColor.darker());
            g.fillOval(-10, -8, 8, 6);
            g.fillOval(5, -12, 6, 8);
            g.fillOval(-8, 8, 10, 7);
            g.fillOval(8, 5, 7, 9);

            g.setColor(Color.BLACK);
            g.drawPolygon(xPoints, yPoints, 6);

            Color cannonColor = color.darker();
            if (damageBoostTimer > 0) {
                cannonColor = Color.RED;
            }
            g.setColor(cannonColor);
            g.fillRect(SIZE/2 - 5, -4, 18, 8);
            g.setColor(Color.BLACK);
            g.drawRect(SIZE/2 - 5, -4, 18, 8);
        }

        g.setTransform(old);

        // Draw effects
        if (hasRockShield) {
            BufferedImage shieldSprite = spriteManager.getSprite("shield");
            if (shieldSprite != null) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
                g.drawImage(shieldSprite, (int)x - 8, (int)y - 8, SIZE + 16, SIZE + 16, null);
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            } else {
                // Fallback shield effect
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

        // Health bar above tank
        g.setColor(Color.RED);
        g.fillRect((int)x, (int)y - 15, SIZE, 5);
        g.setColor(Color.GREEN);
        int healthWidth = (int) (SIZE * (health / 100.0));
        g.fillRect((int)x, (int)y - 15, healthWidth, 5);
        g.setColor(Color.WHITE);
        g.drawRect((int)x, (int)y - 15, SIZE, 5);
    }

    // Getters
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

