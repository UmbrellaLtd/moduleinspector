package com.componentinspector.config;

import com.componentinspector.model.ModuleRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SuffixConfigTest {

    private final SuffixConfig config = SuffixConfig.defaults();

    @Test
    void derivesComponentAndRoleForKnownSuffix() {
        SuffixConfig.Naming naming = config.naming("core-api");
        assertEquals("core", naming.component());
        assertEquals("api", naming.suffix());
        assertEquals(ModuleRole.API, naming.role());
    }

    @Test
    void modelSuffixMapsToDomainRole() {
        SuffixConfig.Naming naming = config.naming("billing-model");
        assertEquals("billing", naming.component());
        assertEquals(ModuleRole.DOMAIN, naming.role());
    }

    @Test
    void multiSegmentComponentNameKeepsPrefix() {
        SuffixConfig.Naming naming = config.naming("foo-bar-impl");
        assertEquals("foo-bar", naming.component());
        assertEquals(ModuleRole.IMPL, naming.role());
    }

    @Test
    void matchesMultiSegmentSuffix() {
        SuffixConfig config = SuffixConfig.defaults();
        config.mappings().put("api-spi-shared", ModuleRole.API);

        SuffixConfig.Naming naming = config.naming("core-api-spi-shared");
        assertEquals("core", naming.component());
        assertEquals("api-spi-shared", naming.suffix());
        assertEquals(ModuleRole.API, naming.role());
    }

    @Test
    void longestMatchingSuffixWins() {
        SuffixConfig config = SuffixConfig.defaults();
        config.mappings().put("shared", ModuleRole.DOMAIN);
        config.mappings().put("api-spi-shared", ModuleRole.API);

        SuffixConfig.Naming naming = config.naming("core-api-spi-shared");
        assertEquals("core", naming.component(), "the more specific suffix should win");
        assertEquals("api-spi-shared", naming.suffix());
        assertEquals(ModuleRole.API, naming.role());
    }

    @Test
    void unknownSuffixIsTreatedAsStandaloneUtility() {
        SuffixConfig.Naming naming = config.naming("commons-lang3");
        assertEquals("commons-lang3", naming.component());
        assertNull(naming.suffix());
        assertEquals(ModuleRole.UNKNOWN, naming.role());
    }

    @Test
    void nameWithoutDashIsUnknown() {
        SuffixConfig.Naming naming = config.naming("utils");
        assertEquals("utils", naming.component());
        assertEquals(ModuleRole.UNKNOWN, naming.role());
    }
}
