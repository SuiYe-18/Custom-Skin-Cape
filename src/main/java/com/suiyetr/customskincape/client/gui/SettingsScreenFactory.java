package com.suiyetr.customskincape.client.gui;

import com.suiyetr.customskincape.client.compat.ModCompat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;

/**
 * Picks the settings screen that fits the installed config library: Cloth Config
 * first, Yet Another Config Lib second, and - when neither is installed - the
 * built-in screen, so the mod never relies on a hard dependency.
 */
public final class SettingsScreenFactory {

    private static final Logger LOGGER = LogUtils.getLogger();

    private SettingsScreenFactory() {
    }

    public static Screen create(Screen parent) {
        if (ModCompat.CLOTH_CONFIG) {
            try {
                return ClothSettingsScreen.create(parent);
            } catch (Throwable t) {
                LOGGER.warn("Cloth Config screen failed, trying the next option", t);
            }
        }
        if (ModCompat.YACL) {
            try {
                Screen screen = YaclSettingsScreen.create(parent);
                if (screen != null) {
                    return screen;
                }
            } catch (Throwable t) {
                LOGGER.warn("YACL screen failed, falling back to the built-in one", t);
            }
        }
        return new NativeSettingsScreen(parent);
    }
}
