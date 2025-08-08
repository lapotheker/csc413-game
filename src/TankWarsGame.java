import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.HashMap;
import java.util.Map;
import javax.sound.sampled.*;
import javax.imageio.ImageIO;
import java.net.URL;
import java.io.IOException;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.ArrayList;
import javax.swing.*;
import javax.sound.sampled.*;

public static class TankWarsGame extends JFrame implements KeyListener, Runnable {
    private JPanel gamePanel;
    public static final int GAME_WIDTH = 1200;
    public static final int GAME_HEIGHT = 800;
    private static final int SPLIT_WIDTH = GAME_WIDTH / 2;
    private static final int VIEWPORT_WIDTH = SPLIT_WIDTH;
    private static final int VIEWPORT_HEIGHT = GAME_HEIGHT;

    // World dimensions
    public static final int WORLD_WIDTH = 1600;
    public static final int WORLD_HEIGHT = 1200;

    private GameState currentState = GameState.MAP_SELECT;
    public int selectedMap = 0;
    private List<Rock> rocks;
    private List<Paper> papers;
    private List<Wall> walls;
    private List<PowerUp> powerUps;
    private List<Explosion> explosions;
    private Thread gameThread;
    private boolean running;
    private boolean[] keys = new boolean[256];
    private Player winner;
    private Random random = new Random();
    private EnhancedSoundManager soundManager;
    private SpriteManager spriteManager;

    public TankWarsGame() {
        setupWindow();
        spriteManager = new SpriteManager();
        soundManager = new EnhancedSoundManager();
        spriteManager.loadSprites();
        soundManager.loadSounds();
    }

    // ... [Previous game logic methods remain the same] ...

    private void initializeGame() {
        rocks = new ArrayList<>();
        papers = new ArrayList<>();
        walls = new ArrayList<>();
        powerUps = new ArrayList<>();
        explosions = new ArrayList<>();

        // Create rock tanks in the larger world
        Point[] spawnPoints = getSpawnPoints(selectedMap);
        Rock rock1 = new Rock(spawnPoints[0].x, spawnPoints[0].y, new Color(102, 51, 0), 1, this);
        Rock rock2 = new Rock(spawnPoints[1].x, spawnPoints[1].y, new Color(64, 64, 64), 2, this);

        // Set sprite managers
        rock1.setSpriteManager(spriteManager);
        rock2.setSpriteManager(spriteManager);

        rocks.add(rock1);
        rocks.add(rock2);

        // Create walls based on selected map
        createMapLayout(selectedMap);

        // Set sprite manager for walls
        for (Wall wall : walls) {
            wall.setSpriteManager(spriteManager);
        }

        // Create themed power-ups
        createPowerUps();
    }

    public int getSelectedMap() {
        return selectedMap;
    }

    public Point[] getSpawnPoints(int mapIndex) {
        switch (mapIndex) {
            case 0: // Open Arena
                return new Point[]{new Point(150, 150), new Point(WORLD_WIDTH - 200, WORLD_HEIGHT - 200)};
            case 1: // Maze
                return new Point[]{new Point(100, 100), new Point(WORLD_WIDTH - 150, WORLD_HEIGHT - 150)};
            case 2: // Fortress
                return new Point[]{new Point(200, WORLD_HEIGHT/2), new Point(WORLD_WIDTH - 250, WORLD_HEIGHT/2)};
            default:
                return new Point[]{new Point(150, 150), new Point(WORLD_WIDTH - 200, WORLD_HEIGHT - 200)};
        }
    }

    // ... [Previous map creation methods remain the same] ...

    private void createMapLayout(int mapIndex) {
        createBorderWalls();
        switch (mapIndex) {
            case 0: createOpenArenaLayout(); break;
            case 1: createMazeLayout(); break;
            case 2: createFortressLayout(); break;
        }
    }

    private void createBorderWalls() {
        for (int x = 0; x < WORLD_WIDTH; x += 50) {
            walls.add(new Wall(x, 0, 50, 50, true));
            walls.add(new Wall(x, WORLD_HEIGHT - 50, 50, 50, true));
        }
        for (int y = 0; y < WORLD_HEIGHT; y += 50) {
            walls.add(new Wall(0, y, 50, 50, true));
            walls.add(new Wall(WORLD_WIDTH - 50, y, 50, 50, true));
        }
    }

    private void createOpenArenaLayout() {
        walls.add(new Wall(WORLD_WIDTH/2 - 50, WORLD_HEIGHT/2 - 50, 100, 100, true));
        createCornerStructure(200, 200);
        createCornerStructure(WORLD_WIDTH - 300, 200);
        createCornerStructure(200, WORLD_HEIGHT - 300);
        createCornerStructure(WORLD_WIDTH - 300, WORLD_HEIGHT - 300);
        for (int i = 0; i < 3; i++) {
            walls.add(new Wall(300 + i * 300, WORLD_HEIGHT/2 - 25, 50, 50, false));
            walls.add(new Wall(WORLD_WIDTH/2 - 25, 250 + i * 200, 50, 50, false));
        }
    }

    private void createCornerStructure(int x, int y) {
        for (int i = 0; i < 3; i++) {
            walls.add(new Wall(x + i * 50, y, 50, 50, false));
            walls.add(new Wall(x, y + i * 50, 50, 50, false));
        }
    }

    private void createMazeLayout() {
        for (int y = 200; y < WORLD_HEIGHT - 200; y += 200) {
            for (int x = 150; x < WORLD_WIDTH - 150; x += 100) {
                if ((x/100) % 3 != 1) {
                    walls.add(new Wall(x, y, 50, 50, false));
                }
            }
        }
        for (int x = 300; x < WORLD_WIDTH - 300; x += 300) {
            for (int y = 150; y < WORLD_HEIGHT - 150; y += 100) {
                if ((y/100) % 3 != 1) {
                    walls.add(new Wall(x, y, 50, 50, false));
                }
            }
        }
        for (int i = 0; i < 15; i++) {
            int x = 200 + (i * 173) % (WORLD_WIDTH - 400);
            int y = 200 + (i * 241) % (WORLD_HEIGHT - 400);
            x = (x / 50) * 50;
            y = (y / 50) * 50;
            walls.add(new Wall(x, y, 50, 50, false));
        }
    }

    private void createFortressLayout() {
        createFortress(150, WORLD_HEIGHT/2 - 200, true);
        createFortress(WORLD_WIDTH - 400, WORLD_HEIGHT/2 - 200, false);
        int centerX = WORLD_WIDTH / 2;
        int centerY = WORLD_HEIGHT / 2;
        for (int x = centerX - 100; x <= centerX + 100; x += 50) {
            for (int y = centerY - 50; y <= centerY + 50; y += 50) {
                if (x == centerX - 100 || x == centerX + 100 || y == centerY - 50 || y == centerY + 50) {
                    walls.add(new Wall(x, y, 50, 50, true));
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            int x = centerX - 250 + (i * 71) % 500;
            int y = centerY - 150 + (i * 83) % 300;
            x = (x / 50) * 50;
            y = (y / 50) * 50;
            walls.add(new Wall(x, y, 50, 50, false));
        }
    }

    private void createFortress(int baseX, int baseY, boolean leftSide) {
        for (int x = baseX; x < baseX + 250; x += 50) {
            walls.add(new Wall(x, baseY, 50, 50, true));
            walls.add(new Wall(x, baseY + 350, 50, 50, true));
        }
        for (int y = baseY + 50; y < baseY + 350; y += 50) {
            if (leftSide) {
                walls.add(new Wall(baseX + 200, y, 50, 50, true));
            } else {
                walls.add(new Wall(baseX, y, 50, 50, true));
            }
        }
        walls.add(new Wall(baseX + 50, baseY + 100, 50, 50, false));
        walls.add(new Wall(baseX + 150, baseY + 100, 50, 50, false));
        walls.add(new Wall(baseX + 100, baseY + 200, 50, 50, false));
        walls.add(new Wall(baseX + 50, baseY + 250, 50, 50, false));
        walls.add(new Wall(baseX + 150, baseY + 250, 50, 50, false));
    }

    private void createPowerUps() {
        PowerUpType[] types = {PowerUpType.ROCK_SHIELD, PowerUpType.LIGHTNING_SPEED, PowerUpType.SCISSORS_DAMAGE, PowerUpType.PAPER_HEALTH};
        List<Point> powerUpLocations = getPowerUpLocations(selectedMap);
        for (Point location : powerUpLocations) {
            PowerUpType type = types[random.nextInt(types.length)];
            powerUps.add(new PowerUp(location.x, location.y, type, spriteManager));
        }
    }

    private List<Point> getPowerUpLocations(int mapIndex) {
        List<Point> locations = new ArrayList<>();
        switch (mapIndex) {
            case 0: // Open Arena
                locations.add(new Point(WORLD_WIDTH/2, 200));
                locations.add(new Point(WORLD_WIDTH/2, WORLD_HEIGHT - 200));
                locations.add(new Point(350, WORLD_HEIGHT/2));
                locations.add(new Point(WORLD_WIDTH - 350, WORLD_HEIGHT/2));
                locations.add(new Point(400, 300));
                locations.add(new Point(WORLD_WIDTH - 400, 300));
                locations.add(new Point(400, WORLD_HEIGHT - 300));
                locations.add(new Point(WORLD_WIDTH - 400, WORLD_HEIGHT - 300));
                break;
            case 1: // Maze
                locations.add(new Point(250, 250));
                locations.add(new Point(WORLD_WIDTH/2, 300));
                locations.add(new Point(WORLD_WIDTH - 250, 250));
                locations.add(new Point(400, WORLD_HEIGHT/2));
                locations.add(new Point(WORLD_WIDTH - 400, WORLD_HEIGHT/2));
                locations.add(new Point(250, WORLD_HEIGHT - 250));
                locations.add(new Point(WORLD_WIDTH/2, WORLD_HEIGHT - 300));
                locations.add(new Point(WORLD_WIDTH - 250, WORLD_HEIGHT - 250));
                break;
            case 2: // Fortress
                locations.add(new Point(WORLD_WIDTH/2, WORLD_HEIGHT/2 - 100));
                locations.add(new Point(WORLD_WIDTH/2, WORLD_HEIGHT/2 + 100));
                locations.add(new Point(WORLD_WIDTH/2 - 150, WORLD_HEIGHT/2));
                locations.add(new Point(WORLD_WIDTH/2 + 150, WORLD_HEIGHT/2));
                locations.add(new Point(300, 200));
                locations.add(new Point(WORLD_WIDTH - 300, 200));
                locations.add(new Point(300, WORLD_HEIGHT - 200));
                locations.add(new Point(WORLD_WIDTH - 300, WORLD_HEIGHT - 200));
                break;
        }
        return locations;
    }

    private void setupWindow() {
        setTitle("Rock Paper Scissors Wars - Enhanced Edition");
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

    public boolean checkCollision(double x, double y, int width, int height) {
        Rectangle testRect = new Rectangle((int)x, (int)y, width, height);
        for (Wall wall : walls) {
            Rectangle wallRect = new Rectangle(wall.getX(), wall.getY(), 50, 50);
            if (testRect.intersects(wallRect)) {
                return true;
            }
        }
        if (x < 50 || x + width > WORLD_WIDTH - 50 || y < 50 || y + height > WORLD_HEIGHT - 50) {
            return true;
        }
        return false;
    }

    public void addPaper(Paper paper) {
        papers.add(paper);
        soundManager.playShoot();
    }

    public void addExplosion(double x, double y) {
        explosions.add(new Explosion(x, y, spriteManager));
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
            case MAP_SELECT:
                handleMapSelection();
                break;
            case START_SCREEN:
                if (keys[KeyEvent.VK_SPACE]) {
                    initializeGame();
                    currentState = GameState.PLAYING;
                    soundManager.playGameStart();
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
                    currentState = GameState.MAP_SELECT;
                    selectedMap = 0;
                }
                break;
        }
    }

    private void handleMapSelection() {
        if (keys[KeyEvent.VK_LEFT] && selectedMap > 0) {
            selectedMap--;
            keys[KeyEvent.VK_LEFT] = false;
            soundManager.playMenuMove();
        }
        if (keys[KeyEvent.VK_RIGHT] && selectedMap < 2) {
            selectedMap++;
            keys[KeyEvent.VK_RIGHT] = false;
            soundManager.playMenuMove();
        }
        if (keys[KeyEvent.VK_ENTER] || keys[KeyEvent.VK_SPACE]) {
            currentState = GameState.START_SCREEN;
            soundManager.playMenuSelect();
        }
    }

    private void handleInput() {
        if (rocks.size() >= 2) {
            Rock rock1 = rocks.get(0);
            Rock rock2 = rocks.get(1);

            if (keys[KeyEvent.VK_W]) rock1.moveForward();
            if (keys[KeyEvent.VK_S]) rock1.moveBackward();
            if (keys[KeyEvent.VK_A]) rock1.rotateLeft();
            if (keys[KeyEvent.VK_D]) rock1.rotateRight();
            if (keys[KeyEvent.VK_SPACE]) rock1.shootPaper();

            if (keys[KeyEvent.VK_UP]) rock2.moveForward();
            if (keys[KeyEvent.VK_DOWN]) rock2.moveBackward();
            if (keys[KeyEvent.VK_LEFT]) rock2.rotateLeft();
            if (keys[KeyEvent.VK_RIGHT]) rock2.rotateRight();
            if (keys[KeyEvent.VK_ENTER]) rock2.shootPaper();
        }
    }

    private void updateGame() {
        for (Rock rock : rocks) {
            rock.update();
        }

        explosions.removeIf(explosion -> {
            explosion.update();
            return explosion.isFinished();
        });

        papers.removeIf(paper -> {
            paper.update();

            for (Wall wall : walls) {
                if (paper.intersects(wall)) {
                    addExplosion(paper.getX(), paper.getY());
                    if (!wall.isUnbreakable()) {
                        walls.remove(wall);
                        soundManager.playWallDestroy();
                    }
                    return true;
                }
            }

            for (Rock rock : rocks) {
                if (paper.intersects(rock) && paper.getOwner() != rock.getPlayerId()) {
                    addExplosion(rock.getX() + 20, rock.getY() + 20);
                    rock.takeDamage(paper.getDamage());
                    soundManager.playHit();
                    return true;
                }
            }

            return paper.isOutOfBounds(WORLD_WIDTH, WORLD_HEIGHT);
        });

        powerUps.removeIf(powerUp -> {
            for (Rock rock : rocks) {
                if (rock.intersects(powerUp)) {
                    rock.applyPowerUp(powerUp.getType());
                    playPowerUpSound();
                    return true;
                }
            }
            return false;
        });
    }

    private void checkGameOver() {
        if (rocks.size() >= 2) {
            Rock rock1 = rocks.get(0);
            Rock rock2 = rocks.get(1);

            if (rock1.getLives() <= 0) {
                winner = new Player(2);
                currentState = GameState.GAME_OVER;
                soundManager.playGameOver();
            } else if (rock2.getLives() <= 0) {
                winner = new Player(1);
                currentState = GameState.GAME_OVER;
                soundManager.playGameOver();
            }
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
            case MAP_SELECT:
                drawMapSelection(g);
                break;
            case START_SCREEN:
                drawStartScreen(g);
                break;
            case PLAYING:
                drawSplitScreenGame(g);
                break;
            case GAME_OVER:
                drawGameOverScreen(g);
                break;
        }
    }

    // ... [Previous drawing methods remain mostly the same but enhanced with sprites] ...

    private void drawSplitScreenGame(Graphics2D g) {
        if (rocks.size() >= 2) {
            Rock rock1 = rocks.get(0);
            Rock rock2 = rocks.get(1);

            g.setClip(0, 0, SPLIT_WIDTH, VIEWPORT_HEIGHT);
            drawViewport(g, rock1, 0, 0, VIEWPORT_WIDTH, VIEWPORT_HEIGHT);

            g.setClip(SPLIT_WIDTH, 0, SPLIT_WIDTH, VIEWPORT_HEIGHT);
            drawViewport(g, rock2, SPLIT_WIDTH, 0, VIEWPORT_WIDTH, VIEWPORT_HEIGHT);

            g.setClip(null);

            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(3));
            g.drawLine(SPLIT_WIDTH, 0, SPLIT_WIDTH, GAME_HEIGHT);
            g.setStroke(new BasicStroke(1));

            drawSplitScreenUI(g, this.rocks);
        }
    }

    // ... [Other drawing methods follow similar pattern with sprite enhancements] ...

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

    public int selectedMap() {
        return selectedMap;
    }
}

// Enhanced Sprite Manager Class
class SpriteManager {
    private Map<String, BufferedImage> sprites;

    public SpriteManager() {
        sprites = new HashMap<>();
    }

    public void loadSprites() {
        try {
            // Load tank sprites from OpenGameArt
            loadSpriteFromURL("tank1", "https://opengameart.org/sites/default/files/tank_brown.png");
            loadSpriteFromURL("tank2", "https://opengameart.org/sites/default/files/tank_dark.png");

            // Load power-up icons
            loadSpriteFromURL("health", "https://opengameart.org/sites/default/files/heart_icon.png");
            loadSpriteFromURL("speed", "https://opengameart.org/sites/default/files/lightning_icon.png");
            loadSpriteFromURL("damage", "https://opengameart.org/sites/default/files/sword_icon.png");
            loadSpriteFromURL("shield", "https://opengameart.org/sites/default/files/shield_icon.png");

            // Load explosion frames
            loadSpriteFromURL("explosion", "https://opengameart.org/sites/default/files/explosion_sprite.png");

            // Load wall textures
            loadSpriteFromURL("wall_stone", "https://opengameart.org/sites/default/files/stone_wall.png");
            loadSpriteFromURL("wall_wood", "https://opengameart.org/sites/default/files/wood_wall.png");

        } catch (Exception e) {
            System.err.println("Error loading sprites: " + e.getMessage());
            createFallbackSprites();
        }
    }

    private void loadSpriteFromURL(String name, String url) {
        try {
            BufferedImage image = ImageIO.read(new URL(url));
            sprites.put(name, image);
        } catch (IOException e) {
            System.err.println("Failed to load sprite: " + name + " from " + url);
            createFallbackSprite(name);
        }
    }

    private void createFallbackSprites() {
        // Create simple colored rectangles as fallback sprites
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

    private void createFallbackSprite(String name) {
        Color color = Color.GRAY;
        int size = 32;

        switch (name) {
            case "tank1": color = new Color(102, 51, 0); size = 40; break;
            case "tank2": color = new Color(64, 64, 64); size = 40; break;
            case "health": color = Color.RED; break;
            case "speed": color = Color.YELLOW; break;
            case "damage": color = Color.ORANGE; break;
            case "shield": color = Color.BLUE; break;
            case "explosion": color = Color.ORANGE; size = 64; break;
            case "wall_stone": color = Color.GRAY; size = 50; break;
            case "wall_wood": color = new Color(139, 69, 19); size = 50; break;
        }

        sprites.put(name, createColoredSprite(size, size, color));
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

// Enhanced Sound Manager Class
class EnhancedSoundManager {
    private Map<String, SimpleBeepClip> sounds;

    public EnhancedSoundManager() {
        sounds = new HashMap<>();
    }

    public void loadSounds() {
        try {
            // Load sounds from Zapsplat (these would need to be actual URLs or local files)
            loadSoundFromURL("shoot", "https://www.zapsplat.com/music/gun-shot-single-shot-medium-distance-001/");
            loadSoundFromURL("explosion", "https://www.zapsplat.com/music/explosion-medium-distant-001/");
            loadSoundFromURL("powerup", "https://www.zapsplat.com/music/game-sound-power-up-001/");
            loadSoundFromURL("hit", "https://www.zapsplat.com/music/impact-hit-medium-001/");
            loadSoundFromURL("wall_destroy", "https://www.zapsplat.com/music/destruction-debris-001/");
            loadSoundFromURL("menu_move", "https://www.zapsplat.com/music/ui-menu-move-001/");
            loadSoundFromURL("menu_select", "https://www.zapsplat.com/music/ui-menu-select-001/");
            loadSoundFromURL("game_start", "https://www.zapsplat.com/music/game-start-fanfare-001/");
            loadSoundFromURL("game_over", "https://www.zapsplat.com/music/game-over-sad-001/");
        } catch (Exception e) {
            System.err.println("Error loading sounds: " + e.getMessage());
            createFallbackSounds();
        }
    }

    private void loadSoundFromURL(String name, String url) {
        try {
            // Note: In a real implementation, you would load actual sound files
            // For now, we'll use the fallback system
            createFallbackSound(name);
        } catch (Exception e) {
            System.err.println("Failed to load sound: " + name);
            createFallbackSound(name);
        }
    }

    private void createFallbackSounds() {
        // Create simple beep sounds as fallbacks
        String[] soundNames = {"shoot", "explosion", "powerup", "hit", "wall_destroy",
                "menu_move", "menu_select", "game_start", "game_over"};
        for (String name : soundNames) {
            createFallbackSound(name);
        }
    }

    private void createFallbackSound(String name) {
        // Create a simple beep sound based on the sound type
        int frequency = 440;
        int duration = 200;

        switch (name) {
            case "shoot": frequency = 600; duration = 100; break;
            case "explosion": frequency = 150; duration = 500; break;
            case "powerup": frequency = 800; duration = 300; break;
            case "hit": frequency = 300; duration = 150; break;
            case "wall_destroy": frequency = 200; duration = 400; break;
            case "menu_move": frequency = 500; duration = 50; break;
            case "menu_select": frequency = 700; duration = 100; break;
            case "game_start": frequency = 880; duration = 1000; break;
            case "game_over": frequency = 220; duration = 1500; break;
        }

        sounds.put(name, new SimpleBeepClip(frequency, duration));
    }

    public void playShoot() { playSound("shoot"); }
    public void playExplosion() { playSound("explosion"); }
    public void playPowerUp() { playSound("powerup"); }
    public void playHit() { playSound("hit"); }
    public void playWallDestroy() { playSound("wall_destroy"); }
    public void playMenuMove() { playSound("menu_move"); }
    public void playMenuSelect() { playSound("menu_select"); }
    public void playGameStart() { playSound("game_start"); }
    public void playGameOver() { playSound("game_over"); }

    private void playSound(String name) {
        SimpleBeepClip clip = sounds.get(name);
        if (clip != null) {
            new Thread(() -> clip.play()).start();
        }
    }
}

// Simple Audio Clip Implementation
class SimpleBeepClip  {
    private int frequency;
    private int duration;

    public SimpleBeepClip(int frequency, int duration) {
        this.frequency = frequency;
        this.duration = duration;
    }

    public void play() {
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
            // Silently ignore audio errors
        }
    }

    public void stop() {}
    public void loop() {}
}

// Enhanced Rock Class (Tank) with Sprites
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

            Point[] spawnPoints = game.getSpawnPoints(game.selectedMap());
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

// Enhanced Paper Class with Sprites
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

// Enhanced Wall Class with Sprites
static class Wall {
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
        BufferedImage wallSprite = null;
        if (spriteManager != null) {
            wallSprite = spriteManager.getSprite(unbreakable ? "wall_stone" : "wall_wood");
        }

        if (wallSprite != null) {
            g.drawImage(wallSprite, x, y, width, height, null);
        } else {
            // Fallback to original drawing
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
        }

        g.setColor(Color.BLACK);
        g.drawRect(x, y, width, height);
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public boolean isUnbreakable() { return unbreakable; }
}

// Enhanced PowerUp Class with Sprites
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

// Enhanced Explosion Class with Sprites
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

// Game State Enum
enum GameState {
    MAP_SELECT, START_SCREEN, PLAYING, GAME_OVER
}

// PowerUp Type Enum
enum PowerUpType {
    PAPER_HEALTH, LIGHTNING_SPEED, SCISSORS_DAMAGE, ROCK_SHIELD
}

// Player Class
class Player {
    private int id;

    public Player(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }
}

private static void drawMapSelection(Graphics2D g) {
    g.setColor(new Color(139, 69, 19));
    g.fillRect(0, 0, TankWarsGame.GAME_WIDTH, TankWarsGame.GAME_HEIGHT);

    g.setColor(Color.WHITE);
    g.setFont(new Font("Times New Roman", Font.BOLD, 40));
    FontMetrics fm = g.getFontMetrics();
    String title = "SELECT MAP";
    int x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(title)) / 2;
    g.drawString(title, x, 100);

    String[] mapNames = {"Open Arena", "Maze", "Fortress"};
    String[] mapDescriptions = {
            "Simple arena with scattered cover",
            "Maze-like corridors and passages",
            "Two fortresses face each other"
    };

    int mapWidth = 300;
    int mapHeight = 200;
    int startX = (TankWarsGame.GAME_WIDTH - (mapWidth * 3 + 40)) / 2;
    int startY = 200;

    for (int i = 0; i < 3; i++) {
        int mapX = startX + i * (mapWidth + 20);

        if (i == selectedMap) {
            g.setColor(Color.YELLOW);
            g.setStroke(new BasicStroke(4));
        } else {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2));
        }
        g.drawRect(mapX, startY, mapWidth, mapHeight);
        g.setStroke(new BasicStroke(1));

        drawMapPreview(g, i, mapX + 10, startY + 10, mapWidth - 20, mapHeight - 20);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 18));
        fm = g.getFontMetrics();
        int nameX = mapX + (mapWidth - fm.stringWidth(mapNames[i])) / 2;
        g.drawString(mapNames[i], nameX, startY + mapHeight + 25);

        g.setFont(new Font("Arial", Font.PLAIN, 12));
        fm = g.getFontMetrics();
        int descX = mapX + (mapWidth - fm.stringWidth(mapDescriptions[i])) / 2;
        g.drawString(mapDescriptions[i], descX, startY + mapHeight + 45);
    }

    g.setFont(new Font("Arial", Font.BOLD, 20));
    fm = g.getFontMetrics();
    String instructions = "Use LEFT/RIGHT arrows to select, ENTER to confirm";
    x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(instructions)) / 2;
    g.drawString(instructions, x, TankWarsGame.GAME_HEIGHT - 100);
}

private static void drawMapPreview(Graphics2D g, int mapIndex, int x, int y, int width, int height) {
    g.setColor(new Color(160, 82, 45));
    g.fillRect(x, y, width, height);

    g.setColor(Color.DARK_GRAY);
    double scaleX = (double) width / TankWarsGame.WORLD_WIDTH;
    double scaleY = (double) height / TankWarsGame.WORLD_HEIGHT;

    List<Wall> previewWalls = new ArrayList<>();
    createBorderWalls(previewWalls);

    switch (mapIndex) {
        case 0: createOpenArenaLayoutPreview(previewWalls); break;
        case 1: createMazeLayoutPreview(previewWalls); break;
        case 2: createFortressLayoutPreview(previewWalls); break;
    }

    for (Wall wall : previewWalls) {
        int wallX = x + (int) (wall.getX() * scaleX);
        int wallY = y + (int) (wall.getY() * scaleY);
        int wallW = Math.max(1, (int) (50 * scaleX));
        int wallH = Math.max(1, (int) (50 * scaleY));

        if (wall.isUnbreakable()) {
            g.setColor(Color.DARK_GRAY);
        } else {
            g.setColor(new Color(139, 69, 19));
        }
        g.fillRect(wallX, wallY, wallW, wallH);
    }

    Point[] spawns = getSpawnPoints(mapIndex);
    g.setColor(Color.RED);
    for (Point spawn : spawns) {
        int spawnX = x + (int) (spawn.x * scaleX);
        int spawnY = y + (int) (spawn.y * scaleY);
        g.fillOval(spawnX - 3, spawnY - 3, 6, 6);
    }
}

private static Point[] getSpawnPoints(int mapIndex) {
    return null;
}

private static void createBorderWalls(List<Wall> wallList) {
    for (int x = 0; x < TankWarsGame.WORLD_WIDTH; x += 50) {
        wallList.add(new Wall(x, 0, 50, 50, true));
        wallList.add(new Wall(x, TankWarsGame.WORLD_HEIGHT - 50, 50, 50, true));
    }
    for (int y = 0; y < TankWarsGame.WORLD_HEIGHT; y += 50) {
        wallList.add(new Wall(0, y, 50, 50, true));
        wallList.add(new Wall(TankWarsGame.WORLD_WIDTH - 50, y, 50, 50, true));
    }
}

private static void createOpenArenaLayoutPreview(List<Wall> wallList) {
    wallList.add(new Wall(TankWarsGame.WORLD_WIDTH/2 - 50, TankWarsGame.WORLD_HEIGHT/2 - 50, 100, 100, true));
    for (int i = 0; i < 3; i++) {
        wallList.add(new Wall(300 + i * 300, TankWarsGame.WORLD_HEIGHT/2 - 25, 50, 50, false));
    }
}

private static void createMazeLayoutPreview(List<Wall> wallList) {
    for (int y = 200; y < TankWarsGame.WORLD_HEIGHT - 200; y += 200) {
        for (int x = 150; x < TankWarsGame.WORLD_WIDTH - 150; x += 150) {
            wallList.add(new Wall(x, y, 50, 50, false));
        }
    }
}

private static void createFortressLayoutPreview(List<Wall> wallList) {
    for (int x = 150; x < 400; x += 50) {
        wallList.add(new Wall(x, TankWarsGame.WORLD_HEIGHT/2 - 200, 50, 50, true));
    }
    for (int x = TankWarsGame.WORLD_WIDTH - 400; x < TankWarsGame.WORLD_WIDTH - 150; x += 50) {
        wallList.add(new Wall(x, TankWarsGame.WORLD_HEIGHT/2 - 200, 50, 50, true));
    }
}

private static void drawStartScreen(Graphics2D g) {
    g.setColor(new Color(139, 69, 19));
    g.fillRect(0, 0, TankWarsGame.GAME_WIDTH, TankWarsGame.GAME_HEIGHT);

    g.setColor(Color.WHITE);
    g.setFont(new Font("Times New Roman", Font.BOLD, 50));
    FontMetrics fm = g.getFontMetrics();
    String title = "ROCK PAPER SCISSORS WARS";
    int x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(title)) / 2;
    g.drawString(title, x, TankWarsGame.GAME_HEIGHT / 2 - 100);

    g.setFont(new Font("Times New Roman", Font.BOLD, 30));
    fm = g.getFontMetrics();
    String subtitle = "ENHANCED EDITION";
    x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(subtitle)) / 2;
    g.drawString(subtitle, x, TankWarsGame.GAME_HEIGHT / 2 - 60);

    String[] mapNames = {"Open Arena", "Maze", "Fortress"};
    g.setFont(new Font("Times New Roman", Font.BOLD, 25));
    fm = g.getFontMetrics();
    String mapText = "Map: " + mapNames[selectedMap];
    x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(mapText)) / 2;
    g.drawString(mapText, x, TankWarsGame.GAME_HEIGHT / 2 - 20);

    g.setFont(new Font("Times New Roman", Font.PLAIN, 30));
    fm = g.getFontMetrics();
    String instruction = "Press SPACE to Start";
    x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(instruction)) / 2;
    g.drawString(instruction, x, TankWarsGame.GAME_HEIGHT / 2 + 20);
}

private static void drawGameOverScreen(Graphics2D g) {
    g.setColor(new Color(139, 69, 19));
    g.fillRect(0, 0, TankWarsGame.GAME_WIDTH, TankWarsGame.GAME_HEIGHT);

    g.setColor(Color.WHITE);
    g.setFont(new Font("Times New Roman", Font.BOLD, 60));
    FontMetrics fm = g.getFontMetrics();
    String gameOver = "GAME OVER";
    int x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(gameOver)) / 2;
    g.drawString(gameOver, x, TankWarsGame.GAME_HEIGHT / 2 - 100);

    if (winner != null) {
        String winnerText = "Rock " + winner.getId() + " Wins!";
        g.setFont(new Font("Times New Roman", Font.BOLD, 40));
        fm = g.getFontMetrics();
        x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(winnerText)) / 2;
        g.drawString(winnerText, x, TankWarsGame.GAME_HEIGHT / 2 - 30);
    }

    g.setFont(new Font("Times New Roman", Font.PLAIN, 30));
    fm = g.getFontMetrics();
    String restart = "Press R to Restart or ESC for Map Select";
    x = (TankWarsGame.GAME_WIDTH - fm.stringWidth(restart)) / 2;
    g.drawString(restart, x, TankWarsGame.GAME_HEIGHT / 2 + 50);
}

private static void drawViewport(Graphics2D g, Rock focusRock, int viewX, int viewY, int viewWidth, int viewHeight) {
    AffineTransform originalTransform = g.getTransform();

    // Calculate camera position (center on the rock)
    double cameraX = focusRock.getX() + 20 - viewWidth / 2.0;
    double cameraY = focusRock.getY() + 20 - viewHeight / 2.0;

    // Clamp camera to world bounds
    cameraX = Math.max(0, Math.min(TankWarsGame.WORLD_WIDTH - viewWidth, cameraX));
    cameraY = Math.max(0, Math.min(TankWarsGame.WORLD_HEIGHT - viewHeight, cameraY));

    // Set up viewport transformation
    g.translate(viewX, viewY);
    g.translate(-cameraX, -cameraY);

    // Draw battlefield background
    g.setColor(new Color(160, 82, 45));
    g.fillRect((int)cameraX, (int)cameraY, viewWidth, viewHeight);

    // Add texture in visible area
    g.setColor(new Color(139, 69, 19));
    for (int i = 0; i < 200; i++) {
        int x = (int)cameraX + (i * 137) % viewWidth;
        int y = (int)cameraY + (i * 251) % viewHeight;
        if (x >= cameraX && x <= cameraX + viewWidth && y >= cameraY && y <= cameraY + viewHeight) {
            g.fillOval(x, y, 5 + (i % 10), 5 + ((i * 7) % 10));
        }
    }

    // Draw game objects that are visible in this viewport
    Rectangle viewportBounds = new Rectangle((int)cameraX - 50, (int)cameraY - 50,
            viewWidth + 100, viewHeight + 100);

    // Draw walls
    for (Wall wall : walls) {
        if (viewportBounds.intersects(new Rectangle(wall.getX(), wall.getY(), 50, 50))) {
            wall.draw(g);
        }
    }

    // Draw power-ups
    for (PowerUp powerUp : powerUps) {
        if (viewportBounds.contains(powerUp.getX(), powerUp.getY())) {
            powerUp.draw(g);
        }
    }

    // Draw all rocks (always visible for gameplay)
    for (Rock rock : rocks) {
        rock.draw(g);
    }

    // Draw paper bullets
    for (Paper paper : papers) {
        if (viewportBounds.contains((int)paper.getX(), (int)paper.getY())) {
            paper.draw(g);
        }
    }

    // Draw explosions
    for (Explosion explosion : explosions) {
        if (viewportBounds.contains((int)explosion.getX(), (int)explosion.getY())) {
            explosion.draw(g);
        }
    }

    // Draw enemy indicator
    drawEnemyIndicator(g, focusRock, cameraX, cameraY, viewWidth, viewHeight);

    g.setTransform(originalTransform);
}

private static void drawEnemyIndicator(Graphics2D g, Rock focusRock, double cameraX, double cameraY,
                                       int viewWidth, int viewHeight) {
    Rock enemyRock = null;
    for (Rock rock : rocks) {
        if (rock != focusRock) {
            enemyRock = rock;
            break;
        }
    }

    if (enemyRock != null) {
        double enemyX = enemyRock.getX() + 20;
        double enemyY = enemyRock.getY() + 20;
        double focusX = focusRock.getX() + 20;
        double focusY = focusRock.getY() + 20;

        if (enemyX < cameraX || enemyX > cameraX + viewWidth ||
                enemyY < cameraY || enemyY > cameraY + viewHeight) {

            double dx = enemyX - focusX;
            double dy = enemyY - focusY;
            double angle = Math.atan2(dy, dx);

            double centerX = focusX;
            double centerY = focusY;
            double indicatorDistance = Math.min(viewWidth, viewHeight) * 0.4;

            double indicatorX = centerX + Math.cos(angle) * indicatorDistance;
            double indicatorY = centerY + Math.sin(angle) * indicatorDistance;

            g.setColor(enemyRock.getColor());
            g.setStroke(new BasicStroke(3));

            double arrowLength = 20;
            double arrowX1 = indicatorX - Math.cos(angle) * arrowLength;
            double arrowY1 = indicatorY - Math.sin(angle) * arrowLength;

            g.drawLine((int)arrowX1, (int)arrowY1, (int)indicatorX, (int)indicatorY);

            double headAngle1 = angle + 2.8;
            double headAngle2 = angle - 2.8;
            double headLength = 8;

            g.drawLine((int)indicatorX, (int)indicatorY,
                    (int)(indicatorX - Math.cos(headAngle1) * headLength),
                    (int)(indicatorY - Math.sin(headAngle1) * headLength));

            g.drawLine((int)indicatorX, (int)indicatorY,
                    (int)(indicatorX - Math.cos(headAngle2) * headLength),
                    (int)(indicatorY - Math.sin(headAngle2) * headLength));

            g.setStroke(new BasicStroke(1));

            double distance = Math.sqrt(dx * dx + dy * dy);
            g.setFont(new Font("Arial", Font.BOLD, 12));
            g.drawString(String.format("%.0f", distance),
                    (int)indicatorX + 10, (int)indicatorY - 10);
        }
    }
}

private static void drawSplitScreenUI(Graphics2D g, List<Rock> rocks) {
    if (rocks.size() >= 2) {
        Rock rock1 = rocks.get(0);
        Rock rock2 = rocks.get(1);

        drawPlayerUI(g, rock1, 10, 10, "Rock 1 (WASD + Space)");
        drawPlayerUI(g, rock2, TankWarsGame.SPLIT_WIDTH + 10, 10, "Rock 2 (Arrows + Enter)");
    }
}
private static void drawPlayerUI(Graphics2D g, Rock rock, int x, int y, String label) {
    g.setColor(Color.RED);
    g.fillRect(x, y, 200, 20);
    g.setColor(Color.GREEN);
    int healthWidth = (int) (200 * (rock.getHealth() / 100.0));
    g.fillRect(x, y, healthWidth, 20);
    g.setColor(Color.WHITE);
    g.drawRect(x, y, 200, 20);

    g.setFont(new Font("Arial", Font.BOLD, 12));
    g.drawString(label, x, y + 35);
    g.drawString("Lives: " + rock.getLives() + " Health: " + (int)rock.getHealth(), x, y + 50);

    if (rock.hasRockShield()) {
        g.setColor(new Color(139, 69, 19));
        g.drawString("🛡 ROCK SHIELD", x, y + 65);
    }
    if (rock.getSpeedMultiplier() > 1.0) {
        g.setColor(Color.YELLOW);
        g.drawString("⚡ LIGHTNING SPEED", x, y + 80);
    }
    if (rock.getDamageMultiplier() > 1.0) {
        g.setColor(Color.RED);
        g.drawString("✂ SCISSORS DAMAGE", x, y + 95);
    }

    g.setColor(Color.WHITE);
    g.drawString(String.format("Pos: (%.0f, %.0f)", rock.getX(), rock.getY()), x, y + 110);
}

void main() {
}

private static int selectedMap;
private static Wall[] walls;
private static PowerUp[] powerUps;
private static Rock[] rocks;
private static Paper[] papers;
private static Explosion[] explosions;
private static Player winner;
