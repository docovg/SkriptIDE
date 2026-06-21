package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CompletionEngineTest {

    private CompletionEngineTest() {
    }

    public static void run() {
        Path project = temporaryProject();
        try {
            Files.writeString(project.resolve("symbols.sk"), """
                    options:
                        prefix: &6[Test]
                    function hello(target: player):
                        send "Hi" to {_target}
                    command /demo:
                        trigger:
                            set {counter} to 1
                    """);

            ProjectIndex index = new ProjectIndex(project);
            index.refresh();
            CompletionEngine engine = new CompletionEngine(index);
            engine.setAddons(List.of(new AddonCatalog(
                    1,
                    "SkBee",
                    "1.0",
                    List.of(new SyntaxDefinition(
                            "effect",
                            "draw particle",
                            "draw particle ${1:flame} at ${2:player}",
                            List.of("body"),
                            "Dessine une particule",
                            ""
                    )),
                    project.resolve("addon.json"),
                    true
            )));

            assertContains(engine.complete("on join:\n    se", 15), "send");
            assertContains(engine.complete("on join:\n    he", 15), "hello");
            assertContains(engine.complete("on join:\n    dr", 15), "draw particle");
            assertContains(engine.complete("on join:\n    {c", 15), "{counter}");
            if (!CompletionEngine.contextAt("on join:\n    send ", 18).equals("body")) {
                throw new AssertionError("Contexte body attendu.");
            }
        } catch (IOException exception) {
            throw new AssertionError("Test de complétion impossible.", exception);
        } finally {
            delete(project);
        }
    }

    private static void assertContains(List<CompletionItem> items, String label) {
        if (items.stream().noneMatch(item -> item.label().equals(label))) {
            throw new AssertionError("Suggestion absente : " + label + " dans " + items);
        }
    }

    private static Path temporaryProject() {
        try {
            return Files.createTempDirectory("skript-completion-test");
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
