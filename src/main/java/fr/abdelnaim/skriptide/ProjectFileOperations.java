package fr.abdelnaim.skriptide;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.stream.Stream;

public final class ProjectFileOperations {

    private final Path projectDirectory;
    private final Path metadataDirectory;

    public ProjectFileOperations(Path projectDirectory) {
        this.projectDirectory = projectDirectory.toAbsolutePath().normalize();
        metadataDirectory = this.projectDirectory.resolve(".skriptide");
    }

    public Path createFile(Path parent, String name) throws IOException {
        Path target = safeChild(parent, name);
        Files.createFile(target);
        return target;
    }

    public Path createDirectory(Path parent, String name) throws IOException {
        Path target = safeChild(parent, name);
        Files.createDirectory(target);
        return target;
    }

    public Path rename(Path source, String newName) throws IOException {
        requireMutable(source);
        return Files.move(source, safeChild(source.getParent(), newName));
    }

    public Path duplicate(Path source) throws IOException {
        requireMutable(source);
        Path target = availableSibling(source, " copie");
        copyRecursively(source, target, false);
        return target;
    }

    public Path copyInto(Path source, Path destinationDirectory, boolean replace)
            throws IOException {
        requireDestination(destinationDirectory);
        Path target = destinationDirectory.resolve(source.getFileName()).normalize();
        requireDestination(target);
        if (source.toAbsolutePath().normalize().equals(target)) {
            target = availableSibling(source, " copie");
        }
        copyRecursively(source, target, replace);
        return target;
    }

    public Path moveInto(Path source, Path destinationDirectory) throws IOException {
        requireMutable(source);
        requireDestination(destinationDirectory);
        Path target = destinationDirectory.resolve(source.getFileName()).normalize();
        requireDestination(target);
        if (source.equals(target)) {
            return source;
        }
        if (Files.isDirectory(source) && target.startsWith(source)) {
            throw new IOException("Impossible de déplacer un dossier dans lui-même.");
        }
        return Files.move(source, target);
    }

    public void delete(Path source) throws IOException {
        requireMutable(source);
        try (Stream<Path> paths = Files.walk(source)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    public boolean isInsideProject(Path path) {
        return path.toAbsolutePath().normalize().startsWith(projectDirectory);
    }

    private void copyRecursively(Path source, Path target, boolean replace)
            throws IOException {
        if (Files.exists(target) && !replace) {
            throw new FileAlreadyExistsException(target.toString());
        }
        if (Files.isDirectory(source)) {
            Files.createDirectories(target);
            try (Stream<Path> children = Files.list(source)) {
                for (Path child : children.toList()) {
                    copyRecursively(
                            child,
                            target.resolve(child.getFileName()),
                            replace
                    );
                }
            }
        } else {
            Files.createDirectories(target.getParent());
            if (replace) {
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.copy(source, target);
            }
        }
    }

    private Path availableSibling(Path source, String suffix) {
        String fileName = source.getFileName().toString();
        String base = fileName;
        String extension = "";
        if (Files.isRegularFile(source)) {
            int dot = fileName.lastIndexOf('.');
            if (dot > 0) {
                base = fileName.substring(0, dot);
                extension = fileName.substring(dot);
            }
        }
        int counter = 1;
        Path candidate;
        do {
            String number = counter == 1 ? "" : " " + counter;
            candidate = source.resolveSibling(base + suffix + number + extension);
            counter++;
        } while (Files.exists(candidate));
        return candidate;
    }

    private Path safeChild(Path parent, String name) {
        if (name == null
                || name.isBlank()
                || name.contains("/")
                || name.contains("\\")
                || name.equals(".")
                || name.equals("..")) {
            throw new IllegalArgumentException("Nom invalide.");
        }
        Path target = parent.toAbsolutePath().normalize().resolve(name).normalize();
        requireDestination(target);
        return target;
    }

    private void requireMutable(Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        if (normalized.equals(projectDirectory)
                || !normalized.startsWith(projectDirectory)
                || normalized.startsWith(metadataDirectory)) {
            throw new IllegalArgumentException("Ce chemin ne peut pas être modifié.");
        }
    }

    private void requireDestination(Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        if (!normalized.startsWith(projectDirectory)
                || normalized.startsWith(metadataDirectory)) {
            throw new IllegalArgumentException("Destination interdite.");
        }
    }
}
