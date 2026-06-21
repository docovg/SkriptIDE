package fr.abdelnaim.skriptide;

public enum SyntaxTokenType {
    NORMAL("Texte normal"),
    COMMENT("Commentaires"),
    STRING("Chaînes"),
    STRING_FORMAT("Formatage de texte"),
    VARIABLE("Variables globales"),
    LOCAL_VARIABLE("Variables locales"),
    OPTION("Options"),
    INTERPOLATION("Interpolations"),
    NUMBER("Nombres"),
    CONSTANT("Constantes"),
    SECTION("Sections et événements"),
    KEYWORD("Mots-clés"),
    EFFECT("Effets importants"),
    VALUE("Valeurs event/loop/arg"),
    TYPE("Types"),
    FUNCTION("Fonctions");

    private final String displayName;

    SyntaxTokenType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
