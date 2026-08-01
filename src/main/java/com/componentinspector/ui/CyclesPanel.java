package com.componentinspector.ui;

import com.componentinspector.analysis.Cycle;
import com.componentinspector.analysis.Inspection;
import com.componentinspector.analysis.ModuleEdge;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Lists detected component-level cycles, each expandable to the module edges that cause it.
 * Double-clicking a cycle opens a pop-up describing the cycle as an ordered walk of module
 * dependencies, one hop per line.
 */
class CyclesPanel extends JPanel {

    private final JLabel summary = new JLabel("No project loaded");
    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));

    CyclesPanel() {
        super(new BorderLayout());
        summary.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(summary, BorderLayout.NORTH);
        add(new JScrollPane(tree), BorderLayout.CENTER);

        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Cycle cycle = cycleAt(e);
                    if (cycle != null) {
                        showCyclePopup(cycle);
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowContextMenu(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowContextMenu(e);
            }
        });
    }

    /** Returns the cycle for the tree node under the mouse event, or {@code null} if none. */
    private Cycle cycleAt(MouseEvent e) {
        TreePath path = tree.getPathForLocation(e.getX(), e.getY());
        if (path != null
                && path.getLastPathComponent() instanceof DefaultMutableTreeNode node
                && node.getUserObject() instanceof CycleRef ref) {
            return ref.cycle();
        }
        return null;
    }

    private void maybeShowContextMenu(MouseEvent e) {
        if (!e.isPopupTrigger()) {
            return;
        }
        Cycle cycle = cycleAt(e);
        if (cycle == null) {
            return;
        }
        tree.setSelectionPath(tree.getPathForLocation(e.getX(), e.getY()));
        JPopupMenu menu = new JPopupMenu();
        JMenuItem showPath = new JMenuItem("Show cycle path");
        showPath.addActionListener(a -> showCyclePopup(cycle));
        menu.add(showPath);
        menu.show(tree, e.getX(), e.getY());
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
                    + "  Double-click a cycle for details." + ignoredNote);
            summary.setForeground(Color.RED.darker());
            for (Cycle cycle : cycles) {
                List<String> hops = hopDescriptions(cycle);
                DefaultMutableTreeNode cycleNode =
                        new DefaultMutableTreeNode(new CycleRef(cycle, String.join(", ", hops)));
                for (String hop : hops) {
                    cycleNode.add(new DefaultMutableTreeNode(hop));
                }
                root.add(cycleNode);
            }
        }
        tree.setModel(new DefaultTreeModel(root));
        for (int r = 0; r < tree.getRowCount(); r++) {
            tree.expandRow(r);
        }
    }

    private void showCyclePopup(Cycle cycle) {
        String title = "Cycle: " + String.join(" → ", cycle.components())
                + " → " + cycle.components().get(0);
        ScrollableTextDialog.show(this, title, String.join("\n", hopDescriptions(cycle)));
    }

    /** One "X depends on Y" description per hop of the cycle's representative path. */
    private List<String> hopDescriptions(Cycle cycle) {
        List<ModuleEdge> hops = cycle.path().isEmpty() ? cycle.edges() : cycle.path();
        List<String> descriptions = new ArrayList<>();
        for (ModuleEdge hop : hops) {
            descriptions.add(moduleName(hop.fromPath()) + " depends on " + moduleName(hop.toPath()));
        }
        return descriptions;
    }

    /** The module name is the last {@code :}-separated segment of the Gradle path. */
    private static String moduleName(String path) {
        int colon = path.lastIndexOf(':');
        return colon >= 0 ? path.substring(colon + 1) : path;
    }

    /** Tree user-object for a cycle node: renders {@code label}, carries the {@link Cycle}. */
    private record CycleRef(Cycle cycle, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
