package fr.abdelnaim.skriptide;

import java.util.List;

public record CompileProfile(
        String name,
        CompileMethod method,
        String outputDirectory,
        String outputFile,
        List<String> includedFiles,
        List<String> excludedFiles,
        List<String> fileOrder
) {
    public CompileProfile {
        includedFiles = List.copyOf(includedFiles);
        excludedFiles = List.copyOf(excludedFiles);
        fileOrder = List.copyOf(fileOrder);
    }

    public static CompileProfile defaults() {
        return new CompileProfile(
                "Défaut",
                CompileMethod.CONCATENATE,
                "build",
                "compiled.sk",
                List.of(),
                List.of(),
                List.of()
        );
    }
}
