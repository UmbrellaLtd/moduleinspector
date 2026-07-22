package com.moduleinspector.config;

import com.moduleinspector.model.ModuleRole;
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

        // Config file (no root path) and location file (the root path) exist under projects/.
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
    void saveAllReplacesExistingProjects(@TempDir Path dir) {
        ConfigStore store = new ConfigStore(dir);
        store.saveProject(project("old", "/tmp/old"));

        AppConfig fresh = new AppConfig();
        fresh.put(project("new", "/tmp/new"));
        fresh.setLastOpenedPath("/tmp/new");
        store.saveAll(fresh);

        AppConfig reloaded = store.load();
        assertEquals(1, reloaded.projects().size());
        assertNotNull(reloaded.findByRoot("/tmp/new"));
        assertTrue(Files.notExists(dir.resolve("projects/old.config")));
    }

    @Test
    void missingDirectoryYieldsEmptyConfig(@TempDir Path dir) {
        AppConfig config = new ConfigStore(dir.resolve("nonexistent")).load();
        assertNotNull(config);
        assertEquals(0, config.projects().size());
        assertFalse(new ConfigStore(dir.resolve("nonexistent")).hasStoredProjects());
    }
}
