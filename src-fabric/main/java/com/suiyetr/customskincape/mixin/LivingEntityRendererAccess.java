package com.suiyetr.customskincape.mixin;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Player renderers bake their model once in the constructor, and vanilla decides
 * classic vs slim there. Swapping the field is how a per-player arm size can be
 * applied without recreating the renderer. The field is not final, so a plain
 * accessor is enough.
 */
@Mixin(LivingEntityRenderer.class)
public interface LivingEntityRendererAccess {

    @Accessor("model")
    void customskincape$setModel(EntityModel<?> model);
}
