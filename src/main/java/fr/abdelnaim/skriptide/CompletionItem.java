package fr.abdelnaim.skriptide;

public record CompletionItem(
        String label,
        String insertText,
        String kind,
        String description,
        String origin,
        int score
) {
}
