package com.moduleinspector.config;

import com.moduleinspector.model.ModuleRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ConfigStoreTest {

    @Test
    void savesAndReloadsConfig(@TempDir Path dir) {
        ConfigStore store = new ConfigStore(dir.resolve("config.json"));

        AppConfig config = new AppConfig();
        ProjectConfig project = ProjectConfig.forNewProject("demo", "/tmp/demo");
        SuffixConfig sc = project.suffixConfig();
        sc.mappings().put("gateway", ModuleRole.API);
        project.setSuffixConfig(sc);
        config.put(project);
        config.setLastOpenedPath("/tmp/demo");
        store.save(config);

        AppConfig reloaded = store.load();
        assertEquals("/tmp/demo", reloaded.lastOpenedPath());
        ProjectConfig reloadedProject = reloaded.findByRoot("/tmp/demo");
        assertNotNull(reloadedProject);
        assertEquals("demo", reloadedProject.name());
        assertEquals(ModuleRole.API, reloadedProject.suffixConfig().roleForSuffix("gateway"));
        assertEquals(ModuleRole.DOMAIN, reloadedProject.suffixConfig().roleForSuffix("model"));
    }

    @Test
    void missingFileYieldsEmptyConfig(@TempDir Path dir) {
        ConfigStore store = new ConfigStore(dir.resolve("does-not-exist.json"));
        AppConfig config = store.load();
        assertNotNull(config);
        assertEquals(0, config.projects().size());
    }
}
