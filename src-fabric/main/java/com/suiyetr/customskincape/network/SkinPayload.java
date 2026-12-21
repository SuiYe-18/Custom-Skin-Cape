package com.suiyetr.customskincape.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Client to server only: "here is my skin / cape" (empty payload = withdraw),
 * or "send me everything you have cached".
 */
public record SkinPayload(int kind, byte[] data) {

    public static final int MAX_BYTES = 1024 * 1024;

    public static SkinPayload request() {
        return new SkinPayload(SkinNetwork.KIND_REQUEST, null);
    }

    public static SkinPayload image(int kind, byte[] data) {
        return new SkinPayload(kind, data);
    }

    public boolean isClear() {
        return data == null || data.length == 0;
    }

    public static void encode(FriendlyByteBuf buf, SkinPayload payload) {
        buf.writeVarInt(payload.kind());
        buf.writeByteArray(payload.data() == null ? new byte[0] : payload.data());
    }

    public static SkinPayload read(FriendlyByteBuf buf) {
        int kind = buf.readVarInt();
        byte[] data = buf.readByteArray(MAX_BYTES);
        return new SkinPayload(kind, data.length == 0 ? null : data);
    }
}
