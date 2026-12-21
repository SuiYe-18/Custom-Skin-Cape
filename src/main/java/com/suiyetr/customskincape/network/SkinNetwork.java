package com.suiyetr.customskincape.network;

import com.suiyetr.customskincape.CustomSkinCape;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * One channel, two distinct message classes: Forge resolves a message's direction
 * by its class, so skin uploads (client to server) and skin updates (server to
 * client) must never share one type.
 */
public final class SkinNetwork {

    public static final int KIND_SKIN = 0;
    public static final int KIND_CAPE = 1;
    public static final int KIND_REQUEST = 2;

    private static final String PROTOCOL = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(CustomSkinCape.MODID, "sync"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private SkinNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(SkinPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SkinPayload::encode)
                .decoder(SkinPayload::decode)
                .consumerMainThread(SkinPayload::handle)
                .add();
        CHANNEL.messageBuilder(SkinUpdate.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkinUpdate::encode)
                .decoder(SkinUpdate::decode)
                .consumerMainThread(SkinUpdate::handle)
                .add();
    }

    public static void toServer(SkinPayload payload) {
        CHANNEL.sendToServer(payload);
    }

    public static void toAll(SkinUpdate payload) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), payload);
    }

    public static void toPlayer(ServerPlayer player, SkinUpdate payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    /** Everyone except the sender: they already have their own files on disk. */
    public static void toAllExcept(ServerPlayer excluded, SkinUpdate payload) {
        if (excluded.getServer() == null) {
            return;
        }
        for (ServerPlayer player : excluded.getServer().getPlayerList().getPlayers()) {
            if (!player.getUUID().equals(excluded.getUUID())) {
                toPlayer(player, payload);
            }
        }
    }
}
