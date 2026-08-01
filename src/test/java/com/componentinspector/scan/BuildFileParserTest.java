package com.componentinspector.scan;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildFileParserTest {

    private final BuildFileParser parser = new BuildFileParser();
    private final Map<String, String> accessors = Map.of(
            "projects.coreApi", ":core-api",
            "projects.coreRuntime", ":core-runtime");

    private Set<String> parse(String content, boolean skipTestDependencies) {
        return parser.parse(content, accessors, skipTestDependencies);
    }

    @Test
    void keepsCompileTimeConfigurations() {
        Set<String> deps = parse("""
                dependencies {
                    api project(':a-api')
                    implementation project(':b-impl')
                    compileOnly project(':c-spi')
                    testImplementation(project(":d-testhelper"))
                }
                """, false);
        assertEquals(Set.of(":a-api", ":b-impl", ":c-spi", ":d-testhelper"), deps);
    }

    @Test
    void dropsRuntimeOnlyConfigurations() {
        Set<String> deps = parse("""
                dependencies {
                    implementation project(':a-api')
                    runtimeOnly project(':b-impl')
                    testRuntimeOnly(project(":c-impl"))
                }
                """, false);
        assertTrue(deps.contains(":a-api"));
        assertFalse(deps.contains(":b-impl"), "runtimeOnly must be skipped");
        assertFalse(deps.contains(":c-impl"), "testRuntimeOnly must be skipped");
        assertEquals(1, deps.size());
    }

    @Test
    void dropsTestConfigurationsWhenRequested() {
        String content = """
                dependencies {
                    implementation project(':a-api')
                    testImplementation project(':b-testhelper')
                    testCompileOnly(project(":c-spi"))
                }
                """;
        assertEquals(Set.of(":a-api"), parse(content, true), "test deps skipped when requested");
        assertEquals(Set.of(":a-api", ":b-testhelper", ":c-spi"), parse(content, false),
                "test deps kept when not skipping");
    }

    @Test
    void recognisesConfiguredExtraTestSourceSets() {
        String content = """
                dependencies {
                    implementation project(':a-api')
                    integrationTestImplementation project(':b-testhelper')
                    functionalTestImplementation(project(":c-api"))
                }
                """;
        // Default (only "test"): integrationTest/functionalTest are NOT test configs, so kept.
        assertEquals(Set.of(":a-api", ":b-testhelper", ":c-api"),
                parser.parse(content, accessors, true, Set.of("test")));

        // Adding the extra source sets makes their deps count as test deps and get skipped.
        assertEquals(Set.of(":a-api"),
                parser.parse(content, accessors, true, Set.of("test", "integrationTest", "functionalTest")));
    }

    @Test
    void handlesKotlinCallFormForBothConfigs() {
        Set<String> deps = parse("""
                dependencies {
                    implementation(project(":a-api"))
                    runtimeOnly(project(":b-impl"))
                }
                """, false);
        assertEquals(Set.of(":a-api"), deps);
    }

    @Test
    void appliesConfigFilterToTypeSafeAccessors() {
        Set<String> deps = parse("""
                dependencies {
                    implementation(projects.coreApi)
                    runtimeOnly(projects.coreRuntime)
                }
                """, false);
        assertTrue(deps.contains(":core-api"));
        assertFalse(deps.contains(":core-runtime"), "runtimeOnly accessor must be skipped");
    }

    @Test
    void keepsReferenceWhenConfigurationCannotBeDetermined() {
        // Not a normal declaration; configuration is undeterminable, so keep it rather than lose it.
        Set<String> deps = parse("add(\"customConfig\", project(':x-api'))", true);
        assertTrue(deps.contains(":x-api"));
    }
}
