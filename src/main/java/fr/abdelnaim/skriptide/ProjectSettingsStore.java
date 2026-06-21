package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ProjectSettingsStore {

    private final Path projectDirectory;
    private final Path settingsDirectory;
    private final Path settingsFile;

    public ProjectSettingsStore(Path projectDirectory) {
        this.projectDirectory = projectDirectory.toAbsolutePath().normalize();
        this.settingsDirectory = this.projectDirectory.resolve(".skriptide");
        this.settingsFile = settingsDirectory.resolve("project.json");
    }

    public ProjectSettings load() {
        if (!Files.isRegularFile(settingsFile)) {
            return ProjectSettings.defaults();
        }
        try {
            Object parsed = SimpleJson.parse(Files.readString(settingsFile, StandardCharsets.UTF_8));
            Map<String, Object> root = object(parsed, "racine");
            List<String> enabledAddons = strings(root.get("enabledAddons"));
            List<CompileProfile> profiles = new ArrayList<>();
            for (Object value : array(root.get("compileProfiles"))) {
                Map<String, Object> profile = object(value, "profil");
                profiles.add(new CompileProfile(
                        string(profile.get("name"), "Défaut"),
                        parseMethod(string(profile.get("method"), "CONCATENATE")),
                        string(profile.get("outputDirectory"), "build"),
                        string(profile.get("outputFile"), "compiled.sk"),
                        strings(profile.get("includedFiles")),
                        strings(profile.get("excludedFiles")),
                        strings(profile.get("fileOrder"))
                ));
            }
            if (profiles.isEmpty()) {
                profiles.add(CompileProfile.defaults());
            }
            return new ProjectSettings(
                    enabledAddons,
                    profiles,
                    string(root.get("activeCompileProfile"), profiles.get(0).name())
            );
        } catch (IOException | IllegalArgumentException exception) {
            return ProjectSettings.defaults();
        }
    }

    public void save(ProjectSettings settings) throws IOException {
        Files.createDirectories(settingsDirectory);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schemaVersion", 1);
        root.put("enabledAddons", settings.enabledAddons());
        List<Object> profiles = new ArrayList<>();
        for (CompileProfile profile : settings.compileProfiles()) {
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("name", profile.name());
            json.put("method", profile.method().name());
            json.put("outputDirectory", profile.outputDirectory());
            json.put("outputFile", profile.outputFile());
            json.put("includedFiles", profile.includedFiles());
            json.put("excludedFiles", profile.excludedFiles());
            json.put("fileOrder", profile.fileOrder());
            profiles.add(json);
        }
        root.put("compileProfiles", profiles);
        root.put("activeCompileProfile", settings.activeCompileProfile());
        Files.writeString(settingsFile, SimpleJson.stringify(root), StandardCharsets.UTF_8);
    }

    public Path settingsDirectory() {
        return settingsDirectory;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> object(Object value, String name) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Objet JSON attendu pour " + name);
        }
        return (Map<String, Object>) map;
    }

    private static List<?> array(Object value) {
        return value instanceof List<?> list ? list : List.of();
    }

    private static List<String> strings(Object value) {
        List<String> result = new ArrayList<>();
        for (Object item : array(value)) {
            if (item instanceof String text) {
                result.add(text);
            }
        }
        return result;
    }

    private static String string(Object value, String fallback) {
        return value instanceof String text ? text : fallback;
    }

    private static CompileMethod parseMethod(String value) {
        try {
            return CompileMethod.valueOf(value);
        } catch (IllegalArgumentException exception) {
            return CompileMethod.CONCATENATE;
        }
    }
}
