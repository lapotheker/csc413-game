public enum GameState {
    START_SCREEN("Main Menu", "Press SPACE to continue"),
    MAP_SELECT("Map Selection", "Choose your battlefield"),
    PLAYING("Battle in Progress", "Fight to the death!"),
    GAME_OVER("Game Over", "Press R to restart");

    private final String displayName;
    private final String description;

    GameState(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isPlayable() {
        return this == PLAYING;
    }

    public boolean isMenu() {
        return this == START_SCREEN || this == MAP_SELECT || this == GAME_OVER;
    }
}