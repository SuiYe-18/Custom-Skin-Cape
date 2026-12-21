package com.suiyetr.customskincape.client.gui;

import com.suiyetr.customskincape.client.compat.ModCompat;
import com.suiyetr.customskincape.client.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Settings screen used when neither Cloth Config nor YACL is installed. Plain vanilla
 * widgets, so the mod always has a working configuration screen.
 */
public class NativeSettingsScreen extends Screen {

    private final Screen parent;
    private final List<Runnable> refresh = new ArrayList<>();

    public NativeSettingsScreen(Screen parent) {
        super(Component.translatable("customskincape.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        refresh.clear();
        ClientConfig config = ClientConfig.get();
        int width = 200;
        int left = (this.width - width) / 2;
        int y = 50;

        addToggle(left, y, width,
                () -> Component.translatable("customskincape.setting.enable_skin")
                        .append(": ").append(onOff(config.enableCustomSkin)),
                () -> config.enableCustomSkin = !config.enableCustomSkin);
        y += 24;
        addToggle(left, y, width,
                () -> Component.translatable("customskincape.setting.enable_cape")
                        .append(": ").append(onOff(config.enableCustomCape)),
                () -> config.enableCustomCape = !config.enableCustomCape);
        y += 24;
        addToggle(left, y, width,
                () -> Component.translatable("customskincape.setting.share")
                        .append(": ").append(onOff(config.shareWithOtherPlayers)),
                () -> {
                    config.shareWithOtherPlayers = !config.shareWithOtherPlayers;
                    com.suiyetr.customskincape.client.net.ClientSkinSync.setSharing(config.shareWithOtherPlayers);
                });
        y += 24;
        if (ModCompat.CUSTOM_SKIN_LOADER) {
            addToggle(left, y, width,
                    () -> Component.translatable("customskincape.setting.external_loader")
                            .append(": ").append(onOff(config.preferExternalSkinLoader)),
                    () -> config.preferExternalSkinLoader = !config.preferExternalSkinLoader);
            y += 24;
        }
        addToggle(left, y, width,
                () -> Component.translatable("customskincape.setting.model")
                        .append(": ").append(ClientConfig.modelLabel(config.model)),
                () -> config.model = switch (config.model) {
                    case AUTO -> ClientConfig.ModelMode.CLASSIC;
                    case CLASSIC -> ClientConfig.ModelMode.SLIM;
                    case SLIM -> ClientConfig.ModelMode.AUTO;
                });
        y += 32;

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            ClientConfig.save();
            Minecraft.getInstance().setScreen(parent);
        }).bounds(this.width / 2 - 50, y, 100, 20).build());
    }

    private void addToggle(int x, int y, int width, SupplierLabel label, Runnable action) {
        Button button = Button.builder(label.get(), b -> {
            action.run();
            b.setMessage(label.get());
        }).bounds(x, y, width, 20).build();
        addRenderableWidget(button);
        refresh.add(() -> button.setMessage(label.get()));
    }

    private static Component onOff(boolean value) {
        return Component.translatable(value ? "customskincape.value.on" : "customskincape.value.off");
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private interface SupplierLabel {
        Component get();
    }
}
