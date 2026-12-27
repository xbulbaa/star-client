package gg.voidclient.screen;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

import java.lang.reflect.Constructor;

/**
 * Safe reflection bridge for Mod Menu and In-Game Account Switcher (IAS) native GUIs
 * with zero hard compile-time dependencies so every Void Client build works with or without them.
 */
public final class VoidIntegrations {
    private VoidIntegrations() {}

    public static boolean isModMenuLoaded() {
        return FabricLoader.getInstance().isModLoaded("modmenu");
    }

    public static boolean isIasLoaded() {
        return FabricLoader.getInstance().isModLoaded("ias");
    }

    public static String getMinecraftVersion() {
        return FabricLoader.getInstance()
            .getModContainer("minecraft")
            .map(c -> c.getMetadata().getVersion().getFriendlyString())
            .orElse("1.21");
    }

    public static String getModVersion(String modId) {
        return FabricLoader.getInstance()
            .getModContainer(modId)
            .map(c -> c.getMetadata().getVersion().getFriendlyString())
            .orElse("");
    }

    public static boolean openNativeModMenu(MinecraftClient mc, Screen parent) {
        if (mc == null || !isModMenuLoaded()) return false;
        String[] candidates = {
            "com.terraformersmc.modmenu.gui.ModsScreen"
        };
        return openScreenByReflection(mc, parent, candidates);
    }

    public static boolean openNativeIas(MinecraftClient mc, Screen parent) {
        if (mc == null || !isIasLoaded()) return false;
        String[] candidates = {
            "ru.vidtu.ias.screen.AccountScreen",
            "the_fireplace.ias.gui.GuiAccountSelector",
            "the_fireplace.ias.gui.AccountListScreen"
        };
        return openScreenByReflection(mc, parent, candidates);
    }

    private static boolean openScreenByReflection(MinecraftClient mc, Screen parent, String[] classNames) {
        for (String name : classNames) {
            try {
                Class<?> cls = Class.forName(name);
                try {
                    Constructor<?> ctor = cls.getConstructor(Screen.class);
                    Object instance = ctor.newInstance(parent);
                    if (instance instanceof Screen screen) {
                        mc.setScreen(screen);
                        return true;
                    }
                } catch (NoSuchMethodException ignored) {
                    Constructor<?> ctor = cls.getConstructor();
                    Object instance = ctor.newInstance();
                    if (instance instanceof Screen screen) {
                        mc.setScreen(screen);
                        return true;
                    }
                }
            } catch (Throwable ignored) {
                // try next candidate class name
            }
        }
        return false;
    }
}
