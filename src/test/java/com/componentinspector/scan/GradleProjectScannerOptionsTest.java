package com.componentinspector.scan;

import com.componentinspector.config.ScanOptions;
import com.componentinspector.config.SuffixConfig;
import com.componentinspector.model.Module;
import com.componentinspector.model.ProjectModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradleProjectScannerOptionsTest {

    @TempDir
    Path root;

    @BeforeEach
    void writeProject() throws IOException {
        write("settings.gradle", "include ':core-api', ':core-impl', ':core-testhelper'\n");
        write("core-impl/build.gradle", """
                dependencies {
                    implementation project(':core-api')
                    testImplementation project(':core-testhelper')
                }
                """);
        write("core-testhelper/build.gradle", """
                dependencies {
                    implementation project(':core-impl')
                }
                """);
    }

    private void write(String relative, String content) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private ProjectModel scan(ScanOptions options) throws IOException {
        return new GradleProjectScanner(SuffixConfig.defaults(), options).scan(root);
    }

    private Set<String> names(ProjectModel model) {
        return model.modules().stream().map(Module::name).collect(Collectors.toSet());
    }

    @Test
    void defaultsSkipTestHelperModulesAndTestDependencies() throws IOException {
        ProjectModel model = scan(ScanOptions.defaults());
        assertEquals(Set.of("core-api", "core-impl"), names(model));
        assertNull(model.module(":core-testhelper"), "testhelper module excluded");
        assertEquals(Set.of(":core-api"), model.module(":core-impl").dependencies(),
                "test dependency on testhelper is dropped");
    }

    @Test
    void keepsEverythingWhenNothingSkipped() throws IOException {
        ProjectModel model = scan(new ScanOptions(false, false));
        assertEquals(Set.of("core-api", "core-impl", "core-testhelper"), names(model));
        assertTrue(model.module(":core-impl").dependencies().contains(":core-testhelper"));
        assertEquals(Set.of(":core-impl"), model.module(":core-testhelper").dependencies());
    }

    @Test
    void skipTestHelpersDropsEdgesIntoTestHelperEvenWhenTestDepsKept() throws IOException {
        ProjectModel model = scan(new ScanOptions(false, true));
        assertNull(model.module(":core-testhelper"));
        // The testImplementation edge points at an excluded module, so it is dropped too.
        assertFalse(model.module(":core-impl").dependencies().contains(":core-testhelper"));
        assertEquals(Set.of(":core-api"), model.module(":core-impl").dependencies());
    }

    @Test
    void skipTestDepsAloneKeepsTestHelperModuleButDropsTestEdge() throws IOException {
        ProjectModel model = scan(new ScanOptions(true, false));
        assertTrue(model.module(":core-testhelper") != null, "testhelper module kept");
        assertEquals(Set.of(":core-api"), model.module(":core-impl").dependencies(),
                "test dependency dropped by config filter");
        assertEquals(Set.of(":core-impl"), model.module(":core-testhelper").dependencies());
    }
}
