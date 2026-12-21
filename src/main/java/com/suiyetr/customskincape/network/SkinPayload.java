package com.suiyetr.customskincape.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.slf4j.Logger;

import java.util.function.Supplier;

/**
 * Client to server only: "here is my skin / cape" (empty payload = withdraw),
 * or "send me everything you have cached".
 *
 * Kept in its own class: Forge resolves a message's direction by its class, so
 * one class can never be registered in both directions.
 */
public final class SkinPayload {

    public static final int MAX_BYTES = 1024 * 1024;

    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    private final int kind;
    private final byte[] data;

    public SkinPayload(int kind, byte[] data) {
        this.kind = kind;
        this.data = data;
    }

    public static SkinPayload request() {
        return new SkinPayload(SkinNetwork.KIND_REQUEST, null);
    }

    public static SkinPayload image(int kind, byte[] data) {
        return new SkinPayload(kind, data);
    }

    public int kind() {
        return kind;
    }

    public byte[] data() {
        return data;
    }

    public boolean isClear() {
        return data == null || data.length == 0;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(kind);
        buf.writeByteArray(data == null ? new byte[0] : data);
    }

    public static SkinPayload decode(FriendlyByteBuf buf) {
        int kind = buf.readVarInt();
        byte[] data = buf.readByteArray(MAX_BYTES);
        return new SkinPayload(kind, data.length == 0 ? null : data);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer sender = context.getSender();
        context.setPacketHandled(true);
        if (sender == null) {
            return;
        }
        switch (kind) {
            case SkinNetwork.KIND_REQUEST -> {
                for (SkinUpdate cached : ServerSkinCache.describeAll()) {
                    SkinNetwork.toPlayer(sender, cached);
                }
            }
            case SkinNetwork.KIND_SKIN, SkinNetwork.KIND_CAPE -> {
                if (!com.suiyetr.customskincape.config.ServerConfig.allowPlayerSkins()) {
                    return;
                }
                if (isClear()) {
                    ServerSkinCache.remove(sender.getUUID(), kind);
                    SkinNetwork.toAllExcept(sender, SkinUpdate.clear(sender.getUUID(), kind));
                    return;
                }
                if (data.length > com.suiyetr.customskincape.config.ServerConfig.maxSkinBytes()
                        || !ServerSkinCache.isValidImage(data, kind)) {
                    return;
                }
                if (ServerSkinCache.store(sender.getUUID(), kind, data)) {
                    LOGGER.info("Cached {} of {} ({} bytes)", kind == SkinNetwork.KIND_CAPE ? "cape" : "skin",
                            sender.getGameProfile().getName(), data.length);
                    SkinNetwork.toAllExcept(sender, SkinUpdate.image(sender.getUUID(), kind, data));
                }
            }
            default -> {
            }
        }
    }
}
