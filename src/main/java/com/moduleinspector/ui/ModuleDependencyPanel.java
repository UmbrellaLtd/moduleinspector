package com.moduleinspector.ui;

import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.model.Module;
import com.moduleinspector.model.ProjectModel;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lists every module as a tree. In the default (forward) direction each module lists the
 * modules it depends on; in the reversed direction each module lists the modules that depend
 * on it. A filter field restricts the top-level module nodes to those whose name contains the
 * entered text (case-insensitive), matching the component-dependency tabs.
 */
class ModuleDependencyPanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));
    private final JTextField filterField = new JTextField();
    private final boolean reversed;
    private ProjectModel model;

    ModuleDependencyPanel(boolean reversed) {
        super(new BorderLayout());
        this.reversed = reversed;

        JButton clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> filterField.setText(""));
        JPanel filterBar = new JPanel(new BorderLayout(6, 0));
        filterBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        filterBar.add(new JLabel("Filter modules:"), BorderLayout.WEST);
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
        this.model = inspection.model();
        rebuild();
    }

    private void rebuild() {
        if (model == null) {
            tree.setModel(new DefaultTreeModel(new DefaultMutableTreeNode("No project loaded")));
            return;
        }
        String filter = filterField.getText().trim().toLowerCase();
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

            List<String> related = reversed
                    ? new ArrayList<>(dependents.getOrDefault(module.path(), List.of()))
                    : new ArrayList<>(module.dependencies());
            related.sort(String::compareToIgnoreCase);

            DefaultMutableTreeNode moduleNode = new DefaultMutableTreeNode(
                    label(module) + "  " + arrow + " " + related.size() + " module(s)");
            for (String path : related) {
                Module other = model.module(path);
                String text = other != null ? label(other) : path;
                moduleNode.add(new DefaultMutableTreeNode(arrow + " " + text));
            }
            root.add(moduleNode);
        }

        root.setUserObject((reversed ? "Reversed module dependencies" : "Module dependencies") + " ("
                + (filter.isEmpty() ? total + " modules)" : shown + " of " + total + " modules)"));

        tree.setModel(new DefaultTreeModel(root));
        tree.expandPath(new TreePath(root.getPath()));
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

    private static String label(Module module) {
        return module.name() + " [" + module.role().getName() + "]";
    }
}
