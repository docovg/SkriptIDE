package fr.abdelnaim.skriptide;

import java.awt.Color;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public final class EditorPreferencesTest {

    private EditorPreferencesTest() {
    }

    public static void run() {
        Preferences node = Preferences.userRoot().node(
                "/fr/abdelnaim/skriptide-test-" + System.nanoTime()
        );

        try {
            EditorPreferences preferences = new EditorPreferences(node);
            assertEquals(EditorTheme.LIGHT, preferences.loadTheme());

            preferences.saveTheme(EditorTheme.DARK);
            assertEquals(EditorTheme.DARK, preferences.loadTheme());

            SyntaxPalette light = SyntaxPalette.defaults(EditorTheme.LIGHT);
            Color customKeyword = new Color(12, 34, 56);
            Color customBackground = new Color(210, 220, 230);
            light.setColor(SyntaxTokenType.KEYWORD, customKeyword);
            light.setBackground(customBackground);
            preferences.savePalette(EditorTheme.LIGHT, light);

            SyntaxPalette loaded = preferences.loadPalette(EditorTheme.LIGHT);
            assertEquals(customKeyword, loaded.color(SyntaxTokenType.KEYWORD));
            assertEquals(customBackground, loaded.background());

            preferences.resetPalette(EditorTheme.LIGHT);
            SyntaxPalette reset = preferences.loadPalette(EditorTheme.LIGHT);
            assertEquals(
                    SyntaxPalette.defaults(EditorTheme.LIGHT).color(SyntaxTokenType.KEYWORD),
                    reset.color(SyntaxTokenType.KEYWORD)
            );
        } finally {
            try {
                node.removeNode();
            } catch (BackingStoreException exception) {
                throw new AssertionError("Nettoyage des préférences impossible.", exception);
            }
        }
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(
                    "Attendu : " + expected + ", obtenu : " + actual
            );
        }
    }
}
