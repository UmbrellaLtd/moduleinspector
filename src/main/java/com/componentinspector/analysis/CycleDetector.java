package com.componentinspector.analysis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds component-level cycles by computing the strongly connected components (SCCs)
 * of a {@link ComponentGraph} with an iterative Tarjan's algorithm. Any SCC with more
 * than one component is a cycle; the module edges connecting members of the SCC are
 * collected so the cycle can be explained concretely.
 *
 * <p>Gradle already forbids module-level cycles, so no self-loops exist in the
 * component graph; a single-component SCC therefore never counts as a cycle.
 */
public final class CycleDetector {

    public List<Cycle> detect(ComponentGraph graph) {
        return detect(graph, Set.of());
    }

    /**
     * Detects cycles, excluding {@code ignoredComponents} from the graph. An ignored
     * component is treated as if absent: cycles that only exist because they route
     * through it disappear, while cycles among non-ignored components are still found.
     */
    public List<Cycle> detect(ComponentGraph graph, Set<String> ignoredComponents) {
        Tarjan tarjan = new Tarjan(graph, ignoredComponents);
        List<List<String>> sccs = tarjan.run();

        List<Cycle> cycles = new ArrayList<>();
        for (List<String> scc : sccs) {
            if (scc.size() < 2) {
                continue;
            }
            Set<String> members = new HashSet<>(scc);
            List<ModuleEdge> edges = new ArrayList<>();
            for (String from : scc) {
                for (String to : graph.successors(from)) {
                    if (members.contains(to)) {
                        edges.addAll(graph.causes(from, to));
                    }
                }
            }
            List<ModuleEdge> path = orderedPath(scc, members, graph);
            cycles.add(new Cycle(List.copyOf(scc), edges, path));
        }
        return cycles;
    }

    /**
     * Builds one representative closed walk around the cycle: an ordered list of module edges
     * starting and ending at the first component. Uses a breadth-first search (from the start
     * component, restricted to the cycle's members) to find a shortest path to some component
     * that links back to the start, then closes the loop. This is O(V + E) and iterative, so it
     * is safe on large, densely connected components — the representative for each component hop
     * is the first module edge between the two components.
     */
    private static List<ModuleEdge> orderedPath(List<String> scc, Set<String> members, ComponentGraph graph) {
        String start = scc.get(0);
        Map<String, String> parent = new HashMap<>();
        parent.put(start, null);
        Deque<String> queue = new ArrayDeque<>();
        queue.add(start);

        String closing = null; // a reachable component with an edge back to start
        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (!current.equals(start) && graph.successors(current).contains(start)) {
                closing = current;
                break;
            }
            for (String next : graph.successors(current)) {
                if (members.contains(next) && !parent.containsKey(next)) {
                    parent.put(next, current);
                    queue.add(next);
                }
            }
        }
        if (closing == null) {
            return List.of(); // no cycle through start (should not happen within an SCC)
        }

        // Reconstruct start -> ... -> closing, then add the closing -> start hop.
        List<String> components = new ArrayList<>();
        for (String c = closing; c != null; c = parent.get(c)) {
            components.add(c);
        }
        Collections.reverse(components);

        List<ModuleEdge> path = new ArrayList<>();
        for (int i = 0; i + 1 < components.size(); i++) {
            addRepresentative(graph, components.get(i), components.get(i + 1), path);
        }
        addRepresentative(graph, closing, start, path);
        return path;
    }

    private static void addRepresentative(ComponentGraph graph, String from, String to, List<ModuleEdge> path) {
        List<ModuleEdge> causes = graph.causes(from, to);
        if (!causes.isEmpty()) {
            path.add(causes.get(0));
        }
    }

    /** Iterative Tarjan's SCC to avoid deep recursion on large graphs. */
    private static final class Tarjan {
        private final ComponentGraph graph;
        private final Set<String> ignored;
        private final Map<String, Integer> index = new HashMap<>();
        private final Map<String, Integer> lowlink = new HashMap<>();
        private final Set<String> onStack = new HashSet<>();
        private final Deque<String> stack = new ArrayDeque<>();
        private final List<List<String>> result = new ArrayList<>();
        private int counter = 0;

        Tarjan(ComponentGraph graph, Set<String> ignored) {
            this.graph = graph;
            this.ignored = ignored;
        }

        List<List<String>> run() {
            for (String node : graph.components()) {
                if (!ignored.contains(node) && !index.containsKey(node)) {
                    strongConnect(node);
                }
            }
            return result;
        }

        /** Successors of a node with ignored components filtered out. */
        private java.util.Iterator<String> successorsOf(String node) {
            List<String> kept = new ArrayList<>();
            for (String s : graph.successors(node)) {
                if (!ignored.contains(s)) {
                    kept.add(s);
                }
            }
            return kept.iterator();
        }

        private void strongConnect(String start) {
            Deque<Frame> work = new ArrayDeque<>();
            work.push(new Frame(start, successorsOf(start)));
            index.put(start, counter);
            lowlink.put(start, counter);
            counter++;
            stack.push(start);
            onStack.add(start);

            while (!work.isEmpty()) {
                Frame frame = work.peek();
                if (frame.successors.hasNext()) {
                    String w = frame.successors.next();
                    if (!index.containsKey(w)) {
                        index.put(w, counter);
                        lowlink.put(w, counter);
                        counter++;
                        stack.push(w);
                        onStack.add(w);
                        work.push(new Frame(w, successorsOf(w)));
                    } else if (onStack.contains(w)) {
                        lowlink.put(frame.node, Math.min(lowlink.get(frame.node), index.get(w)));
                    }
                } else {
                    work.pop();
                    if (lowlink.get(frame.node).equals(index.get(frame.node))) {
                        List<String> scc = new ArrayList<>();
                        String w;
                        do {
                            w = stack.pop();
                            onStack.remove(w);
                            scc.add(w);
                        } while (!w.equals(frame.node));
                        result.add(scc);
                    }
                    Frame parent = work.peek();
                    if (parent != null) {
                        lowlink.put(parent.node, Math.min(lowlink.get(parent.node), lowlink.get(frame.node)));
                    }
                }
            }
        }

        private record Frame(String node, java.util.Iterator<String> successors) {
        }
    }
}
