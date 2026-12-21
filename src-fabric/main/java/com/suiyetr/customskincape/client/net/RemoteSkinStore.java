package com.suiyetr.customskincape.client.net;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.CustomSkinCape;
import com.suiyetr.customskincape.network.SkinNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Skins and capes that other players pushed to us through the server. They live
 * next to the local library: same lookup, same renderer, just keyed by UUID.
 */
public final class RemoteSkinStore {

    private static final Logger LOGGER = LogUtils.getLogger();

    private record Entry(ResourceLocation id, DynamicTexture texture) {
    }

    private static final Map<UUID, Entry> SKINS = new HashMap<>();
    private static final Map<UUID, Entry> CAPES = new HashMap<>();

    private RemoteSkinStore() {
    }

    public static ResourceLocation skin(UUID uuid) {
        Entry entry = SKINS.get(uuid);
        return entry == null ? null : entry.id();
    }

    public static ResourceLocation cape(UUID uuid) {
        Entry entry = CAPES.get(uuid);
        return entry == null ? null : entry.id();
    }

    /** Called from the network handler, already on the client thread. */
    public static void accept(UUID uuid, int kind, byte[] data) {
        if (uuid == null) {
            return;
        }
        Map<UUID, Entry> target = kind == SkinNetwork.KIND_CAPE ? CAPES : SKINS;
        Entry old = target.remove(uuid);
        if (old != null) {
            closeQuietly(old.texture());
        }
        if (data == null || data.length == 0) {
            return;
        }
        try (ByteArrayInputStream in = new ByteArrayInputStream(data)) {
            NativeImage image = NativeImage.read(in);
            ResourceLocation id = new ResourceLocation(CustomSkinCape.MODID,
                    (kind == SkinNetwork.KIND_CAPE ? "remote/cape_" : "remote/skin_")
                            + uuid.toString().replace("-", "").toLowerCase(Locale.ROOT)
                            + "_" + shortHash(data));
            DynamicTexture texture = new DynamicTexture(image);
            texture.setFilter(false, false);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            target.put(uuid, new Entry(id, texture));
            LOGGER.info("Remote {} from {} registered ({} bytes)",
                    kind == SkinNetwork.KIND_CAPE ? "cape" : "skin", uuid, data.length);
        } catch (Exception e) {
            LOGGER.warn("Rejected remote {} from {}: {}", kind == SkinNetwork.KIND_CAPE ? "cape" : "skin", uuid,
                    e.toString());
        }
    }

    public static void clear() {
        for (Entry entry : SKINS.values()) {
            closeQuietly(entry.texture());
        }
        for (Entry entry : CAPES.values()) {
            closeQuietly(entry.texture());
        }
        SKINS.clear();
        CAPES.clear();
    }

    private static void closeQuietly(DynamicTexture texture) {
        try {
            texture.close();
        } catch (Exception ignored) {
        }
    }

    private static String shortHash(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(bytes);
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 4; i++) {
                sb.append(String.format("%02x", hash[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(bytes.length);
        }
    }
}
