package fr.abdelnaim.skriptide;

import java.util.List;

public record SyntaxDefinition(
        String kind,
        String pattern,
        String insertText,
        List<String> contexts,
        String description,
        String returnType
) {
    public SyntaxDefinition {
        contexts = List.copyOf(contexts);
        returnType = returnType == null ? "" : returnType;
    }
}
