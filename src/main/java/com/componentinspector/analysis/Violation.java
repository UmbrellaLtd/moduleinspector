package com.componentinspector.analysis;

import com.componentinspector.model.ModuleRole;

/**
 * A detected breach of an architectural rule, attached to the offending module
 * dependency edge.
 */
public record Violation(Rule rule, Severity severity, String fromPath, String toPath, String message) {

    public enum Severity {
        ERROR,
        WARNING,
        INFO
    }

    public enum Rule {
        IMPL_CONSUMED_ONLY_BY_TESTHELPER("A module of role " + ModuleRole.IMPL.getName() + " must only be consumed by tests or test-helpers"),
        DOMAIN_DEPENDS_ONLY_ON_DOMAIN_OR_UTIL("A module of role " + ModuleRole.DOMAIN.getName() + " must only depend on other " + ModuleRole.DOMAIN.getName() + " modules or simple util modules"),
        /*EOE*/;

        private final String description;

        Rule(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
