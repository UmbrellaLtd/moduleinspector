package com.componentinspector.model;

/**
 * The architectural role a module plays within its component. A role is derived
 * from a module's suffix via the per-project suffix configuration; several
 * suffixes may map to the same role (e.g. {@code model} maps to {@link #DOMAIN}).
 */
public enum ModuleRole {
    API("API"),
    IMPL("Impl"),
    SPI("SPI"),
    DOMAIN("Domain"),
    TESTHELPER("TestHelper"),
    /** A module whose name has no known suffix — treated as a low-level utility / standalone module. */
    UNKNOWN("UnknownModuleRole"),
    /*EOE*/;

    public final String name;

    ModuleRole(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
