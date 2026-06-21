package fr.abdelnaim.skriptide;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ProjectExplorerPanelTest {

    private ProjectExplorerPanelTest() {
    }

    public static void run() {
        Path project;
        try {
            project = Files.createTempDirectory("skript-explorer-test");
            Files.writeString(project.resolve("main.sk"), "on join:\n");
        } catch (IOException exception) {
            throw new AssertionError(exception);
        }

        try {
            SwingUtilities.invokeAndWait(() -> {
                ProjectExplorerPanel panel = new ProjectExplorerPanel(
                        project,
                        path -> {
                        },
                        () -> {
                        },
                        (source, target) -> {
                        },
                        path -> {
                        }
                );
                panel.refresh();
            });
        } catch (Exception exception) {
            throw new AssertionError(
                    "L’explorateur doit pouvoir être construit avec son modèle Swing initial.",
                    exception
            );
        } finally {
            try {
                Files.deleteIfExists(project.resolve("main.sk"));
                Files.deleteIfExists(project);
            } catch (IOException exception) {
                throw new AssertionError(exception);
            }
        }
    }
}
