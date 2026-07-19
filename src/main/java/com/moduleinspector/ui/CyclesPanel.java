package com.moduleinspector.ui;

import com.moduleinspector.analysis.Cycle;
import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.ModuleEdge;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.util.List;

/** Lists detected component-level cycles, each expandable to the module edges that cause it. */
class CyclesPanel extends JPanel {

    private final JLabel summary = new JLabel("No project loaded");
    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));

    CyclesPanel() {
        super(new BorderLayout());
        summary.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(summary, BorderLayout.NORTH);
        add(new JScrollPane(tree), BorderLayout.CENTER);
    }

    void update(Inspection inspection) {
        List<Cycle> cycles = inspection.cycles();
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("Component cycles");

        String ignoredNote = inspection.ignoredComponents().isEmpty()
                ? ""
                : "  (ignoring " + inspection.ignoredComponents().size() + " component(s): "
                        + String.join(", ", new java.util.TreeSet<>(inspection.ignoredComponents())) + ")";

        if (cycles.isEmpty()) {
            summary.setText("No component-level cycles found." + ignoredNote);
            summary.setForeground(new Color(0, 128, 0));
        } else {
            summary.setText(cycles.size() + " component-level cycle(s) found — these should be broken."
                    + ignoredNote);
            summary.setForeground(Color.RED.darker());
            int i = 1;
            for (Cycle cycle : cycles) {
                DefaultMutableTreeNode cycleNode = new DefaultMutableTreeNode(
                        "Cycle " + i++ + ": " + String.join(" ↔ ", cycle.components())
                                + "  (" + cycle.size() + " components)");
                for (ModuleEdge edge : cycle.edges()) {
                    cycleNode.add(new DefaultMutableTreeNode(edge.toString()));
                }
                root.add(cycleNode);
            }
        }
        tree.setModel(new DefaultTreeModel(root));
        for (int r = 0; r < tree.getRowCount(); r++) {
            tree.expandRow(r);
        }
    }
}
