package com.moduleinspector.ui;

import com.moduleinspector.analysis.Cycle;
import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.analysis.ModuleEdge;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
            int i = 1;
            for (Cycle cycle : cycles) {
                String label = "Cycle " + i++ + ": " + String.join(" ↔ ", cycle.components())
                        + "  (" + cycle.size() + " components)";
                DefaultMutableTreeNode cycleNode = new DefaultMutableTreeNode(new CycleRef(cycle, label));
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

    private void showCyclePopup(Cycle cycle) {
        List<ModuleEdge> hops = cycle.path().isEmpty() ? cycle.edges() : cycle.path();
        StringBuilder sb = new StringBuilder();
        for (ModuleEdge hop : hops) {
            sb.append(moduleName(hop.fromPath()))
                    .append(" depends on ")
                    .append(moduleName(hop.toPath()))
                    .append('\n');
        }
        String text = sb.toString().stripTrailing();

        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, area.getFont().getSize()));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(preferredViewport(area, text));

        String title = "Cycle: " + String.join(" → ", cycle.components())
                + " → " + cycle.components().get(0);

        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(true);
        dialog.getContentPane().add(scroll, BorderLayout.CENTER);

        JButton close = new JButton("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(close);
        dialog.getContentPane().add(south, BorderLayout.SOUTH);

        dialog.pack();
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        dialog.setSize(Math.min(dialog.getWidth(), (int) (screen.width * 0.9)),
                Math.min(dialog.getHeight(), (int) (screen.height * 0.85)));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /**
     * A viewport size that fits the widest line so no horizontal scrollbar appears, capped so the
     * dialog stays within 90% of the screen width (and a sensible height).
     */
    private static Dimension preferredViewport(JTextArea area, String text) {
        FontMetrics fm = area.getFontMetrics(area.getFont());
        String[] lines = text.isEmpty() ? new String[]{""} : text.split("\n", -1);
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, fm.stringWidth(line));
        }
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int maxWidth = (int) (screen.width * 0.9);
        int maxHeight = (int) (screen.height * 0.8);
        int width = Math.min(Math.max(widest + 60, 320), maxWidth); // +60: text insets + scrollbar room
        int height = Math.min(lines.length * fm.getHeight() + 24, maxHeight);
        return new Dimension(width, height);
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
