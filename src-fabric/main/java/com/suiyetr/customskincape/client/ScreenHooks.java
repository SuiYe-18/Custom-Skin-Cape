package com.suiyetr.customskincape.client;

import com.suiyetr.customskincape.client.gui.AppearanceScreen;
import com.suiyetr.customskincape.client.gui.PreviewRenderer;
import com.suiyetr.customskincape.client.gui.PreviewState;
import com.suiyetr.customskincape.client.gui.Widgets;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.Component;

/**
 * Entry points: a button inside Video Settings, and a panel on the right edge of
 * the pause menu with a near life-size player model. The panel is narrower than
 * the free margin, so it never touches the vanilla menu column.
 */
public final class ScreenHooks {

    private static final int PANEL_WIDTH = 108;
    private static final int PANEL_HEIGHT = 160;
    private static final int MARGIN = 4;

    private ScreenHooks() {
    }

    private static int panelLeft(Screen screen) {
        return screen.width - PANEL_WIDTH - MARGIN;
    }

    private static int panelTop(Screen screen) {
        return Math.max(18, (screen.height - PANEL_HEIGHT) / 2 - 18);
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof VideoSettingsScreen video) {
                Widgets.add(video, Button.builder(Component.translatable("customskincape.button.appearance"),
                                b -> AppearanceScreen.open(video))
                        .bounds(video.width - 130, video.height - 30, 120, 20)
                        .build());
            } else if (screen instanceof PauseScreen pause) {
                Widgets.add(pause, Button.builder(Component.translatable("customskincape.button.appearance"),
                                b -> AppearanceScreen.open(pause))
                        .bounds(panelLeft(pause) + 6, panelTop(pause) + PANEL_HEIGHT + 4, PANEL_WIDTH - 12, 20)
                        .build());
                ScreenEvents.afterRender(pause).register((rendered, graphics, mouseX, mouseY, tickDelta) ->
                        renderPanel(graphics, (PauseScreen) rendered));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            PreviewState.tick();
            com.suiyetr.customskincape.client.net.ClientSkinSync.tick();
        });
    }

    private static void renderPanel(GuiGraphics graphics, PauseScreen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        int left = panelLeft(screen);
        int top = panelTop(screen);
        int centerX = left + PANEL_WIDTH / 2;
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0x90000000);
        graphics.drawCenteredString(minecraft.font, Component.translatable("customskincape.title.short"),
                centerX, top + 6, 0xFFFFFF);
        PreviewRenderer.drawEntity(graphics, minecraft.player, centerX, top + 84, 54,
                PreviewState.angle());
    }
}
