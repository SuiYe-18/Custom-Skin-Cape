package com.suiyetr.customskincape.client.gui;

import com.suiyetr.customskincape.client.compat.ModCompat;
import com.suiyetr.customskincape.client.config.ClientConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Cloth Config variant. Only ever loaded when cloth_config is present, so the class
 * itself is never touched on a bare installation.
 */
final class ClothSettingsScreen {

    private ClothSettingsScreen() {
    }

    static Screen create(Screen parent) {
        ClientConfig config = ClientConfig.get();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("customskincape.title"));
        builder.setSavingRunnable(ClientConfig::save);

        ConfigEntryBuilder entry = builder.entryBuilder();
        ConfigCategory category = builder.getOrCreateCategory(
                Component.translatable("customskincape.config.category.client"));

        category.addEntry(entry.startBooleanToggle(
                        Component.translatable("customskincape.setting.enable_skin"),
                        config.enableCustomSkin)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.enableCustomSkin = value)
                .build());

        category.addEntry(entry.startBooleanToggle(
                        Component.translatable("customskincape.setting.enable_cape"),
                        config.enableCustomCape)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.enableCustomCape = value)
                .build());

        category.addEntry(entry.startBooleanToggle(
                        Component.translatable("customskincape.setting.share"),
                        config.shareWithOtherPlayers)
                .setDefaultValue(false)
                .setTooltip(Component.translatable("customskincape.hint.local_only"))
                .setSaveConsumer(value -> com.suiyetr.customskincape.client.net.ClientSkinSync.setSharing(value))
                .build());

        if (ModCompat.CUSTOM_SKIN_LOADER) {
            category.addEntry(entry.startBooleanToggle(
                            Component.translatable("customskincape.setting.external_loader"),
                            config.preferExternalSkinLoader)
                    .setDefaultValue(false)
                    .setTooltip(Component.translatable("customskincape.hint.external_loader"))
                    .setSaveConsumer(value -> config.preferExternalSkinLoader = value)
                    .build());
        }

        category.addEntry(entry.startEnumSelector(
                        Component.translatable("customskincape.setting.model"),
                        ClientConfig.ModelMode.class,
                        config.model)
                .setDefaultValue(ClientConfig.ModelMode.AUTO)
                .setEnumNameProvider(value -> ClientConfig.modelLabel((ClientConfig.ModelMode) value))
                .setSaveConsumer(value -> config.model = value)
                .build());

        return builder.build();
    }
}
