package com.moduleinspector.model;

/**
 * The architectural role a module plays within its component. A role is derived
 * from a module's suffix via the per-project suffix configuration; several
 * suffixes may map to the same role (e.g. {@code model} maps to {@link #DOMAIN}).
 */
public enum ModuleRole {
    API,
    IMPL,
    SPI,
    DOMAIN,
    TESTHELPER,
    /** A module whose name has no known suffix — treated as a low-level utility / standalone module. */
    UNKNOWN
}
