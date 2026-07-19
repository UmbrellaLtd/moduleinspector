package com.moduleinspector.analysis;

import com.moduleinspector.config.SuffixConfig;
import com.moduleinspector.model.ProjectModel;
import com.moduleinspector.scan.GradleProjectScanner;

import java.io.IOException;
import java.nio.file.Path;

/** Runs a full inspection: scan the project, then compute all derived analyses. */
public final class InspectionService {

    public Inspection inspect(Path root, SuffixConfig suffixConfig) throws IOException {
        ProjectModel model = new GradleProjectScanner(suffixConfig).scan(root);
        ComponentGraph graph = new ComponentGraphBuilder().build(model);
        var cycles = new CycleDetector().detect(graph);
        var violations = new RuleValidator().validate(model);
        return new Inspection(model, graph, cycles, violations);
    }
}
