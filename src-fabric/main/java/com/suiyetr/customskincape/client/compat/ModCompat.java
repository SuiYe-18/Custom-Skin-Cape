package com.suiyetr.customskincape.client.compat;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Optional integrations. Nothing here is a hard dependency: every flag is resolved
 * through the mod list, so the mod still runs when none of them are installed.
 *
 * Fabric mod ids differ from Forge ("cloth-config" instead of "cloth_config"), so
 * both spellings are accepted.
 */
public final class ModCompat {

    /** 3D Skin Layers rebuilds solid outer layers from a 64 x 64 texture. */
    public static final boolean SKIN_LAYERS_3D = loaded("skinlayers3d");
    /** Cloth Config can draw the settings screen. */
    public static final boolean CLOTH_CONFIG = loaded("cloth-config") || loaded("cloth_config");
    /** Yet Another Config Lib can draw the settings screen. */
    public static final boolean YACL = loaded("yacl") || loaded("yet_another_config_lib_v3");
    /** Custom Skin Loader owns the skin pipeline when present. */
    public static final boolean CUSTOM_SKIN_LOADER = loaded("customskinloader");

    private ModCompat() {
    }

    public static void logSummary() {
        com.mojang.logging.LogUtils.getLogger().info(
                "Compat: 3dSkinLayers={} cloth={} yacl={} customSkinLoader={}",
                SKIN_LAYERS_3D, CLOTH_CONFIG, YACL, CUSTOM_SKIN_LOADER);
        if (!CLOTH_CONFIG && !YACL) {
            com.mojang.logging.LogUtils.getLogger().warn(
                    "Neither Cloth Config nor YACL is installed - the settings screen falls back to the built-in one.");
        }
    }

    private static boolean loaded(String modId) {
        try {
            return FabricLoader.getInstance().isModLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
