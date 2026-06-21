package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ProjectIndex {

    private static final Pattern VARIABLE = Pattern.compile("\\{(_?[^{}%]+)}");
    private static final Pattern OPTION = Pattern.compile("(?m)^\\s*([A-Za-z][\\w-]*)\\s*:");
    private static final Pattern FUNCTION = Pattern.compile(
            "(?im)^\\s*function\\s+([A-Za-z_][\\w-]*)\\s*\\(([^)]*)\\)"
    );
    private static final Pattern COMMAND = Pattern.compile(
            "(?im)^\\s*command\\s+(/[^:\\s]+)([^:]*)\\s*:"
    );

    private final Path projectDirectory;
    private final Map<Path, String> openDocuments = new ConcurrentHashMap<>();
    private volatile List<ProjectSymbol> symbols = List.of();

    public ProjectIndex(Path projectDirectory) {
        this.projectDirectory = projectDirectory.toAbsolutePath().normalize();
    }

    public void refresh() {
        Map<String, ProjectSymbol> indexed = new LinkedHashMap<>();
        try (Stream<Path> paths = Files.walk(projectDirectory)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".sk"))
                    .filter(path -> !path.startsWith(projectDirectory.resolve(".skriptide")))
                    .forEach(path -> indexFile(path, indexed));
        } catch (IOException ignored) {
            symbols = List.copyOf(indexed.values());
            return;
        }
        symbols = List.copyOf(indexed.values());
    }

    public List<ProjectSymbol> symbols() {
        return symbols;
    }

    public void updateDocument(Path file, String text) {
        if (file != null) {
            openDocuments.put(file.toAbsolutePath().normalize(), text);
        }
    }

    private void indexFile(Path file, Map<String, ProjectSymbol> indexed) {
        try {
            Path normalized = file.toAbsolutePath().normalize();
            String text = openDocuments.containsKey(normalized)
                    ? openDocuments.get(normalized)
                    : Files.readString(file, StandardCharsets.UTF_8);
            Matcher variableMatcher = VARIABLE.matcher(text);
            while (variableMatcher.find()) {
                String raw = variableMatcher.group(1);
                String label = "{" + raw + "}";
                indexed.putIfAbsent(
                        "variable:" + label,
                        new ProjectSymbol(label, "variable", label, "Variable du projet")
                );
            }

            Matcher functionMatcher = FUNCTION.matcher(text);
            while (functionMatcher.find()) {
                String name = functionMatcher.group(1);
                String arguments = functionMatcher.group(2).trim();
                indexed.putIfAbsent(
                        "function:" + name,
                        new ProjectSymbol(
                                name,
                                "function",
                                name + "(" + snippetArguments(arguments) + ")",
                                "Fonction définie dans " + projectDirectory.relativize(file)
                        )
                );
            }

            Matcher commandMatcher = COMMAND.matcher(text);
            while (commandMatcher.find()) {
                String command = commandMatcher.group(1);
                indexed.putIfAbsent(
                        "command:" + command,
                        new ProjectSymbol(
                                command,
                                "command",
                                command,
                                "Commande définie dans " + projectDirectory.relativize(file)
                        )
                );
            }

            indexOptions(text, indexed, file);
        } catch (IOException ignored) {
            // Un fichier illisible sera signalé par la validation de compilation.
        }
    }

    private void indexOptions(
            String text,
            Map<String, ProjectSymbol> indexed,
            Path file
    ) {
        boolean inOptions = false;
        for (String line : text.split("\\R")) {
            if (line.trim().equalsIgnoreCase("options:")) {
                inOptions = true;
                continue;
            }
            if (inOptions && !line.isBlank() && !Character.isWhitespace(line.charAt(0))) {
                inOptions = false;
            }
            if (!inOptions) {
                continue;
            }
            Matcher matcher = OPTION.matcher(line);
            if (matcher.find()) {
                String option = "{@" + matcher.group(1) + "}";
                indexed.putIfAbsent(
                        "option:" + option,
                        new ProjectSymbol(
                                option,
                                "option",
                                option,
                                "Option définie dans " + projectDirectory.relativize(file)
                        )
                );
            }
        }
    }

    private String snippetArguments(String arguments) {
        if (arguments.isBlank()) {
            return "";
        }
        List<String> snippets = new ArrayList<>();
        int index = 1;
        for (String argument : arguments.split(",")) {
            String name = argument.trim().split(":")[0].trim();
            snippets.add("${" + index++ + ":" + name + "}");
        }
        return String.join(", ", snippets);
    }
}
