// Zero-dependency generator for the real Void Client Fabric mod source bundle (v1.2.0).
// Features:
// 1. Compact Lunar-style main title screen ("VOID CLIENT") over animated cosmic space + black hole
// 2. Frameless floating 3D beveled ESC pause menu (NO outer box frame, Feather-inspired)
// 3. 12 floating 3D HUD modules (Right Shift): FPS, XYZ, Keystrokes, Ping, Zegar, Pancerz,
//    CPS, Sprint, Zoom, Efekty, Biom, Celownik+
// Leaves InventoryScreen / containers (EQ) 100% vanilla untouched. NOT a resource pack (txt).

export interface VoidHudModuleConfig {
  showFps: boolean;
  showCoords: boolean;
  showKeystrokes: boolean;
  showPing: boolean;
  showClock: boolean;
  showArmor: boolean;
  showCps: boolean;
  showSprint: boolean;
  showZoom: boolean;
  showPotions: boolean;
  showBiome: boolean;
  showCrosshair: boolean;
  customTitleScreen: boolean;
}

export const DEFAULT_VOID_HUD_MODULES: VoidHudModuleConfig = {
  showFps: true,
  showCoords: true,
  showKeystrokes: true,
  showPing: true,
  showClock: true,
  showArmor: true,
  showCps: true,
  showSprint: true,
  showZoom: true,
  showPotions: true,
  showBiome: true,
  showCrosshair: true,
  customTitleScreen: true,
};

interface ZipEntry {
  name: string;
  data: Uint8Array;
}

const CRC_TABLE = (() => {
  const table = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let k = 0; k < 8; k++) {
      c = (c & 1) !== 0 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    }
    table[i] = c >>> 0;
  }
  return table;
})();

function crc32(data: Uint8Array): number {
  let c = 0xffffffff;
  for (let i = 0; i < data.length; i++) {
    c = CRC_TABLE[(c ^ data[i]) & 0xff] ^ (c >>> 8);
  }
  return (c ^ 0xffffffff) >>> 0;
}

function writeU16(view: DataView, offset: number, val: number) {
  view.setUint16(offset, val & 0xffff, true);
}

function writeU32(view: DataView, offset: number, val: number) {
  view.setUint32(offset, val >>> 0, true);
}

function buildStoredZip(entries: ZipEntry[]): Uint8Array {
  const enc = new TextEncoder();
  const parts: Uint8Array[] = [];
  const centralParts: Uint8Array[] = [];
  let offset = 0;

  for (const entry of entries) {
    const nameBytes = enc.encode(entry.name);
    const data = entry.data;
    const crc = crc32(data);

    const localHeader = new Uint8Array(30 + nameBytes.length);
    const lv = new DataView(localHeader.buffer);
    writeU32(lv, 0, 0x04034b50);
    writeU16(lv, 4, 20);
    writeU16(lv, 6, 0x0800);
    writeU16(lv, 8, 0);
    writeU16(lv, 10, 0);
    writeU16(lv, 12, 0);
    writeU32(lv, 14, crc);
    writeU32(lv, 18, data.length);
    writeU32(lv, 22, data.length);
    writeU16(lv, 26, nameBytes.length);
    writeU16(lv, 28, 0);
    localHeader.set(nameBytes, 30);

    const centralHeader = new Uint8Array(46 + nameBytes.length);
    const cv = new DataView(centralHeader.buffer);
    writeU32(cv, 0, 0x02014b50);
    writeU16(cv, 4, 20);
    writeU16(cv, 6, 20);
    writeU16(cv, 8, 0x0800);
    writeU16(cv, 10, 0);
    writeU16(cv, 12, 0);
    writeU16(cv, 14, 0);
    writeU32(cv, 16, crc);
    writeU32(cv, 20, data.length);
    writeU32(cv, 24, data.length);
    writeU16(cv, 28, nameBytes.length);
    writeU16(cv, 30, 0);
    writeU16(cv, 32, 0);
    writeU16(cv, 34, 0);
    writeU16(cv, 36, 0);
    writeU32(cv, 38, 0);
    writeU32(cv, 42, offset);
    centralHeader.set(nameBytes, 46);

    parts.push(localHeader, data);
    centralParts.push(centralHeader);
    offset += localHeader.length + data.length;
  }

  let centralSize = 0;
  for (const cp of centralParts) centralSize += cp.length;

  const end = new Uint8Array(22);
  const ev = new DataView(end.buffer);
  writeU32(ev, 0, 0x06054b50);
  writeU16(ev, 4, 0);
  writeU16(ev, 6, 0);
  writeU16(ev, 8, entries.length);
  writeU16(ev, 10, entries.length);
  writeU32(ev, 12, centralSize);
  writeU32(ev, 16, offset);
  writeU16(ev, 20, 0);

  const total = offset + centralSize + end.length;
  const out = new Uint8Array(total);
  let pos = 0;
  for (const p of parts) {
    out.set(p, pos);
    pos += p.length;
  }
  for (const cp of centralParts) {
    out.set(cp, pos);
    pos += cp.length;
  }
  out.set(end, pos);
  return out;
}

function text(s: string): Uint8Array {
  return new TextEncoder().encode(s);
}

function buildFiles(modules: VoidHudModuleConfig): Array<{ path: string; content: string }> {
  const root = 'void-client';

  const gradleProperties = `org.gradle.jvmargs=-Xmx2G
minecraft_version=1.21.4
yarn_mappings=1.21.4+build.8
loader_version=0.16.10
fabric_version=0.119.2+1.21.4
mod_version=1.2.0
maven_group=gg.voidclient
archives_base_name=void-client
`;

  const settingsGradle = `pluginManagement {
    repositories {
        maven { name = "Fabric"; url = "https://maven.fabricmc.net/" }
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "void-client"
`;

  const buildGradle = `plugins {
    id 'fabric-loom' version '1.9-SNAPSHOT'
    id 'java'
}

version = project.mod_version
group = project.maven_group

base {
    archivesName = project.archives_base_name
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
    withSourcesJar()
}

repositories {
    mavenCentral()
}

dependencies {
    minecraft "com.mojang:minecraft:\${project.minecraft_version}"
    mappings "net.fabricmc:yarn:\${project.yarn_mappings}:v2"
    modImplementation "net.fabricmc:fabric-loader:\${project.loader_version}"
    modImplementation "net.fabricmc.fabric-api:fabric-api:\${project.fabric_version}"
}

processResources {
    inputs.property "version", project.version
    filesMatching("fabric.mod.json") {
        expand "version": project.version
    }
}

tasks.withType(JavaCompile).configureEach {
    it.options.release = 21
    it.options.encoding = "UTF-8"
}
`;

  const fabricModJson = `{
  "schemaVersion": 1,
  "id": "void_client",
  "version": "\${version}",
  "name": "Void Client",
  "description": "Compact Lunar-style cosmic main menu, frameless 3D floating ESC menu & 12 HUD modules (EQ remains untouched).",
  "authors": ["Void Client"],
  "license": "MIT",
  "environment": "client",
  "entrypoints": {
    "client": [
      "gg.voidclient.VoidClientMod"
    ]
  },
  "mixins": [
    "void-client.mixins.json"
  ],
  "depends": {
    "fabricloader": ">=0.16.0",
    "minecraft": "~1.21.4",
    "java": ">=21",
    "fabric-api": "*"
  }
}
`;

  const mixinJson = `{
  "required": true,
  "minVersion": "0.8",
  "package": "gg.voidclient.mixin",
  "compatibilityLevel": "JAVA_21",
  "client": [
    "MinecraftClientMixin",
    "InGameHudMixin"
  ],
  "injectors": {
    "defaultRequire": 1
  }
}`;

  const mainJava = `package gg.voidclient;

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
`;

  const configJava = `package gg.voidclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class VoidClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance()
        .getConfigDir()
        .resolve("void-client.json");

    public boolean showFps = ${modules.showFps};
    public boolean showCoords = ${modules.showCoords};
    public boolean showKeystrokes = ${modules.showKeystrokes};
    public boolean showPing = ${modules.showPing};
    public boolean showClock = ${modules.showClock};
    public boolean showArmor = ${modules.showArmor};
    public boolean showCps = ${modules.showCps};
    public boolean showSprint = ${modules.showSprint};
    public boolean showZoom = ${modules.showZoom};
    public boolean showPotions = ${modules.showPotions};
    public boolean showBiome = ${modules.showBiome};
    public boolean showCrosshair = ${modules.showCrosshair};
    public boolean replaceTitleScreen = ${modules.customTitleScreen};
    public boolean replaceEscMenu = true;
    public boolean fpsBoostEnabled = true;

    // 0 = Krzyż+, 1 = Kropka, 2 = Kółko
    public int crosshairStyle = 0;
    public boolean snapEnabled = true;

    // Normalized [fx, fy] positions in range [0..1] relative to (screenSize - widgetScaledSize)
    public Map<String, float[]> hudPositions = new HashMap<>();
    // Per-widget visual scale in range [0.6..2.0]
    public Map<String, Float> hudScales = new HashMap<>();

    public static VoidClientConfig load() {
        try {
            if (Files.exists(PATH)) {
                String raw = Files.readString(PATH, StandardCharsets.UTF_8);
                VoidClientConfig cfg = GSON.fromJson(raw, VoidClientConfig.class);
                if (cfg != null) {
                    if (cfg.hudPositions == null) cfg.hudPositions = new HashMap<>();
                    if (cfg.hudScales == null) cfg.hudScales = new HashMap<>();
                    if (cfg.crosshairStyle < 0 || cfg.crosshairStyle > 2) cfg.crosshairStyle = 0;
                    return cfg;
                }
            }
        } catch (Exception ignored) {
        }
        VoidClientConfig fresh = new VoidClientConfig();
        fresh.save();
        return fresh;
    }

    public float getHudScale(String id) {
        if (hudScales == null) return 1.0f;
        Float s = hudScales.get(id);
        if (s == null || !Float.isFinite(s)) return 1.0f;
        return Math.max(0.6f, Math.min(2.0f, Math.round(s * 10f) / 10f));
    }

    public void setHudScale(String id, float scale) {
        if (hudScales == null) hudScales = new HashMap<>();
        float clamped = Math.max(0.6f, Math.min(2.0f, Math.round(scale * 10f) / 10f));
        hudScales.put(id, clamped);
    }

    public int[] getHudPos(String id, int screenW, int screenH, int boxW, int boxH, int defaultX, int defaultY) {
        int maxX = Math.max(2, screenW - boxW - 2);
        int maxY = Math.max(2, screenH - boxH - 2);
        if (hudPositions != null) {
            float[] norm = hudPositions.get(id);
            if (norm != null && norm.length == 2 && Float.isFinite(norm[0]) && Float.isFinite(norm[1])) {
                int x = Math.round(norm[0] * Math.max(1, screenW - boxW));
                int y = Math.round(norm[1] * Math.max(1, screenH - boxH));
                return new int[] {
                    Math.max(2, Math.min(maxX, x)),
                    Math.max(2, Math.min(maxY, y))
                };
            }
        }
        return new int[] {
            Math.max(2, Math.min(maxX, defaultX)),
            Math.max(2, Math.min(maxY, defaultY))
        };
    }

    public void setHudPos(String id, int x, int y, int screenW, int screenH, int boxW, int boxH) {
        if (hudPositions == null) hudPositions = new HashMap<>();
        int spanX = Math.max(1, screenW - boxW);
        int spanY = Math.max(1, screenH - boxH);
        int cx = Math.max(2, Math.min(Math.max(2, screenW - boxW - 2), x));
        int cy = Math.max(2, Math.min(Math.max(2, screenH - boxH - 2), y));
        float fx = Math.max(0f, Math.min(1f, cx / (float) spanX));
        float fy = Math.max(0f, Math.min(1f, cy / (float) spanY));
        hudPositions.put(id, new float[] { fx, fy });
    }

    public void resetHudLayout() {
        if (hudPositions == null) hudPositions = new HashMap<>();
        if (hudScales == null) hudScales = new HashMap<>();
        hudPositions.clear();
        hudScales.clear();
        save();
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}`;

  const mixinJava = `package gg.voidclient.mixin;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidPauseScreen;
import gg.voidclient.screen.VoidTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow @Nullable public Screen currentScreen;

    // Replaces TitleScreen (Lunar-style cosmic menu) and GameMenuScreen (frameless 3D floating Void ESC).
    // InventoryScreen / HandledScreen / containers (EQ) remain 100% vanilla untouched.
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen voidClient$replaceScreens(Screen screen) {
        if (
            VoidClientMod.CONFIG.replaceTitleScreen
                && screen instanceof TitleScreen
                && !(screen instanceof VoidTitleScreen)
        ) {
            return new VoidTitleScreen();
        }
        if (
            VoidClientMod.CONFIG.replaceEscMenu
                && screen instanceof GameMenuScreen
                && !(screen instanceof VoidPauseScreen)
                && this.currentScreen == null
        ) {
            return new VoidPauseScreen();
        }
        return screen;
    }
}
`;

  const cosmicJava = `package gg.voidclient.screen;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Animated outer-space backdrop with layered smooth teal/cyan nebula clouds,
 * twinkling 4-point sparkle stars, and a dramatic luminous circular cold-quasar black hole ring.
 */
public final class VoidCosmicRenderer {
    private static final int STAR_COUNT = 260;
    private static final float[] STAR_X = new float[STAR_COUNT];
    private static final float[] STAR_Y = new float[STAR_COUNT];
    private static final float[] STAR_DEPTH = new float[STAR_COUNT];
    private static final float[] STAR_PHASE = new float[STAR_COUNT];
    private static final int[] STAR_SIZE = new int[STAR_COUNT];
    private static final boolean[] STAR_CYAN = new boolean[STAR_COUNT];
    private static final boolean[] STAR_SPARKLE = new boolean[STAR_COUNT];

    static {
        Random rng = new Random(20261225L);
        for (int i = 0; i < STAR_COUNT; i++) {
            STAR_X[i] = rng.nextFloat();
            STAR_Y[i] = rng.nextFloat();
            STAR_DEPTH[i] = 0.25f + rng.nextFloat() * 0.75f;
            STAR_PHASE[i] = rng.nextFloat() * (float) (Math.PI * 2);
            float roll = rng.nextFloat();
            STAR_SIZE[i] = roll > 0.86f ? 2 : 1;
            STAR_CYAN[i] = rng.nextFloat() > 0.48f;
            STAR_SPARKLE[i] = roll > 0.93f;
        }
    }

    private VoidCosmicRenderer() {}

    public static void renderSpace(DrawContext ctx, int width, int height, int mouseX, int mouseY) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        float px = ((mouseX / (float) Math.max(1, width)) - 0.5f) * 14f;
        float py = ((mouseY / (float) Math.max(1, height)) - 0.5f) * 10f;

        // Deep void background gradient
        ctx.fillGradient(0, 0, width, height, 0xFF010308, 0xFF030B17);

        // Smooth layered diagonal teal/cyan nebula clouds matching the preview
        drawGlowDisc(ctx, (int) (width * 0.16f - px * 0.12f), (int) (height * 0.74f), Math.max(110, width / 3), 0x1E0D9488);
        drawGlowDisc(ctx, (int) (width * 0.30f - px * 0.10f), (int) (height * 0.62f), Math.max(85, width / 4), 0x1414B8A6);
        drawGlowDisc(ctx, (int) (width * 0.80f - px * 0.16f), (int) (height * 0.36f), Math.max(115, width / 3), 0x220284C7);
        drawGlowDisc(ctx, (int) (width * 0.68f - px * 0.14f), (int) (height * 0.52f), Math.max(90, width / 4), 0x160EA5E9);

        // Twinkling parallax stars & crisp 4-point cross sparkles
        for (int i = 0; i < STAR_COUNT; i++) {
            float sx = (STAR_X[i] * width - px * STAR_DEPTH[i] + width) % width;
            float sy = (STAR_Y[i] * height - py * STAR_DEPTH[i] + height) % height;
            double twinkle = 0.38 + 0.62 * Math.sin(t * (0.95 + STAR_DEPTH[i] * 1.65) + STAR_PHASE[i]);
            int alpha = Math.max(26, Math.min(255, (int) (twinkle * 240 * STAR_DEPTH[i])));
            int rgb = STAR_CYAN[i] ? 0xBAE6FD : 0xFFFFFF;
            int col = (alpha << 24) | rgb;
            int ix = (int) sx;
            int iy = (int) sy;
            int sz = STAR_SIZE[i];
            ctx.fill(ix, iy, ix + sz, iy + sz, col);
            if (STAR_SPARKLE[i]) {
                int spCol = ((alpha / 2) << 24) | 0x7DD3FC;
                ctx.fill(ix - 2, iy, ix + sz + 2, iy + 1, spCol);
                ctx.fill(ix, iy - 2, ix + 1, iy + sz + 2, spCol);
            }
        }

        // Dramatic glowing circular cold-quasar black hole ring above VOID title
        int cx = (int) (width / 2f - px * 0.22f);
        int cy = (int) (height * 0.25f - py * 0.22f);
        int baseR = Math.max(22, Math.min(36, Math.min(width, height) / 9));

        drawGlowDisc(ctx, cx, cy, baseR + 36, 0x2238BDF8);
        drawGlowDisc(ctx, cx, cy, baseR + 18, 0x3C7DD3FC);
        drawGlowDisc(ctx, cx, cy, baseR + 8, 0x62BAE6FD);

        // Swirling dual glowing luminous accretion arcs
        double rot = t * 0.85;
        drawArcRing(ctx, cx, cy, baseR + 3, 2, 0xD838BDF8, rot);
        drawArcRing(ctx, cx, cy, baseR + 1, 2, 0xF0BAE6FD, -rot * 0.72);
        drawArcRing(ctx, cx, cy, baseR, 2, 0xFFFFFFFF, rot * 0.40);
        // Subtle inner crescent swirl matching the preview icon
        drawArcRing(ctx, cx + 1, cy, baseR - 1, 1, 0xCC7DD3FC, -rot * 0.5 + 1.6);

        // Pure pitch-black event horizon center
        fillCircle(ctx, cx, cy, baseR - 2, 0xFF010206);
    }

    private static void drawGlowDisc(DrawContext ctx, int cx, int cy, int r, int color) {
        int aMax = (color >>> 24) & 0xFF;
        int rgb = color & 0xFFFFFF;
        int bands = 10;
        for (int b = bands; b >= 1; b--) {
            int br = (r * b) / bands;
            float f = 1.0f - ((float) b / (bands + 1));
            int ba = Math.max(1, Math.round(aMax * f * f * 0.65f));
            fillCircle(ctx, cx, cy, br, (ba << 24) | rgb);
        }
    }

    private static void drawArcRing(DrawContext ctx, int cx, int cy, int r, int thickness, int color, double offset) {
        int steps = Math.max(96, r * 5);
        int aBase = (color >>> 24) & 0xFF;
        int rgb = color & 0xFFFFFF;
        for (int i = 0; i < steps; i++) {
            double ang = (i / (double) steps) * Math.PI * 2.0 + offset;
            double shimmer = 0.64 + 0.36 * Math.sin(ang * 2.0 + offset * 1.4);
            int a = Math.max(30, Math.min(255, (int) (aBase * shimmer)));
            int x = cx + (int) Math.round(Math.cos(ang) * r);
            int y = cy + (int) Math.round(Math.sin(ang) * r);
            ctx.fill(x - thickness / 2, y - thickness / 2, x + thickness / 2 + 1, y + thickness / 2 + 1, (a << 24) | rgb);
        }
    }

    private static void fillCircle(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int span = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - span, cy + dy, cx + span, cy + dy + 1, color);
        }
    }
}`;

  const widgetsJava = `package gg.voidclient.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * Rounded beveled obsidian glass 3D widgets matching the Void Client launcher previews:
 * outer cyan glow halo, diagonal specular glass sheen, crisp cyan rims, vector icons,
 * and smooth rounded pill toggle switches.
 */
public final class VoidWidgets {
    // Obsidian glass colors
    public static final int VOID_TOP = 0xDE0E2038;
    public static final int VOID_BOT = 0xE8040914;
    public static final int VOID_TOP_HOVER = 0xEC163052;
    public static final int VOID_BOT_HOVER = 0xF0081326;
    public static final int VOID_RIM = 0x9938BDF8;
    public static final int VOID_RIM_BRIGHT = 0xFFBAE6FD;
    public static final int VOID_HALO = 0x2638BDF8;
    public static final int VOID_HALO_HOVER = 0x4238BDF8;
    public static final int VOID_EXTRUDE = 0xF202060E;

    // Primary ice-cyan button colors
    public static final int CYAN_TOP = 0xFFC5EEFF;
    public static final int CYAN_BOT = 0xFF38BDF8;
    public static final int CYAN_TOP_HOVER = 0xFFE6F8FF;
    public static final int CYAN_BOT_HOVER = 0xFF5FCBF9;
    public static final int CYAN_EXTRUDE = 0xF2045C8F;
    public static final int CYAN_DARK_TEXT = 0xFF03101F;

    // Crimson danger button colors
    public static final int DANGER_TOP = 0xDE43131E;
    public static final int DANGER_BOT = 0xEB1D070D;
    public static final int DANGER_TOP_HOVER = 0xEB5B1B29;
    public static final int DANGER_BOT_HOVER = 0xF2290A13;
    public static final int DANGER_RIM = 0xAAFB7185;
    public static final int DANGER_EXTRUDE = 0xF2150408;

    // Vector icon IDs
    public static final int ICON_NONE = -1;
    public static final int ICON_FPS = 0;
    public static final int ICON_XYZ = 1;
    public static final int ICON_KEYS = 2;
    public static final int ICON_PING = 3;
    public static final int ICON_CLOCK = 4;
    public static final int ICON_ARMOR = 5;
    public static final int ICON_CPS = 6;
    public static final int ICON_SPRINT = 7;
    public static final int ICON_ZOOM = 8;
    public static final int ICON_POTIONS = 9;
    public static final int ICON_BIOME = 10;
    public static final int ICON_CROSSHAIR = 11;
    public static final int ICON_PLAY = 20;
    public static final int ICON_GLOBE = 21;
    public static final int ICON_GEAR = 22;
    public static final int ICON_GRID = 23;
    public static final int ICON_POWER = 24;

    private VoidWidgets() {}

    public static int floatOffset(float phase, float amplitude) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        return (int) Math.round(Math.sin(t * 2.0 + phase) * amplitude);
    }

    public static void drawScaledText(DrawContext ctx, TextRenderer tr, String text, int x, int y, float scale, int color, boolean shadow) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) x, (float) y, 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        if (shadow) {
            ctx.drawTextWithShadow(tr, text, 0, 0, color);
        } else {
            ctx.drawText(tr, text, 0, 0, color, false);
        }
        ctx.getMatrices().pop();
    }

    public static void drawScaledCenteredText(DrawContext ctx, TextRenderer tr, String text, int centerX, int y, float scale, int color, boolean shadow) {
        int drawW = Math.round(tr.getWidth(text) * scale);
        drawScaledText(ctx, tr, text, centerX - drawW / 2, y, scale, color, shadow);
    }

    /**
     * Draw a rounded glass panel with outer glow halo, vertical gradient, diagonal glass sheen,
     * 3D bottom bevel lip, and bright crisp perimeter rim.
     */
    public static void drawGlassPanel(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h,
        int topColor,
        int botColor,
        int extrudeColor,
        int rimColor,
        int haloColor,
        int depth,
        boolean sheen
    ) {
        // Soft drop shadow underneath
        ctx.fill(x + 3, y + h + depth + 1, x + w - 3, y + h + depth + 4, 0x4A000000);
        // Subtle glowing perimeter halo
        ctx.fill(x + 1, y - 1, x + w - 1, y, haloColor);
        ctx.fill(x + 1, y + h + depth, x + w - 1, y + h + depth + 1, haloColor);
        ctx.fill(x - 1, y + 2, x, y + h + depth - 1, haloColor);
        ctx.fill(x + w, y + 2, x + w + 1, y + h + depth - 1, haloColor);

        // 3D beveled bottom lip
        if (depth > 0) {
            ctx.fill(x + 2, y + h - 1, x + w - 2, y + h + depth, extrudeColor);
            ctx.fill(x + 1, y + h - 2, x + 2, y + h + depth - 1, extrudeColor);
            ctx.fill(x + w - 2, y + h - 2, x + w - 1, y + h + depth - 1, extrudeColor);
            // Bottom lip specular line
            ctx.fill(x + 3, y + h + depth - 1, x + w - 3, y + h + depth, 0x40000000);
        }

        // Rounded main body gradient (chamfered 3px corners)
        ctx.fillGradient(x + 2, y + 1, x + w - 2, y + h - 1, topColor, botColor);
        ctx.fill(x + 1, y + 2, x + 2, y + h - 2, blendMid(topColor, botColor));
        ctx.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, blendMid(topColor, botColor));

        // Subtle diagonal specular glass sheen (top-left reflection triangle)
        if (sheen && h >= 16 && w >= 28) {
            int bandH = Math.max(4, h - 6);
            int maxSpan = Math.min(w / 2 + 12, Math.max(14, w - 14));
            for (int row = 0; row < bandH; row++) {
                int span = maxSpan - (row * maxSpan) / Math.max(1, bandH + 6);
                if (span <= 2) break;
                int a = Math.max(6, 26 - row * 22 / bandH);
                ctx.fill(x + 3, y + 2 + row, x + 3 + span, y + 3 + row, (a << 24) | 0xE0F2FE);
            }
        }

        // Top glossy highlight edge inside rim
        ctx.fill(x + 3, y + 1, x + w - 3, y + 2, 0x45E0F2FE);

        // Crisp rounded perimeter rim
        ctx.fill(x + 3, y, x + w - 3, y + 1, rimColor);
        ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, rimColor);
        ctx.fill(x, y + 3, x + 1, y + h - 3, rimColor);
        ctx.fill(x + w - 1, y + 3, x + w, y + h - 3, rimColor);
        // Rounded corner pixels
        ctx.fill(x + 1, y + 1, x + 3, y + 2, rimColor);
        ctx.fill(x + 1, y + 2, x + 2, y + 3, rimColor);
        ctx.fill(x + w - 3, y + 1, x + w - 1, y + 2, rimColor);
        ctx.fill(x + w - 2, y + 2, x + w - 1, y + 3, rimColor);
        ctx.fill(x + 1, y + h - 2, x + 3, y + h - 1, rimColor);
        ctx.fill(x + 1, y + h - 3, x + 2, y + h - 2, rimColor);
        ctx.fill(x + w - 3, y + h - 2, x + w - 1, y + h - 1, rimColor);
        ctx.fill(x + w - 2, y + h - 3, x + w - 1, y + h - 2, rimColor);
    }

    public static void draw3DPanel(DrawContext ctx, int x, int y, int w, int h, int fill, int extrude, int border, int depth) {
        drawGlassPanel(ctx, x, y, w, h, fill, darken(fill, 0.72f), extrude, border, 0x2238BDF8, depth, true);
    }

    private static int blendMid(int c1, int c2) {
        int a = (((c1 >>> 24) & 0xFF) + ((c2 >>> 24) & 0xFF)) / 2;
        int r = (((c1 >>> 16) & 0xFF) + ((c2 >>> 16) & 0xFF)) / 2;
        int g = (((c1 >>> 8) & 0xFF) + ((c2 >>> 8) & 0xFF)) / 2;
        int b = ((c1 & 0xFF) + (c2 & 0xFF)) / 2;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int darken(int color, float factor) {
        int a = (color >>> 24) & 0xFF;
        int r = Math.max(0, Math.min(255, Math.round(((color >>> 16) & 0xFF) * factor)));
        int g = Math.max(0, Math.min(255, Math.round(((color >>> 8) & 0xFF) * factor)));
        int b = Math.max(0, Math.min(255, Math.round((color & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void drawMiniFace(DrawContext ctx, int x, int y, int size) {
        int px = Math.max(1, size / 8);
        int s = px * 8;
        ctx.fill(x - 1, y - 1, x + s + 1, y + s + 1, 0x8038BDF8);
        // Hair & skin (stylized Minecraft player head)
        ctx.fill(x, y, x + s, y + s, 0xFFD9A077);
        ctx.fill(x, y, x + s, y + px * 2, 0xFF4A2E1B);
        ctx.fill(x, y + px * 2, x + px, y + px * 3, 0xFF4A2E1B);
        ctx.fill(x + s - px, y + px * 2, x + s, y + px * 3, 0xFF4A2E1B);
        // Eyes
        ctx.fill(x + px, y + px * 4, x + px * 2, y + px * 5, 0xFFFFFFFF);
        ctx.fill(x + px * 2, y + px * 4, x + px * 3, y + px * 5, 0xFF2B3A67);
        ctx.fill(x + px * 5, y + px * 4, x + px * 6, y + px * 5, 0xFF2B3A67);
        ctx.fill(x + px * 6, y + px * 4, x + px * 7, y + px * 5, 0xFFFFFFFF);
        // Nose & mouth
        ctx.fill(x + px * 3, y + px * 5, x + px * 5, y + px * 6, 0xFFB87F56);
        ctx.fill(x + px * 2, y + px * 6, x + px * 6, y + px * 7, 0xFF6E3B24);
    }

    public static void drawPlayerBadge(DrawContext ctx, TextRenderer tr, int x, int y, String username) {
        String safe = (username == null || username.isEmpty()) ? "Gracz" : username;
        if (safe.length() > 14) safe = safe.substring(0, 14);
        int w = 22 + tr.getWidth(safe) + 8;
        int h = 18;
        drawGlassPanel(ctx, x, y, w, h, VOID_TOP, VOID_BOT, VOID_EXTRUDE, 0x8038BDF8, 0x1E38BDF8, 2, true);
        drawMiniFace(ctx, x + 6, y + 5, 8);
        ctx.drawTextWithShadow(tr, safe, x + 19, y + 5, 0xFFF1F5F9);
    }

    public static void drawKeycapBadge(DrawContext ctx, TextRenderer tr, int x, int y, String label) {
        int w = tr.getWidth(label) + 12;
        int h = 15;
        drawGlassPanel(ctx, x, y, w, h, 0xC80D1B2E, 0xDC050A14, VOID_EXTRUDE, 0x6694A3B8, 0x14000000, 1, false);
        ctx.drawTextWithShadow(tr, label, x + 6, y + 4, 0xFFCBD5E1);
    }

    public static void drawChip3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        int valW = tr.getWidth(value);
        int w = 12 + labelW + valW;
        int h = 15;
        drawGlassPanel(ctx, x, y, w, h, 0xC80A1628, 0xDC040914, VOID_EXTRUDE, 0x7038BDF8, 0x1838BDF8, 1, false);
        int tx = x + 6;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, 0xFF7DD3FC);
            tx += labelW;
        }
        ctx.drawTextWithShadow(tr, value, tx, y + 4, 0xFFF8FAFC);
    }

    /**
     * Draw crisp vector icons inside Void Client cards & buttons (100% pure Java, no missing Unicode glyphs).
     */
    public static void drawIcon(DrawContext ctx, int iconId, int cx, int cy, int color) {
        switch (iconId) {
            case ICON_PLAY -> {
                ctx.fill(cx - 2, cy - 4, cx - 1, cy + 4, color);
                ctx.fill(cx - 1, cy - 3, cx, cy + 3, color);
                ctx.fill(cx, cy - 2, cx + 1, cy + 2, color);
                ctx.fill(cx + 1, cy - 1, cx + 2, cy + 1, color);
                ctx.fill(cx + 2, cy, cx + 3, cy + 1, color);
            }
            case ICON_GLOBE -> {
                ctx.fill(cx - 2, cy - 4, cx + 3, cy - 3, color);
                ctx.fill(cx - 2, cy + 3, cx + 3, cy + 4, color);
                ctx.fill(cx - 4, cy - 2, cx - 3, cy + 2, color);
                ctx.fill(cx + 3, cy - 2, cx + 4, cy + 2, color);
                ctx.fill(cx - 3, cy - 3, cx - 2, cy - 2, color);
                ctx.fill(cx + 2, cy - 3, cx + 3, cy - 2, color);
                ctx.fill(cx - 3, cy + 2, cx - 2, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
                ctx.fill(cx - 3, cy, cx + 4, cy + 1, color);
                ctx.fill(cx, cy - 3, cx + 1, cy + 3, color);
            }
            case ICON_GEAR -> {
                ctx.fill(cx - 1, cy - 4, cx + 2, cy - 3, color);
                ctx.fill(cx - 1, cy + 4, cx + 2, cy + 5, color);
                ctx.fill(cx - 4, cy - 1, cx - 3, cy + 2, color);
                ctx.fill(cx + 4, cy - 1, cx + 5, cy + 2, color);
                ctx.fill(cx - 3, cy - 3, cx + 4, cy + 4, color);
                ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF0A1426);
            }
            case ICON_GRID -> {
                for (int r = -1; r <= 1; r++) {
                    for (int c = -1; c <= 1; c++) {
                        int gx = cx + c * 3;
                        int gy = cy + r * 3;
                        ctx.fill(gx - 1, gy - 1, gx + 1, gy + 1, color);
                    }
                }
            }
            case ICON_POWER -> {
                ctx.fill(cx, cy - 4, cx + 1, cy + 1, color);
                ctx.fill(cx - 3, cy - 2, cx - 2, cy + 2, color);
                ctx.fill(cx + 3, cy - 2, cx + 4, cy + 2, color);
                ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
                ctx.fill(cx - 1, cy + 3, cx + 2, cy + 4, color);
            }
            case ICON_FPS -> {
                ctx.fill(cx - 4, cy - 3, cx + 4, cy - 1, color);
                ctx.fill(cx - 4, cy - 1, cx - 3, cy + 4, color);
                ctx.fill(cx + 3, cy - 1, cx + 4, cy + 4, color);
                ctx.fill(cx - 4, cy + 3, cx + 4, cy + 4, color);
                ctx.fill(cx - 2, cy + 1, cx - 1, cy + 3, color);
                ctx.fill(cx, cy, cx + 1, cy + 3, color);
                ctx.fill(cx + 2, cy - 1, cx + 3, cy + 3, color);
            }
            case ICON_XYZ -> {
                ctx.fill(cx - 4, cy, cx + 5, cy + 1, color);
                ctx.fill(cx, cy - 4, cx + 1, cy + 5, color);
                ctx.fill(cx - 1, cy - 3, cx + 2, cy - 2, color);
                ctx.fill(cx - 1, cy + 3, cx + 2, cy + 4, color);
                ctx.fill(cx - 3, cy - 1, cx - 2, cy + 2, color);
                ctx.fill(cx + 3, cy - 1, cx + 4, cy + 2, color);
            }
            case ICON_KEYS -> {
                ctx.fill(cx - 4, cy - 2, cx + 5, cy - 1, color);
                ctx.fill(cx - 4, cy + 2, cx + 5, cy + 3, color);
                ctx.fill(cx - 4, cy - 2, cx - 3, cy + 3, color);
                ctx.fill(cx + 4, cy - 2, cx + 5, cy + 3, color);
                ctx.fill(cx - 2, cy, cx - 1, cy + 1, color);
                ctx.fill(cx, cy, cx + 1, cy + 1, color);
                ctx.fill(cx + 2, cy, cx + 3, cy + 1, color);
            }
            case ICON_PING -> {
                ctx.fill(cx - 4, cy + 2, cx - 2, cy + 4, color);
                ctx.fill(cx - 1, cy, cx + 1, cy + 4, color);
                ctx.fill(cx + 2, cy - 2, cx + 4, cy + 4, color);
            }
            case ICON_CLOCK -> {
                ctx.fill(cx - 2, cy - 4, cx + 3, cy - 3, color);
                ctx.fill(cx - 2, cy + 3, cx + 3, cy + 4, color);
                ctx.fill(cx - 4, cy - 2, cx - 3, cy + 3, color);
                ctx.fill(cx + 3, cy - 2, cx + 4, cy + 3, color);
                ctx.fill(cx, cy - 2, cx + 1, cy + 1, color);
                ctx.fill(cx, cy, cx + 3, cy + 1, color);
            }
            case ICON_ARMOR -> {
                ctx.fill(cx - 4, cy - 3, cx - 1, cy - 1, color);
                ctx.fill(cx + 1, cy - 3, cx + 4, cy - 1, color);
                ctx.fill(cx - 2, cy - 2, cx + 2, cy + 4, color);
                ctx.fill(cx - 3, cy - 1, cx + 3, cy + 2, color);
            }
            case ICON_CPS -> {
                ctx.fill(cx - 4, cy - 3, cx - 2, cy - 2, color);
                ctx.fill(cx - 4, cy - 3, cx - 3, cy + 4, color);
                ctx.fill(cx - 4, cy + 3, cx - 2, cy + 4, color);
                ctx.fill(cx + 2, cy - 3, cx + 4, cy - 2, color);
                ctx.fill(cx + 3, cy - 3, cx + 4, cy + 4, color);
                ctx.fill(cx + 2, cy + 3, cx + 4, cy + 4, color);
            }
            case ICON_SPRINT -> {
                ctx.fill(cx, cy - 4, cx + 2, cy - 1, color);
                ctx.fill(cx - 2, cy - 1, cx + 3, cy + 1, color);
                ctx.fill(cx - 1, cy + 1, cx + 1, cy + 4, color);
            }
            case ICON_ZOOM -> {
                ctx.fill(cx - 3, cy - 3, cx + 1, cy + 1, color);
                ctx.fill(cx - 2, cy - 2, cx, cy, 0xFF0A1426);
                ctx.fill(cx + 1, cy + 1, cx + 3, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 4, cy + 4, color);
            }
            case ICON_POTIONS -> {
                ctx.fill(cx, cy - 4, cx + 1, cy + 5, color);
                ctx.fill(cx - 4, cy, cx + 5, cy + 1, color);
                ctx.fill(cx - 2, cy - 2, cx - 1, cy - 1, color);
                ctx.fill(cx + 2, cy - 2, cx + 3, cy - 1, color);
                ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
            }
            case ICON_BIOME -> {
                ctx.fill(cx - 4, cy + 3, cx + 5, cy + 4, color);
                ctx.fill(cx - 3, cy + 1, cx + 1, cy + 3, color);
                ctx.fill(cx - 2, cy - 1, cx, cy + 1, color);
                ctx.fill(cx + 1, cy, cx + 4, cy + 3, color);
                ctx.fill(cx + 2, cy - 2, cx + 3, cy, color);
                ctx.fill(cx - 3, cy - 3, cx - 2, cy - 2, color);
            }
            case ICON_CROSSHAIR -> {
                ctx.fill(cx - 4, cy, cx + 5, cy + 1, color);
                ctx.fill(cx, cy - 4, cx + 1, cy + 5, color);
                ctx.fill(cx - 2, cy - 2, cx - 1, cy - 1, color);
                ctx.fill(cx + 2, cy - 2, cx + 3, cy - 1, color);
                ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
            }
            default -> {
            }
        }
    }

    public enum Style {
        PRIMARY,
        GLASS,
        DANGER,
        ICON
    }

    public static final class Void3DButton extends ClickableWidget {
        private final Style style;
        private final Runnable onPress;
        private final float phase;
        private final int iconId;

        public Void3DButton(int x, int y, int width, int height, Text message, Style style, float phase, Runnable onPress) {
            this(x, y, width, height, message, style, phase, ICON_NONE, onPress);
        }

        public Void3DButton(int x, int y, int width, int height, Text message, Style style, float phase, int iconId, Runnable onPress) {
            super(x, y, width, height, message);
            this.style = style;
            this.phase = phase;
            this.iconId = iconId;
            this.onPress = onPress;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean hovered = this.isHovered();
            int dy = floatOffset(phase, hovered ? 0.4f : 1.3f) - (hovered ? 2 : 0);
            int depth = hovered ? 4 : 3;
            int ry = getY() + dy;

            int top;
            int bot;
            int extrude;
            int rim;
            int halo;
            int textColor;
            boolean useShadow;

            if (style == Style.PRIMARY) {
                top = hovered ? CYAN_TOP_HOVER : CYAN_TOP;
                bot = hovered ? CYAN_BOT_HOVER : CYAN_BOT;
                extrude = CYAN_EXTRUDE;
                rim = hovered ? 0xFFFFFFFF : 0xE6E0F2FE;
                halo = hovered ? 0x5538BDF8 : 0x3638BDF8;
                textColor = CYAN_DARK_TEXT;
                useShadow = false;
            } else if (style == Style.DANGER) {
                top = hovered ? DANGER_TOP_HOVER : DANGER_TOP;
                bot = hovered ? DANGER_BOT_HOVER : DANGER_BOT;
                extrude = DANGER_EXTRUDE;
                rim = hovered ? 0xFFFB7185 : DANGER_RIM;
                halo = hovered ? 0x3AFB7185 : 0x20FB7185;
                textColor = 0xFFFFE4E6;
                useShadow = true;
            } else {
                top = hovered ? VOID_TOP_HOVER : VOID_TOP;
                bot = hovered ? VOID_BOT_HOVER : VOID_BOT;
                extrude = VOID_EXTRUDE;
                rim = hovered ? VOID_RIM_BRIGHT : VOID_RIM;
                halo = hovered ? VOID_HALO_HOVER : VOID_HALO;
                textColor = hovered ? 0xFFFFFFFF : 0xFFE2E8F0;
                useShadow = true;
            }

            drawGlassPanel(ctx, getX(), ry, getWidth(), getHeight(), top, bot, extrude, rim, halo, depth, true);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconColor = (style == Style.PRIMARY) ? CYAN_DARK_TEXT : (style == Style.DANGER ? 0xFFFDA4AF : (hovered ? 0xFFBAE6FD : 0xFF7DD3FC));

            if (style == Style.ICON || label.isEmpty()) {
                if (iconId != ICON_NONE) {
                    drawIcon(ctx, iconId, getX() + getWidth() / 2, ry + getHeight() / 2, iconColor);
                }
                return;
            }

            int gap = (iconId != ICON_NONE) ? 14 : 0;
            int totalW = tr.getWidth(label) + gap;
            int startX = getX() + (getWidth() - totalW) / 2;
            int ty = ry + (getHeight() - tr.fontHeight) / 2 + 1;

            if (iconId != ICON_NONE) {
                drawIcon(ctx, iconId, startX + 4, ry + getHeight() / 2, iconColor);
                startX += gap;
            }

            if (useShadow) {
                ctx.drawTextWithShadow(tr, label, startX, ty, textColor);
            } else {
                ctx.drawText(tr, label, startX, ty, textColor, false);
            }
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (this.active && this.onPress != null) {
                this.onPress.run();
            }
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    public static final class Void3DToggleCard extends ClickableWidget {
        private final String title;
        private final int iconId;
        private final float phase;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;

        public Void3DToggleCard(
            int x,
            int y,
            int width,
            int height,
            String title,
            int iconId,
            float phase,
            java.util.function.BooleanSupplier getter,
            java.util.function.Consumer<Boolean> setter
        ) {
            super(x, y, width, height, Text.literal(title));
            this.title = title;
            this.iconId = iconId;
            this.phase = phase;
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean on = getter.getAsBoolean();
            boolean hovered = this.isHovered();
            int dy = floatOffset(phase, hovered ? 0.4f : 1.2f) - (hovered ? 2 : 0);
            int ry = getY() + dy;

            int top = hovered ? VOID_TOP_HOVER : (on ? 0xDE0E223D : 0xC808111F);
            int bot = hovered ? VOID_BOT_HOVER : (on ? 0xEB040A16 : 0xD803060E);
            int rim = on ? (hovered ? 0xFFE0F2FE : 0xCC38BDF8) : (hovered ? 0x9994A3B8 : 0x44FFFFFF);
            int halo = on ? (hovered ? 0x4838BDF8 : 0x2A38BDF8) : 0x10000000;
            int extrude = on ? 0xEE062B47 : VOID_EXTRUDE;

            drawGlassPanel(ctx, getX(), ry, getWidth(), getHeight(), top, bot, extrude, rim, halo, 3, true);

            boolean compact = getWidth() < 110;
            // Left crisp vector icon
            int iconColor = on ? 0xFF7DD3FC : 0xFF64748B;
            int iconX = getX() + (compact ? 10 : 14);
            drawIcon(ctx, iconId, iconX, ry + getHeight() / 2, iconColor);

            // Rounded glowing pill toggle switch on the right
            int sw = compact ? 18 : 22;
            int sh = compact ? 10 : 12;
            int sx = getX() + getWidth() - sw - (compact ? 6 : 8);
            int sy = ry + (getHeight() - sh) / 2;
            drawRoundedPill(ctx, sx, sy, sw, sh, on ? 0xFF38BDF8 : 0xFF1E293B, on ? 0xFFBAE6FD : 0x5564748B);
            int kw = compact ? 6 : 8;
            int knobX = on ? sx + sw - kw - 2 : sx + 2;
            ctx.fill(knobX, sy + 2, knobX + kw, sy + sh - 2, on ? 0xFFFFFFFF : 0xFF94A3B8);
            ctx.fill(knobX + 1, sy + 1, knobX + kw - 1, sy + 2, on ? 0xFFE0F2FE : 0xFFCBD5E1);
            ctx.fill(knobX + 1, sy + sh - 2, knobX + kw - 1, sy + sh - 1, on ? 0xFFBAE6FD : 0xFF64748B);

            // Title text scaled down smoothly if card is narrow so it NEVER overlaps the switch
            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int textX = getX() + (compact ? 19 : 25);
            int maxTextW = Math.max(20, sx - textX - 4);
            int rawW = tr.getWidth(title);
            float tScale = rawW > maxTextW ? Math.max(0.72f, maxTextW / (float) rawW) : 1.0f;
            int textY = ry + Math.round((getHeight() - tr.fontHeight * tScale) / 2f) + 1;
            drawScaledText(ctx, tr, title, textX, textY, tScale, on ? 0xFFFFFFFF : 0xFF94A3B8, true);
        }

        private static void drawRoundedPill(DrawContext ctx, int x, int y, int w, int h, int fill, int rim) {
            ctx.fill(x + 3, y, x + w - 3, y + h, rim);
            ctx.fill(x + 1, y + 2, x + w - 1, y + h - 2, rim);
            ctx.fill(x + 3, y + 1, x + w - 3, y + h - 1, fill);
            ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, fill);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            setter.accept(!getter.getAsBoolean());
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}`;

  const titleScreenJava = `package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/**
 * Compact Lunar-style VOID CLIENT title screen:
 * Does NOT invoke TitleScreen.render() so vanilla panorama / Minecraft logo / splash
 * never paint over the animated cosmic space, circular black hole ring, and VOID wordmark.
 */
public final class VoidTitleScreen extends TitleScreen {
    @Override
    protected void init() {
        this.clearChildren();
        int gap = Math.min(14, Math.max(8, this.width / 48));
        int btnW = Math.min(132, Math.max(96, (this.width - gap - 32) / 2));
        int btnH = 26;
        int rowW = btnW * 2 + gap;
        int rx = (this.width - rowW) / 2;
        int y = (int) (this.height * 0.62f);

        addDrawableChild(new Void3DButton(
            rx, y, btnW, btnH,
            Text.literal("Graj"),
            Style.PRIMARY, 0.0f, VoidWidgets.ICON_PLAY,
            () -> { if (this.client != null) this.client.setScreen(new SelectWorldScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            rx + btnW + gap, y, btnW, btnH,
            Text.literal("Serwery"),
            Style.GLASS, 0.8f, VoidWidgets.ICON_GLOBE,
            () -> { if (this.client != null) this.client.setScreen(new MultiplayerScreen(this)); }
        ));

        int iconSize = 24;
        int iconGap = 8;
        int dockW = iconSize * 4 + iconGap * 3;
        int dx = (this.width - dockW) / 2;
        int dy = Math.min(this.height - iconSize - 22, y + btnH + 13);

        addDrawableChild(new Void3DButton(
            dx, dy, iconSize, iconSize, Text.empty(), Style.ICON, 1.4f, VoidWidgets.ICON_GEAR,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap), dy, iconSize, iconSize, Text.empty(), Style.ICON, 1.9f, VoidWidgets.ICON_GRID,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap) * 2, dy, iconSize, iconSize, Text.empty(), Style.ICON, 2.4f, VoidWidgets.ICON_GLOBE,
            () -> { if (this.client != null) this.client.setScreen(new LanguageOptionsScreen(this, this.client.options, this.client.getLanguageManager())); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap) * 3, dy, iconSize, iconSize, Text.empty(), Style.DANGER, 2.9f, VoidWidgets.ICON_POWER,
            () -> { if (this.client != null) this.client.scheduleStop(); }
        ));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Space backdrop rendered directly in render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Render ONLY our cosmic space, black hole ring, VOID wordmark, badges, and widgets.
        // Never call super.render() (TitleScreen.render) which overwrites with Pale Garden panorama & MC logo.
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        if (this.client != null) {
            VoidWidgets.drawPlayerBadge(ctx, this.textRenderer, 10, 10, this.client.getSession().getUsername());
        }

        int wordmarkY = (int) (this.height * 0.43f) + VoidWidgets.floatOffset(0.3f, 1.2f);
        float titleScale = Math.max(2.1f, Math.min(3.1f, this.height / 100f));
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "VOID", this.width / 2, wordmarkY, titleScale, 0xFFFFFFFF, true);
        int subY = wordmarkY + Math.round(titleScale * 9.5f) + 2;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "CLIENT  ·  1.21.4", this.width / 2, subY, 0.92f, 0xFF7DD3FC, true);

        ctx.drawTextWithShadow(this.textRenderer, "Void Client " + VoidClientMod.VERSION, 10, this.height - 13, 0x8894A3B8);
        if (VoidClientMod.CONFIG.fpsBoostEnabled) {
            String boost = "FPS Boost ON";
            ctx.drawTextWithShadow(this.textRenderer, boost, this.width - this.textRenderer.getWidth(boost) - 10, this.height - 13, 0xBB7DD3FC);
        }

        for (Element child : this.children()) {
            if (child instanceof Drawable drawable) {
                drawable.render(ctx, mouseX, mouseY, delta);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}`;

  const pauseScreenJava = `package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.OpenToLanScreen;
import net.minecraft.client.gui.screen.StatsScreen;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Frameless 3D floating Void Client ESC pause menu matching the Settings preview:
 * blurred world behind, zero outer box, bold scaled VOID CLIENT + avatar badge,
 * cyan Wróć do gry, 2x3 obsidian glass buttons, crimson Wyjdź do menu, and corner HUD chips.
 */
public final class VoidPauseScreen extends GameMenuScreen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private int centerX;
    private int topY;

    public VoidPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        this.clearChildren();
        centerX = this.width / 2;
        topY = Math.max(22, (this.height - 216) / 2);

        int fullW = 264;
        int halfW = (fullW - 10) / 2;
        int x0 = centerX - fullW / 2;
        int y = topY + 46;

        addDrawableChild(new Void3DButton(
            x0, y, fullW, 26,
            Text.literal("Wróć do gry"),
            Style.PRIMARY, 0.0f, VoidWidgets.ICON_PLAY,
            () -> {
                if (this.client != null) {
                    this.client.setScreen(null);
                    this.client.mouse.lockCursor();
                }
            }
        ));
        y += 38;

        addDrawableChild(new Void3DButton(
            x0, y, halfW, 24, Text.literal("Ustawienia"), Style.GLASS, 0.5f,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new Void3DButton(
            x0 + halfW + 10, y, halfW, 24, Text.literal("Moduły HUD"), Style.GLASS, 1.0f,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }
        ));
        y += 33;

        addDrawableChild(new Void3DButton(
            x0, y, halfW, 24, Text.literal("Postępy"), Style.GLASS, 1.5f,
            () -> {
                if (this.client != null && this.client.player != null) {
                    this.client.setScreen(new AdvancementsScreen(this.client.player.networkHandler.getAdvancementHandler(), this));
                }
            }
        ));
        addDrawableChild(new Void3DButton(
            x0 + halfW + 10, y, halfW, 24, Text.literal("Statystyki"), Style.GLASS, 2.0f,
            () -> {
                if (this.client != null && this.client.player != null) {
                    this.client.setScreen(new StatsScreen(this, this.client.player.getStatHandler()));
                }
            }
        ));
        y += 33;

        addDrawableChild(new Void3DButton(
            x0, y, halfW, 24, Text.literal("Paczki zasobów"), Style.GLASS, 2.5f,
            () -> {
                if (this.client != null) {
                    this.client.setScreen(new PackScreen(
                        this.client.getResourcePackManager(),
                        manager -> {
                            this.client.options.refreshResourcePacks(manager);
                            this.client.setScreen(this);
                        },
                        this.client.getResourcePackDir(),
                        Text.literal("Paczki zasobów")
                    ));
                }
            }
        ));
        addDrawableChild(new Void3DButton(
            x0 + halfW + 10, y, halfW, 24, Text.literal("Open to LAN"), Style.GLASS, 3.0f,
            () -> {
                if (this.client != null && this.client.isIntegratedServerRunning()) {
                    this.client.setScreen(new OpenToLanScreen(this));
                }
            }
        ));
        y += 40;

        addDrawableChild(new Void3DButton(
            centerX - 84, y, 168, 23,
            Text.literal("Wyjdź do menu"),
            Style.DANGER, 3.5f,
            this::disconnectToMenu
        ));
    }

    private void disconnectToMenu() {
        if (this.client == null) return;
        boolean local = this.client.isInSingleplayer();
        if (this.client.world != null) this.client.world.disconnect();
        this.client.disconnect();
        VoidTitleScreen title = new VoidTitleScreen();
        this.client.setScreen(local ? title : new MultiplayerScreen(title));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        // Subtle dark cold-quasar tint over blurred world — ZERO outer box/border frame
        ctx.fillGradient(0, 0, this.width, this.height, 0x6E020612, 0xA802050D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int hy = topY + VoidWidgets.floatOffset(0.2f, 1.1f);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "VOID", centerX - 18, hy, 2.3f, 0xFFFFFFFF, true);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "CLIENT", centerX - 18, hy + 22, 0.9f, 0xFF7DD3FC, true);

        if (this.client != null) {
            VoidWidgets.drawPlayerBadge(ctx, this.textRenderer, centerX + 34, hy + 4, this.client.getSession().getUsername());
            renderCornerChips(ctx);
        }
    }

    private void renderCornerChips(DrawContext ctx) {
        if (this.client == null) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cy = 8;
        if (cfg.showFps) {
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, cy, "FPS", String.valueOf(this.client.getCurrentFps()));
            cy += 20;
        }
        if (cfg.showCoords && this.client.player != null) {
            BlockPos p = this.client.player.getBlockPos();
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, cy, "XYZ", p.getX() + " " + p.getY() + " " + p.getZ());
            cy += 20;
        }
        if (cfg.showClock) {
            String t = LocalTime.now().format(CLOCK_FMT);
            VoidWidgets.drawChip3D(ctx, this.textRenderer, this.width - (12 + this.textRenderer.getWidth(t)) - 8, 8, "", t);
        }
        if (cfg.showArmor && this.client.player != null) {
            for (ItemStack stack : this.client.player.getArmorItems()) {
                if (!stack.isEmpty() && stack.isDamageable()) {
                    int pct = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, this.height - 23, "ARM", pct + "%");
                    break;
                }
            }
        }
        if (cfg.fpsBoostEnabled) {
            String label = "ON";
            int bx = this.width - (12 + this.textRenderer.getWidth("FPS BOOST") + 4 + this.textRenderer.getWidth(label)) - 8;
            VoidWidgets.drawChip3D(ctx, this.textRenderer, bx, this.height - 23, "FPS BOOST", label);
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}`;

  const hudScreenJava = `package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.hud.VoidHudRenderer;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import gg.voidclient.screen.VoidWidgets.Void3DToggleCard;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Responsive frameless 4x3 grid of 12 floating 3D Void HUD module cards.
 * Auto-scales card widths and button widths so nothing clips at ANY GUI scale (even 427px wide).
 */
public final class VoidHudModulesScreen extends Screen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] CROSSHAIR_NAMES = { "Krzyż+", "Kropka", "Kółko" };
    private final @Nullable Screen parent;
    private int topY;

    public VoidHudModulesScreen(@Nullable Screen parent) {
        super(Text.literal("VOID · Moduły HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidClientConfig cfg = VoidClientMod.CONFIG;

        int cols = 4;
        int margin = Math.max(8, Math.min(18, this.width / 32));
        int availW = Math.max(240, this.width - margin * 2);
        int gapX = this.width < 520 ? 6 : 9;
        int gapY = this.height < 260 ? 7 : 10;
        int cardW = Math.max(76, Math.min(116, (availW - (cols - 1) * gapX) / cols));
        int cardH = this.height < 260 ? 26 : 30;
        int gridW = cols * cardW + (cols - 1) * gapX;
        int x0 = (this.width - gridW) / 2;
        int totalBlockH = 34 + 3 * cardH + 2 * gapY + 12 + 24;
        topY = Math.max(18, (this.height - totalBlockH) / 2);
        int y0 = topY + 32;

        String[] labels = {
            "FPS", "XYZ", "Keystrokes", "Ping",
            "Zegar", "Pancerz", "CPS", "Sprint",
            "Zoom", "Efekty", "Biom", "Celownik+"
        };
        int[] icons = {
            VoidWidgets.ICON_FPS, VoidWidgets.ICON_XYZ, VoidWidgets.ICON_KEYS, VoidWidgets.ICON_PING,
            VoidWidgets.ICON_CLOCK, VoidWidgets.ICON_ARMOR, VoidWidgets.ICON_CPS, VoidWidgets.ICON_SPRINT,
            VoidWidgets.ICON_ZOOM, VoidWidgets.ICON_POTIONS, VoidWidgets.ICON_BIOME, VoidWidgets.ICON_CROSSHAIR
        };
        java.util.function.BooleanSupplier[] getters = {
            () -> cfg.showFps, () -> cfg.showCoords, () -> cfg.showKeystrokes, () -> cfg.showPing,
            () -> cfg.showClock, () -> cfg.showArmor, () -> cfg.showCps, () -> cfg.showSprint,
            () -> cfg.showZoom, () -> cfg.showPotions, () -> cfg.showBiome, () -> cfg.showCrosshair
        };
        @SuppressWarnings("unchecked")
        java.util.function.Consumer<Boolean>[] setters = new java.util.function.Consumer[] {
            (java.util.function.Consumer<Boolean>) v -> { cfg.showFps = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showCoords = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showKeystrokes = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showPing = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showClock = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showArmor = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showCps = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showSprint = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showZoom = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showPotions = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showBiome = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showCrosshair = v; cfg.save(); }
        };

        for (int i = 0; i < 12; i++) {
            int col = i % cols;
            int row = i / cols;
            addDrawableChild(new Void3DToggleCard(
                x0 + col * (cardW + gapX),
                y0 + row * (cardH + gapY),
                cardW,
                cardH,
                labels[i],
                icons[i],
                i * 0.42f,
                getters[i],
                setters[i]
            ));
        }

        int btnGap = this.width < 520 ? 6 : 10;
        int btnW = Math.max(82, Math.min(126, (availW - btnGap * 2) / 3));
        int bx = (this.width - (btnW * 3 + btnGap * 2)) / 2;
        int by = Math.min(this.height - 28, y0 + 3 * cardH + 2 * gapY + 12);

        addDrawableChild(new Void3DButton(
            bx, by, btnW, 22,
            Text.literal("Edytuj pozycje"),
            Style.GLASS, 0.5f, VoidWidgets.ICON_XYZ,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudEditorScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            bx + btnW + btnGap, by, btnW, 22,
            Text.literal("Cel: " + CROSSHAIR_NAMES[cfg.crosshairStyle % 3]),
            Style.GLASS, 0.8f, VoidWidgets.ICON_CROSSHAIR,
            () -> {
                cfg.crosshairStyle = (cfg.crosshairStyle + 1) % 3;
                cfg.save();
                init();
            }
        ));
        addDrawableChild(new Void3DButton(
            bx + (btnW + btnGap) * 2, by, btnW, 22,
            Text.literal("Gotowe"),
            Style.PRIMARY, 0.2f,
            this::close
        ));
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x7E020612, 0xB802050D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int hy = topY + VoidWidgets.floatOffset(0.1f, 0.8f);
        String heading = "VOID · Moduły HUD";
        String keyLabel = "Prawy Shift";
        float hScale = this.width < 460 ? 1.1f : 1.35f;
        int headingW = Math.round(this.textRenderer.getWidth(heading) * hScale);
        int badgeW = this.textRenderer.getWidth(keyLabel) + 12;
        int totalW = headingW + 8 + badgeW;
        int startX = (this.width - totalW) / 2;
        VoidWidgets.drawScaledText(ctx, this.textRenderer, heading, startX, hy + 2, hScale, 0xFFFFFFFF, true);
        VoidWidgets.drawKeycapBadge(ctx, this.textRenderer, startX + headingW + 8, hy, keyLabel);

        if (this.client != null) {
            String t = LocalTime.now().format(CLOCK_FMT);
            VoidWidgets.drawChip3D(ctx, this.textRenderer, this.width - (12 + this.textRenderer.getWidth(t)) - 8, 8, "", t);
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, 8, "FPS", String.valueOf(this.client.getCurrentFps()));
            if (VoidClientMod.CONFIG.showCrosshair) {
                VoidHudRenderer.drawCustomCrosshair(ctx, this.width - 16, this.height - 16, VoidClientMod.CONFIG.crosshairStyle);
            }
        }
    }
}`;

  const hudRendererJava = `package gg.voidclient.hud;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;

public final class VoidHudRenderer {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean prevAttack = false;
    private static boolean prevUse = false;

    private VoidHudRenderer() {}

    public static void tickClickCounters(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean atk = mc.options.attackKey.isPressed();
        boolean use = mc.options.useKey.isPressed();
        if (atk && !prevAttack) LEFT_CLICKS.addLast(now);
        if (use && !prevUse) RIGHT_CLICKS.addLast(now);
        prevAttack = atk;
        prevUse = use;
        while (!LEFT_CLICKS.isEmpty() && now - LEFT_CLICKS.peekFirst() > 1000L) LEFT_CLICKS.removeFirst();
        while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000L) RIGHT_CLICKS.removeFirst();
    }

    public static int chipWidth(TextRenderer tr, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        return 12 + labelW + tr.getWidth(value);
    }

    private static void drawScaledChip(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, String id, int screenW, int screenH, String label, String value, int defaultX, int defaultY) {
        float scale = cfg.getHudScale(id);
        int rawW = chipWidth(tr, label, value);
        int rawH = 15;
        int scaledW = Math.round(rawW * scale);
        int scaledH = Math.round(rawH * scale);
        int[] pos = cfg.getHudPos(id, screenW, screenH, scaledW, scaledH, defaultX, defaultY);
        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        VoidWidgets.drawChip3D(ctx, tr, 0, 0, label, value);
        ctx.getMatrices().pop();
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        if (cfg.showFps) {
            drawScaledChip(ctx, tr, cfg, "fps", w, h, "FPS", String.valueOf(mc.getCurrentFps()), 8, 8);
        }
        if (cfg.showCoords) {
            BlockPos p = mc.player.getBlockPos();
            drawScaledChip(ctx, tr, cfg, "coords", w, h, "XYZ", p.getX() + " " + p.getY() + " " + p.getZ(), 8, 27);
        }
        if (cfg.showCps) {
            drawScaledChip(ctx, tr, cfg, "cps", w, h, "CPS", LEFT_CLICKS.size() + " | " + RIGHT_CLICKS.size(), 8, 46);
        }
        if (cfg.showPing && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            String val = (entry != null ? entry.getLatency() : 0) + "ms";
            drawScaledChip(ctx, tr, cfg, "ping", w, h, "PING", val, 8, 65);
        }
        if (cfg.showBiome && mc.world != null) {
            Identifier biomeId = mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue()).orElse(null);
            if (biomeId != null) {
                drawScaledChip(ctx, tr, cfg, "biome", w, h, "BIOM", biomeId.getPath().replace('_', ' '), 8, 84);
            }
        }
        if (cfg.showSprint) {
            drawScaledChip(ctx, tr, cfg, "sprint", w, h, "SPRINT", VoidClientMod.toggleSprintEnabled ? "ON" : "OFF", 8, 103);
        }
        if (cfg.showPotions && !mc.player.getStatusEffects().isEmpty()) {
            drawScaledChip(ctx, tr, cfg, "potions", w, h, "EFEKTY", String.valueOf(mc.player.getStatusEffects().size()), 8, 122);
        }
        if (cfg.showZoom && VoidClientMod.zooming) {
            drawScaledChip(ctx, tr, cfg, "zoom", w, h, "ZOOM", "ON", 8, h - 42);
        }
        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            int bw = Math.round(chipWidth(tr, "", time) * cfg.getHudScale("clock"));
            drawScaledChip(ctx, tr, cfg, "clock", w, h, "", time, w - bw - 8, 8);
        }
        if (cfg.showKeystrokes) {
            float scale = cfg.getHudScale("keystrokes");
            int sw = Math.round(58 * scale);
            int sh = Math.round(39 * scale);
            int[] pos = cfg.getHudPos("keystrokes", w, h, sw, sh, w - sw - 8, h - sh - 8);
            ctx.getMatrices().push();
            ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
            ctx.getMatrices().scale(scale, scale, 1.0f);
            drawKey3D(ctx, tr, 20, 0, "W", mc.options.forwardKey.isPressed());
            drawKey3D(ctx, tr, 0, 21, "A", mc.options.leftKey.isPressed());
            drawKey3D(ctx, tr, 20, 21, "S", mc.options.backKey.isPressed());
            drawKey3D(ctx, tr, 40, 21, "D", mc.options.rightKey.isPressed());
            ctx.getMatrices().pop();
        }
        if (cfg.showArmor) {
            float scale = cfg.getHudScale("armor");
            int bw = Math.round(chipWidth(tr, "ARM", "100%") * scale);
            int bh = Math.round(15 * scale);
            int[] pos = cfg.getHudPos("armor", w, h, bw, bh, 8, h - bh - 8);
            int step = Math.round(19 * scale);
            int ay = pos[1];
            for (ItemStack stack : mc.player.getArmorItems()) {
                if (!stack.isEmpty() && stack.isDamageable()) {
                    int pct = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    ctx.getMatrices().push();
                    ctx.getMatrices().translate((float) pos[0], (float) ay, 0.0f);
                    ctx.getMatrices().scale(scale, scale, 1.0f);
                    VoidWidgets.drawChip3D(ctx, tr, 0, 0, "ARM", pct + "%");
                    ctx.getMatrices().pop();
                    ay -= step;
                }
            }
        }

        // Single crisp custom crosshair with subtle dark outline (vanilla crosshair cancelled by InGameHudMixin)
        if (cfg.showCrosshair && mc.options.getPerspective().isFirstPerson()) {
            drawCustomCrosshair(ctx, w / 2, h / 2, cfg.crosshairStyle);
        }
    }

    public static void drawCustomCrosshair(DrawContext ctx, int cx, int cy, int style) {
        int fg = 0xFFF0F9FF;
        int accent = 0xFF7DD3FC;
        int outline = 0xB8020612;
        if (style == 1) {
            // Crisp cyan dot with dark halo
            ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, outline);
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, accent);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else if (style == 2) {
            // Minimal PvP ring + dot
            ctx.fill(cx - 3, cy - 4, cx + 4, cy - 3, outline);
            ctx.fill(cx - 3, cy + 4, cx + 4, cy + 5, outline);
            ctx.fill(cx - 4, cy - 3, cx - 3, cy + 4, outline);
            ctx.fill(cx + 4, cy - 3, cx + 5, cy + 4, outline);
            ctx.fill(cx - 2, cy - 3, cx + 3, cy - 2, accent);
            ctx.fill(cx - 2, cy + 3, cx + 3, cy + 4, accent);
            ctx.fill(cx - 3, cy - 2, cx - 2, cy + 3, accent);
            ctx.fill(cx + 3, cy - 2, cx + 4, cy + 3, accent);
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, outline);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else {
            // Sharp gap crosshair+ with dark contrast outline
            ctx.fill(cx - 6, cy - 1, cx - 1, cy + 2, outline);
            ctx.fill(cx + 2, cy - 1, cx + 7, cy + 2, outline);
            ctx.fill(cx - 1, cy - 6, cx + 2, cy - 1, outline);
            ctx.fill(cx - 1, cy + 2, cx + 2, cy + 7, outline);
            ctx.fill(cx - 5, cy, cx - 2, cy + 1, accent);
            ctx.fill(cx + 3, cy, cx + 6, cy + 1, accent);
            ctx.fill(cx, cy - 5, cx + 1, cy - 2, accent);
            ctx.fill(cx, cy + 3, cx + 1, cy + 6, accent);
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, outline);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        }
    }

    public static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, boolean pressed) {
        int top = pressed ? VoidWidgets.CYAN_TOP : VoidWidgets.VOID_TOP;
        int bot = pressed ? VoidWidgets.CYAN_BOT : VoidWidgets.VOID_BOT;
        int extrude = pressed ? VoidWidgets.CYAN_EXTRUDE : VoidWidgets.VOID_EXTRUDE;
        int rim = pressed ? 0xFFFFFFFF : 0x7838BDF8;
        int halo = pressed ? 0x4438BDF8 : 0x1638BDF8;
        int color = pressed ? VoidWidgets.CYAN_DARK_TEXT : 0xFFF1F5F9;
        VoidWidgets.drawGlassPanel(ctx, x, y + (pressed ? 1 : 0), 18, 18, top, bot, extrude, rim, halo, pressed ? 1 : 2, true);
        ctx.drawText(tr, label, x + (18 - tr.getWidth(label)) / 2, y + 5 + (pressed ? 1 : 0), color, false);
    }
}`;

  const buildBat = `@echo off
title Void Client 1.2.0 - Build Fabric Mod
echo.
echo [VOID CLIENT] Budowanie moda Fabric 1.21.4 (Lunar Title + Frameless 3D ESC + 12 HUD Modules)...
echo.
where java >nul 2>nul
if errorlevel 1 (
  echo [BLAD] Nie znaleziono Java 21 w systemie!
  pause
  exit /b 1
)
where gradle >nul 2>nul
if errorlevel 1 (
  echo [INFO] Brak globalnego Gradle - otworz folder w IntelliJ IDEA albo zainstaluj Gradle 8.11+
  pause
  exit /b 1
)
call gradle build
if errorlevel 1 (
  echo [BLAD] Kompilacja nie powiodla sie.
  pause
  exit /b 1
)
echo.
echo [OK] Gotowy mod: build\\libs\\void-client-1.2.0.jar
set "TARGET=%APPDATA%\\.singularity-launcher\\instances\\1.21.4-fabric\\mods"
if exist "%TARGET%" (
  copy /Y "build\\libs\\void-client-1.2.0.jar" "%TARGET%\\" >nul
  echo [AUTO] Skopiowano do: %TARGET%
)
pause
`;

  const readmePl = `# Void Client 1.2.0 (Mod Fabric 1.21.4)

Prawdziwy mod kliencki **Fabric (Java + Mixin)** — **nie texture pack / txt**.

## Co zawiera
- **Menu główne (VOID CLIENT)**: kompaktowy układ w stylu **Lunar Client** na animowanym tle **kosmosu z czarną dziurą i latającymi przyciskami 3D**.
- **Menu ESC (VOID)**: **bez zewnętrznej ramki**, same lewitujące, wypukłe przyciski 3D nad rozmytym światem.
- **12 modułów HUD** (Prawy Shift): **FPS, XYZ, Keystrokes (WASD), Ping, Zegar, Pancerz, CPS, Sprint (klawisz G), Zoom (klawisz C), Efekty, Biom, Celownik+**.
- **Ekwipunek (EQ), skrzynki i kontenery pozostają w 100% domyślne.**

## Budowanie
1. Zainstaluj **Java 21** oraz **Gradle 8.11+** (lub otwórz projekt w IntelliJ IDEA).
2. Uruchom \`BUILD.bat\` — gotowy plik \`build\\libs\\void-client-1.2.0.jar\` wrzuć do \`mods/\` na instancji **Fabric 1.21.4** z **Fabric API**.
`;

  const hudEditorJava = `package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.hud.VoidHudRenderer;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lunar/Feather-grade drag-and-drop HUD layout editor:
 * - Magnetic snapping to center, edges, and other widgets with live glowing guide lines
 * - Scroll wheel over any widget to scale it individually (0.6x - 2.0x)
 * - Arrow keys to nudge selected widget 1px (Shift + Arrow = 5px)
 * - Press R to reset the selected/hovered widget back to default scale & position
 * - Auto-saves normalized coordinates to config/void-client.json
 */
public final class VoidHudEditorScreen extends Screen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int SNAP_PX = 6;
    private final @Nullable Screen parent;
    private final List<HudItem> items = new ArrayList<>();
    private @Nullable HudItem selected = null;
    private @Nullable HudItem dragging = null;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;
    private int snapGuideX = -1;
    private int snapGuideY = -1;

    private static final class HudItem {
        final String id;
        final String displayName;
        final String label;
        final String value;
        final boolean isKeys;
        final int baseW;
        final int baseH;
        final int defaultX;
        final int defaultY;
        float scale;
        int x;
        int y;

        HudItem(String id, String displayName, String label, String value, boolean isKeys, int baseW, int baseH, int defaultX, int defaultY, float scale, int x, int y) {
            this.id = id;
            this.displayName = displayName;
            this.label = label;
            this.value = value;
            this.isKeys = isKeys;
            this.baseW = baseW;
            this.baseH = baseH;
            this.defaultX = defaultX;
            this.defaultY = defaultY;
            this.scale = scale;
            this.x = x;
            this.y = y;
        }

        int w() { return Math.max(8, Math.round(baseW * scale)); }
        int h() { return Math.max(8, Math.round(baseH * scale)); }

        boolean hit(double mx, double my) {
            return mx >= x - 3 && mx <= x + w() + 3 && my >= y - 3 && my <= y + h() + 3;
        }
    }

    public VoidHudEditorScreen(@Nullable Screen parent) {
        super(Text.literal("VOID · Edytor pozycji HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rebuildItems();
        rebuildDock();
    }

    private void rebuildDock() {
        this.clearChildren();
        int btnW = 104;
        int gap = 8;
        int startX = (this.width - (btnW * 3 + gap * 2)) / 2;
        int btnY = this.height - 34;

        addDrawableChild(new Void3DButton(
            startX, btnY, btnW, 22,
            Text.literal("Magnes: " + (VoidClientMod.CONFIG.snapEnabled ? "ON" : "OFF")),
            Style.GLASS, 0.4f,
            () -> {
                VoidClientMod.CONFIG.snapEnabled = !VoidClientMod.CONFIG.snapEnabled;
                VoidClientMod.CONFIG.save();
                rebuildDock();
            }
        ));
        addDrawableChild(new Void3DButton(
            startX + btnW + gap, btnY, btnW, 22,
            Text.literal("Resetuj wszystko"),
            Style.DANGER, 0.2f,
            () -> {
                VoidClientMod.CONFIG.resetHudLayout();
                selected = null;
                dragging = null;
                rebuildItems();
            }
        ));
        addDrawableChild(new Void3DButton(
            startX + (btnW + gap) * 2, btnY, btnW, 22,
            Text.literal("Gotowe"),
            Style.PRIMARY, 0.0f,
            this::close
        ));
    }

    private void rebuildItems() {
        items.clear();
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int w = this.width;
        int h = this.height;

        if (cfg.showFps) addChip("fps", "FPS", "FPS", "240", 8, 8);
        if (cfg.showCoords) addChip("coords", "XYZ", "XYZ", "124 68 -42", 8, 27);
        if (cfg.showCps) addChip("cps", "CPS", "CPS", "12 | 9", 8, 46);
        if (cfg.showPing) addChip("ping", "Ping", "PING", "18ms", 8, 65);
        if (cfg.showBiome) addChip("biome", "Biom", "BIOM", "tajga", 8, 84);
        if (cfg.showSprint) addChip("sprint", "Sprint", "SPRINT", "ON", 8, 103);
        if (cfg.showPotions) addChip("potions", "Efekty", "EFEKTY", "2", 8, 122);
        if (cfg.showZoom) addChip("zoom", "Zoom", "ZOOM", "ON", 8, h - 42);
        if (cfg.showArmor) addChip("armor", "Pancerz", "ARM", "96%", 8, h - 23);
        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            int bw = VoidHudRenderer.chipWidth(this.textRenderer, "", time);
            addChip("clock", "Zegar", "", time, w - Math.round(bw * cfg.getHudScale("clock")) - 8, 8);
        }
        if (cfg.showKeystrokes) {
            float sc = cfg.getHudScale("keystrokes");
            int sw = Math.round(58 * sc);
            int sh = Math.round(39 * sc);
            int[] pos = cfg.getHudPos("keystrokes", w, h, sw, sh, w - sw - 8, h - sh - 8);
            items.add(new HudItem("keystrokes", "Keystrokes", "", "", true, 58, 39, w - 66, h - 47, sc, pos[0], pos[1]));
        }
    }

    private void addChip(String id, String displayName, String label, String sampleVal, int defaultX, int defaultY) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        float sc = cfg.getHudScale(id);
        int bw = VoidHudRenderer.chipWidth(this.textRenderer, label, sampleVal);
        int bh = 15;
        int[] pos = cfg.getHudPos(id, this.width, this.height, Math.round(bw * sc), Math.round(bh * sc), defaultX, defaultY);
        items.add(new HudItem(id, displayName, label, sampleVal, false, bw, bh, defaultX, defaultY, sc, pos[0], pos[1]));
    }

    private @Nullable HudItem findTopAt(double mx, double my) {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).hit(mx, my)) return items.get(i);
        }
        return null;
    }

    private void saveItem(HudItem item) {
        VoidClientMod.CONFIG.setHudScale(item.id, item.scale);
        VoidClientMod.CONFIG.setHudPos(item.id, item.x, item.y, this.width, this.height, item.w(), item.h());
        VoidClientMod.CONFIG.save();
    }

    private void clampItem(HudItem item) {
        int maxX = Math.max(2, this.width - item.w() - 2);
        int maxY = Math.max(2, this.height - item.h() - 2);
        item.x = Math.max(2, Math.min(maxX, item.x));
        item.y = Math.max(2, Math.min(maxY, item.y));
    }

    private void applySnap(HudItem item) {
        snapGuideX = -1;
        snapGuideY = -1;
        if (!VoidClientMod.CONFIG.snapEnabled) return;

        int iw = item.w();
        int ih = item.h();
        int bestDx = SNAP_PX + 1;
        int bestDy = SNAP_PX + 1;
        int snapX = item.x;
        int snapY = item.y;

        // Screen edges & center X
        int[] xTargets = { 8, this.width / 2 - iw / 2, this.width - iw - 8 };
        int[] xLines = { 8, this.width / 2, this.width - 8 };
        for (int i = 0; i < xTargets.length; i++) {
            int d = Math.abs(item.x - xTargets[i]);
            if (d < bestDx) { bestDx = d; snapX = xTargets[i]; snapGuideX = xLines[i]; }
        }
        // Screen edges & center Y
        int[] yTargets = { 8, this.height / 2 - ih / 2, this.height - ih - 8 };
        int[] yLines = { 8, this.height / 2, this.height - 8 };
        for (int i = 0; i < yTargets.length; i++) {
            int d = Math.abs(item.y - yTargets[i]);
            if (d < bestDy) { bestDy = d; snapY = yTargets[i]; snapGuideY = yLines[i]; }
        }

        // Snap to edges of OTHER widgets
        for (HudItem other : items) {
            if (other == item) continue;
            int dLeft = Math.abs(item.x - other.x);
            if (dLeft < bestDx) { bestDx = dLeft; snapX = other.x; snapGuideX = other.x; }
            int dRight = Math.abs((item.x + iw) - (other.x + other.w()));
            if (dRight < bestDx) { bestDx = dRight; snapX = other.x + other.w() - iw; snapGuideX = other.x + other.w(); }
            int dTop = Math.abs(item.y - other.y);
            if (dTop < bestDy) { bestDy = dTop; snapY = other.y; snapGuideY = other.y; }
            int dStack = Math.abs(item.y - (other.y + other.h() + 4));
            if (dStack < bestDy) { bestDy = dStack; snapY = other.y + other.h() + 4; snapGuideY = other.y + other.h() + 4; }
        }

        if (bestDx <= SNAP_PX) item.x = snapX;
        if (bestDy <= SNAP_PX) item.y = snapY;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        HudItem hit = findTopAt(mouseX, mouseY);
        if (button == 0) {
            selected = hit;
            if (hit != null) {
                dragging = hit;
                dragOffsetX = (int) mouseX - hit.x;
                dragOffsetY = (int) mouseY - hit.y;
                return true;
            }
        } else if (button == 2 && hit != null) {
            // Middle-click resets single widget
            hit.scale = 1.0f;
            hit.x = hit.defaultX;
            hit.y = hit.defaultY;
            clampItem(hit);
            saveItem(hit);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging != null && button == 0) {
            dragging.x = (int) mouseX - dragOffsetX;
            dragging.y = (int) mouseY - dragOffsetY;
            applySnap(dragging);
            clampItem(dragging);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null && button == 0) {
            saveItem(dragging);
            dragging = null;
            snapGuideX = -1;
            snapGuideY = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        HudItem target = findTopAt(mouseX, mouseY);
        if (target == null) target = selected;
        if (target != null && verticalAmount != 0) {
            float next = target.scale + (verticalAmount > 0 ? 0.1f : -0.1f);
            target.scale = Math.max(0.6f, Math.min(2.0f, Math.round(next * 10f) / 10f));
            selected = target;
            clampItem(target);
            saveItem(target);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            this.close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_S) {
            VoidClientMod.CONFIG.snapEnabled = !VoidClientMod.CONFIG.snapEnabled;
            VoidClientMod.CONFIG.save();
            rebuildDock();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_R && selected != null) {
            selected.scale = 1.0f;
            selected.x = selected.defaultX;
            selected.y = selected.defaultY;
            clampItem(selected);
            saveItem(selected);
            return true;
        }
        if (selected != null) {
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? 5 : 1;
            boolean moved = false;
            if (keyCode == GLFW.GLFW_KEY_LEFT) { selected.x -= step; moved = true; }
            if (keyCode == GLFW.GLFW_KEY_RIGHT) { selected.x += step; moved = true; }
            if (keyCode == GLFW.GLFW_KEY_UP) { selected.y -= step; moved = true; }
            if (keyCode == GLFW.GLFW_KEY_DOWN) { selected.y += step; moved = true; }
            if (moved) {
                clampItem(selected);
                saveItem(selected);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        VoidClientMod.CONFIG.save();
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x4E020612, 0x7A02050D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        // Rule-of-thirds + center subtle alignment grid while dragging
        if (dragging != null) {
            int grid = 0x1A38BDF8;
            ctx.fill(this.width / 3, 0, this.width / 3 + 1, this.height, grid);
            ctx.fill((this.width * 2) / 3, 0, (this.width * 2) / 3 + 1, this.height, grid);
            ctx.fill(0, this.height / 3, this.width, this.height / 3 + 1, grid);
            ctx.fill(0, (this.height * 2) / 3, this.width, (this.height * 2) / 3 + 1, grid);
            ctx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x2C7DD3FC);
            ctx.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x2C7DD3FC);

            // Bright magnetic snap axis lines
            if (snapGuideX >= 0) ctx.fill(snapGuideX, 0, snapGuideX + 1, this.height, 0xCC7DD3FC);
            if (snapGuideY >= 0) ctx.fill(0, snapGuideY, this.width, snapGuideY + 1, 0xCC7DD3FC);
        }

        // Top compact instruction glass bar
        String hint = "Przeciągnij: pozycja  ·  Scroll: rozmiar  ·  Strzałki: 1px  ·  R: reset";
        int hw = this.textRenderer.getWidth(hint) + 18;
        VoidWidgets.drawGlassPanel(ctx, (this.width - hw) / 2, 8, hw, 17, VoidWidgets.VOID_TOP, VoidWidgets.VOID_BOT, VoidWidgets.VOID_EXTRUDE, 0x8838BDF8, 0x1838BDF8, 2, true);
        ctx.drawTextWithShadow(this.textRenderer, hint, (this.width - this.textRenderer.getWidth(hint)) / 2, 13, 0xFFE0F2FE);

        // Live preview of the selected single crosshair in center
        if (VoidClientMod.CONFIG.showCrosshair) {
            VoidHudRenderer.drawCustomCrosshair(ctx, this.width / 2, this.height / 2, VoidClientMod.CONFIG.crosshairStyle);
        }

        // Render every active HUD module at its exact scale & saved position with corner L-brackets
        HudItem hovered = findTopAt(mouseX, mouseY);
        for (HudItem item : items) {
            boolean isActive = item == dragging || item == selected || item == hovered;
            int iw = item.w();
            int ih = item.h();

            ctx.getMatrices().push();
            ctx.getMatrices().translate((float) item.x, (float) item.y, 0.0f);
            ctx.getMatrices().scale(item.scale, item.scale, 1.0f);
            if (item.isKeys) {
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 20, 0, "W", true);
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 0, 21, "A", false);
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 20, 21, "S", false);
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 40, 21, "D", false);
            } else {
                VoidWidgets.drawChip3D(ctx, this.textRenderer, 0, 0, item.label, item.value);
            }
            ctx.getMatrices().pop();

            // Crisp selection highlight & L-shaped corner brackets
            int tint = isActive ? 0x2038BDF8 : 0x0A38BDF8;
            int bracket = item == dragging ? 0xFFFFFFFF : (isActive ? 0xFF7DD3FC : 0x6638BDF8);
            ctx.fill(item.x - 2, item.y - 2, item.x + iw + 2, item.y + ih + 2, tint);
            drawCornerBrackets(ctx, item.x - 2, item.y - 2, iw + 4, ih + 4, 5, bracket);
        }

        // Floating precision readout tooltip for active/hovered widget
        HudItem focus = dragging != null ? dragging : (hovered != null ? hovered : selected);
        if (focus != null) {
            String scaleTxt = String.format(java.util.Locale.ROOT, "%.1fx", focus.scale);
            String info = focus.displayName + "  ·  X:" + focus.x + " Y:" + focus.y + "  ·  " + scaleTxt;
            int tw = this.textRenderer.getWidth(info) + 12;
            int tx = Math.max(4, Math.min(this.width - tw - 4, focus.x + focus.w() / 2 - tw / 2));
            int ty = focus.y + focus.h() + 6;
            if (ty + 16 > this.height - 40) ty = Math.max(28, focus.y - 20);
            VoidWidgets.drawGlassPanel(ctx, tx, ty, tw, 15, 0xE60B1D36, 0xF0040914, VoidWidgets.VOID_EXTRUDE, 0xCC7DD3FC, 0x2238BDF8, 1, false);
            ctx.drawTextWithShadow(this.textRenderer, info, tx + 6, ty + 4, 0xFFF8FAFC);
        }
    }

    private static void drawCornerBrackets(DrawContext ctx, int x, int y, int w, int h, int len, int color) {
        int l = Math.max(3, Math.min(len, Math.min(w, h) / 2));
        // Top-left
        ctx.fill(x, y, x + l, y + 1, color);
        ctx.fill(x, y, x + 1, y + l, color);
        // Top-right
        ctx.fill(x + w - l, y, x + w, y + 1, color);
        ctx.fill(x + w - 1, y, x + w, y + l, color);
        // Bottom-left
        ctx.fill(x, y + h - 1, x + l, y + h, color);
        ctx.fill(x, y + h - l, x + 1, y + h, color);
        // Bottom-right
        ctx.fill(x + w - l, y + h - 1, x + w, y + h, color);
        ctx.fill(x + w - 1, y + h - l, x + w, y + h, color);
    }
}`;

  const inGameHudMixinJava = `package gg.voidclient.mixin;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the vanilla crosshair whenever Void Client's custom Celownik+ is active,
 * preventing double crosshairs. Turning Celownik+ off restores the vanilla crosshair.
 */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void voidClient$hideVanillaCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (VoidClientMod.CONFIG.showCrosshair) {
            ci.cancel();
        }
    }
}`;

  return [
    { path: `${root}/gradle.properties`, content: gradleProperties },
    { path: `${root}/settings.gradle`, content: settingsGradle },
    { path: `${root}/build.gradle`, content: buildGradle },
    { path: `${root}/BUILD.bat`, content: buildBat },
    { path: `${root}/README_PL.md`, content: readmePl },
    { path: `${root}/src/main/resources/fabric.mod.json`, content: fabricModJson },
    { path: `${root}/src/main/resources/void-client.mixins.json`, content: mixinJson },
    { path: `${root}/src/main/java/gg/voidclient/VoidClientMod.java`, content: mainJava },
    { path: `${root}/src/main/java/gg/voidclient/config/VoidClientConfig.java`, content: configJava },
    { path: `${root}/src/main/java/gg/voidclient/mixin/MinecraftClientMixin.java`, content: mixinJava },
    { path: `${root}/src/main/java/gg/voidclient/screen/VoidCosmicRenderer.java`, content: cosmicJava },
    { path: `${root}/src/main/java/gg/voidclient/screen/VoidWidgets.java`, content: widgetsJava },
    { path: `${root}/src/main/java/gg/voidclient/screen/VoidTitleScreen.java`, content: titleScreenJava },
    { path: `${root}/src/main/java/gg/voidclient/screen/VoidPauseScreen.java`, content: pauseScreenJava },
    { path: `${root}/src/main/java/gg/voidclient/screen/VoidHudModulesScreen.java`, content: hudScreenJava },
    { path: `${root}/src/main/java/gg/voidclient/hud/VoidHudRenderer.java`, content: hudRendererJava },
    { path: `${root}/src/main/java/gg/voidclient/screen/VoidHudEditorScreen.java`, content: hudEditorJava },
    { path: `${root}/src/main/java/gg/voidclient/mixin/InGameHudMixin.java`, content: inGameHudMixinJava },
  ];
}

export function buildVoidFabricModZipBytes(
  modules: VoidHudModuleConfig = DEFAULT_VOID_HUD_MODULES,
): Uint8Array {
  const files = buildFiles(modules);
  return buildStoredZip(files.map((f) => ({ name: f.path, data: text(f.content) })));
}

export function bytesToBase64(bytes: Uint8Array): string {
  let binary = '';
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    const chunk = bytes.subarray(i, i + chunkSize);
    binary += String.fromCharCode(...chunk);
  }
  return btoa(binary);
}

export function downloadVoidFabricMod(
  modules: VoidHudModuleConfig = DEFAULT_VOID_HUD_MODULES,
): number {
  const bytes = buildVoidFabricModZipBytes(modules);
  const blob = new Blob(
    [bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength) as ArrayBuffer],
    { type: 'application/zip' },
  );
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'void-client-1.2.0-fabric.zip';
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
  return bytes.length;
}
