package com.moduleinspector.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Persists configuration under {@code ~/.moduleinspector}. Each project is stored as a pair of
 * files in the {@code projects/} sub-directory:
 * <ul>
 *   <li>{@code <name>.config} — the project settings as JSON (the real name is in the {@code name}
 *       attribute; the root path is <em>not</em> included);</li>
 *   <li>{@code <name>.location.config} — the project's root path, as plain text.</li>
 * </ul>
 * The file name is the project name with any character outside {@code [A-Za-z0-9._-]} replaced by
 * {@code _}, so the sanitised name is the storage key (a same-named project overwrites). The last
 * opened root path is kept in {@code last-opened.config}.
 */
public final class ConfigStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_SUFFIX = ".config";
    private static final String LOCATION_SUFFIX = ".location.config";

    private final Path baseDir;
    private final Path projectsDir;
    private final Path lastOpenedFile;

    public ConfigStore() {
        this(defaultBaseDir());
    }

    /** @param baseDir the {@code .moduleinspector} directory to store configuration under */
    public ConfigStore(Path baseDir) {
        this.baseDir = baseDir;
        this.projectsDir = baseDir.resolve("projects");
        this.lastOpenedFile = baseDir.resolve("last-opened.config");
    }

    private static Path defaultBaseDir() {
        // Allow overriding the location (used by tests/tools to avoid touching the real home).
        String override = System.getProperty("moduleinspector.home");
        String home = override != null ? override : System.getProperty("user.home");
        return Path.of(home, ".moduleinspector");
    }

    public Path baseDir() {
        return baseDir;
    }

    /** Converts a project name to a file-system-safe key by replacing unsupported characters. */
    static String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "unnamed";
        }
        StringBuilder sb = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean safe = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '.' || c == '-' || c == '_';
            sb.append(safe ? c : '_');
        }
        return sb.toString();
    }

    // --- aggregate JSON (used by View/Import config) ---

    /** Parses aggregate configuration JSON into an {@link AppConfig}; throws on malformed JSON. */
    public AppConfig parse(String json) {
        return GSON.fromJson(json, AppConfig.class);
    }

    /** Serialises the aggregate configuration to pretty-printed JSON (includes root paths). */
    public String toJson(AppConfig config) {
        return GSON.toJson(config) + "\n";
    }

    /** Writes {@code content} to {@code file}, ensuring it ends with a trailing newline. */
    private static void writeText(Path file, String content) throws IOException {
        String withNewline = content.endsWith("\n") ? content : content + "\n";
        Files.writeString(file, withNewline, StandardCharsets.UTF_8);
    }

    // --- loading ---

    public AppConfig load() {
        AppConfig config = new AppConfig();
        config.projects().addAll(loadProjects());
        String lastOpened = readLastOpened();
        if (lastOpened != null && !lastOpened.isBlank()) {
            config.setLastOpenedPath(lastOpened);
        }
        return config;
    }

    private List<ProjectConfig> loadProjects() {
        List<ProjectConfig> projects = new ArrayList<>();
        if (!Files.isDirectory(projectsDir)) {
            return projects;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(projectsDir, "*" + CONFIG_SUFFIX)) {
            for (Path file : stream) {
                String fileName = file.getFileName().toString();
                if (fileName.endsWith(LOCATION_SUFFIX)) {
                    continue; // that's a location file, handled alongside its config
                }
                try {
                    ProjectConfig project = GSON.fromJson(
                            Files.readString(file, StandardCharsets.UTF_8), ProjectConfig.class);
                    if (project == null) {
                        continue;
                    }
                    String key = fileName.substring(0, fileName.length() - CONFIG_SUFFIX.length());
                    Path location = projectsDir.resolve(key + LOCATION_SUFFIX);
                    if (Files.isRegularFile(location)) {
                        project.setRootPath(Files.readString(location, StandardCharsets.UTF_8).trim());
                    }
                    projects.add(project);
                } catch (IOException | RuntimeException e) {
                    // Skip a corrupt/unreadable project file rather than failing the whole load.
                }
            }
        } catch (IOException e) {
            // Directory not readable: treat as no stored projects.
        }
        return projects;
    }

    private String readLastOpened() {
        if (!Files.isRegularFile(lastOpenedFile)) {
            return null;
        }
        try {
            return Files.readString(lastOpenedFile, StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            return null;
        }
    }

    // --- saving ---

    /** Writes the config and location files for a single project. */
    public void saveProject(ProjectConfig project) {
        try {
            Files.createDirectories(projectsDir);
            String key = sanitize(project.name());
            JsonObject json = GSON.toJsonTree(project).getAsJsonObject();
            json.remove("rootPath"); // the root path lives in the separate location file
            writeText(projectsDir.resolve(key + CONFIG_SUFFIX), GSON.toJson(json));
            writeText(projectsDir.resolve(key + LOCATION_SUFFIX),
                    project.rootPath() == null ? "" : project.rootPath());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to save project " + project.name(), e);
        }
    }

    public void saveLastOpened(String rootPath) {
        try {
            Files.createDirectories(baseDir);
            writeText(lastOpenedFile, rootPath == null ? "" : rootPath);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to save last-opened path", e);
        }
    }

    /** Replaces all stored projects with those in {@code config} (used when importing). */
    public void saveAll(AppConfig config) {
        try {
            if (Files.isDirectory(projectsDir)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(projectsDir, "*" + CONFIG_SUFFIX)) {
                    for (Path file : stream) {
                        Files.deleteIfExists(file);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to clear existing project configs", e);
        }
        for (ProjectConfig project : config.projects()) {
            saveProject(project);
        }
        saveLastOpened(config.lastOpenedPath());
    }

    /** Whether any project configuration is currently stored. */
    public boolean hasStoredProjects() {
        return !loadProjects().isEmpty();
    }
}
