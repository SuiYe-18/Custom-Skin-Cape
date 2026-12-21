package com.suiyetr.customskincape.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Server to client only: the skin or cape of one specific player, or a withdraw. */
public final class SkinUpdate {

    private final UUID player;
    private final int kind;
    private final byte[] data;

    private SkinUpdate(UUID player, int kind, byte[] data) {
        this.player = player;
        this.kind = kind;
        this.data = data;
    }

    public static SkinUpdate image(UUID player, int kind, byte[] data) {
        return new SkinUpdate(player, kind, data);
    }

    public static SkinUpdate clear(UUID player, int kind) {
        return new SkinUpdate(player, kind, null);
    }

    public UUID player() {
        return player;
    }

    public int kind() {
        return kind;
    }

    public boolean isClear() {
        return data == null || data.length == 0;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(player);
        buf.writeVarInt(kind);
        buf.writeByteArray(data == null ? new byte[0] : data);
    }

    public static SkinUpdate decode(FriendlyByteBuf buf) {
        UUID player = buf.readUUID();
        int kind = buf.readVarInt();
        byte[] data = buf.readByteArray(SkinPayload.MAX_BYTES);
        return new SkinUpdate(player, kind, data.length == 0 ? null : data);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.setPacketHandled(true);
        if (player == null || (kind != SkinNetwork.KIND_SKIN && kind != SkinNetwork.KIND_CAPE)) {
            return;
        }
        final byte[] payload = isClear() ? null : data;
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.suiyetr.customskincape.client.net.RemoteSkinStore.accept(player, kind, payload)));
    }
}
