package com.suiyetr.customskincape.mixin;

import com.suiyetr.customskincape.client.skin.SkinFileManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla only draws a cape when the player skin carries a Mojang cape texture.
 * Feeding our own texture here lets the vanilla cape model, animation and
 * elytra handling do all the rendering work for us.
 */
@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {

    @Inject(method = "getCloakTextureLocation()Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void customskincape$swapCapeTexture(CallbackInfoReturnable<ResourceLocation> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        boolean localPlayer = Minecraft.getInstance().player == self;
        ResourceLocation override = SkinFileManager.capeTextureFor(self.getUUID(), localPlayer);
        if (override != null) {
            cir.setReturnValue(override);
        }
    }

    /**
     * 3D Skin Layers reads the skin straight from here (PlayerUtil.getPlayerSkin) and
     * then builds its solid meshes from a 64 x 64 image, so it gets the aligned twin
     * instead of the HD texture. Everything else keeps using the full resolution one.
     */
    @Inject(method = "getSkinTextureLocation()Lnet/minecraft/resources/ResourceLocation;", at = @At("HEAD"), cancellable = true)
    private void customskincape$swapLayerTexture(CallbackInfoReturnable<ResourceLocation> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        boolean localPlayer = Minecraft.getInstance().player == self;
        ResourceLocation override = SkinFileManager.layerTextureFor(self.getUUID(), localPlayer);
        if (override != null) {
            cir.setReturnValue(override);
        }
    }
}
