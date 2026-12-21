package com.suiyetr.customskincape.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Client settings, stored as plain JSON so it works with or without Cloth Config. */
public final class ClientConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final ClientConfig INSTANCE = new ClientConfig();

    public boolean enableCustomSkin = true;
    public boolean enableCustomCape = true;
    public boolean shareWithOtherPlayers = false;
    /** When Custom Skin Loader is installed, let it win instead of ours. */
    public boolean preferExternalSkinLoader = false;
    public ModelMode model = ModelMode.AUTO;

    private ClientConfig() {
    }

    public static ClientConfig get() {
        return INSTANCE;
    }

    public static Path path() {
        return new File(Minecraft.getInstance().gameDirectory, "config/customskincape/config.json").toPath();
    }

    public static void load() {
        Path path = path();
        if (!Files.exists(path)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            ClientConfig loaded = GSON.fromJson(reader, ClientConfig.class);
            if (loaded != null) {
                INSTANCE.enableCustomSkin = loaded.enableCustomSkin;
                INSTANCE.enableCustomCape = loaded.enableCustomCape;
                INSTANCE.shareWithOtherPlayers = loaded.shareWithOtherPlayers;
                INSTANCE.preferExternalSkinLoader = loaded.preferExternalSkinLoader;
                INSTANCE.model = loaded.model == null ? ModelMode.AUTO : loaded.model;
            }
            // Rewrite so keys added in later builds appear instead of staying missing.
            save();
        } catch (Exception e) {
            LOGGER.error("Failed to read {}", path, e);
        }
    }

    public static void save() {
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(INSTANCE, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to write {}", path, e);
        }
    }

    /** Localised name of an arm size option, shared by the Cloth, YACL and built-in screens. */
    public static net.minecraft.network.chat.Component modelLabel(ModelMode mode) {
        return net.minecraft.network.chat.Component.translatable(
                "customskincape.model." + mode.name().toLowerCase(java.util.Locale.ROOT));
    }
    public enum ModelMode {
        AUTO,
        CLASSIC,
        SLIM
    }
}
