
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class TankWarsGame extends JFrame implements KeyListener, Runnable {
    private JPanel gamePanel;
    public static final int GAME_WIDTH = 1200;
    public static final int GAME_HEIGHT = 800;
    private static final int SPLIT_WIDTH = GAME_WIDTH / 2;
    private static final int VIEWPORT_WIDTH = SPLIT_WIDTH;
    private static final int VIEWPORT_HEIGHT = GAME_HEIGHT;

    // World dimensions
    public static final int WORLD_WIDTH = 1600;
    public static final int WORLD_HEIGHT = 1200;

    private GameState currentState = GameState.START_SCREEN;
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
    private SoundManager soundManager;
    private SpriteManager spriteManager;

    public TankWarsGame() {
        setupWindow();
        spriteManager = new SpriteManager();
        soundManager = new SoundManager();
        spriteManager.loadSprites();
        soundManager.loadSounds();
    }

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
                return new Point[]{new Point(200, WORLD_HEIGHT / 2), new Point(WORLD_WIDTH - 250, WORLD_HEIGHT / 2)};
            default:
                return new Point[]{new Point(150, 150), new Point(WORLD_WIDTH - 200, WORLD_HEIGHT - 200)};
        }
    }

    private void createMapLayout(int mapIndex) {
        createBorderWalls();
        switch (mapIndex) {
            case 0:
                createOpenArenaLayout();
                break;
            case 1:
                createMazeLayout();
                break;
            case 2:
                createFortressLayout();
                break;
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
        walls.add(new Wall(WORLD_WIDTH / 2 - 50, WORLD_HEIGHT / 2 - 50, 100, 100, true));
        createCornerStructure(200, 200);
        createCornerStructure(WORLD_WIDTH - 300, 200);
        createCornerStructure(200, WORLD_HEIGHT - 300);
        createCornerStructure(WORLD_WIDTH - 300, WORLD_HEIGHT - 300);
        for (int i = 0; i < 3; i++) {
            walls.add(new Wall(300 + i * 300, WORLD_HEIGHT / 2 - 25, 50, 50, false));
            walls.add(new Wall(WORLD_WIDTH / 2 - 25, 250 + i * 200, 50, 50, false));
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
                if ((x / 100) % 3 != 1) {
                    walls.add(new Wall(x, y, 50, 50, false));
                }
            }
        }
        for (int x = 300; x < WORLD_WIDTH - 300; x += 300) {
            for (int y = 150; y < WORLD_HEIGHT - 150; y += 100) {
                if ((y / 100) % 3 != 1) {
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
        createFortress(150, WORLD_HEIGHT / 2 - 200, true);
        createFortress(WORLD_WIDTH - 400, WORLD_HEIGHT / 2 - 200, false);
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
                locations.add(new Point(WORLD_WIDTH / 2, 200));
                locations.add(new Point(WORLD_WIDTH / 2, WORLD_HEIGHT - 200));
                locations.add(new Point(350, WORLD_HEIGHT / 2));
                locations.add(new Point(WORLD_WIDTH - 350, WORLD_HEIGHT / 2));
                locations.add(new Point(400, 300));
                locations.add(new Point(WORLD_WIDTH - 400, 300));
                locations.add(new Point(400, WORLD_HEIGHT - 300));
                locations.add(new Point(WORLD_WIDTH - 400, WORLD_HEIGHT - 300));
                break;
            case 1: // Maze
                locations.add(new Point(250, 250));
                locations.add(new Point(WORLD_WIDTH / 2, 300));
                locations.add(new Point(WORLD_WIDTH - 250, 250));
                locations.add(new Point(400, WORLD_HEIGHT / 2));
                locations.add(new Point(WORLD_WIDTH - 400, WORLD_HEIGHT / 2));
                locations.add(new Point(250, WORLD_HEIGHT - 250));
                locations.add(new Point(WORLD_WIDTH / 2, WORLD_HEIGHT - 300));
                locations.add(new Point(WORLD_WIDTH - 250, WORLD_HEIGHT - 250));
                break;
            case 2: // Fortress
                locations.add(new Point(WORLD_WIDTH / 2, WORLD_HEIGHT / 2 - 100));
                locations.add(new Point(WORLD_WIDTH / 2, WORLD_HEIGHT / 2 + 100));
                locations.add(new Point(WORLD_WIDTH / 2 - 150, WORLD_HEIGHT / 2));
                locations.add(new Point(WORLD_WIDTH / 2 + 150, WORLD_HEIGHT / 2));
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
        Rectangle testRect = new Rectangle((int) x, (int) y, width, height);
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
                if (keys[KeyEvent.VK_SPACE] || keys[KeyEvent.VK_ENTER]) {
                    currentState = GameState.MAP_SELECT; // Go to map select instead of playing
                    soundManager.playMenuSelect();
                    keys[KeyEvent.VK_SPACE] = false; // Prevent immediate triggering
                    keys[KeyEvent.VK_ENTER] = false;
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
            initializeGame(); // Initialize the game here
            currentState = GameState.PLAYING; // Go directly to playing
            soundManager.playGameStart();
            keys[KeyEvent.VK_ENTER] = false; // Prevent immediate triggering
            keys[KeyEvent.VK_SPACE] = false;
        }
        if (keys[KeyEvent.VK_ESCAPE]) {
            currentState = GameState.START_SCREEN; // Allow going back to start screen
            keys[KeyEvent.VK_ESCAPE] = false;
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
                if (keys[KeyEvent.VK_R]) {
                    restartGame();
                } else if (keys[KeyEvent.VK_ESCAPE]) {
                    currentState = GameState.START_SCREEN;
                    selectedMap = 0;
                    keys[KeyEvent.VK_ESCAPE] = false;
                } else if (keys[KeyEvent.VK_M]) {
                    currentState = GameState.MAP_SELECT;
                    keys[KeyEvent.VK_M] = false;
                }
                break;
        }
    }

    private void drawMapSelection(Graphics2D g) {
        g.setColor(new Color(139, 69, 19));
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Times New Roman", Font.BOLD, 40));
        FontMetrics fm = g.getFontMetrics();
        String title = "SELECT MAP";
        int x = (GAME_WIDTH - fm.stringWidth(title)) / 2;
        g.drawString(title, x, 100);

        String[] mapNames = {"Open Arena", "Maze", "Fortress"};
        String[] mapDescriptions = {
                "Simple arena with scattered cover",
                "Maze-like corridors and passages",
                "Two fortresses face each other"
        };

        int mapWidth = 300;
        int mapHeight = 200;
        int startX = (GAME_WIDTH - (mapWidth * 3 + 40)) / 2;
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
        String instructions = "LEFT/RIGHT: Select map | ENTER/SPACE: Start Game | ESC: Back";
        x = (GAME_WIDTH - fm.stringWidth(instructions)) / 2;
        g.drawString(instructions, x, GAME_HEIGHT - 100);
    }

    private void drawMapPreview(Graphics2D g, int mapIndex, int x, int y, int width, int height) {
        g.setColor(new Color(160, 82, 45));
        g.fillRect(x, y, width, height);

        g.setColor(Color.DARK_GRAY);
        double scaleX = (double) width / WORLD_WIDTH;
        double scaleY = (double) height / WORLD_HEIGHT;

        List<Wall> previewWalls = new ArrayList<>();
        createBorderWallsPreview(previewWalls);

        switch (mapIndex) {
            case 0:
                createOpenArenaLayoutPreview(previewWalls);
                break;
            case 1:
                createMazeLayoutPreview(previewWalls);
                break;
            case 2:
                createFortressLayoutPreview(previewWalls);
                break;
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

    private void createBorderWallsPreview(List<Wall> wallList) {
        for (int x = 0; x < WORLD_WIDTH; x += 50) {
            wallList.add(new Wall(x, 0, 50, 50, true));
            wallList.add(new Wall(x, WORLD_HEIGHT - 50, 50, 50, true));
        }
        for (int y = 0; y < WORLD_HEIGHT; y += 50) {
            wallList.add(new Wall(0, y, 50, 50, true));
            wallList.add(new Wall(WORLD_WIDTH - 50, y, 50, 50, true));
        }
    }

    private void createOpenArenaLayoutPreview(List<Wall> wallList) {
        wallList.add(new Wall(WORLD_WIDTH / 2 - 50, WORLD_HEIGHT / 2 - 50, 100, 100, true));
        for (int i = 0; i < 3; i++) {
            wallList.add(new Wall(300 + i * 300, WORLD_HEIGHT / 2 - 25, 50, 50, false));
        }
    }

    private void createMazeLayoutPreview(List<Wall> wallList) {
        for (int y = 200; y < WORLD_HEIGHT - 200; y += 200) {
            for (int x = 150; x < WORLD_WIDTH - 150; x += 150) {
                wallList.add(new Wall(x, y, 50, 50, false));
            }
        }
    }

    private void createFortressLayoutPreview(List<Wall> wallList) {
        for (int x = 150; x < 400; x += 50) {
            wallList.add(new Wall(x, WORLD_HEIGHT / 2 - 200, 50, 50, true));
        }
        for (int x = WORLD_WIDTH - 400; x < WORLD_WIDTH - 150; x += 50) {
            wallList.add(new Wall(x, WORLD_HEIGHT / 2 - 200, 50, 50, true));
        }
    }

    private void drawStartScreen(Graphics2D g) {
        g.setColor(new Color(139, 69, 19));
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Times New Roman", Font.BOLD, 50));
        FontMetrics fm = g.getFontMetrics();
        String title = "ROCK PAPER SCISSORS WARS";
        int x = (GAME_WIDTH - fm.stringWidth(title)) / 2;
        g.drawString(title, x, GAME_HEIGHT / 2 - 100);

        g.setFont(new Font("Times New Roman", Font.BOLD, 30));
        fm = g.getFontMetrics();
        String subtitle = "ENHANCED EDITION";
        x = (GAME_WIDTH - fm.stringWidth(subtitle)) / 2;
        g.drawString(subtitle, x, GAME_HEIGHT / 2 - 60);

        g.setFont(new Font("Times New Roman", Font.PLAIN, 30));
        fm = g.getFontMetrics();
        String instruction = "Press SPACE or ENTER to Continue";
        x = (GAME_WIDTH - fm.stringWidth(instruction)) / 2;
        g.drawString(instruction, x, GAME_HEIGHT / 2 + 20);

        g.setFont(new Font("Arial", Font.PLAIN, 18));
        fm = g.getFontMetrics();
        String[] instructions = {
                "Player 1: WASD to move, SPACE to shoot",
                "Player 2: Arrow keys to move, ENTER to shoot",
                "Collect power-ups to gain advantages!",
                "Last tank standing wins!"
        };

        int startY = GAME_HEIGHT / 2 + 80;
        for (int i = 0; i < instructions.length; i++) {
            x = (GAME_WIDTH - fm.stringWidth(instructions[i])) / 2;
            g.drawString(instructions[i], x, startY + (i * 25));
        }
    }

    private void drawGameOverScreen(Graphics2D g) {
        g.setColor(new Color(139, 69, 19));
        g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Times New Roman", Font.BOLD, 60));
        FontMetrics fm = g.getFontMetrics();
        String gameOver = "GAME OVER";
        int x = (GAME_WIDTH - fm.stringWidth(gameOver)) / 2;
        g.drawString(gameOver, x, GAME_HEIGHT / 2 - 100);

        if (winner != null) {
            String winnerText = "Player " + winner.getId() + " Wins!";
            g.setFont(new Font("Times New Roman", Font.BOLD, 40));
            fm = g.getFontMetrics();
            x = (GAME_WIDTH - fm.stringWidth(winnerText)) / 2;
            g.drawString(winnerText, x, GAME_HEIGHT / 2 - 30);
        }


        g.setFont(new Font("Times New Roman", Font.PLAIN, 25));
        fm = g.getFontMetrics();
        String instructions = "R: Restart | M: Map Select | ESC: Main Menu";
        x = (GAME_WIDTH - fm.stringWidth(instructions)) / 2;
        g.drawString(instructions, x, GAME_HEIGHT / 2 + 50);
    }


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

    private void drawViewport(Graphics2D g, Rock focusRock, int viewX, int viewY, int viewWidth, int viewHeight) {
        AffineTransform originalTransform = g.getTransform();

        // Calculate camera position (center on the rock)
        double cameraX = focusRock.getX() + 20 - viewWidth / 2.0;
        double cameraY = focusRock.getY() + 20 - viewHeight / 2.0;

        // Clamp camera to world bounds
        cameraX = Math.max(0, Math.min(WORLD_WIDTH - viewWidth, cameraX));
        cameraY = Math.max(0, Math.min(WORLD_HEIGHT - viewHeight, cameraY));

        // Set up viewport transformation
        g.translate(viewX, viewY);
        g.translate(-cameraX, -cameraY);

        // Draw battlefield background
        g.setColor(new Color(160, 82, 45));
        g.fillRect((int) cameraX, (int) cameraY, viewWidth, viewHeight);

        // Add texture in visible area
        g.setColor(new Color(139, 69, 19));
        for (int i = 0; i < 200; i++) {
            int x = (int) cameraX + (i * 137) % viewWidth;
            int y = (int) cameraY + (i * 251) % viewHeight;
            if (x >= cameraX && x <= cameraX + viewWidth && y >= cameraY && y <= cameraY + viewHeight) {
                g.fillOval(x, y, 5 + (i % 10), 5 + ((i * 7) % 10));
            }
        }

        // Draw game objects that are visible in this viewport
        Rectangle viewportBounds = new Rectangle((int) cameraX - 50, (int) cameraY - 50,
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
            if (viewportBounds.contains((int) paper.getX(), (int) paper.getY())) {
                paper.draw(g);
            }
        }

        // Draw explosions
        for (Explosion explosion : explosions) {
            if (viewportBounds.contains((int) explosion.getX(), (int) explosion.getY())) {
                explosion.draw(g);
            }
        }

        // Draw enemy indicator
        drawEnemyIndicator(g, focusRock, cameraX, cameraY, viewWidth, viewHeight);

        g.setTransform(originalTransform);
    }

    private void drawEnemyIndicator(Graphics2D g, Rock focusRock, double cameraX, double cameraY,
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

                g.drawLine((int) arrowX1, (int) arrowY1, (int) indicatorX, (int) indicatorY);

                double headAngle1 = angle + 2.8;
                double headAngle2 = angle - 2.8;
                double headLength = 8;

                g.drawLine((int) indicatorX, (int) indicatorY,
                        (int) (indicatorX - Math.cos(headAngle1) * headLength),
                        (int) (indicatorY - Math.sin(headAngle1) * headLength));

                g.drawLine((int) indicatorX, (int) indicatorY,
                        (int) (indicatorX - Math.cos(headAngle2) * headLength),
                        (int) (indicatorY - Math.sin(headAngle2) * headLength));

                g.setStroke(new BasicStroke(1));

                double distance = Math.sqrt(dx * dx + dy * dy);
                g.setFont(new Font("Arial", Font.BOLD, 12));
                g.drawString(String.format("%.0f", distance),
                        (int) indicatorX + 10, (int) indicatorY - 10);
            }
        }
    }

    private void drawSplitScreenUI(Graphics2D g, List<Rock> rocks) {
        if (rocks.size() >= 2) {
            Rock rock1 = rocks.get(0);
            Rock rock2 = rocks.get(1);

            drawPlayerUI(g, rock1, 10, 10, "Rock 1 (WASD + Space)");
            drawPlayerUI(g, rock2, SPLIT_WIDTH + 10, 10, "Rock 2 (Arrows + Enter)");
        }
    }

    private void drawPlayerUI(Graphics2D g, Rock rock, int x, int y, String label) {
        g.setColor(Color.RED);
        g.fillRect(x, y, 200, 20);
        g.setColor(Color.GREEN);
        int healthWidth = (int) (200 * (rock.getHealth() / 100.0));
        g.fillRect(x, y, healthWidth, 20);
        g.setColor(Color.WHITE);
        g.drawRect(x, y, 200, 20);

        g.setFont(new Font("Arial", Font.BOLD, 12));
        g.drawString(label, x, y + 35);
        g.drawString("Lives: " + rock.getLives() + " Health: " + (int) rock.getHealth(), x, y + 50);

        if (rock.hasRockShield()) {
            g.setColor(new Color(139, 69, 19));
            g.drawString("ROCK SHIELD", x, y + 65);
        }
        if (rock.getSpeedMultiplier() > 1.0) {
            g.setColor(Color.YELLOW);
            g.drawString("LIGHTNING SPEED", x, y + 80);
        }
        if (rock.getDamageMultiplier() > 1.0) {
            g.setColor(Color.RED);
            g.drawString("SCISSORS DAMAGE", x, y + 95);
        }

        g.setColor(Color.WHITE);
        g.drawString(String.format("Pos: (%.0f, %.0f)", rock.getX(), rock.getY()), x, y + 110);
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
    public void keyTyped(KeyEvent e) {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TankWarsGame game = new TankWarsGame();
            game.setVisible(true);
            game.startGame();
        });
    }
}

