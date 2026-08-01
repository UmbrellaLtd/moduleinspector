package com.componentinspector.analysis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Enumerates the paths by which one node transitively reaches another, following a directed
 * neighbour function (e.g. module dependencies). Because Gradle forbids module-level cycles the
 * dependency graph is a DAG, so the number of distinct paths is well defined.
 */
public final class DependencyPaths {

    /** Maximum number of include paths listed at once. */
    public static final int MAX_PATHS = 200;

    /**
     * @param paths      up to {@link #MAX_PATHS} paths, each an ordered list of node ids from the
     *                   start node to the target node (inclusive)
     * @param totalCount the total number of paths (may exceed {@code paths.size()})
     */
    public record Result(List<List<String>> paths, long totalCount) {
        public boolean truncated() {
            return totalCount > paths.size();
        }
    }

    private DependencyPaths() {
    }

    /** Counts (without listing) the paths from {@code from} to {@code to} following {@code neighbors}. */
    public static long count(String from, String to, Function<String, Collection<String>> neighbors) {
        return countPaths(from, to, neighbors, new HashMap<>(), new HashSet<>());
    }

    /** Finds the paths from {@code from} to {@code to} following {@code neighbors}. */
    public static Result find(String from, String to, Function<String, Collection<String>> neighbors) {
        List<List<String>> paths = new ArrayList<>();
        List<String> current = new ArrayList<>();
        current.add(from);
        Set<String> onPath = new HashSet<>();
        onPath.add(from);
        enumerate(from, to, neighbors, current, onPath, paths);

        long total = countPaths(from, to, neighbors, new HashMap<>(), new HashSet<>());
        return new Result(paths, total);
    }

    private static void enumerate(String node, String to, Function<String, Collection<String>> neighbors,
            List<String> path, Set<String> onPath, List<List<String>> out) {
        if (node.equals(to)) {
            out.add(new ArrayList<>(path));
            return;
        }
        for (String next : neighbors.apply(node)) {
            if (out.size() >= MAX_PATHS) {
                return;
            }
            if (onPath.contains(next)) {
                continue; // guard against unexpected cycles
            }
            path.add(next);
            onPath.add(next);
            enumerate(next, to, neighbors, path, onPath, out);
            path.remove(path.size() - 1);
            onPath.remove(next);
        }
    }

    private static long countPaths(String node, String to, Function<String, Collection<String>> neighbors,
            Map<String, Long> memo, Set<String> onPath) {
        if (node.equals(to)) {
            return 1L;
        }
        Long cached = memo.get(node);
        if (cached != null) {
            return cached;
        }
        onPath.add(node);
        long sum = 0;
        for (String next : neighbors.apply(node)) {
            if (onPath.contains(next)) {
                continue; // skip back-edges (the graph is expected to be acyclic)
            }
            sum += countPaths(next, to, neighbors, memo, onPath);
            if (sum < 0) { // overflow: clamp to a large value
                sum = Long.MAX_VALUE;
                break;
            }
        }
        onPath.remove(node);
        memo.put(node, sum);
        return sum;
    }
}
