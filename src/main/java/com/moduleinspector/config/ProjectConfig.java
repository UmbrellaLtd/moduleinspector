package com.moduleinspector.config;

import com.moduleinspector.model.Role;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persisted per-project settings: a display name, the project root path, and the
 * project's suffix→role mappings (seeded from {@link SuffixConfig#defaults()}).
 *
 * <p>Fields are plain and Gson-friendly. The suffix mappings are stored as a map
 * so they serialize cleanly; use {@link #suffixConfig()} for the typed view.
 */
public final class ProjectConfig {

    private String name;
    private String rootPath;
    private Map<String, Role> suffixes;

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
}
