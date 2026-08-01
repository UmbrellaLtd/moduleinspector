package com.componentinspector.config;

import com.componentinspector.model.ModuleRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigStoreTest {

    private ProjectConfig project(String name, String rootPath) {
        ProjectConfig project = ProjectConfig.forNewProject(name, rootPath);
        SuffixConfig sc = project.suffixConfig();
        sc.mappings().put("gateway", ModuleRole.API);
        project.setSuffixConfig(sc);
        return project;
    }

    @Test
    void savesEachProjectAsTwoFilesAndReloads(@TempDir Path dir) throws IOException {
        ConfigStore store = new ConfigStore(dir);
        store.saveProject(project("demo", "/tmp/demo"));
        store.saveLastOpened("/tmp/demo");

        Path configFile = dir.resolve("projects/demo.config");
        Path locationFile = dir.resolve("projects/demo.location.config");
        assertTrue(Files.isRegularFile(configFile));
        assertTrue(Files.isRegularFile(locationFile));
        assertFalse(Files.readString(configFile).contains("rootPath"), "root path must not be in the config file");
        assertEquals("/tmp/demo", Files.readString(locationFile).trim());
        // All configuration files end with a trailing newline.
        assertTrue(Files.readString(configFile).endsWith("\n"));
        assertTrue(Files.readString(locationFile).endsWith("\n"));
        assertTrue(Files.readString(dir.resolve("last-opened.config")).endsWith("\n"));

        AppConfig reloaded = store.load();
        assertEquals("/tmp/demo", reloaded.lastOpenedPath());
        ProjectConfig p = reloaded.findByRoot("/tmp/demo");
        assertNotNull(p);
        assertEquals("demo", p.name());
        assertEquals(ModuleRole.API, p.suffixConfig().roleForSuffix("gateway"));
        assertEquals(ModuleRole.DOMAIN, p.suffixConfig().roleForSuffix("model"));
    }

    @Test
    void sanitizesUnsafeCharactersInFileName(@TempDir Path dir) {
        ConfigStore store = new ConfigStore(dir);
        store.saveProject(project("group:app/name", "/tmp/x"));

        assertTrue(Files.isRegularFile(dir.resolve("projects/group_app_name.config")));
        assertTrue(Files.isRegularFile(dir.resolve("projects/group_app_name.location.config")));
        // The real name is preserved inside the config.
        assertEquals("group:app/name", store.load().findByRoot("/tmp/x").name());
    }

    @Test
    void projectJsonExcludesRootPathAndRoundTrips(@TempDir Path dir) {
        ConfigStore store = new ConfigStore(dir);
        String json = store.toJson(project("demo", "/tmp/demo"));
        assertFalse(json.contains("rootPath"), "serialised project config must not contain rootPath");
        assertTrue(json.endsWith("\n"));

        ProjectConfig parsed = store.parseProject(json);
        assertEquals("demo", parsed.name());
        assertEquals(ModuleRole.API, parsed.suffixConfig().roleForSuffix("gateway"));
    }

    @Test
    void missingDirectoryYieldsEmptyConfig(@TempDir Path dir) {
        AppConfig config = new ConfigStore(dir.resolve("nonexistent")).load();
        assertNotNull(config);
        assertEquals(0, config.projects().size());
    }
}
