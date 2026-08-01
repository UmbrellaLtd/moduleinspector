package com.componentinspector.ui;

import com.componentinspector.analysis.ComponentGraph;
import com.componentinspector.analysis.Inspection;
import com.componentinspector.model.Component;
import com.componentinspector.model.Module;
import com.componentinspector.model.ProjectModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Browses components and their modules; shows dependencies and dependents of the selection.
 * A filter field restricts the tree to modules whose name contains the entered text
 * (case-insensitive); a component is shown when it has at least one matching module.
 */
class ModulesPanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));
    private final JTextArea details = new JTextArea();
    private final JTextField filterField = new JTextField();
    private ProjectModel model;
    private ComponentGraph componentGraph;

    ModulesPanel() {
        super(new BorderLayout());
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.addTreeSelectionListener(e -> showDetails());

        details.setEditable(false);
        details.setLineWrap(false);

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
                rebuildTree();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                rebuildTree();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                rebuildTree();
            }
        });

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(tree), new JScrollPane(details));
        split.setResizeWeight(0.4);
        add(filterBar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
    }

    void update(Inspection inspection) {
        this.model = inspection.model();
        this.componentGraph = inspection.componentGraph();
        rebuildTree();
        details.setText("");
    }

    private void rebuildTree() {
        if (model == null) {
            tree.setModel(new DefaultTreeModel(new DefaultMutableTreeNode("No project loaded")));
            return;
        }
        String filter = filterField.getText().trim().toLowerCase();

        List<Component> components = new ArrayList<>(model.components());
        components.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));

        DefaultMutableTreeNode root = new DefaultMutableTreeNode("");
        int shownModules = 0;
        for (Component component : components) {
            List<Module> modules = new ArrayList<>(component.modules());
            modules.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
            List<Module> matching = new ArrayList<>();
            for (Module module : modules) {
                if (filter.isEmpty() || module.name().toLowerCase().contains(filter)) {
                    matching.add(module);
                }
            }
            if (matching.isEmpty()) {
                continue;
            }
            shownModules += matching.size();
            DefaultMutableTreeNode compNode = new DefaultMutableTreeNode(
                    new ComponentRef(component.name(), matching.size()));
            for (Module module : matching) {
                compNode.add(new DefaultMutableTreeNode(new ModuleRef(module)));
            }
            root.add(compNode);
        }

        int totalModules = model.modules().size();
        root.setUserObject(model.root().getFileName() + " ("
                + (filter.isEmpty()
                        ? totalModules + " modules, " + model.components().size() + " components)"
                        : shownModules + " of " + totalModules + " modules)"));

        tree.setModel(new DefaultTreeModel(root));
        if (filter.isEmpty()) {
            tree.expandPath(new TreePath(root.getPath()));
        } else {
            for (int r = 0; r < tree.getRowCount(); r++) {
                tree.expandRow(r);
            }
        }
    }

    private void showDetails() {
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
        if (node == null || model == null) {
            return;
        }
        if (node.getUserObject() instanceof ModuleRef ref) {
            showModuleDetails(ref.module());
        } else if (node.getUserObject() instanceof ComponentRef comp) {
            showComponentDetails(comp.name());
        }
    }

    private void showModuleDetails(Module module) {
        StringBuilder sb = new StringBuilder();
        sb.append("Module:     ").append(module.name()).append('\n');
        sb.append("Path:       ").append(module.path()).append('\n');
        sb.append("Component:  ").append(module.component()).append('\n');
        sb.append("Role:       ").append(module.role().getName()).append('\n');
        sb.append("Directory:  ").append(module.directory()).append("\n\n");

        sb.append("Depends on (").append(module.dependencies().size()).append("):\n");
        if (module.dependencies().isEmpty()) {
            sb.append("  (none)\n");
        } else {
            module.dependencies().stream().sorted()
                    .forEach(d -> sb.append("  → ").append(d).append(roleSuffix(d)).append('\n'));
        }

        List<String> dependents = dependentsOf(module);
        sb.append("\nDepended on by (").append(dependents.size()).append("):\n");
        if (dependents.isEmpty()) {
            sb.append("  (none)\n");
        } else {
            dependents.forEach(d -> sb.append("  ← ").append(d).append(roleSuffix(d)).append('\n'));
        }

        details.setText(sb.toString());
        details.setCaretPosition(0);
    }

    private void showComponentDetails(String componentName) {
        Component component = model.component(componentName);
        if (component == null) {
            return;
        }
        List<Module> modules = new ArrayList<>(component.modules());
        modules.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));

        StringBuilder sb = new StringBuilder();
        sb.append("Component:  ").append(componentName).append("\n\n");
        sb.append("Modules (").append(modules.size()).append("):\n");
        for (Module module : modules) {
            sb.append("  * ").append(module.name()).append(" [").append(module.role().getName()).append("]\n");
        }

        // Union of the modules' dependencies, excluding dependencies within this component.
        List<Module> deps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Module module : modules) {
            for (String dep : module.dependencies()) {
                Module target = model.module(dep);
                if (target != null && !target.component().equals(componentName) && seen.add(dep)) {
                    deps.add(target);
                }
            }
        }
        deps.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        sb.append("\nDepends on (union of module dependencies, ").append(deps.size()).append("):\n");
        if (deps.isEmpty()) {
            sb.append("  (none)\n");
        } else {
            for (Module target : deps) {
                sb.append("  → ").append(target.name()).append(" [").append(target.role().getName())
                        .append("]  (").append(target.component()).append(")\n");
            }
        }

        // Components that depend on this component (reverse component dependencies).
        List<String> dependents = componentGraph == null
                ? new ArrayList<>()
                : new ArrayList<>(componentGraph.predecessors(componentName));
        dependents.sort(String::compareToIgnoreCase);
        sb.append("\nDepended on by component(s) (").append(dependents.size()).append("):\n");
        if (dependents.isEmpty()) {
            sb.append("  (none)\n");
        } else {
            for (String other : dependents) {
                sb.append("  ← ").append(other).append('\n');
            }
        }

        details.setText(sb.toString());
        details.setCaretPosition(0);
    }

    private String roleSuffix(String path) {
        Module m = model.module(path);
        return m != null ? " (" + m.role().getName() + ")" : "";
    }

    private List<String> dependentsOf(Module target) {
        List<String> result = new ArrayList<>();
        for (Module m : model.modules()) {
            if (m.dependencies().contains(target.path())) {
                result.add(m.path());
            }
        }
        result.sort(String::compareTo);
        return result;
    }

    /** Tree user-object for a component node: renders "name (count)", carries the component name. */
    private record ComponentRef(String name, int shownModules) {
        @Override
        public String toString() {
            return name + " (" + shownModules + ")";
        }
    }

    /** Wrapper so a tree node can render a module by name while keeping the model reference. */
    private record ModuleRef(Module module) {
        @Override
        public String toString() {
            return module.name() + "  [" + module.role().getName() + "]";
        }
    }
}
