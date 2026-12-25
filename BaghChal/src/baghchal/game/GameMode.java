package baghchal.game;

public enum GameMode {
    PVE_GOAT("Play as Goats", "vs AI Tigers"),
    PVE_TIGER("Play as Tigers", "vs AI Goats"),
    PVP("Pass & Play", "2 Players Local");

    public final String title;
    public final String subtitle;

    GameMode(String title, String subtitle) {
        this.title = title;
        this.subtitle = subtitle;
    }
}
