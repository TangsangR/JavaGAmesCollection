package baghchal.game;

public enum Difficulty {
    EASY("Easy", 2),
    MEDIUM("Medium", 3),
    HARD("Hard", 5);

    public final String label;
    public final int depth;

    Difficulty(String label, int depth) {
        this.label = label;
        this.depth = depth;
    }
}
