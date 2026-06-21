package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class AddonCatalogService {

    private static final List<String> VALID_KINDS = List.of(
            "event", "effect", "condition", "expression", "section", "type"
    );

    private final Path addonsDirectory;

    public AddonCatalogService(Path projectDirectory) {
        addonsDirectory = projectDirectory.toAbsolutePath().normalize()
                .resolve(".skriptide/addons");
    }

    public AddonCatalog importCatalog(Path source) throws IOException {
        AddonCatalog parsed = parse(source, true);
        Files.createDirectories(addonsDirectory);
        String safeName = parsed.name().replaceAll("[^A-Za-z0-9._-]+", "-");
        Path destination = addonsDirectory.resolve(safeName + ".json");
        if (!source.toAbsolutePath().normalize().equals(destination.toAbsolutePath().normalize())) {
            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
        }
        return parse(destination, true);
    }

    public List<AddonCatalog> load(ProjectSettings settings) {
        if (!Files.isDirectory(addonsDirectory)) {
            return List.of();
        }
        List<AddonCatalog> catalogs = new ArrayList<>();
        try (Stream<Path> files = Files.list(addonsDirectory)) {
            files.filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .forEach(path -> {
                        try {
                            AddonCatalog catalog = parse(path, false);
                            catalogs.add(catalog.withEnabled(
                                    settings.enabledAddons().contains(catalog.name())
                            ));
                        } catch (IOException | IllegalArgumentException ignored) {
                            // Un catalogue invalide sera signalé lors de son import.
                        }
                    });
        } catch (IOException ignored) {
            return List.of();
        }
        return List.copyOf(catalogs);
    }

    public void delete(AddonCatalog catalog) throws IOException {
        Files.deleteIfExists(catalog.source());
    }

    @SuppressWarnings("unchecked")
    AddonCatalog parse(Path file, boolean enabled) throws IOException {
        Object parsed = SimpleJson.parse(Files.readString(file, StandardCharsets.UTF_8));
        if (!(parsed instanceof Map<?, ?> rawRoot)) {
            throw new IllegalArgumentException("La racine du catalogue doit être un objet.");
        }
        Map<String, Object> root = (Map<String, Object>) rawRoot;
        int schemaVersion = ((Number) root.getOrDefault("schemaVersion", 0L)).intValue();
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("schemaVersion doit valoir 1.");
        }
        String name = requiredString(root, "name");
        String version = requiredString(root, "version");
        Object syntaxValue = root.get("syntaxes");
        if (!(syntaxValue instanceof List<?> syntaxList)) {
            throw new IllegalArgumentException("syntaxes doit être une liste.");
        }
        List<SyntaxDefinition> syntaxes = new ArrayList<>();
        for (Object entry : syntaxList) {
            if (!(entry instanceof Map<?, ?> rawSyntax)) {
                throw new IllegalArgumentException("Chaque syntaxe doit être un objet.");
            }
            Map<String, Object> syntax = (Map<String, Object>) rawSyntax;
            String kind = requiredString(syntax, "kind").toLowerCase();
            if (!VALID_KINDS.contains(kind)) {
                throw new IllegalArgumentException("Type de syntaxe inconnu : " + kind);
            }
            List<String> contexts = stringList(syntax.get("contexts"));
            syntaxes.add(new SyntaxDefinition(
                    kind,
                    requiredString(syntax, "pattern"),
                    requiredString(syntax, "insertText"),
                    contexts.isEmpty() ? List.of("any") : contexts,
                    optionalString(syntax, "description"),
                    optionalString(syntax, "returnType")
            ));
        }
        return new AddonCatalog(schemaVersion, name, version, syntaxes, file, enabled);
    }

    private static String requiredString(Map<String, Object> map, String key) {
        String value = optionalString(map, key);
        if (value.isBlank()) {
            throw new IllegalArgumentException("Champ obligatoire absent : " + key);
        }
        return value;
    }

    private static String optionalString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof String text ? text : "";
    }

    private static List<String> stringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        return list.stream().filter(String.class::isInstance).map(String.class::cast).toList();
    }
}
