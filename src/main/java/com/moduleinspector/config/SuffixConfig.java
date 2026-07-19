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
     * Derives the component, suffix and role for a module name. The suffix is the
     * trailing {@code -}-separated token when it matches a known suffix; otherwise
     * the whole name is treated as its own component with role {@link Role#UNKNOWN}.
     */
    public Naming naming(String moduleName) {
        int dash = moduleName.lastIndexOf('-');
        if (dash > 0 && dash < moduleName.length() - 1) {
            String candidate = moduleName.substring(dash + 1);
            Role role = suffixToRole.get(candidate);
            if (role != null) {
                return new Naming(moduleName.substring(0, dash), candidate, role);
            }
        }
        return new Naming(moduleName, null, Role.UNKNOWN);
    }
}
