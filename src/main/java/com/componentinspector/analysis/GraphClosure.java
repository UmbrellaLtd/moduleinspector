package com.componentinspector.analysis;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;

/** Graph reachability helper shared by the dependency views. */
public final class GraphClosure {

    private GraphClosure() {
    }

    /**
     * Returns every node reachable from {@code start} by following {@code neighbors} transitively,
     * excluding {@code start} itself. Safe on cyclic graphs (each node is visited once).
     */
    public static Set<String> reachable(String start, Function<String, Collection<String>> neighbors) {
        Set<String> reached = new LinkedHashSet<>();
        Deque<String> stack = new ArrayDeque<>(neighbors.apply(start));
        while (!stack.isEmpty()) {
            String node = stack.pop();
            if (node.equals(start) || !reached.add(node)) {
                continue;
            }
            for (String next : neighbors.apply(node)) {
                if (!next.equals(start) && !reached.contains(next)) {
                    stack.push(next);
                }
            }
        }
        return reached;
    }
}
