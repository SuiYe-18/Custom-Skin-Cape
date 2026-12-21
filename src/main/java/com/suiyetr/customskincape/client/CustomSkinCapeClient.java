package com.suiyetr.customskincape.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import com.suiyetr.customskincape.client.config.ClientConfig;
import com.suiyetr.customskincape.client.gui.SettingsScreenFactory;
import com.suiyetr.customskincape.client.skin.SkinEntry;
import com.suiyetr.customskincape.client.skin.SkinFileManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.slf4j.Logger;

import java.util.List;
import java.util.Locale;

public final class CustomSkinCapeClient {

    private static final Logger LOGGER = LogUtils.getLogger();

    private CustomSkinCapeClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(CustomSkinCapeClient::onClientSetup);
        MinecraftForge.EVENT_BUS.addListener(CustomSkinCapeClient::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(ScreenHooks::onScreenInit);
        MinecraftForge.EVENT_BUS.addListener(ScreenHooks::onScreenRender);
        MinecraftForge.EVENT_BUS.addListener(ScreenHooks::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(CustomSkinCapeClient::onLogin);
        MinecraftForge.EVENT_BUS.addListener(CustomSkinCapeClient::onLogout);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> SettingsScreenFactory.create(parent)));
    }

    private static void onLogin(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        com.suiyetr.customskincape.client.net.ClientSkinSync.onJoin();
    }

    private static void onLogout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        com.suiyetr.customskincape.client.net.ClientSkinSync.onLeave();
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ClientConfig.load();
            com.suiyetr.customskincape.client.compat.ModCompat.logSummary();
            ShareState.setEnabled(ClientConfig.get().shareWithOtherPlayers);
            SkinFileManager.SKINS.scan();
            SkinFileManager.CAPES.scan();
            LOGGER.info("Custom Skin & Cape client ready");
        });
    }

    private static void onRegisterCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("customskincape")
                .then(Commands.literal("skin")
                        .then(Commands.argument("file", StringArgumentType.greedyString())
                                .executes(ctx -> applySkin(ctx))))
                .then(Commands.literal("cape")
                        .then(Commands.argument("file", StringArgumentType.greedyString())
                                .executes(ctx -> applyCape(ctx))))
                .then(Commands.literal("list").executes(CustomSkinCapeClient::list))
                .then(Commands.literal("reload").executes(CustomSkinCapeClient::reload))
                .then(Commands.literal("clear").executes(CustomSkinCapeClient::clear))
                .then(Commands.literal("share")
                        .then(Commands.literal("on").executes(ctx -> setShare(ctx, true)))
                        .then(Commands.literal("off").executes(ctx -> setShare(ctx, false)))));
    }

    private static int applySkin(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "file");
        CommandSourceStack source = ctx.getSource();
        if (SkinFileManager.SKINS.apply(name)) {
            com.suiyetr.customskincape.client.net.ClientSkinSync.shareCurrent();
            source.sendSuccess(() -> Component.translatable("customskincape.command.skin.applied",
                    SkinFileManager.SKINS.appliedName()), false);
            return 1;
        }
        source.sendFailure(Component.translatable("customskincape.command.not_found", name));
        return 0;
    }

    private static int applyCape(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "file");
        CommandSourceStack source = ctx.getSource();
        if (SkinFileManager.CAPES.apply(name)) {
            com.suiyetr.customskincape.client.net.ClientSkinSync.shareCurrent();
            source.sendSuccess(() -> Component.translatable("customskincape.command.cape.applied",
                    SkinFileManager.CAPES.appliedName()), false);
            return 1;
        }
        source.sendFailure(Component.translatable("customskincape.command.not_found", name));
        return 0;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        List<SkinEntry> skins = SkinFileManager.SKINS.list();
        List<SkinEntry> capes = SkinFileManager.CAPES.list();
        source.sendSuccess(() -> Component.translatable("customskincape.command.list.header",
                String.valueOf(skins.size()), String.valueOf(capes.size())), false);
        for (SkinEntry entry : skins) {
            source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                    "  skin: %s (%d × %d, %s)", entry.name(), entry.width(), entry.height(),
                    entry.modelLabel())), false);
        }
        for (SkinEntry entry : capes) {
            source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                    "  cape: %s (%d × %d)", entry.name(), entry.width(), entry.height())), false);
        }
        return skins.size() + capes.size();
    }

    private static int reload(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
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
        source.sendSuccess(() -> Component.translatable("customskincape.command.reload",
                String.valueOf(skins), String.valueOf(capes)), false);
        return skins + capes;
    }

    private static int clear(CommandContext<CommandSourceStack> ctx) {
        SkinFileManager.SKINS.clear();
        SkinFileManager.CAPES.clear();
        ctx.getSource().sendSuccess(() -> Component.translatable("customskincape.command.cleared"), false);
        return 1;
    }

    private static int setShare(CommandContext<CommandSourceStack> ctx, boolean on) {
        com.suiyetr.customskincape.client.net.ClientSkinSync.setSharing(on);
        ctx.getSource().sendSuccess(() -> Component.translatable(
                on ? "customskincape.command.share.on" : "customskincape.command.share.off"), false);
        if (on && !com.suiyetr.customskincape.client.net.ClientSkinSync.available()) {
            ctx.getSource().sendSuccess(
                    () -> Component.translatable("customskincape.command.share.no_server"), false);
        }
        return on ? 1 : 0;
    }
}
