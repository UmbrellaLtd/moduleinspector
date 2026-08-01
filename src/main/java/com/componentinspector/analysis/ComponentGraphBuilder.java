package com.componentinspector.analysis;

import com.componentinspector.model.Module;
import com.componentinspector.model.ProjectModel;

/** Collapses a {@link ProjectModel}'s module graph into a {@link ComponentGraph}. */
public final class ComponentGraphBuilder {

    public ComponentGraph build(ProjectModel model) {
        ComponentGraph graph = new ComponentGraph();
        model.components().forEach(c -> graph.addComponent(c.name()));

        for (Module from : model.modules()) {
            for (String depPath : from.dependencies()) {
                Module to = model.module(depPath);
                if (to == null) {
                    continue;
                }
                if (!from.component().equals(to.component())) {
                    graph.addEdge(from.component(), to.component(), new ModuleEdge(from.path(), to.path()));
                }
            }
        }
        return graph;
    }
}
