package com.componentinspector.analysis;

/** A directed dependency between two modules, identified by their Gradle paths. */
public record ModuleEdge(String fromPath, String toPath) {

    @Override
    public String toString() {
        return fromPath + " -> " + toPath;
    }
}
