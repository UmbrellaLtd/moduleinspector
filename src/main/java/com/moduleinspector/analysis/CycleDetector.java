package com.moduleinspector.analysis;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
            cycles.add(new Cycle(List.copyOf(scc), edges));
        }
        return cycles;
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
