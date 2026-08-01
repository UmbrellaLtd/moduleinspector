package com.componentinspector.analysis;

import java.util.List;

/**
 * A component-level cycle: a set of components that are mutually reachable.
 *
 * @param components the components that make up the cycle (SCC members)
 * @param edges      every module dependency edge between members of the cycle
 * @param path       one representative closed walk around the cycle, as an ordered list of
 *                   module edges (each hop is a module in one component depending on a module
 *                   in the next); the last hop returns to the first component
 */
public record Cycle(List<String> components, List<ModuleEdge> edges, List<ModuleEdge> path) {

    public int size() {
        return components.size();
    }
}
