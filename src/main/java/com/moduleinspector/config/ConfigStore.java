package com.moduleinspector.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads and saves {@link AppConfig} as JSON under {@code ~/.moduleinspector/config.json}.
 * A missing or unreadable file yields a fresh empty {@link AppConfig}.
 */
public final class ConfigStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path configFile;

    public ConfigStore() {
        this(defaultConfigFile());
    }

    public ConfigStore(Path configFile) {
        this.configFile = configFile;
    }

    private static Path defaultConfigFile() {
        // Allow overriding the config location (used by tests/tools to avoid touching the real home).
        String override = System.getProperty("moduleinspector.home");
        String home = override != null ? override : System.getProperty("user.home");
        return Path.of(home, ".moduleinspector", "config.json");
    }

    public Path configFile() {
        return configFile;
    }

    /** Parses configuration JSON into an {@link AppConfig}; throws on malformed JSON. */
    public AppConfig parse(String json) {
        return GSON.fromJson(json, AppConfig.class);
    }

    /** Serialises a configuration to pretty-printed JSON (the same format written to disk). */
    public String toJson(AppConfig config) {
        return GSON.toJson(config);
    }

    public AppConfig load() {
        if (!Files.isRegularFile(configFile)) {
            return new AppConfig();
        }
        try {
            String json = Files.readString(configFile, StandardCharsets.UTF_8);
            AppConfig config = GSON.fromJson(json, AppConfig.class);
            return config != null ? config : new AppConfig();
        } catch (IOException | RuntimeException e) {
            // Corrupt or unreadable config should not crash the app; start fresh.
            return new AppConfig();
        }
    }

    public void save(AppConfig config) {
        try {
            Path parent = configFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(configFile, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to save config to " + configFile, e);
        }
    }
}
