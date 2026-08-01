package com.componentinspector.analysis;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencyPathsTest {

    @Test
    void findsAllPathsWhenBelowLimit() {
        // A -> B -> D and A -> C -> D : two distinct paths.
        Map<String, List<String>> graph = Map.of(
                "A", List.of("B", "C"),
                "B", List.of("D"),
                "C", List.of("D"),
                "D", List.of());

        DependencyPaths.Result result = DependencyPaths.find("A", "D", neighbors(graph));

        assertEquals(2, result.totalCount());
        assertEquals(2, result.paths().size());
        assertFalse(result.truncated());
        assertTrue(result.paths().stream().allMatch(p -> p.get(0).equals("A") && p.get(p.size() - 1).equals("D")));
    }

    @Test
    void capsListedPathsAtMaxButReportsTotal() {
        // A chain of 8 "diamonds" yields 2^8 = 256 distinct paths from L0 to L8.
        int diamonds = 8;
        Map<String, List<String>> graph = new HashMap<>();
        for (int i = 0; i < diamonds; i++) {
            String from = "L" + i;
            String to = "L" + (i + 1);
            graph.put(from, List.of("A" + i, "B" + i));
            graph.put("A" + i, List.of(to));
            graph.put("B" + i, List.of(to));
        }

        DependencyPaths.Result result = DependencyPaths.find("L0", "L" + diamonds, neighbors(graph));

        assertEquals(256, result.totalCount());
        assertEquals(DependencyPaths.MAX_PATHS, result.paths().size());
        assertTrue(result.truncated());
    }

    private static java.util.function.Function<String, Collection<String>> neighbors(Map<String, List<String>> graph) {
        return node -> graph.getOrDefault(node, new ArrayList<>());
    }
}
