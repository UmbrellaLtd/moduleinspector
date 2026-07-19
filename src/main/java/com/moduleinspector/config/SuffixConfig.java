package com.moduleinspector.config;

import com.moduleinspector.model.Role;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maps module-name suffixes to architectural {@link Role}s and derives a module's
 * component/suffix/role from its name. New projects are seeded with {@link #defaults()}.
 */
public final class SuffixConfig {

    /** Result of interpreting a module name against the configured suffixes. */
    public record Naming(String component, String suffix, Role role) {
    }

    private final Map<String, Role> suffixToRole;

    public SuffixConfig(Map<String, Role> suffixToRole) {
        this.suffixToRole = new LinkedHashMap<>(suffixToRole);
    }

    /** The default suffix set applied to every new project. */
    public static SuffixConfig defaults() {
        Map<String, Role> map = new LinkedHashMap<>();
        map.put("api", Role.API);
        map.put("impl", Role.IMPL);
        map.put("spi", Role.SPI);
        map.put("domain", Role.DOMAIN);
        map.put("model", Role.DOMAIN);
        map.put("testhelper", Role.TESTHELPER);
        return new SuffixConfig(map);
    }

    /** Live view of the suffix→role mappings (insertion-ordered). */
    public Map<String, Role> mappings() {
        return suffixToRole;
    }

    public Role roleForSuffix(String suffix) {
        return suffixToRole.getOrDefault(suffix, Role.UNKNOWN);
    }

    /**
     * Derives the component, suffix and role for a module name. Each configured suffix is
     * tested against the name as {@code -<suffix>}, so multi-segment suffixes (e.g.
     * {@code api-spi-shared}) match; the longest matching suffix wins so that a more
     * specific suffix takes precedence over a shorter one that also matches. If nothing
     * matches, the whole name is its own component with role {@link Role#UNKNOWN}.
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
        return new Naming(moduleName, null, Role.UNKNOWN);
    }
}
