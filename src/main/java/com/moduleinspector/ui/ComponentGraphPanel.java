package com.moduleinspector.ui;

import com.moduleinspector.analysis.ComponentGraph;
import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.ModuleEdge;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows the collapsed component dependency graph as a tree. In the default (forward) direction
 * each component lists the components it depends on; in the reversed direction each component
 * lists the components that depend on it.
 */
class ComponentGraphPanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));
    private final boolean reversed;

    ComponentGraphPanel() {
        this(false);
    }

    ComponentGraphPanel(boolean reversed) {
        super(new BorderLayout());
        this.reversed = reversed;
        add(new JScrollPane(tree), BorderLayout.CENTER);
    }

    void update(Inspection inspection) {
        ComponentGraph graph = inspection.componentGraph();
        String rootLabel = (reversed ? "Reversed component graph" : "Component graph")
                + " (" + graph.components().size() + " components)";
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(rootLabel);

        String arrow = reversed ? "←" : "→";
        List<String> components = new ArrayList<>(graph.components());
        components.sort(String::compareToIgnoreCase);
        for (String component : components) {
            List<String> related = new ArrayList<>(
                    reversed ? graph.predecessors(component) : graph.successors(component));
            related.sort(String::compareToIgnoreCase);

            DefaultMutableTreeNode compNode = new DefaultMutableTreeNode(
                    component + "  " + arrow + " " + related.size() + " component(s)");
            for (String other : related) {
                // Forward: this component depends on `other`  (edge component -> other).
                // Reversed: `other` depends on this component (edge other -> component).
                List<ModuleEdge> causes = reversed
                        ? graph.causes(other, component)
                        : graph.causes(component, other);
                DefaultMutableTreeNode otherNode = new DefaultMutableTreeNode(
                        arrow + " " + other + "  (" + causes.size() + " module edge(s))");
                for (ModuleEdge cause : causes) {
                    otherNode.add(new DefaultMutableTreeNode(cause.toString()));
                }
                compNode.add(otherNode);
            }
            root.add(compNode);
        }
        tree.setModel(new DefaultTreeModel(root));
        tree.expandPath(new TreePath(root.getPath()));
    }
}
