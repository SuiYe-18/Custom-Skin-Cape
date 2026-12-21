package com.suiyetr.customskincape;

import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.config.ServerConfig;
import com.suiyetr.customskincape.network.SkinNetwork;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;

/**
 * Common entry point. Works on a dedicated server too: all rendering lives in the
 * client entry point ({@code com.suiyetr.customskincape.client.CustomSkinCapeClient}).
 */
public class CustomSkinCape implements ModInitializer {

    public static final String MODID = "customskincape";
    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        ServerConfig.load();
        SkinNetwork.registerCommon();
        LOGGER.info("Custom Skin & Cape common setup");
    }
}
