package fr.abdelnaim.skriptide;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class CompletionEngine {

    private static final List<SyntaxDefinition> STANDARD = List.of(
            syntax("section", "command /name:", "command /${1:name}:\n\ttrigger:\n\t\t${2:send \"Hello\" to player}", "root", "Déclare une commande"),
            syntax("event", "on join:", "on join:\n\t${1:send \"Bienvenue\" to player}", "root", "Événement de connexion"),
            syntax("event", "on quit:", "on quit:\n\t${1:send \"%player% est parti\"}", "root", "Événement de déconnexion"),
            syntax("section", "options:", "options:\n\t${1:prefix}: ${2:&6[Serveur]}", "root", "Options du script"),
            syntax("effect", "send", "send \"${1:message}\" to ${2:player}", "body", "Envoie un message"),
            syntax("effect", "set", "set ${1:{variable}} to ${2:value}", "body", "Affecte une valeur"),
            syntax("effect", "add", "add ${1:1} to ${2:{variable}}", "body", "Ajoute une valeur"),
            syntax("effect", "remove", "remove ${1:1} from ${2:{variable}}", "body", "Retire une valeur"),
            syntax("effect", "teleport", "teleport ${1:player} to ${2:location}", "body", "Téléporte une entité"),
            syntax("effect", "wait", "wait ${1:1 second}", "body", "Attend une durée"),
            syntax("condition", "if", "if ${1:condition}:\n\t${2:}", "body", "Ajoute une condition"),
            syntax("section", "loop", "loop ${1:players}:\n\t${2:}", "body", "Boucle sur des valeurs"),
            syntax("expression", "player", "player", "expression", "Joueur courant"),
            syntax("expression", "event-player", "event-player", "expression", "Joueur de l’événement"),
            syntax("expression", "arg-player", "arg-player", "expression", "Argument joueur"),
            syntax("type", "text", "text", "type", "Type texte"),
            syntax("type", "number", "number", "type", "Type nombre"),
            syntax("type", "player", "player", "type", "Type joueur")
    );

    private final ProjectIndex projectIndex;
    private volatile List<AddonCatalog> addons = List.of();

    public CompletionEngine(ProjectIndex projectIndex) {
        this.projectIndex = projectIndex;
    }

    public void setAddons(List<AddonCatalog> catalogs) {
        addons = catalogs.stream().filter(AddonCatalog::enabled).toList();
    }

    public List<CompletionItem> complete(String text, int caretPosition) {
        String prefix = prefixAt(text, caretPosition);
        String context = contextAt(text, caretPosition);
        List<CompletionItem> result = new ArrayList<>();

        for (SyntaxDefinition syntax : STANDARD) {
            addSyntax(result, syntax, "Skript", prefix, context);
        }
        for (AddonCatalog addon : addons) {
            for (SyntaxDefinition syntax : addon.syntaxes()) {
                addSyntax(result, syntax, addon.name(), prefix, context);
            }
        }
        for (ProjectSymbol symbol : projectIndex.symbols()) {
            int score = matchScore(symbol.name(), prefix) + 25;
            if (score > 0) {
                result.add(new CompletionItem(
                        symbol.name(),
                        symbol.insertText(),
                        symbol.kind(),
                        symbol.description(),
                        "Projet",
                        score
                ));
            }
        }

        return result.stream()
                .sorted(Comparator.comparingInt(CompletionItem::score).reversed()
                        .thenComparing(CompletionItem::label, String.CASE_INSENSITIVE_ORDER))
                .distinct()
                .limit(30)
                .toList();
    }

    public static int prefixStart(String text, int caretPosition) {
        int start = Math.max(0, Math.min(caretPosition, text.length()));
        while (start > 0) {
            char character = text.charAt(start - 1);
            if (Character.isLetterOrDigit(character)
                    || "_-/{@".indexOf(character) >= 0) {
                start--;
            } else {
                break;
            }
        }
        return start;
    }

    static String contextAt(String text, int caretPosition) {
        int lineStart = text.lastIndexOf('\n', Math.max(0, caretPosition - 1)) + 1;
        String currentLine = text.substring(lineStart, Math.min(caretPosition, text.length()));
        String trimmed = currentLine.trim();
        if (trimmed.startsWith("function ") || trimmed.startsWith("command ")) {
            return "root";
        }
        if (trimmed.contains(": ") || trimmed.startsWith("if ")) {
            return "expression";
        }

        String before = text.substring(0, Math.min(caretPosition, text.length()));
        String[] lines = before.split("\\R", -1);
        for (int index = lines.length - 1; index >= 0; index--) {
            String line = lines[index].trim().toLowerCase(Locale.ROOT);
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("options:")) {
                return "option";
            }
            if (line.endsWith(":")) {
                return "body";
            }
        }
        return "root";
    }

    private void addSyntax(
            List<CompletionItem> result,
            SyntaxDefinition syntax,
            String origin,
            String prefix,
            String context
    ) {
        if (!supportsContext(syntax.contexts(), context)) {
            return;
        }
        int score = matchScore(syntax.pattern(), prefix);
        if (score <= 0) {
            return;
        }
        result.add(new CompletionItem(
                syntax.pattern(),
                syntax.insertText(),
                syntax.kind(),
                syntax.description(),
                origin,
                score
        ));
    }

    private boolean supportsContext(List<String> contexts, String context) {
        return contexts.contains("any")
                || contexts.contains(context)
                || (context.equals("body") && contexts.contains("expression"));
    }

    private int matchScore(String candidate, String prefix) {
        if (prefix.isBlank()) {
            return 20;
        }
        String normalizedCandidate = candidate.toLowerCase(Locale.ROOT);
        String normalizedPrefix = prefix.toLowerCase(Locale.ROOT);
        if (normalizedCandidate.startsWith(normalizedPrefix)) {
            return 100 - Math.min(30, candidate.length() - prefix.length());
        }
        if (normalizedCandidate.contains(normalizedPrefix)) {
            return 55;
        }
        return 0;
    }

    private String prefixAt(String text, int caretPosition) {
        int start = prefixStart(text, caretPosition);
        return text.substring(start, Math.min(caretPosition, text.length()));
    }

    private static SyntaxDefinition syntax(
            String kind,
            String pattern,
            String insertText,
            String context,
            String description
    ) {
        return new SyntaxDefinition(
                kind,
                pattern,
                insertText,
                List.of(context),
                description,
                ""
        );
    }
}
