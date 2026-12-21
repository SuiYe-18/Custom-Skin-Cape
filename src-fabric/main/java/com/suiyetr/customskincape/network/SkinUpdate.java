package com.suiyetr.customskincape.network;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** Server to client only: the skin or cape of one specific player, or a withdraw. */
public record SkinUpdate(UUID player, int kind, byte[] data) {

    public static SkinUpdate image(UUID player, int kind, byte[] data) {
        return new SkinUpdate(player, kind, data);
    }

    public static SkinUpdate clear(UUID player, int kind) {
        return new SkinUpdate(player, kind, null);
    }

    public boolean isClear() {
        return data == null || data.length == 0;
    }

    public static void encode(FriendlyByteBuf buf, SkinUpdate update) {
        buf.writeUUID(update.player());
        buf.writeVarInt(update.kind());
        buf.writeByteArray(update.data() == null ? new byte[0] : update.data());
    }

    public static SkinUpdate read(FriendlyByteBuf buf) {
        UUID player = buf.readUUID();
        int kind = buf.readVarInt();
        byte[] data = buf.readByteArray(SkinPayload.MAX_BYTES);
        return new SkinUpdate(player, kind, data.length == 0 ? null : data);
    }
}
