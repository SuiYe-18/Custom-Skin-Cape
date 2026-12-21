package com.suiyetr.customskincape;

import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.client.CustomSkinCapeClient;
import com.suiyetr.customskincape.config.ServerConfig;
import com.suiyetr.customskincape.network.SkinNetwork;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(CustomSkinCape.MODID)
public class CustomSkinCape {

    public static final String MODID = "customskincape";
    private static final Logger LOGGER = LogUtils.getLogger();

    public CustomSkinCape() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ServerConfig.SPEC,
                "customskincape-common.toml");

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CustomSkinCapeClient.init(modBus));
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SkinNetwork::register);
        LOGGER.info("Custom Skin & Cape common setup");
    }
}
