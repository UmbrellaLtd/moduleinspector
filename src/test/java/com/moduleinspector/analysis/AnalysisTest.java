package com.moduleinspector.analysis;

import com.moduleinspector.config.SuffixConfig;
import com.moduleinspector.model.Module;
import com.moduleinspector.model.ProjectModel;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnalysisTest {

    private final SuffixConfig suffixes = SuffixConfig.defaults();

    private Module addModule(ProjectModel model, String name) {
        SuffixConfig.Naming naming = suffixes.naming(name);
        Module module = new Module(":" + name, name, Path.of(name),
                naming.component(), naming.suffix(), naming.role());
        model.addModule(module);
        return module;
    }

    private ProjectModel model(String... names) {
        ProjectModel model = new ProjectModel(Path.of("."));
        for (String name : names) {
            addModule(model, name);
        }
        return model;
    }

    private void dep(ProjectModel model, String from, String to) {
        model.module(":" + from).addDependency(":" + to);
    }

    @Test
    void detectsComponentCycleAcrossModules() {
        ProjectModel model = model("core-api", "core-impl", "billing-api", "billing-impl");
        dep(model, "core-impl", "billing-api");   // core -> billing
        dep(model, "billing-impl", "core-api");   // billing -> core

        ComponentGraph graph = new ComponentGraphBuilder().build(model);
        List<Cycle> cycles = new CycleDetector().detect(graph);

        assertEquals(1, cycles.size());
        assertEquals(Set.of("core", "billing"), Set.copyOf(cycles.get(0).components()));
        assertEquals(2, cycles.get(0).edges().size());
    }

    @Test
    void noCycleWhenDependenciesAreAcyclic() {
        ProjectModel model = model("core-api", "billing-impl");
        dep(model, "billing-impl", "core-api");   // billing -> core only

        ComponentGraph graph = new ComponentGraphBuilder().build(model);
        assertTrue(new CycleDetector().detect(graph).isEmpty());
    }

    @Test
    void intraComponentEdgesDoNotFormComponentEdges() {
        ProjectModel model = model("core-api", "core-impl");
        dep(model, "core-impl", "core-api");      // same component

        ComponentGraph graph = new ComponentGraphBuilder().build(model);
        assertTrue(graph.successors("core").isEmpty());
        assertTrue(new CycleDetector().detect(graph).isEmpty());
    }

    @Test
    void flagsNonTesthelperDependingOnImpl() {
        ProjectModel model = model("core-api", "billing-impl", "billing-testhelper");
        dep(model, "core-api", "billing-impl");        // api -> impl : ERROR
        dep(model, "billing-testhelper", "billing-impl"); // testhelper -> impl : OK

        List<Violation> violations = new RuleValidator().validate(model);
        List<Violation> implViolations = violations.stream()
                .filter(v -> v.rule() == Violation.Rule.IMPL_CONSUMED_ONLY_BY_TESTHELPER)
                .collect(Collectors.toList());
        assertEquals(1, implViolations.size());
        assertEquals(":core-api", implViolations.get(0).fromPath());
    }

    @Test
    void flagsDomainDependingOnNonDomain() {
        ProjectModel model = model("core-domain", "billing-api", "util-commons");
        dep(model, "core-domain", "billing-api");   // domain -> api : ERROR
        dep(model, "core-domain", "util-commons");  // domain -> unknown/util : OK

        List<Violation> violations = new RuleValidator().validate(model).stream()
                .filter(v -> v.rule() == Violation.Rule.DOMAIN_DEPENDS_ONLY_ON_DOMAIN_OR_UTIL)
                .collect(Collectors.toList());
        assertEquals(1, violations.size());
        assertEquals(":billing-api", violations.get(0).toPath());
    }

    @Test
    void warnsWhenNonImplConsumesSpi() {
        ProjectModel model = model("core-spi", "billing-api", "billing-impl");
        dep(model, "billing-api", "core-spi");   // api -> spi : WARNING
        dep(model, "billing-impl", "core-spi");  // impl -> spi : OK

        List<Violation> violations = new RuleValidator().validate(model).stream()
                .filter(v -> v.rule() == Violation.Rule.SPI_CONSUMED_ONLY_BY_IMPL)
                .collect(Collectors.toList());
        assertEquals(1, violations.size());
        assertEquals(Violation.Severity.WARNING, violations.get(0).severity());
        assertEquals(":billing-api", violations.get(0).fromPath());
    }
}
