package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ProjectFileOperationsTest {

    private ProjectFileOperationsTest() {
    }

    public static void run() {
        Path project = createTemporaryDirectory("skript-file-operations");
        Path external = createTemporaryDirectory("skript-file-external");
        try {
            ProjectFileOperations operations = new ProjectFileOperations(project);
            Path scripts = operations.createDirectory(project, "scripts");
            Path main = operations.createFile(scripts, "main.sk");
            Files.writeString(main, "on join:\n");

            Path renamed = operations.rename(main, "join.sk");
            assertTrue(Files.exists(renamed));

            Path duplicate = operations.duplicate(renamed);
            assertTrue(Files.exists(duplicate));
            assertTrue(!duplicate.equals(renamed));

            Path destination = operations.createDirectory(project, "moved");
            Path moved = operations.moveInto(renamed, destination);
            assertTrue(Files.exists(moved));
            assertTrue(!Files.exists(renamed));

            Path externalFile = Files.writeString(external.resolve("addon.sk"), "on quit:\n");
            Path imported = operations.copyInto(externalFile, scripts, false);
            assertTrue(Files.exists(imported));

            operations.delete(destination);
            assertTrue(!Files.exists(destination));

            assertRejected(() -> operations.createFile(project.getParent(), "outside.sk"));
            assertRejected(() -> operations.delete(project));
        } catch (IOException exception) {
            throw new AssertionError("Test des opérations de fichiers impossible.", exception);
        } finally {
            delete(project);
            delete(external);
        }
    }

    private static Path createTemporaryDirectory(String prefix) {
        try {
            return Files.createTempDirectory(prefix);
        } catch (IOException exception) {
            throw new AssertionError(exception);
        }
    }

    private static void assertRejected(ThrowingRunnable action) {
        try {
            action.run();
            throw new AssertionError("L’opération aurait dû être refusée.");
        } catch (IllegalArgumentException | IOException expected) {
            // Comportement attendu.
        }
    }

    private static void delete(Path root) {
        try (var paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException exception) {
                    throw new IllegalStateException(exception);
                }
            });
        } catch (IOException exception) {
            throw new AssertionError(exception);
        }
    }

    private static void assertTrue(boolean condition) {
        if (!condition) {
            throw new AssertionError("Condition attendue non satisfaite.");
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws IOException;
    }
}
