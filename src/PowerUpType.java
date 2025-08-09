public enum PowerUpType {

    ROCK_SHIELD,

    LIGHTNING_SPEED,

    SCISSORS_DAMAGE,

    PAPER_HEALTH;

    public String getDisplayName() {
        switch (this) {
            case ROCK_SHIELD:
                return "Rock Shield";
            case LIGHTNING_SPEED:
                return "Lightning Speed";
            case SCISSORS_DAMAGE:
                return "Scissors Damage";
            case PAPER_HEALTH:
                return "Paper Health";
            default:
                return this.name();
        }
    }

    public String getDescription() {
        switch (this) {
            case ROCK_SHIELD:
                return "Reduces damage taken by 70% for 15 seconds";
            case LIGHTNING_SPEED:
                return "Increases movement speed by 80% for 10 seconds";
            case SCISSORS_DAMAGE:
                return "Doubles bullet damage for 10 seconds";
            case PAPER_HEALTH:
                return "Instantly restores 50 health points";
            default:
                return "Unknown power-up";
        }
    }

    public int getDurationFrames() {
        switch (this) {
            case ROCK_SHIELD:
                return 900; // 15 seconds
            case LIGHTNING_SPEED:
                return 600; // 10 seconds
            case SCISSORS_DAMAGE:
                return 600; // 10 seconds
            case PAPER_HEALTH:
                return 0;   // Instant
            default:
                return 0;
        }
    }

    public java.awt.Color getPrimaryColor() {
        switch (this) {
            case ROCK_SHIELD:
                return new java.awt.Color(139, 69, 19); // Brown
            case LIGHTNING_SPEED:
                return java.awt.Color.YELLOW;
            case SCISSORS_DAMAGE:
                return java.awt.Color.RED;
            case PAPER_HEALTH:
                return java.awt.Color.GREEN;
            default:
                return java.awt.Color.MAGENTA;
        }
    }
}
