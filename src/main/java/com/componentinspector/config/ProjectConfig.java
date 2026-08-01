package com.componentinspector.config;

import com.componentinspector.model.ModuleRole;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persisted per-project settings: a display name, the project root path, and the
 * project's suffix→role mappings (seeded from {@link SuffixConfig#defaults()}).
 *
 * <p>Fields are plain and Gson-friendly. The suffix mappings are stored as a map
 * so they serialize cleanly; use {@link #suffixConfig()} for the typed view.
 */
public final class ProjectConfig {

    private String name;
    // The root path is not part of the stored config; it is kept separately (a *.location.config
    // file) and only held at runtime, hence transient so it is never serialized.
    private transient String rootPath;
    private Map<String, ModuleRole> suffixes;
    // Default to skipping test artifacts. The no-arg constructor below ensures these
    // initializers run under Gson, so configs persisted before these fields existed
    // load with the intended defaults.
    private boolean skipTestDependencies = true;
    private boolean skipTestHelpers = true;
    // Source sets treated as test source sets; their configurations (e.g.
    // integrationTestImplementation) count as test dependencies. Seeded with "test".
    private List<String> testSourceSets = new ArrayList<>(List.of("test"));
    // Components excluded from cycle detection: a cycle that only exists because it routes
    // through one of these is not reported. They still appear in the module/graph views.
    private List<String> ignoredComponents = new ArrayList<>();

    /** No-arg constructor for Gson. */
    public ProjectConfig() {
        this.suffixes = new LinkedHashMap<>();
    }

    public ProjectConfig(String name, String rootPath, SuffixConfig suffixConfig) {
        this.name = name;
        this.rootPath = rootPath;
        this.suffixes = new LinkedHashMap<>(suffixConfig.mappings());
    }

    /** Creates a config for a freshly opened project, seeded with the default suffixes. */
    public static ProjectConfig forNewProject(String name, String rootPath) {
        return new ProjectConfig(name, rootPath, SuffixConfig.defaults());
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String rootPath() {
        return rootPath;
    }

    public void setRootPath(String rootPath) {
        this.rootPath = rootPath;
    }

    /** Typed view over the persisted suffix mappings. */
    public SuffixConfig suffixConfig() {
        if (suffixes == null || suffixes.isEmpty()) {
            return SuffixConfig.defaults();
        }
        return new SuffixConfig(suffixes);
    }

    public void setSuffixConfig(SuffixConfig suffixConfig) {
        this.suffixes = new LinkedHashMap<>(suffixConfig.mappings());
    }

    public ScanOptions scanOptions() {
        Set<String> sourceSets = (testSourceSets == null || testSourceSets.isEmpty())
                ? Set.of("test")
                : new LinkedHashSet<>(testSourceSets);
        return new ScanOptions(skipTestDependencies, skipTestHelpers, sourceSets);
    }

    public void setScanOptions(ScanOptions options) {
        this.skipTestDependencies = options.skipTestDependencies();
        this.skipTestHelpers = options.skipTestHelpers();
        this.testSourceSets = new ArrayList<>(options.testSourceSets());
    }

    /** Components excluded from cycle detection (never {@code null}). */
    public Set<String> ignoredComponents() {
        return ignoredComponents == null ? new LinkedHashSet<>() : new LinkedHashSet<>(ignoredComponents);
    }

    public void setIgnoredComponents(Set<String> components) {
        this.ignoredComponents = new ArrayList<>(components);
    }
}
