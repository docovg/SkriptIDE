package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class AddonCatalogServiceTest {

    private AddonCatalogServiceTest() {
    }

    public static void run() {
        Path project;
        try {
            project = Files.createTempDirectory("skript-addon-test");
            Path source = project.resolve("source.json");
            Files.writeString(source, """
                    {
                      "schemaVersion": 1,
                      "name": "SkBee",
                      "version": "3.0",
                      "syntaxes": [
                        {
                          "kind": "effect",
                          "pattern": "draw particle",
                          "insertText": "draw particle ${1:flame}",
                          "contexts": ["body"],
                          "description": "Particules"
                        }
                      ]
                    }
                    """);
            AddonCatalogService service = new AddonCatalogService(project);
            AddonCatalog imported = service.importCatalog(source);
            if (!imported.name().equals("SkBee") || imported.syntaxes().size() != 1) {
                throw new AssertionError("Catalogue addon incorrect.");
            }
            List<AddonCatalog> loaded = service.load(new ProjectSettings(
                    List.of("SkBee"),
                    List.of(CompileProfile.defaults()),
                    "Défaut"
            ));
            if (loaded.size() != 1 || !loaded.get(0).enabled()) {
                throw new AssertionError("Activation addon non restaurée.");
            }
        } catch (IOException exception) {
            throw new AssertionError("Test addon impossible.", exception);
        } finally {
            // Le dossier est supprimé par le système à terme ; aucun état utilisateur n’est touché.
        }
    }
}
