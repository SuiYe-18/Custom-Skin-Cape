package com.suiyetr.customskincape.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.client.config.ClientConfig;
import com.suiyetr.customskincape.client.net.ClientNetwork;
import com.suiyetr.customskincape.client.net.ClientSkinSync;
import com.suiyetr.customskincape.client.skin.SkinEntry;
import com.suiyetr.customskincape.client.skin.SkinFileManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;

import java.util.List;
import java.util.Locale;

public final class CustomSkinCapeClient implements ClientModInitializer {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitializeClient() {
        ClientConfig.load();
        com.suiyetr.customskincape.client.compat.ModCompat.logSummary();
        ShareState.setEnabled(ClientConfig.get().shareWithOtherPlayers);

        /*
         * Scanning registers DynamicTexture instances, which call glGenTextures.
         * A client entrypoint runs inside Minecraft's constructor, before the GL
         * context exists, and that produced a hard EXCEPTION_ACCESS_VIOLATION in
         * lwjgl_opengl. CLIENT_STARTED is the first safe point.
         */
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            SkinFileManager.SKINS.scan();
            SkinFileManager.CAPES.scan();
            LOGGER.info("Custom Skin & Cape client ready");
        });

        ClientNetwork.registerClient();
        ScreenHooks.register();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientSkinSync.onJoin());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientSkinSync.onLeave());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                registerCommands(dispatcher));
    }

    private static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("customskincape")
                .then(ClientCommandManager.literal("skin")
                        .then(ClientCommandManager.argument("file", StringArgumentType.greedyString())
                                .executes(CustomSkinCapeClient::applySkin)))
                .then(ClientCommandManager.literal("cape")
                        .then(ClientCommandManager.argument("file", StringArgumentType.greedyString())
                                .executes(CustomSkinCapeClient::applyCape)))
                .then(ClientCommandManager.literal("list").executes(CustomSkinCapeClient::list))
                .then(ClientCommandManager.literal("reload").executes(CustomSkinCapeClient::reload))
                .then(ClientCommandManager.literal("clear").executes(CustomSkinCapeClient::clear))
                .then(ClientCommandManager.literal("share")
                        .then(ClientCommandManager.literal("on").executes(ctx -> setShare(ctx, true)))
                        .then(ClientCommandManager.literal("off").executes(ctx -> setShare(ctx, false)))));
    }

    private static int applySkin(CommandContext<FabricClientCommandSource> ctx) {
        String name = StringArgumentType.getString(ctx, "file");
        FabricClientCommandSource source = ctx.getSource();
        if (SkinFileManager.SKINS.apply(name)) {
            ClientSkinSync.shareCurrent();
            source.sendFeedback(Component.translatable("customskincape.command.skin.applied",
                    SkinFileManager.SKINS.appliedName()));
            return 1;
        }
        source.sendError(Component.translatable("customskincape.command.not_found", name));
        return 0;
    }

    private static int applyCape(CommandContext<FabricClientCommandSource> ctx) {
        String name = StringArgumentType.getString(ctx, "file");
        FabricClientCommandSource source = ctx.getSource();
        if (SkinFileManager.CAPES.apply(name)) {
            ClientSkinSync.shareCurrent();
            source.sendFeedback(Component.translatable("customskincape.command.cape.applied",
                    SkinFileManager.CAPES.appliedName()));
            return 1;
        }
        source.sendError(Component.translatable("customskincape.command.not_found", name));
        return 0;
    }

    private static int list(CommandContext<FabricClientCommandSource> ctx) {
        FabricClientCommandSource source = ctx.getSource();
        List<SkinEntry> skins = SkinFileManager.SKINS.list();
        List<SkinEntry> capes = SkinFileManager.CAPES.list();
        source.sendFeedback(Component.translatable("customskincape.command.list.header",
                String.valueOf(skins.size()), String.valueOf(capes.size())));
        for (SkinEntry entry : skins) {
            source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                    "  skin: %s (%d x %d, %s)", entry.name(), entry.width(), entry.height(),
                    entry.modelLabel())));
        }
        for (SkinEntry entry : capes) {
            source.sendFeedback(Component.literal(String.format(Locale.ROOT,
                    "  cape: %s (%d x %d)", entry.name(), entry.width(), entry.height())));
        }
        return skins.size() + capes.size();
    }

    private static int reload(CommandContext<FabricClientCommandSource> ctx) {
        FabricClientCommandSource source = ctx.getSource();
        String appliedSkin = SkinFileManager.SKINS.appliedName();
        String appliedCape = SkinFileManager.CAPES.appliedName();
        int skins = SkinFileManager.SKINS.scan().size();
        int capes = SkinFileManager.CAPES.scan().size();
        if (appliedSkin != null) {
            SkinFileManager.SKINS.apply(appliedSkin);
        }
        if (appliedCape != null) {
            SkinFileManager.CAPES.apply(appliedCape);
        }
        source.sendFeedback(Component.translatable("customskincape.command.reload",
                String.valueOf(skins), String.valueOf(capes)));
        return skins + capes;
    }

    private static int clear(CommandContext<FabricClientCommandSource> ctx) {
        SkinFileManager.SKINS.clear();
        SkinFileManager.CAPES.clear();
        ctx.getSource().sendFeedback(Component.translatable("customskincape.command.cleared"));
        return 1;
    }

    private static int setShare(CommandContext<FabricClientCommandSource> ctx, boolean on) {
        ClientSkinSync.setSharing(on);
        FabricClientCommandSource source = ctx.getSource();
        source.sendFeedback(Component.translatable(
                on ? "customskincape.command.share.on" : "customskincape.command.share.off"));
        if (on && !ClientSkinSync.available()) {
            source.sendFeedback(Component.translatable("customskincape.command.share.no_server"));
        }
        return on ? 1 : 0;
    }
}
