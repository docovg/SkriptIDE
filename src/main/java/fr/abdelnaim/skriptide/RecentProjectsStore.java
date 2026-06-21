package fr.abdelnaim.skriptide;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.prefs.Preferences;

public final class RecentProjectsStore {

    private static final int MAX_PROJECTS = 12;
    private static final String COUNT_KEY = "count";

    private final Preferences preferences;

    public RecentProjectsStore() {
        this(Preferences.userNodeForPackage(RecentProjectsStore.class).node("recentProjects"));
    }

    RecentProjectsStore(Preferences preferences) {
        this.preferences = preferences;
    }

    public List<RecentProject> load() {
        int count = Math.min(MAX_PROJECTS, Math.max(0, preferences.getInt(COUNT_KEY, 0)));
        List<RecentProject> projects = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            String value = preferences.get("path." + index, "");
            if (value.isBlank()) {
                continue;
            }
            try {
                Path path = Path.of(value).toAbsolutePath().normalize();
                if (Files.isDirectory(path)) {
                    projects.add(new RecentProject(
                            path,
                            preferences.getLong("opened." + index, 0L)
                    ));
                }
            } catch (InvalidPathException ignored) {
                // Une ancienne entrée invalide est simplement retirée.
            }
        }
        save(projects);
        return List.copyOf(projects);
    }

    public List<RecentProject> add(Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        Map<Path, RecentProject> unique = new LinkedHashMap<>();
        unique.put(normalized, new RecentProject(normalized, System.currentTimeMillis()));
        for (RecentProject project : load()) {
            unique.putIfAbsent(project.path(), project);
        }

        List<RecentProject> projects = unique.values().stream()
                .limit(MAX_PROJECTS)
                .toList();
        save(projects);
        return projects;
    }

    public List<RecentProject> remove(Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        List<RecentProject> projects = load().stream()
                .filter(project -> !project.path().equals(normalized))
                .toList();
        save(projects);
        return projects;
    }

    void save(List<RecentProject> projects) {
        int oldCount = Math.max(0, preferences.getInt(COUNT_KEY, 0));
        int count = Math.min(MAX_PROJECTS, projects.size());
        preferences.putInt(COUNT_KEY, count);

        for (int index = 0; index < count; index++) {
            RecentProject project = projects.get(index);
            preferences.put("path." + index, project.path().toString());
            preferences.putLong("opened." + index, project.lastOpenedAt());
        }
        for (int index = count; index < oldCount; index++) {
            preferences.remove("path." + index);
            preferences.remove("opened." + index);
        }
    }
}
