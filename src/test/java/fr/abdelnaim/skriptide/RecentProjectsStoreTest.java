package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public final class RecentProjectsStoreTest {

    private RecentProjectsStoreTest() {
    }

    public static void run() {
        Preferences node = Preferences.userRoot().node(
                "/fr/abdelnaim/skriptide-recent-test-" + System.nanoTime()
        );
        Path root;
        try {
            root = Files.createTempDirectory("skript-ide-recent-test");
        } catch (IOException exception) {
            throw new AssertionError("Dossier temporaire impossible.", exception);
        }

        try {
            RecentProjectsStore store = new RecentProjectsStore(node);
            Path first = Files.createDirectory(root.resolve("Premier"));
            Path second = Files.createDirectory(root.resolve("Second"));

            store.add(first);
            store.add(second);
            store.add(first);

            List<RecentProject> projects = store.load();
            assertEquals(2, projects.size());
            assertEquals(first.toAbsolutePath(), projects.get(0).path());
            assertEquals(second.toAbsolutePath(), projects.get(1).path());

            store.remove(first);
            assertEquals(second.toAbsolutePath(), store.load().get(0).path());

            Files.delete(second);
            assertEquals(0, store.load().size());
        } catch (IOException exception) {
            throw new AssertionError("Test des projets récents impossible.", exception);
        } finally {
            try {
                node.removeNode();
                Files.deleteIfExists(root.resolve("Premier"));
                Files.deleteIfExists(root.resolve("Second"));
                Files.deleteIfExists(root);
            } catch (BackingStoreException | IOException exception) {
                throw new AssertionError("Nettoyage du test impossible.", exception);
            }
        }
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(
                    "Attendu : " + expected + ", obtenu : " + actual
            );
        }
    }
}
