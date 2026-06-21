package fr.abdelnaim.skriptide;

import java.util.List;

public record ProjectSettings(
        List<String> enabledAddons,
        List<CompileProfile> compileProfiles,
        String activeCompileProfile
) {
    public ProjectSettings {
        enabledAddons = List.copyOf(enabledAddons);
        compileProfiles = List.copyOf(compileProfiles);
    }

    public static ProjectSettings defaults() {
        return new ProjectSettings(List.of(), List.of(CompileProfile.defaults()), "Défaut");
    }
}
