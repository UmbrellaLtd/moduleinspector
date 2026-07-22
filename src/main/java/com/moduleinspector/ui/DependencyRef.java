package com.moduleinspector.ui;

/**
 * Tree user-object for a dependency entry. Renders as {@link #text}; {@link #transitive} tells
 * {@link DependencyTreeCellRenderer} whether to draw it in italic (transitive) or normal (direct).
 */
record DependencyRef(String text, boolean transitive) {

    @Override
    public String toString() {
        return text;
    }
}
