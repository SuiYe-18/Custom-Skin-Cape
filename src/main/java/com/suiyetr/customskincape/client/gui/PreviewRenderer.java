package com.suiyetr.customskincape.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.LivingEntity;

/**
 * Draws a live player model inside a screen. This mirrors what the vanilla
 * inventory does: flip 180 degrees around Z so the model stands upright in GUI
 * space, lift it by half its height, then turn it around Y so it faces the
 * viewer. Skipping the Z flip is what makes a model render upside down.
 */
public final class PreviewRenderer {

    private PreviewRenderer() {
    }

    public static void drawEntity(GuiGraphics graphics, LivingEntity entity, int x, int y, int scale,
                                  float rotationDegrees) {
        if (entity == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 100.0);
        pose.scale((float) scale, (float) scale, (float) scale);
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.translate(0.0F, -0.9F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(rotationDegrees));
        dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, 1.0F, pose,
                minecraft.renderBuffers().bufferSource(), LightTexture.FULL_BRIGHT);
        minecraft.renderBuffers().bufferSource().endBatch();
        pose.popPose();
    }
}
