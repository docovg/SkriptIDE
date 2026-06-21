package fr.abdelnaim.skriptide;

import java.nio.file.Path;
import java.util.List;

public record CompileResult(boolean success, List<Diagnostic> diagnostics, List<Path> outputs) {
    public CompileResult {
        diagnostics = List.copyOf(diagnostics);
        outputs = List.copyOf(outputs);
    }
}
