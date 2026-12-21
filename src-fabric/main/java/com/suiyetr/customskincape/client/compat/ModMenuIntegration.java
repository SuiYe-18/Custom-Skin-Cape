package com.suiyetr.customskincape.client.compat;

import com.suiyetr.customskincape.client.gui.SettingsScreenFactory;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Standard Fabric path for a config button: Mod Menu asks this entrypoint for a
 * screen, and the factory picks Cloth, YACL or the built-in one at that moment.
 * The class is only ever loaded when Mod Menu itself is present, so the API stays
 * a compile-only dependency.
 */
public final class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SettingsScreenFactory::create;
    }
}
