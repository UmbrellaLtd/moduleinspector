package com.moduleinspector.scan;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts <em>internal</em> project dependencies from the contents of a
 * {@code build.gradle} / {@code build.gradle.kts} file. External library
 * dependencies are ignored entirely.
 *
 * <p>Two forms are recognised:
 * <ul>
 *   <li>String references — {@code project(':core-api')}, {@code project(path: ':x')},
 *       {@code project(path = ":x")} (Groovy and Kotlin).</li>
 *   <li>Type-safe project accessors — {@code projects.coreApi},
 *       {@code projects.core.coreApi}. These are resolved against the set of known
 *       module accessor names supplied by the caller.</li>
 * </ul>
 */
public final class BuildFileParser {

    private static final Pattern PROJECT_STRING =
            Pattern.compile("project\\s*\\(\\s*(?:path\\s*[:=]\\s*)?[\"']([^\"']+)[\"']");
    private static final Pattern PROJECT_ACCESSOR =
            Pattern.compile("\\bprojects((?:\\.[A-Za-z0-9_]+)+)");

    /**
     * @param buildFileContent   the raw text of a build file
     * @param accessorToPath     map from type-safe accessor string (e.g. {@code projects.coreApi})
     *                           to the module's Gradle path, for resolving accessor references
     * @return the Gradle paths of referenced projects (not yet filtered to known modules)
     */
    public Set<String> parse(String buildFileContent, Map<String, String> accessorToPath) {
        String source = GradleText.stripComments(buildFileContent);
        Set<String> deps = new LinkedHashSet<>();

        Matcher strings = PROJECT_STRING.matcher(source);
        while (strings.find()) {
            deps.add(GradleText.normalizePath(strings.group(1)));
        }

        Matcher accessors = PROJECT_ACCESSOR.matcher(source);
        while (accessors.find()) {
            String accessor = "projects" + accessors.group(1);
            String path = accessorToPath.get(accessor);
            if (path != null) {
                deps.add(path);
            }
        }
        return deps;
    }
}
