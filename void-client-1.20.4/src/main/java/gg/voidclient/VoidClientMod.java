package gg.voidclient;

import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.cosmetics.VoidCosmeticsFeatureRenderer;
import gg.voidclient.hud.VoidHudRenderer;
import gg.voidclient.screen.VoidHudModulesScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public final class VoidClientMod implements ClientModInitializer {
    public static final String MOD_ID = "void_client";
    public static final String VERSION = "1.3.0";
    public static VoidClientConfig CONFIG = VoidClientConfig.load();
    public static boolean toggleSprintEnabled = false;
    public static boolean zooming = false;

    // Live PvP stats
    public static int comboCount = 0;
    public static long lastHitAt = 0L;
    public static double lastReach = 0.0;
    public static long lastReachAt = 0L;
    private static int savedFovBeforeZoom = -1;
    private static int auraParticleTick = 0;
    private static boolean appliedNightVision = false;

    private static KeyBinding openHudMenuKey;
    private static KeyBinding zoomKey;
    private static KeyBinding sprintToggleKey;

    @Override
    public void onInitializeClient() {
        CONFIG = VoidClientConfig.load();

        openHudMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.void_client.hud_menu",
            InputUtil.Type.KEYSYM,
            CONFIG.menuKeyCode,
            "Void Client"
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.void_client.zoom",
            CONFIG.zoomKeyMouse ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM,
            CONFIG.zoomKeyCode,
            "Void Client"
        ));
        sprintToggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.void_client.toggle_sprint",
            CONFIG.sprintKeyMouse ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM,
            CONFIG.sprintKeyCode,
            "Void Client"
        ));

        // Register 3D in-game cosmetics layer (Capes, Halo/Crown/Visor, Wings, Auras)
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                registrationHelper.register(new VoidCosmeticsFeatureRenderer(playerRenderer));
            }
        });

        // Track PvP combo & reach accurately on client attacks
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (world.isClient && mc.player != null && player.getId() == mc.player.getId()) {
                long now = System.currentTimeMillis();
                double dist = hitResult != null
                    ? player.getEyePos().distanceTo(hitResult.getPos())
                    : player.getEyePos().distanceTo(entity.getBoundingBox().getCenter());
                lastReach = Math.min(6.0, dist);
                lastReachAt = now;
                if (now - lastHitAt < 2500L) {
                    comboCount++;
                } else {
                    comboCount = 1;
                }
                lastHitAt = now;
            }
            return ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register((ctx, tickDelta) -> VoidHudRenderer.render(ctx, tickDelta));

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
            if (client.player != null) {
                // Auto Sprint
                if (CONFIG.showSprint && toggleSprintEnabled && client.options.forwardKey.isPressed()) {
                    client.player.setSprinting(true);
                }
                // Reset combo when taking damage or idle
                long now = System.currentTimeMillis();
                if (client.player.hurtTime > 8 || (comboCount > 0 && now - lastHitAt > 3500L)) {
                    comboCount = 0;
                }
                // Client-side Fullbright (safe hidden Night Vision, works seamlessly with Sodium!)
                if (CONFIG.showFullbright) {
                    StatusEffectInstance existing = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
                    if (existing == null || (!existing.isAmbient() && existing.getDuration() < 260)) {
                        client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
                        appliedNightVision = true;
                    }
                } else if (appliedNightVision) {
                    StatusEffectInstance existing = client.player.getStatusEffect(StatusEffects.NIGHT_VISION);
                    if (existing != null && !existing.shouldShowIcon() && !existing.shouldShowParticles()) {
                        client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                    }
                    appliedNightVision = false;
                }

                // Live ambient aura particles around the player (visible nicely in F5!)
                if (CONFIG.cosmeticsEnabled && CONFIG.aura != null && !CONFIG.aura.equals("none") && client.world != null) {
                    auraParticleTick++;
                    if (auraParticleTick % 4 == 0 && !client.options.getPerspective().isFirstPerson()) {
                        double angle = (System.currentTimeMillis() % 10000L) * 0.0045;
                        double px = client.player.getX() + Math.cos(angle) * 0.7;
                        double pz = client.player.getZ() + Math.sin(angle) * 0.7;
                        double py = client.player.getY() + 0.5 + Math.sin(angle * 2.0) * 0.35;
                        if (CONFIG.aura.equals("ice_ring")) {
                            client.world.addParticle(ParticleTypes.SNOWFLAKE, px, py, pz, 0.0, 0.01, 0.0);
                        } else if (CONFIG.aura.equals("stardust")) {
                            client.world.addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0, 0.015, 0.0);
                        }
                    }
                }
            }

            // Smooth zero-mixin Zoom (saves & restores exact user FOV!)
            boolean wantZoom = CONFIG.showZoom && client.currentScreen == null && zoomKey.isPressed();
            if (wantZoom && !zooming) {
                savedFovBeforeZoom = client.options.getFov().getValue();
                int targetFov = Math.max(30, Math.round(savedFovBeforeZoom / (float) Math.max(2, CONFIG.zoomFactor)));
                client.options.getFov().setValue(targetFov);
                zooming = true;
            } else if (!wantZoom && zooming) {
                if (savedFovBeforeZoom >= 30) {
                    client.options.getFov().setValue(savedFovBeforeZoom);
                }
                savedFovBeforeZoom = -1;
                zooming = false;
            }

            VoidHudRenderer.tickClickCounters(client);
        });
    }

    public static void applyKeybinds() {
        if (openHudMenuKey != null) {
            openHudMenuKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(CONFIG.menuKeyCode));
        }
        if (zoomKey != null) {
            zoomKey.setBoundKey((CONFIG.zoomKeyMouse ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM).createFromCode(CONFIG.zoomKeyCode));
        }
        if (sprintToggleKey != null) {
            sprintToggleKey.setBoundKey((CONFIG.sprintKeyMouse ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM).createFromCode(CONFIG.sprintKeyCode));
        }
        KeyBinding.updateKeysByCode();
        CONFIG.save();
    }

    public static boolean matchesMenuKey(int keyCode) {
        return keyCode == CONFIG.menuKeyCode;
    }

    public static String formatKeyLabel(int code, boolean isMouse) {
        if (isMouse) {
            return switch (code) {
                case 0 -> "LPM";
                case 1 -> "PPM";
                case 2 -> "ŚPM";
                default -> "M" + (code + 1);
            };
        }
        return switch (code) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "P.Shift";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L.Shift";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "P.Ctrl";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L.Ctrl";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "P.Alt";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L.Alt";
            case GLFW.GLFW_KEY_SPACE -> "Spacja";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
            case GLFW.GLFW_KEY_ENTER -> "Enter";
            case GLFW.GLFW_KEY_BACKSPACE -> "Back";
            case GLFW.GLFW_KEY_INSERT -> "Ins";
            case GLFW.GLFW_KEY_DELETE -> "Del";
            case GLFW.GLFW_KEY_HOME -> "Home";
            case GLFW.GLFW_KEY_END -> "End";
            case GLFW.GLFW_KEY_PAGE_UP -> "PgUp";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "PgDn";
            case GLFW.GLFW_KEY_UP -> "↑";
            case GLFW.GLFW_KEY_DOWN -> "↓";
            case GLFW.GLFW_KEY_LEFT -> "←";
            case GLFW.GLFW_KEY_RIGHT -> "→";
            default -> {
                if (code >= GLFW.GLFW_KEY_F1 && code <= GLFW.GLFW_KEY_F12) {
                    yield "F" + (code - GLFW.GLFW_KEY_F1 + 1);
                }
                String name = GLFW.glfwGetKeyName(code, 0);
                yield (name != null && !name.isEmpty()) ? name.toUpperCase() : ("K" + code);
            }
        };
    }
}
