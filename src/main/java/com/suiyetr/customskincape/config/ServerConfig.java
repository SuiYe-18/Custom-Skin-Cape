package com.suiyetr.customskincape.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server / world side switches, stored in config/customskincape-common.toml. */
public final class ServerConfig {

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue ALLOW_PLAYER_SKINS;
    private static final ForgeConfigSpec.IntValue MAX_SKIN_BYTES;
    private static final ForgeConfigSpec.IntValue MAX_CACHED_PLAYERS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Custom Skin & Cape - server side settings").push("sharing");
        ALLOW_PLAYER_SKINS = builder
                .comment("Accept custom skin and cape uploads from players and forward them to everyone.")
                .define("allowPlayerSkins", true);
        MAX_SKIN_BYTES = builder
                .comment("Largest accepted upload per image. HD skins and capes need more than 32 KB.")
                .defineInRange("maxSkinBytes", 512 * 1024, 1024, 1024 * 1024);
        MAX_CACHED_PLAYERS = builder
                .comment("How many players may have their skin cached at once.")
                .defineInRange("maxCachedPlayers", 64, 1, 512);
        builder.pop();
        SPEC = builder.build();
    }

    private ServerConfig() {
    }

    public static boolean allowPlayerSkins() {
        try {
            return ALLOW_PLAYER_SKINS.get();
        } catch (Exception e) {
            return true;
        }
    }

    public static int maxSkinBytes() {
        try {
            return MAX_SKIN_BYTES.get();
        } catch (Exception e) {
            return 512 * 1024;
        }
    }

    public static int maxCachedPlayers() {
        try {
            return MAX_CACHED_PLAYERS.get();
        } catch (Exception e) {
            return 64;
        }
    }
}
