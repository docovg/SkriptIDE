package fr.abdelnaim.skriptide;

import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

public final class SyntaxPalette {

    private final EnumMap<SyntaxTokenType, Color> colors;
    private Color background;
    private Color selection;
    private Color caret;

    public SyntaxPalette(
            Map<SyntaxTokenType, Color> colors,
            Color background,
            Color selection,
            Color caret
    ) {
        this.colors = new EnumMap<>(SyntaxTokenType.class);
        this.colors.putAll(colors);
        this.background = background;
        this.selection = selection;
        this.caret = caret;
    }

    public static SyntaxPalette defaults(EditorTheme theme) {
        EnumMap<SyntaxTokenType, Color> colors = new EnumMap<>(SyntaxTokenType.class);

        if (theme == EditorTheme.DARK) {
            colors.put(SyntaxTokenType.NORMAL, color("#D4D4D4"));
            colors.put(SyntaxTokenType.COMMENT, color("#6A9955"));
            colors.put(SyntaxTokenType.STRING, color("#CE9178"));
            colors.put(SyntaxTokenType.STRING_FORMAT, color("#D7BA7D"));
            colors.put(SyntaxTokenType.VARIABLE, color("#9CDCFE"));
            colors.put(SyntaxTokenType.LOCAL_VARIABLE, color("#4FC1FF"));
            colors.put(SyntaxTokenType.OPTION, color("#C586C0"));
            colors.put(SyntaxTokenType.INTERPOLATION, color("#DCDCAA"));
            colors.put(SyntaxTokenType.NUMBER, color("#B5CEA8"));
            colors.put(SyntaxTokenType.CONSTANT, color("#569CD6"));
            colors.put(SyntaxTokenType.SECTION, color("#C586C0"));
            colors.put(SyntaxTokenType.KEYWORD, color("#569CD6"));
            colors.put(SyntaxTokenType.EFFECT, color("#F44747"));
            colors.put(SyntaxTokenType.VALUE, color("#4EC9B0"));
            colors.put(SyntaxTokenType.TYPE, color("#4EC9B0"));
            colors.put(SyntaxTokenType.FUNCTION, color("#DCDCAA"));
            return new SyntaxPalette(
                    colors,
                    color("#1B1E24"),
                    color("#2F4A73"),
                    color("#FFFFFF")
            );
        }

        colors.put(SyntaxTokenType.NORMAL, color("#202124"));
        colors.put(SyntaxTokenType.COMMENT, color("#5F7F3A"));
        colors.put(SyntaxTokenType.STRING, color("#A31515"));
        colors.put(SyntaxTokenType.STRING_FORMAT, color("#795E26"));
        colors.put(SyntaxTokenType.VARIABLE, color("#0066B8"));
        colors.put(SyntaxTokenType.LOCAL_VARIABLE, color("#0070C1"));
        colors.put(SyntaxTokenType.OPTION, color("#8A2BE2"));
        colors.put(SyntaxTokenType.INTERPOLATION, color("#795E26"));
        colors.put(SyntaxTokenType.NUMBER, color("#098658"));
        colors.put(SyntaxTokenType.CONSTANT, color("#0000FF"));
        colors.put(SyntaxTokenType.SECTION, color("#AF00DB"));
        colors.put(SyntaxTokenType.KEYWORD, color("#0000FF"));
        colors.put(SyntaxTokenType.EFFECT, color("#D00000"));
        colors.put(SyntaxTokenType.VALUE, color("#267F99"));
        colors.put(SyntaxTokenType.TYPE, color("#267F99"));
        colors.put(SyntaxTokenType.FUNCTION, color("#795E26"));
        return new SyntaxPalette(
                colors,
                Color.WHITE,
                color("#ADD6FF"),
                Color.BLACK
        );
    }

    public SyntaxPalette copy() {
        return new SyntaxPalette(colors, background, selection, caret);
    }

    public Color color(SyntaxTokenType type) {
        return colors.get(type);
    }

    public void setColor(SyntaxTokenType type, Color color) {
        colors.put(type, color);
    }

    public Color background() {
        return background;
    }

    public void setBackground(Color background) {
        this.background = background;
    }

    public Color selection() {
        return selection;
    }

    public void setSelection(Color selection) {
        this.selection = selection;
    }

    public Color caret() {
        return caret;
    }

    public void setCaret(Color caret) {
        this.caret = caret;
    }

    public static Color color(String hex) {
        return Color.decode(hex);
    }
}
