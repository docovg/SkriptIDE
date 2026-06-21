package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ProjectService {

    private static final String STARTER_SCRIPT = """
            # Premier fichier du projet
            on join:
                send "Bienvenue %player% !"
            """;

    public Path create(Path parentDirectory, String projectName) throws IOException {
        String normalizedName = normalizeName(projectName);
        Path projectDirectory = parentDirectory
                .toAbsolutePath()
                .normalize()
                .resolve(normalizedName);

        if (Files.exists(projectDirectory)) {
            throw new IOException("Un fichier ou dossier porte déjà ce nom.");
        }

        Files.createDirectories(projectDirectory);
        Files.writeString(
                projectDirectory.resolve("main.sk"),
                STARTER_SCRIPT,
                StandardCharsets.UTF_8
        );
        return projectDirectory;
    }

    static String normalizeName(String projectName) {
        String normalized = projectName == null ? "" : projectName.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Le nom du projet est obligatoire.");
        }
        if (normalized.equals(".")
                || normalized.equals("..")
                || normalized.contains("/")
                || normalized.contains("\\")
                || normalized.contains(":")) {
            throw new IllegalArgumentException("Le nom du projet contient un caractère interdit.");
        }
        return normalized;
    }
}
