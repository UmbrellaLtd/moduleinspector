package com.componentinspector.analysis;

import com.componentinspector.config.ScanOptions;
import com.componentinspector.config.SuffixConfig;
import com.componentinspector.model.ProjectModel;
import com.componentinspector.scan.GradleProjectScanner;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

/** Runs a full inspection: scan the project, then compute all derived analyses. */
public final class InspectionService {

    public Inspection inspect(Path root, SuffixConfig suffixConfig, ScanOptions options,
                              Set<String> ignoredComponents) throws IOException {
        ProjectModel model = new GradleProjectScanner(suffixConfig, options).scan(root);
        ComponentGraph graph = new ComponentGraphBuilder().build(model);
        var cycles = new CycleDetector().detect(graph, ignoredComponents);
        var violations = new RuleValidator().validate(model);
        return new Inspection(model, graph, cycles, violations, ignoredComponents);
    }
}
