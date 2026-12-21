package com.suiyetr.customskincape.client.net;

import com.suiyetr.customskincape.network.SkinNetwork;
import com.suiyetr.customskincape.network.SkinPayload;
import com.suiyetr.customskincape.network.SkinUpdate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Client half of the channel. Kept apart from {@link SkinNetwork} so the common
 * class never references client-only types.
 */
public final class ClientNetwork {

    private ClientNetwork() {
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(SkinNetwork.CHANNEL,
                (client, handler, buf, responseSender) -> {
                    SkinUpdate update = SkinUpdate.read(buf);
                    client.execute(() -> {
                        if (update.kind() != SkinNetwork.KIND_SKIN && update.kind() != SkinNetwork.KIND_CAPE) {
                            return;
                        }
                        RemoteSkinStore.accept(update.player(), update.kind(),
                                update.isClear() ? null : update.data());
                    });
                });
    }

    /** True when the server also runs this mod; otherwise we stay local-only. */
    public static boolean serverHasMod() {
        try {
            return ClientPlayNetworking.canSend(SkinNetwork.CHANNEL);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void toServer(int kind, byte[] data) {
        if (!serverHasMod()) {
            return;
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        SkinPayload.encode(buf, SkinPayload.image(kind, data));
        ClientPlayNetworking.send(SkinNetwork.CHANNEL, buf);
    }

    public static void requestCache() {
        if (!serverHasMod()) {
            return;
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        SkinPayload.encode(buf, SkinPayload.request());
        ClientPlayNetworking.send(SkinNetwork.CHANNEL, buf);
    }
}
