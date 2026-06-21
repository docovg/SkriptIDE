package fr.abdelnaim.skriptide;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import javax.swing.border.TitledBorder;
import java.awt.Color;
import java.awt.BorderLayout;

public final class ThemeManagerTest {

    private ThemeManagerTest() {
    }

    public static void run() {
        SyntaxPalette darkPalette = SyntaxPalette.defaults(EditorTheme.DARK);
        ThemeManager.apply(EditorTheme.DARK, darkPalette, null);

        Color buttonBackground = UIManager.getColor("Button.background");
        Color buttonForeground = UIManager.getColor("Button.foreground");
        assertReadable(buttonBackground, buttonForeground);

        Color fieldBackground = UIManager.getColor("TextField.background");
        Color fieldForeground = UIManager.getColor("TextField.foreground");
        assertReadable(fieldBackground, fieldForeground);

        verifyComponentHierarchy(darkPalette);
    }

    private static void verifyComponentHierarchy(SyntaxPalette palette) {
        JPanel root = new JPanel(new BorderLayout());
        JTabbedPane tabs = new JTabbedPane();
        JPanel editorPanel = new JPanel(new BorderLayout());
        editorPanel.add(new JScrollPane(new JTextArea()), BorderLayout.CENTER);
        tabs.addTab("main.sk", editorPanel);

        JPanel compilation = new JPanel(new BorderLayout());
        compilation.setBorder(BorderFactory.createTitledBorder("Compilation"));
        compilation.add(new JScrollPane(new JTextArea()), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tabs, compilation);
        root.add(split);

        ThemeManager.apply(EditorTheme.DARK, palette, root);

        Color expectedPanel = UiTheme.of(EditorTheme.DARK).panel();
        assertEquals(expectedPanel, root.getBackground());
        assertEquals(expectedPanel, tabs.getBackground());
        assertEquals(expectedPanel, editorPanel.getBackground());
        assertEquals(expectedPanel, split.getBackground());

        if (!(compilation.getBorder() instanceof TitledBorder titledBorder)) {
            throw new AssertionError("Bordure titrée attendue.");
        }
        assertReadable(compilation.getBackground(), titledBorder.getTitleColor());
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Attendu : " + expected + ", obtenu : " + actual);
        }
    }

    private static void assertReadable(Color background, Color foreground) {
        double contrast = contrastRatio(background, foreground);
        if (contrast < 4.5) {
            throw new AssertionError(
                    "Contraste insuffisant : " + contrast
                            + " entre " + background + " et " + foreground
            );
        }
    }

    private static double contrastRatio(Color first, Color second) {
        double firstLuminance = luminance(first);
        double secondLuminance = luminance(second);
        double lighter = Math.max(firstLuminance, secondLuminance);
        double darker = Math.min(firstLuminance, secondLuminance);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double luminance(Color color) {
        return 0.2126 * channel(color.getRed())
                + 0.7152 * channel(color.getGreen())
                + 0.0722 * channel(color.getBlue());
    }

    private static double channel(int value) {
        double normalized = value / 255.0;
        return normalized <= 0.04045
                ? normalized / 12.92
                : Math.pow((normalized + 0.055) / 1.055, 2.4);
    }
}
