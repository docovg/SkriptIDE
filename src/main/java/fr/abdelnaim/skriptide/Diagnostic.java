package fr.abdelnaim.skriptide;

import java.nio.file.Path;

public record Diagnostic(Severity severity, String message, Path file, int line) {
    public enum Severity {
        INFO,
        WARNING,
        ERROR
    }
}
