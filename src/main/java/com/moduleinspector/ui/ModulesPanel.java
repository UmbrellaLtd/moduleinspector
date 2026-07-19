package com.moduleinspector.ui;

import com.moduleinspector.analysis.Inspection;
import com.moduleinspector.model.Component;
import com.moduleinspector.model.Module;
import com.moduleinspector.model.ProjectModel;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** Browses components and their modules; shows dependencies and dependents of the selection. */
class ModulesPanel extends JPanel {

    private final JTree tree = new JTree(new DefaultMutableTreeNode("No project loaded"));
    private final JTextArea details = new JTextArea();
    private ProjectModel model;

    ModulesPanel() {
        super(new BorderLayout());
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.addTreeSelectionListener(e -> showDetails());

        details.setEditable(false);
        details.setLineWrap(false);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(tree), new JScrollPane(details));
        split.setResizeWeight(0.4);
        add(split, BorderLayout.CENTER);
    }

    void update(Inspection inspection) {
        this.model = inspection.model();
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(
                model.root().getFileName() + " (" + model.modules().size() + " modules, "
                        + model.components().size() + " components)");

        List<Component> components = new ArrayList<>(model.components());
        components.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        for (Component component : components) {
            DefaultMutableTreeNode compNode = new DefaultMutableTreeNode(
                    component.name() + " (" + component.modules().size() + ")");
            List<Module> modules = new ArrayList<>(component.modules());
            modules.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
            for (Module module : modules) {
                compNode.add(new DefaultMutableTreeNode(new ModuleRef(module)));
            }
            root.add(compNode);
        }
        tree.setModel(new DefaultTreeModel(root));
        expandFirstLevel(root);
        details.setText("");
    }

    private void expandFirstLevel(DefaultMutableTreeNode root) {
        tree.expandPath(new TreePath(root.getPath()));
    }

    private void showDetails() {
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
        if (node == null || !(node.getUserObject() instanceof ModuleRef ref) || model == null) {
            return;
        }
        Module module = ref.module();
        StringBuilder sb = new StringBuilder();
        sb.append("Module:     ").append(module.name()).append('\n');
        sb.append("Path:       ").append(module.path()).append('\n');
        sb.append("Component:  ").append(module.component()).append('\n');
        sb.append("Role:       ").append(module.role()).append('\n');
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

    private String roleSuffix(String path) {
        Module m = model.module(path);
        return m != null ? " (" + m.role() + ")" : "";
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

    /** Wrapper so a tree node can render a module by name while keeping the model reference. */
    private record ModuleRef(Module module) {
        @Override
        public String toString() {
            return module.name() + "  [" + module.role() + "]";
        }
    }
}
