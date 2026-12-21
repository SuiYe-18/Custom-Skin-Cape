package com.suiyetr.customskincape.client.net;

import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.client.ShareState;
import com.suiyetr.customskincape.client.config.ClientConfig;
import com.suiyetr.customskincape.client.skin.SkinFileManager;
import com.suiyetr.customskincape.network.SkinNetwork;
import com.suiyetr.customskincape.network.SkinPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.slf4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;

/** Uploads the local player's current skin/cape and pulls the ones already cached. */
public final class ClientSkinSync {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_IMAGE_BYTES = 512 * 1024;

    /** Waits a few ticks after join before uploading, so nothing races the login. */
    private static int joinDelay = -1;

    private ClientSkinSync() {
    }

    /** True when the server also runs this mod; otherwise we stay local-only. */
    public static boolean available() {
        ClientPacketListener listener = Minecraft.getInstance().getConnection();
        if (listener == null) {
            return false;
        }
        try {
            return SkinNetwork.CHANNEL.isRemotePresent(listener.getConnection());
        } catch (Throwable t) {
            LOGGER.debug("Could not probe the server channel: {}", t.toString());
            return false;
        }
    }

    public static void onJoin() {
        RemoteSkinStore.clear();
        joinDelay = -1;
        if (!available()) {
            LOGGER.info("Server has no Custom Skin & Cape, staying local only");
            return;
        }
        SkinNetwork.toServer(SkinPayload.request());
        joinDelay = 40;
    }

    public static void onLeave() {
        RemoteSkinStore.clear();
        joinDelay = -1;
    }

    /** Driven from the client tick: uploads a moment after joining. */
    public static void tick() {
        if (joinDelay < 0) {
            return;
        }
        if (joinDelay > 0) {
            joinDelay--;
            return;
        }
        joinDelay = -1;
        shareCurrent();
    }

    /** Flips the sharing switch, persists it, and pushes or withdraws right away. */
    public static void toggle() {
        setSharing(!ShareState.enabled());
    }

    public static void setSharing(boolean enabled) {
        ShareState.setEnabled(enabled);
        ClientConfig.get().shareWithOtherPlayers = enabled;
        ClientConfig.save();
        if (enabled) {
            shareCurrent();
        } else {
            withdraw();
        }
    }

    /** Pushes both images as they are on disk, keeping native HD resolution. */
    public static void shareCurrent() {
        if (!ShareState.enabled() || !available()) {
            return;
        }
        send(SkinNetwork.KIND_SKIN, SkinFileManager.SKINS.appliedPath());
        send(SkinNetwork.KIND_CAPE, SkinFileManager.CAPES.appliedPath());
    }

    /** Stops sharing: the server drops our entry and everyone removes the copy. */
    public static void withdraw() {
        if (!available()) {
            return;
        }
        SkinNetwork.toServer(SkinPayload.image(SkinNetwork.KIND_SKIN, null));
        SkinNetwork.toServer(SkinPayload.image(SkinNetwork.KIND_CAPE, null));
    }

    private static void send(int kind, Path path) {
        byte[] bytes = null;
        if (path != null) {
            try {
                if (Files.size(path) <= MAX_IMAGE_BYTES) {
                    bytes = Files.readAllBytes(path);
                } else {
                    LOGGER.warn("{} is larger than {} bytes, not shared", path, MAX_IMAGE_BYTES);
                }
            } catch (Exception e) {
                LOGGER.warn("Could not read {}", path, e);
            }
        }
        SkinNetwork.toServer(SkinPayload.image(kind, bytes));
    }
}
