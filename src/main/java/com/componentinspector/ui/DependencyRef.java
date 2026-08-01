package com.componentinspector.ui;

/**
 * Tree user-object for a dependency entry. Renders as {@link #text}; {@link #transitive} tells
 * {@link DependencyTreeCellRenderer} whether to draw it in italic (transitive) or normal (direct).
 *
 * <p>For transitive <em>module</em> entries, {@link #fromPath} and {@link #toPath} carry the
 * depender and dependee module paths so the include paths between them can be listed on demand;
 * they are {@code null} for direct entries and for component entries.
 */
record DependencyRef(String text, boolean transitive, String fromPath, String toPath) {

    DependencyRef(String text, boolean transitive) {
        this(text, transitive, null, null);
    }

    /** Whether this entry carries the depender/dependee needed to list transitive include paths. */
    boolean hasPathInfo() {
        return fromPath != null && toPath != null;
    }

    @Override
    public String toString() {
        return text;
    }
}
