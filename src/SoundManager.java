

import java.util.HashMap;
import java.util.Map;

public class SoundManager {
    private Map<String, SimpleBeepClip> sounds;

    public SoundManager() {
        sounds = new HashMap<>();
    }

    public void loadSounds() {
        try {
            createFallbackSounds();
        } catch (Exception e) {
            System.err.println("Error loading sounds: " + e.getMessage());
            createFallbackSounds();
        }
    }

    private void createFallbackSounds() {
        String[] soundNames = {"shoot", "explosion", "powerup", "hit", "wall_destroy",
                "menu_move", "menu_select", "game_start", "game_over"};
        for (String name : soundNames) {
            createFallbackSound(name);
        }
    }

    private void createFallbackSound(String name) {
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
