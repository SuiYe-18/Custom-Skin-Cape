package com.suiyetr.customskincape.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.suiyetr.customskincape.client.render.ArmSize;
import com.suiyetr.customskincape.client.skin.SkinFileManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {

    @Inject(
            method = "getTextureLocation(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void customskincape$swapSkinTexture(AbstractClientPlayer player,
                                                CallbackInfoReturnable<ResourceLocation> cir) {
        boolean localPlayer = Minecraft.getInstance().player == player;
        ResourceLocation override = SkinFileManager.skinTextureFor(player.getUUID(), localPlayer);
        if (override != null) {
            cir.setReturnValue(override);
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD")
    )
    private void customskincape$armSize(AbstractClientPlayer player, float yaw, float partialTick,
                                        PoseStack poseStack, MultiBufferSource buffers, int light,
                                        CallbackInfo ci) {
        ArmSize.apply((net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>) (Object) this, player);
    }

    @Inject(
            method = "renderRightHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;)V",
            at = @At("HEAD")
    )
    private void customskincape$rightHandArmSize(PoseStack poseStack, MultiBufferSource buffers, int light,
                                                 AbstractClientPlayer player, CallbackInfo ci) {
        ArmSize.apply((net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>) (Object) this, player);
    }

    @Inject(
            method = "renderLeftHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;)V",
            at = @At("HEAD")
    )
    private void customskincape$leftHandArmSize(PoseStack poseStack, MultiBufferSource buffers, int light,
                                                AbstractClientPlayer player, CallbackInfo ci) {
        ArmSize.apply((net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?>) (Object) this, player);
    }
}
