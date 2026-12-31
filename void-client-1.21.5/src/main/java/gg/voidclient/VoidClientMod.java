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
    public static net.minecraft.entity.LivingEntity lastAttackedEntity = null;
    public static long lastAttackedEntityAt = 0L;
    private static boolean prevOnGround = true;
    private static final java.util.List<double[]> activeJumpCircles = new java.util.ArrayList<>();
    private static int targetGlowTick = 0;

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
                if (entity instanceof net.minecraft.entity.LivingEntity living) {
                    lastAttackedEntity = living;
                    lastAttackedEntityAt = now;
                }
            }
            return ActionResult.PASS;
        });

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
                            client.world.addParticleClient(ParticleTypes.SNOWFLAKE, px, py, pz, 0.0, 0.01, 0.0);
                        } else if (CONFIG.aura.equals("stardust")) {
                            client.world.addParticleClient(ParticleTypes.END_ROD, px, py, pz, 0.0, 0.015, 0.0);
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

                            // Trigger selected kill animation when recently hit entity is defeated
                if (lastAttackedEntity != null && client.world != null) {
                    if (System.currentTimeMillis() - lastAttackedEntityAt > 6000L) {
                        lastAttackedEntity = null;
                    } else if (lastAttackedEntity.isDead() || lastAttackedEntity.getHealth() <= 0.0f) {
                        spawnKillAnimation(client, lastAttackedEntity.getX(), lastAttackedEntity.getY() + 1.0, lastAttackedEntity.getZ());
                        lastAttackedEntity = null;
                    }
                }
            // Jump Circles: detect jump & spawn expanding ground ring particles
            if (client.player != null && client.world != null) {
                boolean onGroundNow = client.player.isOnGround();
                if (CONFIG.jumpCirclesEnabled && prevOnGround && !onGroundNow && client.player.getVelocity().y > 0.12) {
                    activeJumpCircles.add(new double[] { client.player.getX(), client.player.getY() + 0.06, client.player.getZ(), (double) System.currentTimeMillis() });
                    if (activeJumpCircles.size() > 8) activeJumpCircles.remove(0);
                }
                prevOnGround = onGroundNow;
                if (!activeJumpCircles.isEmpty()) {
                    long jcNow = System.currentTimeMillis();
                    long lifeMs = Math.max(500L, Math.round(CONFIG.jumpCircleDuration * 1000.0));
                    java.util.Iterator<double[]> it = activeJumpCircles.iterator();
                    while (it.hasNext()) {
                        double[] c = it.next();
                        double p = (jcNow - c[3]) / (double) lifeMs;
                        if (p >= 1.0) { it.remove(); continue; }
                        double radius = (0.28 + p * 1.45) * Math.max(0.5, CONFIG.jumpCircleSize);
                        int segs = 14;
                        String st = CONFIG.jumpCircleStyle == null ? "amethyst_ring" : CONFIG.jumpCircleStyle;
                        for (int i = 0; i < segs; i++) {
                            double ang = (i / (double) segs) * Math.PI * 2.0 + p * 1.5;
                            double rx = c[0] + Math.cos(ang) * radius;
                            double rz = c[2] + Math.sin(ang) * radius;
                            var pt = switch (st) {
                                case "aurora" -> (i % 2 == 0) ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.WITCH;
                                case "neon_violet" -> ParticleTypes.DRAGON_BREATH;
                                case "crystal_white" -> ParticleTypes.END_ROD;
                                case "emerald" -> ParticleTypes.HAPPY_VILLAGER;
                                default -> (i % 3 == 0) ? ParticleTypes.END_ROD : ParticleTypes.PORTAL;
                            };
                            client.world.addParticleClient(pt, rx, c[1], rz, 0.0, 0.01, 0.0);
                        }
                    }
                }
            }
            // Target Glow orbiting particles around recently hit living entity
            if (lastAttackedEntity != null && client.world != null && CONFIG.targetGlowEffect != null && !CONFIG.targetGlowEffect.equals("none")) {
                if (lastAttackedEntity.isAlive() && System.currentTimeMillis() - lastAttackedEntityAt < 6000L) {
                    targetGlowTick++;
                    if (targetGlowTick % 2 == 0) {
                        spawnTargetGlow(client, lastAttackedEntity.getX(), lastAttackedEntity.getY(), lastAttackedEntity.getZ(), lastAttackedEntity.getHeight());
                    }
                }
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

    private static void spawnKillAnimation(MinecraftClient client, double x, double y, double z) {
        if (client.world == null || CONFIG.killAnimation == null || CONFIG.killAnimation.equals("none")) return;
        String anim = CONFIG.killAnimation;
        switch (anim) {
            case "amethyst_burst" -> {
                for (int i = 0; i < 18; i++) {
                    double a = (i / 18.0) * Math.PI * 2.0;
                    client.world.addParticleClient(ParticleTypes.WITCH, x, y, z, Math.cos(a) * 0.22, 0.14, Math.sin(a) * 0.22);
                }
            }
            case "lightning" -> {
                for (int i = 0; i < 16; i++) {
                    client.world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, x, y + i * 0.45, z, 0.0, 0.05, 0.0);
                }
            }
            case "particles" -> {
                for (int i = 0; i < 20; i++) {
                    double a = (i / 20.0) * Math.PI * 2.0;
                    client.world.addParticleClient(i % 2 == 0 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.PORTAL, x + Math.cos(a) * 0.4, y, z + Math.sin(a) * 0.4, Math.cos(a) * 0.1, 0.18, Math.sin(a) * 0.1);
                }
            }
            case "shockwave" -> {
                for (int i = 0; i < 24; i++) {
                    double a = (i / 24.0) * Math.PI * 2.0;
                    client.world.addParticleClient(ParticleTypes.END_ROD, x + Math.cos(a) * 0.2, y - 0.3, z + Math.sin(a) * 0.2, Math.cos(a) * 0.28, 0.01, Math.sin(a) * 0.28);
                }
            }
            case "dissolve" -> {
                for (int i = 0; i < 16; i++) {
                    client.world.addParticleClient(ParticleTypes.SOUL_FIRE_FLAME, x + (Math.random() - 0.5) * 0.8, y + (Math.random() - 0.5) * 0.8, z + (Math.random() - 0.5) * 0.8, 0.0, 0.08, 0.0);
                }
            }
            default -> {}
        }
    }

    private static void spawnTargetGlow(MinecraftClient client, double tx, double ty, double tz, double h) {
        if (client.world == null) return;
        String eff = CONFIG.targetGlowEffect;
        double t = System.currentTimeMillis() * 0.0045;
        int count = switch (eff) {
            case "dust", "wind" -> 6;
            case "stars", "flames" -> 4;
            default -> 3;
        };
        for (int i = 0; i < count; i++) {
            double ang = t + (i * Math.PI * 2.0 / count);
            double r = eff.equals("wind") ? 0.95 : (eff.equals("dust") ? 0.85 : 0.78);
            double py = ty + h * (0.28 + 0.55 * (0.5 + 0.5 * Math.sin(t * 1.4 + i * 2.0)));
            double px = tx + Math.cos(ang) * r;
            double pz = tz + Math.sin(ang) * r;
            switch (eff) {
                case "birds" -> client.world.addParticleClient(ParticleTypes.CLOUD, px, py + 0.25, pz, -Math.sin(ang) * 0.04, 0.01, Math.cos(ang) * 0.04);
                case "cards" -> client.world.addParticleClient(i % 2 == 0 ? ParticleTypes.CRIT : ParticleTypes.ENCHANTED_HIT, px, py, pz, 0.0, 0.02, 0.0);
                case "wind" -> client.world.addParticleClient(ParticleTypes.WHITE_ASH, px, ty + 0.2 + (i * h * 0.14), pz, -Math.sin(ang) * 0.09, 0.02, Math.cos(ang) * 0.09);
                case "dust" -> client.world.addParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, ty + h * 0.4, pz, (Math.random() - 0.5) * 0.04, 0.02, (Math.random() - 0.5) * 0.04);
                case "flames" -> client.world.addParticleClient(ParticleTypes.FLAME, px, py, pz, 0.0, 0.03, 0.0);
                case "amethyst_shards" -> client.world.addParticleClient(ParticleTypes.WITCH, px, py, pz, 0.0, 0.025, 0.0);
                case "aurora_ring" -> client.world.addParticleClient(i % 2 == 0 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.PORTAL, px, ty + h * 0.55, pz, 0.0, 0.01, 0.0);
                case "stars" -> client.world.addParticleClient(ParticleTypes.END_ROD, px, py + 0.15, pz, 0.0, 0.02, 0.0);
                case "butterflies" -> client.world.addParticleClient(i % 2 == 0 ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.WITCH, px, py + 0.2, pz, 0.0, 0.015, 0.0);
                default -> {}
            }
        }
    }
}
