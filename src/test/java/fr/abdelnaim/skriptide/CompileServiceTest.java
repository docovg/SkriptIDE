package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CompileServiceTest {

    private CompileServiceTest() {
    }

    public static void run() {
        Path project = createProject();
        try {
            Files.writeString(project.resolve("a.sk"), "on join:\n    send \"A\"\n");
            Files.writeString(project.resolve("b.sk"), "on quit:\n    send \"B\"\n");
            CompileService service = new CompileService(project);

            CompileResult concatenated = service.compile(new CompileProfile(
                    "Concat",
                    CompileMethod.CONCATENATE,
                    "build",
                    "all.sk",
                    List.of(),
                    List.of(),
                    List.of("b.sk", "a.sk")
            ));
            if (!concatenated.success()) {
                throw new AssertionError("CONCATENATE a échoué : " + concatenated.diagnostics());
            }
            String output = Files.readString(project.resolve("build/all.sk"));
            if (output.indexOf("b.sk") > output.indexOf("a.sk")) {
                throw new AssertionError("Ordre configurable non respecté.");
            }

            CompileResult perFile = service.compile(new CompileProfile(
                    "Files",
                    CompileMethod.PER_FILE,
                    "dist",
                    "",
                    List.of("a.sk"),
                    List.of(),
                    List.of()
            ));
            if (!perFile.success() || !Files.exists(project.resolve("dist/a.sk"))) {
                throw new AssertionError("PER_FILE a échoué.");
            }

            Files.writeString(project.resolve("invalid.sk"), "send \"non fermé\n");
            CompileResult invalid = service.compile(new CompileProfile(
                    "Invalid",
                    CompileMethod.CONCATENATE,
                    "bad",
                    "bad.sk",
                    List.of("invalid.sk"),
                    List.of(),
                    List.of()
            ));
            if (invalid.success()) {
                throw new AssertionError("Une erreur structurelle aurait dû bloquer l’export.");
            }
        } catch (IOException exception) {
            throw new AssertionError("Test compilation impossible.", exception);
        } finally {
            delete(project);
        }
    }

    private static Path createProject() {
        try {
            return Files.createTempDirectory("skript-compile-test");
        } catch (IOException exception) {
            throw new AssertionError(exception);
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
}
