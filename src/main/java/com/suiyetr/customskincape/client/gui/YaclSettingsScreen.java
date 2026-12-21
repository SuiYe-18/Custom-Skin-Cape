package com.suiyetr.customskincape.client.gui;

import com.suiyetr.customskincape.client.compat.ModCompat;
import com.suiyetr.customskincape.client.config.ClientConfig;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Method;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Yet Another Config Lib variant, built entirely through reflection: YACL is a soft
 * dependency, so its classes must not be linked at build time. Any failure throws
 * out of {@link #create(Screen)} and the factory falls back to the built-in screen.
 */
final class YaclSettingsScreen {

    private static final String API = "dev.isxander.yacl3.api.";

    private YaclSettingsScreen() {
    }

    static Screen create(Screen parent) throws Exception {
        Class<?> yacl = Class.forName(API + "YetAnotherConfigLib");
        Class<?> yaclBuilder = Class.forName(API + "YetAnotherConfigLib$Builder");
        Class<?> category = Class.forName(API + "ConfigCategory");
        Class<?> categoryBuilder = Class.forName(API + "ConfigCategory$Builder");
        Class<?> option = Class.forName(API + "Option");
        Class<?> optionBuilder = Class.forName(API + "Option$Builder");
        Class<?> booleanController = Class.forName(API + "controller.BooleanControllerBuilder");
        Class<?> controllerBuilder = Class.forName(API + "controller.ControllerBuilder");

        Object root = yacl.getMethod("createBuilder").invoke(null);
        yaclBuilder.getMethod("title", Component.class)
                .invoke(root, Component.translatable("customskincape.title"));

        Object categoryObj = category.getMethod("createBuilder").invoke(null);
        categoryBuilder.getMethod("name", Component.class)
                .invoke(categoryObj, Component.translatable("customskincape.config.category.client"));

        ClientConfig config = ClientConfig.get();
        addToggle(categoryBuilder, categoryObj, option, optionBuilder, booleanController, controllerBuilder,
                "customskincape.setting.enable_skin", true,
                () -> config.enableCustomSkin, value -> config.enableCustomSkin = value);
        addToggle(categoryBuilder, categoryObj, option, optionBuilder, booleanController, controllerBuilder,
                "customskincape.setting.enable_cape", true,
                () -> config.enableCustomCape, value -> config.enableCustomCape = value);
        addToggle(categoryBuilder, categoryObj, option, optionBuilder, booleanController, controllerBuilder,
                "customskincape.setting.share", false,
                () -> config.shareWithOtherPlayers,
                value -> com.suiyetr.customskincape.client.net.ClientSkinSync.setSharing(value));
        if (ModCompat.CUSTOM_SKIN_LOADER) {
            addToggle(categoryBuilder, categoryObj, option, optionBuilder, booleanController, controllerBuilder,
                    "customskincape.setting.external_loader", false,
                    () -> config.preferExternalSkinLoader, value -> config.preferExternalSkinLoader = value);
        }

        Object builtCategory = categoryBuilder.getMethod("build").invoke(categoryObj);
        yaclBuilder.getMethod("category", category).invoke(root, builtCategory);
        yaclBuilder.getMethod("save", Runnable.class).invoke(root, (Runnable) ClientConfig::save);
        Object lib = yaclBuilder.getMethod("build").invoke(root);
        return (Screen) yacl.getMethod("generateScreen", Screen.class).invoke(lib, parent);
    }

    private static void addToggle(Class<?> categoryBuilder, Object categoryObj, Class<?> option,
                                  Class<?> optionBuilder, Class<?> booleanController, Class<?> controllerBuilder,
                                  String key, boolean defaultValue,
                                  Supplier<Boolean> getter, Consumer<Boolean> setter) throws Exception {
        Object builder = option.getMethod("createBuilder").invoke(null);
        optionBuilder.getMethod("name", Component.class).invoke(builder, Component.translatable(key));
        optionBuilder.getMethod("binding", Object.class, Supplier.class, Consumer.class)
                .invoke(builder, defaultValue, getter, setter);

        Method controllerMethod = optionBuilder.getMethod("controller", Function.class);
        Function<Object, Object> controllerFactory = target -> {
            try {
                Object boolBuilder = booleanController.getMethod("create", option).invoke(null, target);
                return controllerBuilder.getMethod("build").invoke(boolBuilder);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        };
        controllerMethod.invoke(builder, controllerFactory);

        Object builtOption = optionBuilder.getMethod("build").invoke(builder);
        categoryBuilder.getMethod("option", option).invoke(categoryObj, builtOption);
    }
}
