package fr.abdelnaim.skriptide;

import java.nio.file.Path;
import java.util.List;

public record AddonCatalog(
        int schemaVersion,
        String name,
        String version,
        List<SyntaxDefinition> syntaxes,
        Path source,
        boolean enabled
) {
    public AddonCatalog {
        syntaxes = List.copyOf(syntaxes);
    }

    public AddonCatalog withEnabled(boolean value) {
        return new AddonCatalog(schemaVersion, name, version, syntaxes, source, value);
    }
}
