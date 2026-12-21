package com.suiyetr.customskincape.client.gui;

import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.mixin.ScreenAccess;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;

/**
 * Adds a widget to a vanilla screen through the {@link ScreenAccess} mixin.
 * Reflection was the first attempt and it silently failed: Loom remaps method
 * names, so a string lookup for "addRenderableWidget" matches nothing at runtime.
 */
public final class Widgets {

    private static final Logger LOGGER = LogUtils.getLogger();

    private Widgets() {
    }

    public static void add(Screen screen, AbstractWidget widget) {
        if (!(screen instanceof ScreenAccess access)) {
            LOGGER.warn("Screen {} is not mixin-patched, widget skipped", screen.getClass().getSimpleName());
            return;
        }
        try {
            access.customskincape$addRenderableWidget(widget);
        } catch (Throwable t) {
            LOGGER.warn("Could not add a widget to {}", screen.getClass().getSimpleName(), t);
        }
    }
}
