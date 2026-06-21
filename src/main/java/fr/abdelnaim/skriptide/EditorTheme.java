package fr.abdelnaim.skriptide;

public enum EditorTheme {
    LIGHT("Clair"),
    DARK("Sombre");

    private final String displayName;

    EditorTheme(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
