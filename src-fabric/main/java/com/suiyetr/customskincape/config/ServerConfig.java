package com.suiyetr.customskincape.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server side switches. Fabric ships no config framework, so this is plain JSON:
 * config/customskincape-common.json. A missing or broken file falls back to the
 * defaults, never to an exception.
 */
public final class ServerConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final ServerConfig INSTANCE = new ServerConfig();

    public boolean allowPlayerSkins = true;
    public int maxSkinBytes = 512 * 1024;
    public int maxCachedPlayers = 64;

    private ServerConfig() {
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("customskincape-common.json");
    }

    public static void load() {
        Path path = path();
        if (!Files.exists(path)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            ServerConfig loaded = GSON.fromJson(reader, ServerConfig.class);
            if (loaded != null) {
                INSTANCE.allowPlayerSkins = loaded.allowPlayerSkins;
                INSTANCE.maxSkinBytes = clamp(loaded.maxSkinBytes, 1024, 1024 * 1024, 512 * 1024);
                INSTANCE.maxCachedPlayers = clamp(loaded.maxCachedPlayers, 1, 512, 64);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to read {}, using defaults", path, e);
        }
    }

    public static void save() {
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to write {}", path, e);
        }
    }

    private static int clamp(int value, int min, int max, int fallback) {
        return (value < min || value > max) ? fallback : value;
    }

    public static boolean allowPlayerSkins() {
        return INSTANCE.allowPlayerSkins;
    }

    public static int maxSkinBytes() {
        return INSTANCE.maxSkinBytes;
    }

    public static int maxCachedPlayers() {
        return INSTANCE.maxCachedPlayers;
    }
}
