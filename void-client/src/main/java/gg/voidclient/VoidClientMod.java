package gg.voidclient;

import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.hud.VoidHudRenderer;
import gg.voidclient.screen.VoidHudModulesScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class VoidClientMod implements ClientModInitializer {
    public static final String MOD_ID = "void_client";
    public static final String VERSION = "1.2.0";
    public static VoidClientConfig CONFIG = VoidClientConfig.load();
    public static boolean toggleSprintEnabled = false;
    public static boolean zooming = false;

    private static KeyBinding openHudMenuKey;
    private static KeyBinding zoomKey;
    private static KeyBinding sprintToggleKey;

    @Override
    public void onInitializeClient() {
        CONFIG = VoidClientConfig.load();

        openHudMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.void_client.hud_menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            "Void Client"
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.void_client.zoom",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            "Void Client"
        ));
        sprintToggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.void_client.toggle_sprint",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "Void Client"
        ));

        HudRenderCallback.EVENT.register(VoidHudRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openHudMenuKey.wasPressed()) {
                if (client.player != null && client.currentScreen == null) {
                    client.setScreen(new VoidHudModulesScreen(null));
                }
            }
            while (sprintToggleKey.wasPressed()) {
                if (CONFIG.showSprint) {
                    toggleSprintEnabled = !toggleSprintEnabled;
                }
            }
            if (CONFIG.showSprint && toggleSprintEnabled && client.player != null && client.options.forwardKey.isPressed()) {
                client.player.setSprinting(true);
            }
            zooming = CONFIG.showZoom && zoomKey.isPressed();
            VoidHudRenderer.tickClickCounters(client);
        });
    }
}
