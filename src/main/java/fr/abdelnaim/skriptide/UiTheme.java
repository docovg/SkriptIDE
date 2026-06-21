package fr.abdelnaim.skriptide;

import java.awt.Color;

/**
 * Centralise la palette de l'interface (hors coloration syntaxique) afin de
 * donner un rendu moderne et cohérent à l'ensemble des écrans. Les valeurs
 * s'inspirent des éditeurs récents (VS Code, IntelliJ) : fonds profonds en
 * mode sombre, accent bleu vif et bordures discrètes.
 */
public final class UiTheme {

    private final boolean dark;

    private UiTheme(boolean dark) {
        this.dark = dark;
    }

    public static UiTheme of(EditorTheme theme) {
        return new UiTheme(theme == EditorTheme.DARK);
    }

    public boolean isDark() {
        return dark;
    }

    /** Fond principal des panneaux (barres, explorateur, console). */
    public Color panel() {
        return dark ? color("#1F2229") : color("#F4F5F7");
    }

    /** Fond légèrement contrasté pour les barres secondaires. */
    public Color panelAlt() {
        return dark ? color("#23262E") : color("#ECEEF1");
    }

    /** Fond des zones de saisie et listes. */
    public Color field() {
        return dark ? color("#2A2E37") : Color.WHITE;
    }

    /** Texte principal. */
    public Color foreground() {
        return dark ? color("#E4E6EB") : color("#1F2328");
    }

    /** Texte secondaire (sous-titres, indices). */
    public Color mutedForeground() {
        return dark ? color("#9AA0AB") : color("#6B7280");
    }

    /** Couleur d'accent (sélection active, boutons primaires, indicateurs). */
    public Color accent() {
        return color("#3B82F6");
    }

    /** Variante survol de l'accent. */
    public Color accentHover() {
        return color("#2F6FE0");
    }

    /** Texte posé sur l'accent. */
    public Color accentForeground() {
        return Color.WHITE;
    }

    /** Sélection douce (listes, menus). */
    public Color selection() {
        return dark ? color("#2F3A52") : color("#DCE8FB");
    }

    /** Bordures discrètes. */
    public Color border() {
        return dark ? color("#33373F") : color("#DADDE2");
    }

    /** Fond des boutons secondaires. */
    public Color buttonBackground() {
        return dark ? color("#2E333D") : Color.WHITE;
    }

    public Color buttonHover() {
        return dark ? color("#3A404B") : color("#EDEFF2");
    }

    /** Survol léger (onglet, élément de liste non sélectionné). */
    public Color hover() {
        return dark ? color("#2A2E37") : color("#E6E9ED");
    }

    public static Color color(String hex) {
        return Color.decode(hex);
    }

    public static Color withAlpha(Color base, int alpha) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha);
    }
}
