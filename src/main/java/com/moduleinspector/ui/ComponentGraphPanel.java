package com.moduleinspector.ui;

import com.moduleinspector.analysis.ComponentGraph;
import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.ModuleEdge;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Shows the collapsed component dependency graph as a tree. In the default (forward) direction
 * each component lists the components it depends on; in the reversed direction each component
 * lists the components that depend on it. A filter field restricts the top-level component nodes
 * to those whose name contains the entered text (case-insensitive).
 */
class ComponentGraphPanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));
    private final JTextField filterField = new JTextField();
    private final boolean reversed;
    private Inspection inspection;

    ComponentGraphPanel() {
        this(false);
    }

    ComponentGraphPanel(boolean reversed) {
        super(new BorderLayout());
        this.reversed = reversed;

        JButton clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> filterField.setText(""));

        JPanel filterBar = new JPanel(new BorderLayout(6, 0));
        filterBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        filterBar.add(new JLabel("Filter components:"), BorderLayout.WEST);
        filterBar.add(filterField, BorderLayout.CENTER);
        filterBar.add(clearButton, BorderLayout.EAST);
        filterField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                rebuild();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuild();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuild();
            }
        });

        add(filterBar, BorderLayout.NORTH);
        add(new JScrollPane(tree), BorderLayout.CENTER);
    }

    void update(Inspection inspection) {
        this.inspection = inspection;
        rebuild();
    }

    private void rebuild() {
        if (inspection == null) {
            tree.setModel(new DefaultTreeModel(new DefaultMutableTreeNode("No project loaded")));
            return;
        }
        ComponentGraph graph = inspection.componentGraph();
        String filter = filterField.getText().trim().toLowerCase();
        String arrow = reversed ? "←" : "→";

        List<String> components = new ArrayList<>(graph.components());
        components.sort(String::compareToIgnoreCase);
        List<String> matching = new ArrayList<>();
        for (String component : components) {
            if (filter.isEmpty() || component.toLowerCase().contains(filter)) {
                matching.add(component);
            }
        }

        String rootLabel = (reversed ? "Reversed component dependencies" : "Component dependencies") + " ("
                + (filter.isEmpty()
                        ? components.size() + " components)"
                        : matching.size() + " of " + components.size() + " components)");
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(rootLabel);

        for (String component : matching) {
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
