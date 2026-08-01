package com.componentinspector.scan;

import com.componentinspector.config.ScanOptions;
import com.componentinspector.config.SuffixConfig;
import com.componentinspector.model.Module;
import com.componentinspector.model.ProjectModel;
import com.componentinspector.model.ModuleRole;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Scans an inspected Gradle project into an in-memory {@link ProjectModel} using
 * static parsing of {@code settings.gradle(.kts)} and each module's
 * {@code build.gradle(.kts)}. Only internal project dependencies are recorded.
 *
 * <p>Module directories are resolved using Gradle's default layout (the project
 * path maps to a directory path), which covers the common case; custom
 * {@code projectDir} assignments in settings are not currently honoured.
 */
public final class GradleProjectScanner {

    private final SuffixConfig suffixConfig;
    private final ScanOptions options;
    private final SettingsParser settingsParser = new SettingsParser();
    private final BuildFileParser buildFileParser = new BuildFileParser();

    public GradleProjectScanner(SuffixConfig suffixConfig, ScanOptions options) {
        this.suffixConfig = suffixConfig;
        this.options = options;
    }

    public ProjectModel scan(Path root) throws IOException {
        ProjectModel model = new ProjectModel(root);

        Path settingsFile = firstExisting(root, "settings.gradle.kts", "settings.gradle");
        if (settingsFile == null) {
            throw new IOException("No settings.gradle(.kts) found in " + root);
        }

        String settingsContent = Files.readString(settingsFile, StandardCharsets.UTF_8);
        for (String path : settingsParser.parse(settingsContent)) {
            String name = lastSegment(path);
            SuffixConfig.Naming naming = suffixConfig.naming(name);
            if (options.skipTestHelpers() && naming.role() == ModuleRole.TESTHELPER) {
                continue;
            }
            Path dir = resolveDirectory(root, path);
            model.addModule(new Module(path, name, dir, naming.component(), naming.suffix(), naming.role()));
        }

        Map<String, String> accessorToPath = buildAccessorMap(model);

        for (Module module : model.modules()) {
            Path buildFile = firstExisting(module.directory(), "build.gradle.kts", "build.gradle");
            if (buildFile == null) {
                continue;
            }
            String content = Files.readString(buildFile, StandardCharsets.UTF_8);
            for (String dep : buildFileParser.parse(content, accessorToPath,
                    options.skipTestDependencies(), options.testSourceSets())) {
                if (!dep.equals(module.path()) && model.module(dep) != null) {
                    module.addDependency(dep);
                }
            }
        }
        return model;
    }

    private static Path resolveDirectory(Path root, String path) {
        Path dir = root;
        for (String segment : path.split(":")) {
            if (!segment.isEmpty()) {
                dir = dir.resolve(segment);
            }
        }
        return dir;
    }

    private static String lastSegment(String path) {
        int colon = path.lastIndexOf(':');
        return colon >= 0 ? path.substring(colon + 1) : path;
    }

    private static Map<String, String> buildAccessorMap(ProjectModel model) {
        Map<String, String> map = new HashMap<>();
        for (Module module : model.modules()) {
            map.put(accessorFor(module.path()), module.path());
        }
        return map;
    }

    /** Computes the Gradle type-safe accessor for a path, e.g. {@code :core:core-api} → {@code projects.core.coreApi}. */
    static String accessorFor(String path) {
        StringBuilder sb = new StringBuilder("projects");
        for (String segment : path.split(":")) {
            if (!segment.isEmpty()) {
                sb.append('.').append(toCamelCase(segment));
            }
        }
        return sb.toString();
    }

    /** Converts a Gradle name segment to its accessor form: {@code core-api} / {@code core_api} → {@code coreApi}. */
    private static String toCamelCase(String segment) {
        StringBuilder sb = new StringBuilder(segment.length());
        boolean upperNext = false;
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (c == '-' || c == '_' || c == '.') {
                upperNext = true;
            } else if (upperNext) {
                sb.append(Character.toUpperCase(c));
                upperNext = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static Path firstExisting(Path dir, String... names) {
        for (String name : names) {
            Path candidate = dir.resolve(name);
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }
}
