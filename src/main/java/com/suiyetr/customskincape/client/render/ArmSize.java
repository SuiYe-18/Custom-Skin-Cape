package com.suiyetr.customskincape.client.render;

import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.client.config.ClientConfig;
import com.suiyetr.customskincape.client.skin.SkinEntry;
import com.suiyetr.customskincape.client.skin.SkinFileManager;
import com.suiyetr.customskincape.mixin.LivingEntityRendererAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.slf4j.Logger;

/**
 * Arm thickness at render time.
 *
 * AUTO uses whatever the loaded texture says (4 px arm means classic, 3 px means
 * slim, measured by SkinModelDetector). CLASSIC and SLIM force the thick or thin
 * arm regardless of the file. Player renderers bake one model at construction, so
 * the switch has to swap the model instance on the renderer; both variants are
 * baked once and cached here.
 */
public final class ArmSize {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static PlayerModel<AbstractClientPlayer> classicModel;
    private static PlayerModel<AbstractClientPlayer> slimModel;
    private static boolean bakeFailed;

    private ArmSize() {
    }

    /** true = thin arm, false = thick arm, null = leave the vanilla model alone. */
    public static Boolean desiredSlim(AbstractClientPlayer player) {
        ClientConfig.ModelMode mode = ClientConfig.get().model;
        if (mode == ClientConfig.ModelMode.CLASSIC) {
            return Boolean.FALSE;
        }
        if (mode == ClientConfig.ModelMode.SLIM) {
            return Boolean.TRUE;
        }
        boolean local = Minecraft.getInstance().player == player;
        SkinEntry entry = local ? SkinFileManager.SKINS.appliedEntry() : null;
        if (entry != null) {
            return entry.slim();
        }
        // Remote players and cape-only setups keep the model they already have.
        return null;
    }

    public static void apply(LivingEntityRenderer<?, ?> renderer, AbstractClientPlayer player) {
        if (player == null) {
            return;
        }
        Boolean slim = desiredSlim(player);
        if (slim == null) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = model(slim);
        if (model == null) {
            return;
        }
        ((LivingEntityRendererAccess) renderer).customskincape$setModel(model);
    }

    private static PlayerModel<AbstractClientPlayer> model(boolean slim) {
        if (bakeFailed) {
            return null;
        }
        PlayerModel<AbstractClientPlayer> cached = slim ? slimModel : classicModel;
        if (cached != null) {
            return cached;
        }
        try {
            ModelPart part = Minecraft.getInstance().getEntityModels()
                    .bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER);
            PlayerModel<AbstractClientPlayer> baked = new PlayerModel<>(part, slim);
            if (slim) {
                slimModel = baked;
            } else {
                classicModel = baked;
            }
            return baked;
        } catch (Throwable t) {
            bakeFailed = true;
            LOGGER.warn("Could not bake the {} player model, arm size switch disabled", slim ? "slim" : "classic", t);
            return null;
        }
    }
}
