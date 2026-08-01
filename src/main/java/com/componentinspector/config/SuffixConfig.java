package com.componentinspector.config;

import com.componentinspector.model.ModuleRole;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps module-name suffixes to architectural {@link ModuleRole}s and derives a module's
 * component/suffix/role from its name. New projects are seeded with {@link #defaults()}.
 */
public final class SuffixConfig {

    /** Result of interpreting a module name against the configured suffixes. */
    public record Naming(String component, String suffix, ModuleRole role) {
    }

    private final Map<String, ModuleRole> suffixToRole;

    public SuffixConfig(Map<String, ModuleRole> suffixToRole) {
        this.suffixToRole = new LinkedHashMap<>(suffixToRole);
    }

    /** The default suffix set applied to every new project. */
    public static SuffixConfig defaults() {
        Map<String, ModuleRole> map = new LinkedHashMap<>();
        map.put("api", ModuleRole.API);
        map.put("impl", ModuleRole.IMPL);
        map.put("spi", ModuleRole.SPI);
        map.put("domain", ModuleRole.DOMAIN);
        map.put("model", ModuleRole.DOMAIN);
        map.put("testhelper", ModuleRole.TESTHELPER);
        return new SuffixConfig(map);
    }

    /** Live view of the suffix→role mappings (insertion-ordered). */
    public Map<String, ModuleRole> mappings() {
        return suffixToRole;
    }

    public ModuleRole roleForSuffix(String suffix) {
        return suffixToRole.getOrDefault(suffix, ModuleRole.UNKNOWN);
    }

    /**
     * Derives the component, suffix and role for a module name. Each configured suffix is
     * tested against the name as {@code -<suffix>}, so multi-segment suffixes (e.g.
     * {@code api-spi-shared}) match; the longest matching suffix wins so that a more
     * specific suffix takes precedence over a shorter one that also matches. If nothing
     * matches, the whole name is its own component with role {@link ModuleRole#UNKNOWN}.
     */
    public Naming naming(String moduleName) {
        String bestSuffix = null;
        for (String suffix : suffixToRole.keySet()) {
            // Require a non-empty component prefix before "-<suffix>".
            if (moduleName.length() > suffix.length() + 1 && moduleName.endsWith("-" + suffix)) {
                if (bestSuffix == null || suffix.length() > bestSuffix.length()) {
                    bestSuffix = suffix;
                }
            }
        }
        if (bestSuffix != null) {
            String component = moduleName.substring(0, moduleName.length() - bestSuffix.length() - 1);
            return new Naming(component, bestSuffix, suffixToRole.get(bestSuffix));
        }
        return new Naming(moduleName, null, ModuleRole.UNKNOWN);
    }
}
