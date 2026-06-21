package fr.abdelnaim.skriptide;

import java.nio.file.Path;

public record RecentProject(Path path, long lastOpenedAt) {

    public RecentProject {
        path = path.toAbsolutePath().normalize();
    }

    public String name() {
        Path fileName = path.getFileName();
        return fileName == null ? path.toString() : fileName.toString();
    }
}
