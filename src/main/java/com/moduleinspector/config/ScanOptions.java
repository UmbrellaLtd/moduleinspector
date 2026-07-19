package com.moduleinspector.config;

/**
 * Options that control what a scan includes.
 *
 * @param skipTestDependencies when {@code true}, project dependencies declared under
 *                             test configurations ({@code testImplementation},
 *                             {@code testCompileOnly}, …) are not recorded
 * @param skipTestHelpers      when {@code true}, modules whose role is
 *                             {@code testhelper} are excluded from the model entirely
 */
public record ScanOptions(boolean skipTestDependencies, boolean skipTestHelpers) {

    /** Both options enabled — the default for new projects. */
    public static ScanOptions defaults() {
        return new ScanOptions(true, true);
    }
}
