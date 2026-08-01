package com.componentinspector.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Top-level persisted application state: the set of known projects (keyed by root
 * path) and the most-recently-opened project path.
 */
public final class AppConfig {

    private List<ProjectConfig> projects = new ArrayList<>();
    private String lastOpenedPath;

    public List<ProjectConfig> projects() {
        if (projects == null) {
            projects = new ArrayList<>();
        }
        return projects;
    }

    public String lastOpenedPath() {
        return lastOpenedPath;
    }

    public void setLastOpenedPath(String lastOpenedPath) {
        this.lastOpenedPath = lastOpenedPath;
    }

    /** Returns the config for the given root path, or {@code null} if unknown. */
    public ProjectConfig findByRoot(String rootPath) {
        for (ProjectConfig project : projects()) {
            if (project.rootPath() != null && project.rootPath().equals(rootPath)) {
                return project;
            }
        }
        return null;
    }

    /** Adds or replaces the config for its root path. */
    public void put(ProjectConfig config) {
        ProjectConfig existing = findByRoot(config.rootPath());
        if (existing != null) {
            projects().remove(existing);
        }
        projects().add(config);
    }
}
