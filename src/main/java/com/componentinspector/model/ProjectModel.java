package com.componentinspector.model;

import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The in-memory result of scanning an inspected project: all modules keyed by
 * Gradle path, and all components keyed by name. Derived analyses (component
 * graph, cycles, rule violations) are computed from this model by the
 * {@code analysis} package.
 */
public final class ProjectModel {

    private final Path root;
    private final Map<String, Module> modulesByPath = new LinkedHashMap<>();
    private final Map<String, Component> componentsByName = new LinkedHashMap<>();

    public ProjectModel(Path root) {
        this.root = root;
    }

    public Path root() {
        return root;
    }

    public Collection<Module> modules() {
        return modulesByPath.values();
    }

    public Collection<Component> components() {
        return componentsByName.values();
    }

    public Module module(String path) {
        return modulesByPath.get(path);
    }

    public Component component(String name) {
        return componentsByName.get(name);
    }

    /** Registers a module and attaches it to its component, creating the component if needed. */
    public void addModule(Module module) {
        modulesByPath.put(module.path(), module);
        componentsByName
                .computeIfAbsent(module.component(), Component::new)
                .addModule(module);
    }
}
