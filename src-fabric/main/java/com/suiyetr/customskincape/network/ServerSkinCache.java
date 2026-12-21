package com.suiyetr.customskincape.network;

import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.config.ServerConfig;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side memory cache. Images are validated by reading the PNG header only,
 * so nothing is ever decoded on the server thread.
 */
public final class ServerSkinCache {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** uuid -> [skinBytes, capeBytes] */
    private static final Map<UUID, byte[][]> CACHE = new ConcurrentHashMap<>();

    private ServerSkinCache() {
    }

    public static boolean store(UUID uuid, int kind, byte[] data) {
        if (CACHE.size() >= ServerConfig.maxCachedPlayers() && !CACHE.containsKey(uuid)) {
            LOGGER.info("Skin cache is full ({} players), ignoring upload from {}", CACHE.size(), uuid);
            return false;
        }
        byte[][] slots = CACHE.computeIfAbsent(uuid, k -> new byte[2][]);
        slots[kind] = data;
        return true;
    }

    public static void remove(UUID uuid, int kind) {
        byte[][] slots = CACHE.get(uuid);
        if (slots == null) {
            return;
        }
        if (kind == SkinNetwork.KIND_SKIN) {
            slots[0] = null;
        } else {
            slots[1] = null;
        }
        if (slots[0] == null && slots[1] == null) {
            CACHE.remove(uuid);
        }
    }

    /** Everything currently cached, ready to be replayed to a joining client. */
    public static List<SkinUpdate> describeAll() {
        List<SkinUpdate> out = new ArrayList<>();
        for (Map.Entry<UUID, byte[][]> entry : CACHE.entrySet()) {
            for (int kind = 0; kind < 2; kind++) {
                byte[] data = entry.getValue()[kind];
                if (data != null) {
                    out.add(SkinUpdate.image(entry.getKey(), kind, data));
                }
            }
        }
        return out;
    }

    public static void clearAll() {
        CACHE.clear();
    }

    /**
     * Reads the IHDR chunk: no decoding, no AWT, no image allocation.
     * The layout must be an exact multiple of 64 × 64 (skin) or 64 × 32 (cape).
     */
    public static boolean isValidImage(byte[] data, int kind) {
        if (data == null || data.length < 24) {
            return false;
        }
        if ((data[0] & 0xFF) != 0x89 || data[1] != 'P' || data[2] != 'N' || data[3] != 'G') {
            return false;
        }
        if (data[12] != 'I' || data[13] != 'H' || data[14] != 'D' || data[15] != 'R') {
            return false;
        }
        int width = readInt(data, 16);
        int height = readInt(data, 20);
        if (width < 64 || height < 32 || width % 64 != 0 || height % 32 != 0 || width / 64 > 32) {
            return false;
        }
        if (kind == SkinNetwork.KIND_CAPE) {
            return height == width / 2;
        }
        return height == width || height * 2 == width;
    }

    private static int readInt(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 24) | ((data[offset + 1] & 0xFF) << 16)
                | ((data[offset + 2] & 0xFF) << 8) | (data[offset + 3] & 0xFF);
    }
}
