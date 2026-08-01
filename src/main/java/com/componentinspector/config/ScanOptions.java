package com.componentinspector.config;

import java.util.Set;

/**
 * Options that control what a scan includes.
 *
 * @param skipTestDependencies when {@code true}, project dependencies declared under
 *                             a test configuration are not recorded
 * @param skipTestHelpers      when {@code true}, modules whose role is
 *                             {@code testhelper} are excluded from the model entirely
 * @param testSourceSets       names of the source sets treated as test source sets; a
 *                             configuration counts as a test configuration when its name
 *                             starts with one of these (e.g. {@code test} →
 *                             {@code testImplementation}, {@code integrationTest} →
 *                             {@code integrationTestImplementation})
 */
public record ScanOptions(boolean skipTestDependencies, boolean skipTestHelpers, Set<String> testSourceSets) {

    /** Normalises the source-set set: never {@code null}, always an immutable copy. */
    public ScanOptions {
        testSourceSets = testSourceSets == null ? Set.of("test") : Set.copyOf(testSourceSets);
    }

    /** Convenience constructor using only the default {@code test} source set. */
    public ScanOptions(boolean skipTestDependencies, boolean skipTestHelpers) {
        this(skipTestDependencies, skipTestHelpers, Set.of("test"));
    }

    /** All options at their defaults — the starting point for new projects. */
    public static ScanOptions defaults() {
        return new ScanOptions(true, true);
    }
}
