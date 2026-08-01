package com.componentinspector.scan;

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
 * <p>Only <em>compile-time</em> dependencies are recorded: a project reference is
 * kept when it is declared under a compile-classpath configuration
 * ({@code api}, {@code implementation}, {@code compileOnly}, their test/other
 * source-set variants, …) and skipped when declared under a runtime-only
 * configuration ({@code runtimeOnly}, {@code testRuntimeOnly}, any
 * {@code *runtime*} configuration). References whose configuration cannot be
 * determined are kept, to avoid silently dropping real dependencies.
 *
 * <p>Two reference forms are recognised:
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

    /** Parses using only the default {@code test} source set for test-configuration detection. */
    public Set<String> parse(String buildFileContent, Map<String, String> accessorToPath,
                             boolean skipTestDependencies) {
        return parse(buildFileContent, accessorToPath, skipTestDependencies, Set.of("test"));
    }

    /**
     * @param buildFileContent      the raw text of a build file
     * @param accessorToPath        map from type-safe accessor string (e.g. {@code projects.coreApi})
     *                              to the module's Gradle path, for resolving accessor references
     * @param skipTestDependencies  when {@code true}, references declared under a test
     *                              configuration ({@code testImplementation}, …) are skipped
     * @param testSourceSets        source-set names whose configurations count as test
     *                              configurations (a configuration is a test configuration when
     *                              its name starts with one of these, e.g. {@code integrationTest})
     * @return the Gradle paths of referenced projects (not yet filtered to known modules)
     */
    public Set<String> parse(String buildFileContent, Map<String, String> accessorToPath,
                             boolean skipTestDependencies, Set<String> testSourceSets) {
        String source = GradleText.stripComments(buildFileContent);
        Set<String> deps = new LinkedHashSet<>();

        Matcher strings = PROJECT_STRING.matcher(source);
        while (strings.find()) {
            if (isKept(precedingConfiguration(source, strings.start()), skipTestDependencies, testSourceSets)) {
                deps.add(GradleText.normalizePath(strings.group(1)));
            }
        }

        Matcher accessors = PROJECT_ACCESSOR.matcher(source);
        while (accessors.find()) {
            String path = accessorToPath.get("projects" + accessors.group(1));
            if (path != null
                    && isKept(precedingConfiguration(source, accessors.start()), skipTestDependencies, testSourceSets)) {
                deps.add(path);
            }
        }
        return deps;
    }

    private static boolean isKept(String configuration, boolean skipTestDependencies, Set<String> testSourceSets) {
        if (isRuntimeConfiguration(configuration)) {
            return false;
        }
        return !(skipTestDependencies && isTestConfiguration(configuration, testSourceSets));
    }

    /**
     * A configuration belongs to a test source set when its (lower-cased) name starts with the
     * (lower-cased) name of one of the configured test source sets — e.g. source set {@code test}
     * matches {@code testImplementation}, and {@code integrationTest} matches
     * {@code integrationTestImplementation}.
     */
    private static boolean isTestConfiguration(String configuration, Set<String> testSourceSets) {
        if (configuration == null) {
            return false;
        }
        String lower = configuration.toLowerCase();
        for (String sourceSet : testSourceSets) {
            if (!sourceSet.isBlank() && lower.startsWith(sourceSet.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    /**
     * A configuration is runtime-only if its name contains {@code runtime}
     * (e.g. {@code runtimeOnly}, {@code testRuntimeOnly}, {@code integrationTestRuntimeOnly}).
     * An undeterminable configuration ({@code null}) is treated as compile-time so the
     * reference is not silently dropped.
     */
    private static boolean isRuntimeConfiguration(String configuration) {
        return configuration != null && configuration.toLowerCase().contains("runtime");
    }

    /**
     * Finds the dependency-configuration identifier that immediately precedes a project
     * reference, handling both {@code config project(...)} (Groovy) and
     * {@code config(project(...))} (Kotlin) forms. Returns {@code null} if no identifier
     * is found (e.g. the reference is nested in some other expression).
     */
    private static String precedingConfiguration(String source, int referenceStart) {
        int i = referenceStart - 1;
        i = skipWhitespaceBackwards(source, i);
        // Kotlin call form: config(project(...)) — step over the opening parenthesis.
        if (i >= 0 && source.charAt(i) == '(') {
            i = skipWhitespaceBackwards(source, i - 1);
        }
        int end = i;
        while (i >= 0 && isIdentifierChar(source.charAt(i))) {
            i--;
        }
        return i == end ? null : source.substring(i + 1, end + 1);
    }

    private static int skipWhitespaceBackwards(String source, int from) {
        int i = from;
        while (i >= 0 && Character.isWhitespace(source.charAt(i))) {
            i--;
        }
        return i;
    }

    private static boolean isIdentifierChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }
}
