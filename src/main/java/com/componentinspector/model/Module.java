package com.componentinspector.model;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A single Gradle project (subproject) in the inspected application.
 *
 * <p>A module's {@link #name()} is the last segment of its Gradle {@link #path()}
 * (e.g. path {@code :core:core-api} → name {@code core-api}). Its {@link #component()},
 * {@link #suffix()} and {@link #role()} are derived from the name via the project's
 * suffix configuration. {@link #dependencies()} holds only <em>internal</em> project
 * dependencies (Gradle paths); external library dependencies are ignored.
 */
public final class Module {

    private final String path;
    private final String name;
    private final Path directory;
    private final String component;
    private final String suffix;
    private final ModuleRole role;
    private final Set<String> dependencies = new LinkedHashSet<>();

    public Module(String path, String name, Path directory, String component, String suffix, ModuleRole role) {
        this.path = path;
        this.name = name;
        this.directory = directory;
        this.component = component;
        this.suffix = suffix;
        this.role = role;
    }

    public String path() {
        return path;
    }

    public String name() {
        return name;
    }

    public Path directory() {
        return directory;
    }

    public String component() {
        return component;
    }

    /** The matched suffix, or {@code null} if the name had no known suffix. */
    public String suffix() {
        return suffix;
    }

    public ModuleRole role() {
        return role;
    }

    /** Gradle paths of the internal project dependencies of this module. */
    public Set<String> dependencies() {
        return dependencies;
    }

    public void addDependency(String dependencyPath) {
        dependencies.add(dependencyPath);
    }

    @Override
    public String toString() {
        return path + " (" + role + ")";
    }
}
