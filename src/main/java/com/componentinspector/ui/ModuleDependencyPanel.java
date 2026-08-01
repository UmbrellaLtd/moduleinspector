package com.componentinspector.ui;

import com.componentinspector.analysis.DependencyPaths;
import com.componentinspector.analysis.GraphClosure;
import com.componentinspector.analysis.Inspection;
import com.componentinspector.model.Module;
import com.componentinspector.model.ProjectModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lists every module as a tree. In the default (forward) direction each module lists the
 * modules it depends on; in the reversed direction each module lists the modules that depend
 * on it. A filter field restricts the top-level module nodes to those whose name contains the
 * entered text (case-insensitive). When "Include transitive" is checked, transitively reached
 * modules are also listed (in italic) in addition to the direct ones (in normal font).
 */
class ModuleDependencyPanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));
    private final JTextField filterField = new JTextField();
    private final JCheckBox includeTransitive = new JCheckBox("Include transitive");
    private final boolean reversed;
    private ProjectModel model;

    ModuleDependencyPanel(boolean reversed) {
        super(new BorderLayout());
        this.reversed = reversed;
        tree.setCellRenderer(new DependencyTreeCellRenderer());
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowContextMenu(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowContextMenu(e);
            }
        });

        JButton clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> filterField.setText(""));
        includeTransitive.addActionListener(e -> rebuild());

        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        east.add(clearButton);
        east.add(includeTransitive);

        JPanel filterBar = new JPanel(new BorderLayout(6, 0));
        filterBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        filterBar.add(new JLabel("Filter modules:"), BorderLayout.WEST);
        filterBar.add(filterField, BorderLayout.CENTER);
        filterBar.add(east, BorderLayout.EAST);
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
        this.model = inspection.model();
        rebuild();
    }

    private void rebuild() {
        if (model == null) {
            tree.setModel(new DefaultTreeModel(new DefaultMutableTreeNode("No project loaded")));
            return;
        }
        String filter = filterField.getText().trim().toLowerCase();
        boolean transitive = includeTransitive.isSelected();
        Map<String, List<String>> dependents = reversed ? buildDependents() : Map.of();

        List<Module> modules = new ArrayList<>(model.modules());
        modules.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));

        int total = modules.size();
        int shown = 0;
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("");
        String arrow = reversed ? "←" : "→";

        for (Module module : modules) {
            if (!filter.isEmpty() && !module.name().toLowerCase().contains(filter)) {
                continue;
            }
            shown++;

            List<String> direct = sorted(reversed
                    ? dependents.getOrDefault(module.path(), List.of())
                    : module.dependencies());
            List<String> transitiveOnly = transitive
                    ? sorted(minus(reachable(module.path(), dependents), direct, module.path()))
                    : List.of();

            DefaultMutableTreeNode moduleNode = new DefaultMutableTreeNode(
                    label(module) + "  " + arrow + " " + (direct.size() + transitiveOnly.size()) + " module(s)");
            for (String path : direct) {
                moduleNode.add(new DefaultMutableTreeNode(new DependencyRef(arrow + " " + labelFor(path), false)));
            }
            for (String path : transitiveOnly) {
                // The include path runs from the depender to the dependee (forward dependencies):
                // forward view = top module -> transitive dep; reversed view = transitive dependent -> top module.
                String from = reversed ? path : module.path();
                String to = reversed ? module.path() : path;
                long pathCount = DependencyPaths.count(from, to, this::directDependencies);
                String text = arrow + " " + labelFor(path) + " (" + pathCount + " paths)";
                moduleNode.add(new DefaultMutableTreeNode(new DependencyRef(text, true, from, to)));
            }
            root.add(moduleNode);
        }

        root.setUserObject((reversed ? "Reversed module dependencies" : "Module dependencies") + " ("
                + (filter.isEmpty() ? total + " modules)" : shown + " of " + total + " modules)"));

        tree.setModel(new DefaultTreeModel(root));
        tree.expandPath(new TreePath(root.getPath()));
    }

    private void maybeShowContextMenu(MouseEvent e) {
        if (!e.isPopupTrigger()) {
            return;
        }
        DependencyRef ref = refAt(e);
        if (ref == null || !ref.hasPathInfo()) {
            return; // only transitive module entries offer include paths
        }
        tree.setSelectionPath(tree.getPathForLocation(e.getX(), e.getY()));
        JPopupMenu menu = new JPopupMenu();
        JMenuItem item = new JMenuItem("Show transitive include paths");
        item.addActionListener(a -> showIncludePaths(ref));
        menu.add(item);
        menu.show(tree, e.getX(), e.getY());
    }

    private DependencyRef refAt(MouseEvent e) {
        TreePath path = tree.getPathForLocation(e.getX(), e.getY());
        if (path != null
                && path.getLastPathComponent() instanceof DefaultMutableTreeNode node
                && node.getUserObject() instanceof DependencyRef ref) {
            return ref;
        }
        return null;
    }

    private void showIncludePaths(DependencyRef ref) {
        DependencyPaths.Result result =
                DependencyPaths.find(ref.fromPath(), ref.toPath(), this::directDependencies);

        StringBuilder sb = new StringBuilder();
        for (List<String> path : result.paths()) {
            List<String> names = new ArrayList<>();
            for (String p : path) {
                names.add(nameOf(p));
            }
            sb.append(String.join("  →  ", names)).append('\n');
        }
        if (result.truncated()) {
            sb.append("\nOnly showing the first ").append(DependencyPaths.MAX_PATHS)
                    .append(" of ").append(result.totalCount()).append(" paths.");
        }

        String title = "Transitive include paths: " + nameOf(ref.fromPath()) + " → " + nameOf(ref.toPath());
        ScrollableTextDialog.show(this, title, sb.toString().stripTrailing());
    }

    private String nameOf(String path) {
        Module m = model.module(path);
        return m != null ? m.name() : path;
    }

    private Set<String> reachable(String path, Map<String, List<String>> dependents) {
        return reversed
                ? GraphClosure.reachable(path, p -> dependents.getOrDefault(p, List.of()))
                : GraphClosure.reachable(path, this::directDependencies);
    }

    private Collection<String> directDependencies(String path) {
        Module m = model.module(path);
        return m != null ? m.dependencies() : List.of();
    }

    /** Maps each module path to the paths of the modules that depend on it. */
    private Map<String, List<String>> buildDependents() {
        Map<String, List<String>> dependents = new LinkedHashMap<>();
        for (Module module : model.modules()) {
            for (String dep : module.dependencies()) {
                dependents.computeIfAbsent(dep, k -> new ArrayList<>()).add(module.path());
            }
        }
        return dependents;
    }

    private static List<String> minus(Set<String> all, List<String> direct, String self) {
        List<String> result = new ArrayList<>(all);
        result.removeAll(direct);
        result.remove(self);
        return result;
    }

    private static List<String> sorted(Collection<String> paths) {
        List<String> list = new ArrayList<>(paths);
        list.sort(String::compareToIgnoreCase);
        return list;
    }

    private String labelFor(String path) {
        Module m = model.module(path);
        return m != null ? label(m) : path;
    }

    private static String label(Module module) {
        return module.name() + " [" + module.role().getName() + "]";
    }
}
