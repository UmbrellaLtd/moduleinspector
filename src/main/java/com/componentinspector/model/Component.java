package com.componentinspector.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A logical component: the group of {@link Module}s that share a base name after
 * a known suffix is stripped (e.g. {@code core-api}, {@code core-impl} → {@code core}).
 */
public final class Component {

    private final String name;
    private final List<Module> modules = new ArrayList<>();

    public Component(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    public List<Module> modules() {
        return modules;
    }

    public void addModule(Module module) {
        modules.add(module);
    }

    /** Returns the modules in this component that play the given role. */
    public List<Module> modulesWithRole(ModuleRole role) {
        List<Module> result = new ArrayList<>();
        for (Module module : modules) {
            if (module.role() == role) {
                result.add(module);
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return name + " " + modules;
    }
}
