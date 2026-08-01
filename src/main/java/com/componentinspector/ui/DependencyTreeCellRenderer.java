package com.componentinspector.ui;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.Component;
import java.awt.Font;

/** Renders {@link DependencyRef} nodes in italic when they represent a transitive dependency. */
class DependencyTreeCellRenderer extends DefaultTreeCellRenderer {

    @Override
    public Component getTreeCellRendererComponent(JTree tree, Object value, boolean selected,
            boolean expanded, boolean leaf, int row, boolean hasFocus) {
        super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
        boolean transitive = value instanceof DefaultMutableTreeNode node
                && node.getUserObject() instanceof DependencyRef ref
                && ref.transitive();
        Font base = tree.getFont();
        if (base != null) {
            setFont(base.deriveFont(transitive ? Font.ITALIC : Font.PLAIN));
        }
        return this;
    }
}
