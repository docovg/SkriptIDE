package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ProjectServiceTest {

    private ProjectServiceTest() {
    }

    public static void run() {
        Path temporaryDirectory;
        try {
            temporaryDirectory = Files.createTempDirectory("skript-ide-project-test");
        } catch (IOException exception) {
            throw new AssertionError("Impossible de créer le dossier temporaire.", exception);
        }

        try {
            ProjectService service = new ProjectService();
            Path project = service.create(temporaryDirectory, "Mon Projet");
            assertTrue(Files.isDirectory(project));
            assertTrue(Files.isRegularFile(project.resolve("main.sk")));
            assertTrue(Files.readString(project.resolve("main.sk")).contains("on join:"));

            assertInvalidName(service, temporaryDirectory, "");
            assertInvalidName(service, temporaryDirectory, "../autre");
        } catch (IOException exception) {
            throw new AssertionError("Création du projet impossible.", exception);
        } finally {
            deleteRecursively(temporaryDirectory);
        }
    }

    private static void assertInvalidName(
            ProjectService service,
            Path parent,
            String name
    ) {
        try {
            service.create(parent, name);
            throw new AssertionError("Le nom aurait dû être refusé : " + name);
        } catch (IllegalArgumentException expected) {
            // Comportement attendu.
        } catch (IOException exception) {
            throw new AssertionError("Mauvais type d'erreur pour : " + name, exception);
        }
    }

    private static void deleteRecursively(Path root) {
        try (var paths = Files.walk(root)) {
            paths.sorted((left, right) -> right.compareTo(left))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException exception) {
                            throw new IllegalStateException(exception);
                        }
                    });
        } catch (IOException exception) {
            throw new AssertionError("Nettoyage du test impossible.", exception);
        }
    }

    private static void assertTrue(boolean value) {
        if (!value) {
            throw new AssertionError("La condition attendue est fausse.");
        }
    }
}
