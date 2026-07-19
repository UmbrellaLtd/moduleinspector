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

/** Shows the collapsed component dependency graph as a tree: each component and what it depends on. */
class ComponentGraphPanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));

    ComponentGraphPanel() {
        super(new BorderLayout());
        add(new JScrollPane(tree), BorderLayout.CENTER);
    }

    void update(Inspection inspection) {
        ComponentGraph graph = inspection.componentGraph();
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(
                "Component graph (" + graph.components().size() + " components)");

        List<String> components = new ArrayList<>(graph.components());
        components.sort(String::compareToIgnoreCase);
        for (String component : components) {
            List<String> targets = new ArrayList<>(graph.successors(component));
            targets.sort(String::compareToIgnoreCase);
            DefaultMutableTreeNode compNode = new DefaultMutableTreeNode(
                    component + "  → " + targets.size() + " component(s)");
            for (String target : targets) {
                List<ModuleEdge> causes = graph.causes(component, target);
                DefaultMutableTreeNode targetNode = new DefaultMutableTreeNode(
                        "→ " + target + "  (" + causes.size() + " module edge(s))");
                for (ModuleEdge cause : causes) {
                    targetNode.add(new DefaultMutableTreeNode(cause.toString()));
                }
                compNode.add(targetNode);
            }
            root.add(compNode);
        }
        tree.setModel(new DefaultTreeModel(root));
        tree.expandPath(new TreePath(root.getPath()));
    }
}
