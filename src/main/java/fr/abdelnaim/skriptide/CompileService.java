package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class CompileService {

    private final Path projectDirectory;
    private final SkriptValidator validator = new SkriptValidator();

    public CompileService(Path projectDirectory) {
        this.projectDirectory = projectDirectory.toAbsolutePath().normalize();
    }

    public CompileResult compile(CompileProfile profile) {
        List<Diagnostic> diagnostics = new ArrayList<>();
        List<Path> files = resolveFiles(profile, diagnostics);
        if (profile.outputDirectory().isBlank()) {
            diagnostics.add(error("Le dossier de sortie est obligatoire.", null));
        }
        Path outputDirectory = projectDirectory.resolve(profile.outputDirectory()).normalize();
        if (!outputDirectory.startsWith(projectDirectory)) {
            diagnostics.add(error("Le dossier de sortie doit rester dans le projet.", null));
        }

        for (Path file : files) {
            try {
                diagnostics.addAll(validator.validate(
                        file,
                        Files.readString(file, StandardCharsets.UTF_8)
                ));
            } catch (IOException exception) {
                diagnostics.add(error("Fichier illisible : " + exception.getMessage(), file));
            }
        }
        if (diagnostics.stream().anyMatch(
                diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR
        )) {
            return new CompileResult(false, diagnostics, List.of());
        }

        try {
            Files.createDirectories(outputDirectory);
            List<Path> outputs = profile.method() == CompileMethod.CONCATENATE
                    ? concatenate(profile, files, outputDirectory)
                    : copyPerFile(files, outputDirectory);
            diagnostics.add(new Diagnostic(
                    Diagnostic.Severity.INFO,
                    "Compilation terminée : " + outputs.size() + " sortie(s).",
                    null,
                    0
            ));
            return new CompileResult(true, diagnostics, outputs);
        } catch (IOException exception) {
            diagnostics.add(error("Échec de l’export : " + exception.getMessage(), null));
            return new CompileResult(false, diagnostics, List.of());
        }
    }

    private List<Path> resolveFiles(
            CompileProfile profile,
            List<Diagnostic> diagnostics
    ) {
        Set<String> excluded = Set.copyOf(profile.excludedFiles());
        List<Path> available = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(projectDirectory)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".sk"))
                    .filter(path -> !path.startsWith(projectDirectory.resolve(".skriptide")))
                    .filter(path -> !path.startsWith(
                            projectDirectory.resolve(profile.outputDirectory()).normalize()
                    ))
                    .forEach(available::add);
        } catch (IOException exception) {
            diagnostics.add(error("Impossible de parcourir le projet.", null));
            return List.of();
        }

        Set<String> included = Set.copyOf(profile.includedFiles());
        available.removeIf(path -> {
            String relative = relative(path);
            return excluded.contains(relative)
                    || (!included.isEmpty() && !included.contains(relative));
        });

        List<String> order = profile.fileOrder();
        available.sort(Comparator
                .comparingInt((Path path) -> {
                    int index = order.indexOf(relative(path));
                    return index < 0 ? Integer.MAX_VALUE : index;
                })
                .thenComparing(this::relative));
        return available;
    }

    private List<Path> concatenate(
            CompileProfile profile,
            List<Path> files,
            Path outputDirectory
    ) throws IOException {
        String outputName = profile.outputFile().isBlank()
                ? "compiled.sk"
                : profile.outputFile();
        if (!outputName.endsWith(".sk") || outputName.contains("/") || outputName.contains("\\")) {
            throw new IOException("Nom de fichier de sortie invalide.");
        }
        Path output = outputDirectory.resolve(outputName);
        StringBuilder builder = new StringBuilder();
        for (Path file : files) {
            builder.append("# ===== ").append(relative(file)).append(" =====\n");
            builder.append(Files.readString(file, StandardCharsets.UTF_8));
            if (!builder.toString().endsWith("\n")) {
                builder.append('\n');
            }
            builder.append('\n');
        }
        Files.writeString(output, builder.toString(), StandardCharsets.UTF_8);
        return List.of(output);
    }

    private List<Path> copyPerFile(List<Path> files, Path outputDirectory) throws IOException {
        List<Path> outputs = new ArrayList<>();
        for (Path file : files) {
            Path output = outputDirectory.resolve(projectDirectory.relativize(file));
            Files.createDirectories(output.getParent());
            Files.copy(file, output, StandardCopyOption.REPLACE_EXISTING);
            outputs.add(output);
        }
        return outputs;
    }

    private String relative(Path path) {
        return projectDirectory.relativize(path).toString().replace('\\', '/');
    }

    private Diagnostic error(String message, Path file) {
        return new Diagnostic(Diagnostic.Severity.ERROR, message, file, 0);
    }
}
