package fr.abdelnaim.skriptide;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;
import java.util.prefs.Preferences;

public final class EditorPreferences {

    private static final String THEME_KEY = "activeTheme";
    private static final String BACKGROUND_KEY = "background";
    private static final String SELECTION_KEY = "selection";
    private static final String CARET_KEY = "caret";

    private final Preferences preferences;

    public EditorPreferences() {
        this(Preferences.userNodeForPackage(EditorPreferences.class));
    }

    EditorPreferences(Preferences preferences) {
        this.preferences = preferences;
    }

    public EditorTheme loadTheme() {
        String value = preferences.get(THEME_KEY, EditorTheme.LIGHT.name());
        try {
            return EditorTheme.valueOf(value);
        } catch (IllegalArgumentException exception) {
            return EditorTheme.LIGHT;
        }
    }

    public void saveTheme(EditorTheme theme) {
        preferences.put(THEME_KEY, theme.name());
    }

    public SyntaxPalette loadPalette(EditorTheme theme) {
        SyntaxPalette defaults = SyntaxPalette.defaults(theme);
        Map<SyntaxTokenType, Color> colors = new EnumMap<>(SyntaxTokenType.class);
        String prefix = theme.name().toLowerCase() + ".";

        for (SyntaxTokenType type : SyntaxTokenType.values()) {
            colors.put(
                    type,
                    loadColor(prefix + "syntax." + type.name(), defaults.color(type))
            );
        }

        return new SyntaxPalette(
                colors,
                loadColor(prefix + BACKGROUND_KEY, defaults.background()),
                loadColor(prefix + SELECTION_KEY, defaults.selection()),
                loadColor(prefix + CARET_KEY, defaults.caret())
        );
    }

    public void savePalette(EditorTheme theme, SyntaxPalette palette) {
        String prefix = theme.name().toLowerCase() + ".";
        for (SyntaxTokenType type : SyntaxTokenType.values()) {
            preferences.putInt(prefix + "syntax." + type.name(), palette.color(type).getRGB());
        }
        preferences.putInt(prefix + BACKGROUND_KEY, palette.background().getRGB());
        preferences.putInt(prefix + SELECTION_KEY, palette.selection().getRGB());
        preferences.putInt(prefix + CARET_KEY, palette.caret().getRGB());
    }

    public void resetPalette(EditorTheme theme) {
        savePalette(theme, SyntaxPalette.defaults(theme));
    }

    private Color loadColor(String key, Color fallback) {
        return new Color(preferences.getInt(key, fallback.getRGB()), true);
    }
}
