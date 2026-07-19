package com.moduleinspector.analysis;

import com.moduleinspector.model.ProjectModel;

import java.util.List;

/** The full result of inspecting a project: the model plus all derived analyses. */
public record Inspection(
        ProjectModel model,
        ComponentGraph componentGraph,
        List<Cycle> cycles,
        List<Violation> violations) {
}
