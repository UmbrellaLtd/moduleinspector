package com.componentinspector.analysis;

import com.componentinspector.config.SuffixConfig;
import com.componentinspector.model.Module;
import com.componentinspector.model.ProjectModel;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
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

        // The ordered path is a closed loop: each hop's target component leads into the next
        // hop's source component, and the last hop returns to the first.
        List<ModuleEdge> path = cycles.get(0).path();
        assertEquals(2, path.size());
        assertLoop(path);
    }

    /** Asserts the edges form a closed walk by component (target of each hop == source of the next). */
    private void assertLoop(List<ModuleEdge> path) {
        for (int i = 0; i < path.size(); i++) {
            ModuleEdge current = path.get(i);
            ModuleEdge next = path.get((i + 1) % path.size());
            String toComponent = componentOf(current.toPath());
            String fromComponentNext = componentOf(next.fromPath());
            assertEquals(toComponent, fromComponentNext,
                    "hop " + current + " should lead into " + next);
        }
    }

    private String componentOf(String path) {
        return suffixes.naming(path.substring(path.lastIndexOf(':') + 1)).component();
    }

    @Test
    void ignoredComponentSuppressesCycleThatRoutesThroughIt() {
        ProjectModel model = model("core-api", "core-impl", "billing-api", "billing-impl");
        dep(model, "core-impl", "billing-api");   // core -> billing
        dep(model, "billing-impl", "core-api");   // billing -> core

        ComponentGraph graph = new ComponentGraphBuilder().build(model);
        CycleDetector detector = new CycleDetector();

        assertEquals(1, detector.detect(graph).size(), "cycle present when nothing ignored");
        assertTrue(detector.detect(graph, Set.of("billing")).isEmpty(),
                "cycle gone once billing is ignored");
    }

    @Test
    void ignoredComponentKeepsCyclesThatExistWithoutIt() {
        // a <-> b <-> c is a 3-cycle, and a <-> c also holds directly.
        ProjectModel model = model("a-api", "a-impl", "b-api", "b-impl", "c-api", "c-impl");
        dep(model, "a-impl", "b-api");   // a -> b
        dep(model, "b-impl", "c-api");   // b -> c
        dep(model, "a-impl", "c-api");   // a -> c
        dep(model, "c-impl", "a-api");   // c -> a

        ComponentGraph graph = new ComponentGraphBuilder().build(model);
        CycleDetector detector = new CycleDetector();

        assertEquals(Set.of("a", "b", "c"),
                Set.copyOf(detector.detect(graph).get(0).components()));

        List<Cycle> withoutB = detector.detect(graph, Set.of("b"));
        assertEquals(1, withoutB.size(), "a <-> c cycle survives ignoring b");
        assertEquals(Set.of("a", "c"), Set.copyOf(withoutB.get(0).components()));
    }

    @Test
    void handlesLargeDenseComponentCycleQuickly() {
        // A complete digraph over N components (every impl depends on every other api) is one big,
        // dense SCC. A naive DFS for the cycle path would explode; this must stay fast.
        int n = 30;
        List<String> names = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            names.add("c" + i + "-api");
            names.add("c" + i + "-impl");
        }
        ProjectModel model = model(names.toArray(new String[0]));
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i != j) {
                    dep(model, "c" + i + "-impl", "c" + j + "-api");
                }
            }
        }
        ComponentGraph graph = new ComponentGraphBuilder().build(model);

        List<Cycle> cycles = assertTimeoutPreemptively(java.time.Duration.ofSeconds(5),
                () -> new CycleDetector().detect(graph));

        assertEquals(1, cycles.size());
        assertEquals(n, cycles.get(0).size());
        assertFalse(cycles.get(0).path().isEmpty(), "a representative path should be produced");
        assertLoop(cycles.get(0).path());
    }

    @Test
    void computesTransitiveSuccessorsAndPredecessors() {
        // Component chain a -> b -> c.
        ProjectModel model = model("a-api", "a-impl", "b-api", "b-impl", "c-api", "c-impl");
        dep(model, "a-impl", "b-api");   // a -> b
        dep(model, "b-impl", "c-api");   // b -> c

        ComponentGraph graph = new ComponentGraphBuilder().build(model);

        assertEquals(Set.of("b"), graph.successors("a"));
        assertEquals(Set.of("b", "c"), graph.transitiveSuccessors("a"), "a reaches c through b");
        assertEquals(Set.of("c"), graph.successors("b"));
        assertEquals(Set.of("a", "b"), graph.transitivePredecessors("c"), "c is reached from a and b");
        assertTrue(graph.transitiveSuccessors("c").isEmpty());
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
}
