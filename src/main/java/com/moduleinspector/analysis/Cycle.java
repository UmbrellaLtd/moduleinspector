package com.moduleinspector.analysis;

import java.util.List;

/**
 * A component-level cycle: a set of components that are mutually reachable, together
 * with the module dependency edges (between members of the cycle) that create it.
 */
public record Cycle(List<String> components, List<ModuleEdge> edges) {

    public int size() {
        return components.size();
    }
}
