package fr.abdelnaim.skriptide;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class SkriptValidator {

    public List<Diagnostic> validate(Path file, String text) {
        List<Diagnostic> diagnostics = new ArrayList<>();
        int line = 1;
        boolean inString = false;
        int variableDepth = 0;

        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '\n') {
                if (inString) {
                    diagnostics.add(new Diagnostic(
                            Diagnostic.Severity.ERROR,
                            "Chaîne non fermée.",
                            file,
                            line
                    ));
                    inString = false;
                }
                line++;
                continue;
            }
            if (character == '"' && (index == 0 || text.charAt(index - 1) != '\\')) {
                inString = !inString;
            } else if (!inString && character == '#') {
                int end = text.indexOf('\n', index);
                index = end < 0 ? text.length() : end - 1;
            } else if (!inString && character == '{') {
                variableDepth++;
            } else if (!inString && character == '}') {
                if (variableDepth == 0) {
                    diagnostics.add(new Diagnostic(
                            Diagnostic.Severity.ERROR,
                            "Accolade fermante sans variable ouverte.",
                            file,
                            line
                    ));
                } else {
                    variableDepth--;
                }
            }
        }
        if (inString) {
            diagnostics.add(new Diagnostic(
                    Diagnostic.Severity.ERROR,
                    "Chaîne non fermée.",
                    file,
                    line
            ));
        }
        if (variableDepth > 0) {
            diagnostics.add(new Diagnostic(
                    Diagnostic.Severity.ERROR,
                    "Variable non fermée.",
                    file,
                    line
            ));
        }
        return diagnostics;
    }
}
