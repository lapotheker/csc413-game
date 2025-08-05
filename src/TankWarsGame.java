import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public class TankWarsGame extends JFrame implements KeyListener, Runnable {
    private JPanel gamePanel;
    private static final int GAME_WIDTH = 1200;
    private static final int GAME_HEIGHT = 800;
    private static final int SPLIT_WIDTH = GAME_WIDTH / 2;

    private GameState currentState = GameState.START_SCREEN;
    private List<Tank> tanks;
    private List<Bullet> bullets;
    private List<Wall> walls;
    private List<PowerUp> powerUps;
    private List<Explosion> explosions; // For explosion animations
    private Thread gameThread;
    private boolean running;
    private boolean[] keys = new boolean[256];
    private Player winner;
    private Random random = new Random();
    private SoundManager soundManager;

    public TankWarsGame() {
        initializeGame();
        setupWindow();
        soundManager = new SoundManager();
    }

    private void initializeGame() {
        tanks = new ArrayList<>();
        bullets = new ArrayList<>();
        walls = new ArrayList<>();
        powerUps = new ArrayList<>();
        explosions = new ArrayList<>();

        Tank tank1 = new Tank(100, 100, Color.BLUE, 1, this);
        Tank tank2 = new Tank(1000, 600, Color.RED, 2, this);
        tanks.add(tank1);
        tanks.add(tank2);

        createWalls();

        PowerUpType[] types = {PowerUpType.HEALTH, PowerUpType.SPEED, PowerUpType.DAMAGE, PowerUpType.SHIELD};
        for (int i = 0; i < 8; i++) {
            int x = 150 + random.nextInt(GAME_WIDTH - 300);
            int y = 150 + random.nextInt(GAME_HEIGHT - 300);
            PowerUpType type = types[random.nextInt(types.length)];
            powerUps.add(new PowerUp(x, y, type));
        }
    }

    private void createWalls() {
        for (int x = 0; x < GAME_WIDTH; x += 50) {
            walls.add(new Wall(x, 0, 50, 50, true)); // Top
            walls.add(new Wall(x, GAME_HEIGHT - 50, 50, 50, true)); // Bottom
        }
        for (int y = 0; y < GAME_HEIGHT; y += 50) {
            walls.add(new Wall(0, y, 50, 50, true)); // Left
            walls.add(new Wall(GAME_WIDTH - 50, y, 50, 50, true)); // Right
        }

        for (int i = 0; i < 10; i++) {
            int x = 100 + random.nextInt(GAME_WIDTH - 200);
            int y = 100 + random.nextInt(GAME_HEIGHT - 200);
            walls.add(new Wall(x, y, 50, 50, random.nextBoolean()));
        }
    }

    private void setupWindow() {
        setTitle("Tank Wars");
        setSize(GAME_WIDTH, GAME_HEIGHT);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLocationRelativeTo(null);

        gamePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                render((Graphics2D) g);
            }
        };

        gamePanel.setFocusable(true);
        gamePanel.requestFocusInWindow();
        gamePanel.addKeyListener(this);

        setContentPane(gamePanel);
    }

    public void addBullet(Bullet bullet) {
        bullets.add(bullet);
        soundManager.playShoot();
    }

    public void addExplosion(double x, double y) {
        explosions.add(new Explosion(x, y));
        soundManager.playExplosion();
    }

    public void playPowerUpSound() {
        soundManager.playPowerUp();
    }

    public void startGame() {
        running = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        double nsPerTick = 1000000000.0 / 60.0;
        double delta = 0;

        while (running) {
            long now = System.nanoTime();
            delta += (now - lastTime) / nsPerTick;
            lastTime = now;

            if (delta >= 1) {
                update();
                gamePanel.repaint();
                delta--;
            }

            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private void update() {
        switch (currentState) {
            case START_SCREEN:
                if (keys[KeyEvent.VK_SPACE]) {
                    currentState = GameState.PLAYING;
                }
                break;
            case PLAYING:
                handleInput();
                updateGame();
                checkGameOver();
                break;
            case GAME_OVER:
                if (keys[KeyEvent.VK_R]) {
                    restartGame();
                } else if (keys[KeyEvent.VK_ESCAPE]) {
                    System.exit(0);
                }
                break;
        }
    }

    private void handleInput() {
        Tank tank1 = tanks.get(0);
        Tank tank2 = tanks.get(1);

        // Player 1 (WASD)
        if (keys[KeyEvent.VK_W]) tank1.moveForward();
        if (keys[KeyEvent.VK_S]) tank1.moveBackward();
        if (keys[KeyEvent.VK_A]) tank1.rotateLeft();
        if (keys[KeyEvent.VK_D]) tank1.rotateRight();
        if (keys[KeyEvent.VK_SPACE]) tank1.shoot();

        // Player 2 (Arrows)
        if (keys[KeyEvent.VK_UP]) tank2.moveForward();
        if (keys[KeyEvent.VK_DOWN]) tank2.moveBackward();
        if (keys[KeyEvent.VK_LEFT]) tank2.rotateLeft();
        if (keys[KeyEvent.VK_RIGHT]) tank2.rotateRight();
        if (keys[KeyEvent.VK_ENTER]) tank2.shoot();
    }

    private void updateGame() {
        for (Tank tank : tanks) {
            tank.update();
        }

        explosions.removeIf(explosion -> {
            explosion.update();
            return explosion.isFinished();
        });

        bullets.removeIf(bullet -> {
            bullet.update();

            for (Wall wall : walls) {
                if (bullet.intersects(wall)) {
                    addExplosion(bullet.getX(), bullet.getY());
                    if (!wall.isUnbreakable()) {
                        walls.remove(wall);
                    }
                    return true;
                }
            }

            for (Tank tank : tanks) {
                if (bullet.intersects(tank) && bullet.getOwner() != tank.getPlayerId()) {
                    addExplosion(tank.getX() + 20, tank.getY() + 20); // Add explosion at tank
                    tank.takeDamage(bullet.getDamage());
                    return true;
                }
            }

            return bullet.isOutOfBounds();
        });

        powerUps.removeIf(powerUp -> {
            for (Tank tank : tanks) {
                if (tank.intersects(powerUp)) {
                    tank.applyPowerUp(powerUp.getType());
                    playPowerUpSound(); // Play power-up sound
                    return true;
                }
            }
            return false;
        });
    }

    private void checkGameOver() {
        Tank tank1 = tanks.get(0);
        Tank tank2 = tanks.get(1);

        if (tank1.getLives() <= 0) {
            winner = new Player(2);
            currentState = GameState.GAME_OVER;
        } else if (tank2.getLives() <= 0) {
            winner = new Player(1);
            currentState = GameState.GAME_OVER;
        }
    }

    private void restartGame() {
        initializeGame();
        currentState = GameState.PLAYING;
        winner = null;
    }

    public void render(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        switch (currentState) {
            case START_SCREEN:
                drawStartScreen(g);
                break;
            case PLAYING:
                drawGame(g);
                break;
            case GAME_OVER:
                drawGameOverScreen(g);
                break;
        }
    }

    private void drawStartScreen(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 48));
        FontMetrics fm = g.getFontMetrics();
        String title = "TANK WARS";
        int x = (GAME_WIDTH - fm.stringWidth(title)) / 2;
        g.drawString(title, x, GAME_HEIGHT / 2 - 50);

        g.setFont(new Font("Arial", Font.PLAIN, 24));
        fm = g.getFontMetrics();
        String instruction = "Press SPACE to Start";
        x = (GAME_WIDTH - fm.stringWidth(instruction)) / 2;
        g.drawString(instruction, x, GAME_HEIGHT / 2 + 50);

        g.setFont(new Font("Arial", Font.PLAIN, 16));
        fm = g.getFontMetrics();
        String controls1 = "Player 1: WASD to move, SPACE to shoot";
        String controls2 = "Player 2: Arrow keys to move, ENTER to shoot";
        String powerUps = "Power-ups: H=Health, S=Speed, D=Damage, ★=Shield";
        x = (GAME_WIDTH - fm.stringWidth(controls1)) / 2;
        g.drawString(controls1, x, GAME_HEIGHT / 2 + 100);
        x = (GAME_WIDTH - fm.stringWidth(controls2)) / 2;
        g.drawString(controls2, x, GAME_HEIGHT / 2 + 120);
        x = (GAME_WIDTH - fm.stringWidth(powerUps)) / 2;
        g.drawString(powerUps, x, GAME_HEIGHT / 2 + 140);
    }

    private void drawGame(Graphics2D g) {
        g.setColor(new Color(34, 139, 34));
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        g.setColor(Color.WHITE);
        g.drawLine(SPLIT_WIDTH, 0, SPLIT_WIDTH, GAME_HEIGHT);

        for (Wall wall : walls) {
            wall.draw(g);
        }

        for (PowerUp powerUp : powerUps) {
            powerUp.draw(g);
        }

        for (Tank tank : tanks) {
            tank.draw(g);
        }

        for (Bullet bullet : bullets) {
            bullet.draw(g);
        }

        for (Explosion explosion : explosions) {
            explosion.draw(g);
        }

        drawUI(g);
    }

    private void drawUI(Graphics2D g) {
        Tank tank1 = tanks.get(0);
        Tank tank2 = tanks.get(1);

        drawHealthBar(g, tank1, 10, 10, "Player 1");
        drawHealthBar(g, tank2, SPLIT_WIDTH + 10, 10, "Player 2");

        drawMiniMap(g, 10, GAME_HEIGHT - 160, 150, 150);
        drawMiniMap(g, SPLIT_WIDTH + 10, GAME_HEIGHT - 160, 150, 150);
    }

    private void drawHealthBar(Graphics2D g, Tank tank, int x, int y, String label) {
        g.setColor(Color.RED);
        g.fillRect(x, y, 200, 20);
        g.setColor(Color.GREEN);
        int healthWidth = (int) (200 * (tank.getHealth() / 100.0));
        g.fillRect(x, y, healthWidth, 20);
        g.setColor(Color.WHITE);
        g.drawRect(x, y, 200, 20);
        g.drawString(label + " - Lives: " + tank.getLives() + " Health: " + (int)tank.getHealth(), x, y + 35);
    }

    private void drawMiniMap(Graphics2D g, int x, int y, int width, int height) {
        g.setColor(Color.DARK_GRAY);
        g.fillRect(x, y, width, height);
        g.setColor(Color.WHITE);
        g.drawRect(x, y, width, height);

        double scaleX = (double) width / GAME_WIDTH;
        double scaleY = (double) height / GAME_HEIGHT;

        for (Tank tank : tanks) {
            g.setColor(tank.getColor());
            int tankX = x + (int) (tank.getX() * scaleX);
            int tankY = y + (int) (tank.getY() * scaleY);
            g.fillOval(tankX - 2, tankY - 2, 4, 4);
        }
    }

    private void drawGameOverScreen(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 48));
        FontMetrics fm = g.getFontMetrics();
        String gameOver = "GAME OVER";
        int x = (GAME_WIDTH - fm.stringWidth(gameOver)) / 2;
        g.drawString(gameOver, x, GAME_HEIGHT / 2 - 100);

        if (winner != null) {
            String winnerText = "Player " + winner.getId() + " Wins!";
            g.setFont(new Font("Arial", Font.BOLD, 36));
            fm = g.getFontMetrics();
            x = (GAME_WIDTH - fm.stringWidth(winnerText)) / 2;
            g.drawString(winnerText, x, GAME_HEIGHT / 2 - 30);
        }

        g.setFont(new Font("Arial", Font.PLAIN, 24));
        fm = g.getFontMetrics();
        String restart = "Press R to Restart or ESC to Exit";
        x = (GAME_WIDTH - fm.stringWidth(restart)) / 2;
        g.drawString(restart, x, GAME_HEIGHT / 2 + 50);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        keys[e.getKeyCode()] = true;
    }

    @Override
    public void keyReleased(KeyEvent e) {
        keys[e.getKeyCode()] = false;
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TankWarsGame game = new TankWarsGame();
            game.setVisible(true);
            game.startGame();
        });
    }
}

enum GameState {
    START_SCREEN, PLAYING, GAME_OVER
}

class Tank {
    private double x, y, angle = 0;
    private Color color;
    private int playerId, lives = 3;
    private double health = 100;
    private int shootCooldown = 0;
    private static final double BASE_SPEED = 2.0;
    private static final int SIZE = 40;
    private TankWarsGame game; // Reference to the main game

    private double speedMultiplier = 1.0;
    private double damageMultiplier = 1.0;
    private boolean hasShield = false;
    private int speedBoostTimer = 0;
    private int damageBoostTimer = 0;
    private int shieldTimer = 0;

    public Tank(double x, double y, Color color, int playerId, TankWarsGame game) {
        this.x = x;
        this.y = y;
        this.color = color;
        this.playerId = playerId;
        this.game = game;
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
                hasShield = false;
            }
        }
    }

    public void moveForward() {
        double speed = BASE_SPEED * speedMultiplier;
        double newX = x + Math.cos(Math.toRadians(angle)) * speed;
        double newY = y + Math.sin(Math.toRadians(angle)) * speed;
        if (newX > 50 && newX < 1150 && newY > 50 && newY < 750) {
            x = newX; y = newY;
        }
    }

    public void moveBackward() {
        double speed = BASE_SPEED * speedMultiplier;
        double newX = x - Math.cos(Math.toRadians(angle)) * speed;
        double newY = y - Math.sin(Math.toRadians(angle)) * speed;
        if (newX > 50 && newX < 1150 && newY > 50 && newY < 750) {
            x = newX; y = newY;
        }
    }

    public void rotateLeft() { angle -= 3; }
    public void rotateRight() { angle += 3; }

    public void shoot() {
        if (shootCooldown <= 0) {
            double bulletX = x + SIZE/2 + Math.cos(Math.toRadians(angle)) * (SIZE/2 + 10);
            double bulletY = y + SIZE/2 + Math.sin(Math.toRadians(angle)) * (SIZE/2 + 10);
            Bullet bullet = new Bullet(bulletX, bulletY, angle, playerId, damageMultiplier);
            game.addBullet(bullet);
            shootCooldown = 30; // 0.5 second cooldown at 60fps
        }
    }

    public void takeDamage(double damage) {
        if (hasShield) {
            damage *= 0.5;
        }

        health -= damage;
        if (health <= 0) {
            lives--;
            health = 100;
            speedMultiplier = 1.0;
            damageMultiplier = 1.0;
            hasShield = false;
            speedBoostTimer = 0;
            damageBoostTimer = 0;
            shieldTimer = 0;

            if (playerId == 1) {
                x = 100; y = 100;
            } else {
                x = 1000; y = 600;
            }
        }
    }

    public void applyPowerUp(PowerUpType type) {
        switch (type) {
            case HEALTH:
                heal(50);
                break;
            case SPEED:
                speedMultiplier = 1.5;
                speedBoostTimer = 600;
                break;
            case DAMAGE:
                damageMultiplier = 1.5;
                damageBoostTimer = 600;
                break;
            case SHIELD:
                hasShield = true;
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

        // Tank body
        Color tankColor = color;
        if (speedBoostTimer > 0) {
            tankColor = tankColor.brighter(); // Brighter when speed boosted
        }
        g.setColor(tankColor);
        g.fillRect(-SIZE/2, -SIZE/2, SIZE, SIZE);
        g.setColor(Color.BLACK);
        g.drawRect(-SIZE/2, -SIZE/2, SIZE, SIZE);

        // Tank barrel
        Color barrelColor = color.darker();
        if (damageBoostTimer > 0) {
            barrelColor = Color.RED;
        }
        g.setColor(barrelColor);
        g.fillRect(SIZE/2 - 5, -3, 15, 6);

        g.setTransform(old);

        // Draw shield effect
        if (hasShield) {
            g.setColor(new Color(0, 255, 255, 100));
            g.fillOval((int)x - 5, (int)y - 5, SIZE + 10, SIZE + 10);
            g.setColor(Color.CYAN);
            g.drawOval((int)x - 5, (int)y - 5, SIZE + 10, SIZE + 10);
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
    public boolean hasShield() { return hasShield; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public double getDamageMultiplier() { return damageMultiplier; }
}

class Bullet {
    private double x, y, vx, vy;
    private int owner;
    private double damage;
    private static final double BASE_SPEED = 8.0;

    public Bullet(double x, double y, double angle, int owner, double damageMultiplier) {
        this.x = x;
        this.y = y;
        this.owner = owner;
        this.damage = 25 * damageMultiplier;
        this.vx = Math.cos(Math.toRadians(angle)) * BASE_SPEED;
        this.vy = Math.sin(Math.toRadians(angle)) * BASE_SPEED;
    }

    public void update() {
        x += vx;
        y += vy;
    }

    public boolean isOutOfBounds() {
        return x < 0 || x > 1200 || y < 0 || y > 800;
    }

    public boolean intersects(Object other) {
        if (other instanceof Wall) {
            Wall w = (Wall) other;
            return x >= w.getX() && x <= w.getX() + 50 && y >= w.getY() && y <= w.getY() + 50;
        } else if (other instanceof Tank) {
            Tank t = (Tank) other;
            return x >= t.getX() && x <= t.getX() + 40 && y >= t.getY() && y <= t.getY() + 40;
        }
        return false;
    }

    public void draw(Graphics2D g) {
        if (damage > 25) {
            g.setColor(Color.RED);
            g.fillOval((int)x-4, (int)y-4, 8, 8);
            g.setColor(Color.YELLOW);
            g.drawOval((int)x-4, (int)y-4, 8, 8);
        } else {
            g.setColor(Color.YELLOW);
            g.fillOval((int)x-3, (int)y-3, 6, 6);
            g.setColor(Color.ORANGE);
            g.drawOval((int)x-3, (int)y-3, 6, 6);
        }
    }

    public int getOwner() { return owner; }
    public double getDamage() { return damage; }
    public double getX() { return x; }
    public double getY() { return y; }
}

class Wall {
    private int x, y, width, height;
    private boolean unbreakable;

    public Wall(int x, int y, int w, int h, boolean unbreakable) {
        this.x = x;
        this.y = y;
        this.width = w;
        this.height = h;
        this.unbreakable = unbreakable;
    }

    public void draw(Graphics2D g) {
        if (unbreakable) {
            g.setColor(Color.DARK_GRAY);
        } else {
            g.setColor(new Color(139, 69, 19));
        }
        g.fillRect(x, y, width, height);
        g.setColor(Color.BLACK);
        g.drawRect(x, y, width, height);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public boolean isUnbreakable() { return unbreakable; }
}

class PowerUp {
    private int x, y;
    private PowerUpType type;

    public PowerUp(int x, int y, PowerUpType type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }

    public void draw(Graphics2D g) {
        Color powerUpColor;
        String symbol;

        switch (type) {
            case HEALTH:
                powerUpColor = Color.GREEN;
                symbol = "H";
                break;
            case SPEED:
                powerUpColor = Color.BLUE;
                symbol = "S";
                break;
            case DAMAGE:
                powerUpColor = Color.RED;
                symbol = "D";
                break;
            case SHIELD:
                powerUpColor = Color.CYAN;
                symbol = "★";
                break;
            default:
                powerUpColor = Color.GRAY;
                symbol = "?";
        }

        long time = System.currentTimeMillis();
        double pulseScale = 1.0 + 0.2 * Math.sin(time / 200.0);
        int size = (int) (24 * pulseScale);

        g.setColor(powerUpColor);
        g.fillOval(x - size/2, y - size/2, size, size);
        g.setColor(Color.WHITE);
        g.drawOval(x - size/2, y - size/2, size, size);

        float alpha = 0.3f + 0.2f * (float) Math.sin(time / 300.0);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setColor(powerUpColor.brighter());
        g.fillOval(x - size/2 - 5, y - size/2 - 5, size + 10, size + 10);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int symbolWidth = fm.stringWidth(symbol);
        g.drawString(symbol, x - symbolWidth/2, y + 4);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public PowerUpType getType() { return type; }
}

enum PowerUpType {
    HEALTH, SPEED, DAMAGE, SHIELD
}

class Player {
    private int id;

    public Player(int id) { this.id = id; }
    public int getId() { return id; }
}

class SoundManager {
    public void playShoot() {
        playBeep(800, 100);
    }

    public void playExplosion() {
        playBeep(200, 300);
    }

    public void playPowerUp() {
        new Thread(() -> {
            playBeep(400, 100);
            try { Thread.sleep(50); } catch (InterruptedException e) {}
            playBeep(600, 100);
            try { Thread.sleep(50); } catch (InterruptedException e) {}
            playBeep(800, 100);
        }).start();
    }

    private void playBeep(int frequency, int duration) {
        try {
            int sampleRate = 8000;
            int samples = (sampleRate * duration) / 1000;
            byte[] buffer = new byte[samples];

            for (int i = 0; i < samples; i++) {
                double angle = 2.0 * Math.PI * i * frequency / sampleRate;
                buffer[i] = (byte) (Math.sin(angle) * 127);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            DataLine.Info info = new DataLine.Info(Clip.class, format);

            if (AudioSystem.isLineSupported(info)) {
                Clip clip = (Clip) AudioSystem.getLine(info);
                clip.open(format, buffer, 0, buffer.length);
                clip.start();
            }
        } catch (Exception e) {
        }
    }
}

class Explosion {
    private double x, y;
    private int frame = 0;
    private static final int MAX_FRAMES = 30;
    private Random random = new Random();
    private List<Particle> particles;

    public Explosion(double x, double y) {
        this.x = x;
        this.y = y;
        this.particles = new ArrayList<>();

        for (int i = 0; i < 20; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double speed = 2 + random.nextDouble() * 4;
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

    public void draw(Graphics2D g) {
        float alpha = 1.0f - (float) frame / MAX_FRAMES;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        int size = (int) (30 * (1.0 - (double) frame / MAX_FRAMES));
        g.setColor(Color.YELLOW);
        g.fillOval((int) x - size/2, (int) y - size/2, size, size);
        g.setColor(Color.RED);
        g.fillOval((int) x - size/3, (int) y - size/3, size/3*2, size/3*2);

        for (Particle particle : particles) {
            particle.draw(g);
        }

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }

    private class Particle {
        private double x, y, vx, vy;
        private Color color;

        public Particle(double x, double y, double angle, double speed) {
            this.x = x;
            this.y = y;
            this.vx = Math.cos(angle) * speed;
            this.vy = Math.sin(angle) * speed;

            Color[] colors = {Color.RED, Color.ORANGE, Color.YELLOW};
            this.color = colors[random.nextInt(colors.length)];
        }

        public void update() {
            x += vx;
            y += vy;
            vx *= 0.98; // Slow down particles
            vy *= 0.98;
        }

        public void draw(Graphics2D g) {
            g.setColor(color);
            g.fillOval((int) x - 2, (int) y - 2, 4, 4);
        }
    }
}