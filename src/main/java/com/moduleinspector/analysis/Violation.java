package com.moduleinspector.analysis;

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
        IMPL_CONSUMED_ONLY_BY_TESTHELPER,
        DOMAIN_DEPENDS_ONLY_ON_DOMAIN_OR_UTIL,
        SPI_CONSUMED_ONLY_BY_IMPL
    }
}
