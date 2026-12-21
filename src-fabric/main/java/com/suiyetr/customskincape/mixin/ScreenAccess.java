package com.suiyetr.customskincape.mixin;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Vanilla screens keep {@code addRenderableWidget} protected, and Fabric offers no
 * public hook for adding a widget to someone else's screen. This accessor is a
 * compile-time mixin: the names survive remapping, unlike reflection by string.
 */
@Mixin(Screen.class)
public interface ScreenAccess {

    @Invoker("addRenderableWidget")
    GuiEventListener customskincape$addRenderableWidget(GuiEventListener widget);
}
