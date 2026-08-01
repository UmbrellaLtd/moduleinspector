package com.componentinspector.scan;

import com.componentinspector.config.ScanOptions;
import com.componentinspector.config.SuffixConfig;
import com.componentinspector.model.Module;
import com.componentinspector.model.ProjectModel;
import com.componentinspector.model.ModuleRole;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradleProjectScannerTest {

    private ProjectModel scanSample() throws Exception {
        Path root = sampleRoot();
        // These tests verify parsing mechanics, including that test-compile deps are read,
        // so scan without skipping anything.
        return new GradleProjectScanner(SuffixConfig.defaults(), new ScanOptions(false, false)).scan(root);
    }

    private Path sampleRoot() throws URISyntaxException {
        return Path.of(getClass().getClassLoader().getResource("sample-project/settings.gradle").toURI())
                .getParent();
    }

    @Test
    void discoversAllIncludedModulesAndIgnoresCommentedOnes() throws Exception {
        ProjectModel model = scanSample();
        var names = model.modules().stream().map(Module::name).collect(Collectors.toSet());
        assertEquals(
                java.util.Set.of("core-api", "core-impl", "core-domain", "billing-api", "billing-impl", "commons"),
                names);
    }

    @Test
    void groupsModulesIntoComponents() throws Exception {
        ProjectModel model = scanSample();
        assertEquals(3, model.component("core").modules().size());
        assertEquals(2, model.component("billing").modules().size());
        assertEquals(1, model.component("commons").modules().size());
    }

    @Test
    void assignsRolesFromSuffixes() throws Exception {
        ProjectModel model = scanSample();
        assertEquals(ModuleRole.API, model.module(":core-api").role());
        assertEquals(ModuleRole.IMPL, model.module(":core-impl").role());
        assertEquals(ModuleRole.DOMAIN, model.module(":core-domain").role());
        assertEquals(ModuleRole.UNKNOWN, model.module(":commons").role());
    }

    @Test
    void recordsInternalProjectDependenciesOnly() throws Exception {
        ProjectModel model = scanSample();
        var coreImplDeps = model.module(":core-impl").dependencies();
        assertTrue(coreImplDeps.contains(":core-api"));
        assertTrue(coreImplDeps.contains(":core-domain"));
        assertTrue(coreImplDeps.contains(":commons"));
        assertEquals(3, coreImplDeps.size(), "external deps must be ignored");
    }

    @Test
    void resolvesTypeSafeProjectAccessors() throws Exception {
        ProjectModel model = scanSample();
        var coreApiDeps = model.module(":core-api").dependencies();
        assertTrue(coreApiDeps.contains(":core-domain"), "string project() ref");
        assertTrue(coreApiDeps.contains(":commons"), "projects.commons accessor ref");
        assertFalse(coreApiDeps.stream().anyMatch(d -> d.contains("gson")), "external dep ignored");
    }

    @Test
    void accessorForComputesNestedCamelCase() {
        assertEquals("projects.coreApi", GradleProjectScanner.accessorFor(":core-api"));
        assertEquals("projects.core.coreApi", GradleProjectScanner.accessorFor(":core:core-api"));
    }
}
