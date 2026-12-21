package com.suiyetr.customskincape.network;

import com.suiyetr.customskincape.CustomSkinCape;
import com.suiyetr.customskincape.config.ServerConfig;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.slf4j.Logger;

/**
 * Common side networking. One channel, two directions: skin uploads (client to
 * server, {@link SkinPayload}) and skin broadcasts (server to client,
 * {@link SkinUpdate}). The client half lives in
 * {@code com.suiyetr.customskincape.client.net.ClientNetwork}, so a dedicated
 * server never touches client classes.
 */
public final class SkinNetwork {

    public static final ResourceLocation CHANNEL = new ResourceLocation(CustomSkinCape.MODID, "sync");

    public static final int KIND_SKIN = 0;
    public static final int KIND_CAPE = 1;
    public static final int KIND_REQUEST = 2;

    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    private SkinNetwork() {
    }

    public static void registerCommon() {
        ServerPlayNetworking.registerGlobalReceiver(CHANNEL, SkinNetwork::onServerPacket);
    }

    private static void onServerPacket(MinecraftServer server, ServerPlayer player,
                                       ServerGamePacketListenerImpl handler, FriendlyByteBuf buf,
                                       PacketSender sender) {
        SkinPayload payload = SkinPayload.read(buf);
        server.execute(() -> handle(payload, player));
    }

    private static void handle(SkinPayload payload, ServerPlayer sender) {
        if (sender == null || payload == null) {
            return;
        }
        switch (payload.kind()) {
            case KIND_REQUEST -> {
                for (SkinUpdate cached : ServerSkinCache.describeAll()) {
                    toPlayer(sender, cached);
                }
            }
            case KIND_SKIN, KIND_CAPE -> {
                if (!ServerConfig.allowPlayerSkins()) {
                    return;
                }
                if (payload.isClear()) {
                    ServerSkinCache.remove(sender.getUUID(), payload.kind());
                    toAllExcept(sender, SkinUpdate.clear(sender.getUUID(), payload.kind()));
                    return;
                }
                if (payload.data().length > ServerConfig.maxSkinBytes()
                        || !ServerSkinCache.isValidImage(payload.data(), payload.kind())) {
                    return;
                }
                if (ServerSkinCache.store(sender.getUUID(), payload.kind(), payload.data())) {
                    LOGGER.info("Cached {} of {} ({} bytes)",
                            payload.kind() == KIND_CAPE ? "cape" : "skin",
                            sender.getGameProfile().getName(), payload.data().length);
                    toAllExcept(sender, SkinUpdate.image(sender.getUUID(), payload.kind(), payload.data()));
                }
            }
            default -> {
            }
        }
    }

    public static void toPlayer(ServerPlayer player, SkinUpdate update) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        SkinUpdate.encode(buf, update);
        ServerPlayNetworking.send(player, CHANNEL, buf);
    }

    /** Everyone except the sender: they already have their own files on disk. */
    public static void toAllExcept(ServerPlayer excluded, SkinUpdate update) {
        MinecraftServer server = excluded.getServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.getUUID().equals(excluded.getUUID())) {
                toPlayer(player, update);
            }
        }
    }
}
