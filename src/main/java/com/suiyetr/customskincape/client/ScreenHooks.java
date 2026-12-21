package com.suiyetr.customskincape.client;

import com.suiyetr.customskincape.client.gui.AppearanceScreen;
import com.suiyetr.customskincape.client.gui.PreviewRenderer;
import com.suiyetr.customskincape.client.gui.PreviewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;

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

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof VideoSettingsScreen screen) {
            event.addListener(Button.builder(Component.translatable("customskincape.button.appearance"),
                            b -> AppearanceScreen.open(screen))
                    .bounds(screen.width - 130, screen.height - 30, 120, 20)
                    .build());
        } else if (event.getScreen() instanceof PauseScreen screen) {
            event.addListener(Button.builder(Component.translatable("customskincape.button.appearance"),
                            b -> AppearanceScreen.open(screen))
                    .bounds(panelLeft(screen) + 6, panelTop(screen) + PANEL_HEIGHT + 4, PANEL_WIDTH - 12, 20)
                    .build());
        }
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            PreviewState.tick();
            com.suiyetr.customskincape.client.net.ClientSkinSync.tick();
        }
    }

    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof PauseScreen screen)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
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
