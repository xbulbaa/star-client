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
    "MinecraftClientMixin"
  ],
  "injectors": {
    "defaultRequire": 1
  }
}
`;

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

    public static VoidClientConfig load() {
        try {
            if (Files.exists(PATH)) {
                String raw = Files.readString(PATH, StandardCharsets.UTF_8);
                VoidClientConfig cfg = GSON.fromJson(raw, VoidClientConfig.class);
                if (cfg != null) return cfg;
            }
        } catch (Exception ignored) {
        }
        VoidClientConfig fresh = new VoidClientConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
`;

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
 * Pure Java animated outer-space backdrop with parallax stars and cold-quasar black hole ring.
 */
public final class VoidCosmicRenderer {
    private static final int STAR_COUNT = 210;
    private static final float[] STAR_X = new float[STAR_COUNT];
    private static final float[] STAR_Y = new float[STAR_COUNT];
    private static final float[] STAR_DEPTH = new float[STAR_COUNT];
    private static final float[] STAR_PHASE = new float[STAR_COUNT];
    private static final int[] STAR_SIZE = new int[STAR_COUNT];
    private static final boolean[] STAR_CYAN = new boolean[STAR_COUNT];

    static {
        Random rng = new Random(20261225L);
        for (int i = 0; i < STAR_COUNT; i++) {
            STAR_X[i] = rng.nextFloat();
            STAR_Y[i] = rng.nextFloat();
            STAR_DEPTH[i] = 0.25f + rng.nextFloat() * 0.75f;
            STAR_PHASE[i] = rng.nextFloat() * (float) (Math.PI * 2);
            STAR_SIZE[i] = rng.nextFloat() > 0.85f ? 2 : 1;
            STAR_CYAN[i] = rng.nextFloat() > 0.58f;
        }
    }

    private VoidCosmicRenderer() {}

    public static void renderSpace(DrawContext ctx, int width, int height, int mouseX, int mouseY) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        float px = ((mouseX / (float) Math.max(1, width)) - 0.5f) * 16f;
        float py = ((mouseY / (float) Math.max(1, height)) - 0.5f) * 12f;

        ctx.fillGradient(0, 0, width, height, 0xFF02040A, 0xFF060E1F);

        int bandY = (int) (height * 0.36f + Math.sin(t * 0.16) * 8);
        ctx.fillGradient(0, bandY - 95, width, bandY + 130, 0x0003152A, 0x2A0D3B66);
        ctx.fillGradient(0, bandY + 15, width, bandY + 185, 0x240A2540, 0x0002040A);

        int cx = (int) (width / 2f - px * 0.25f);
        int cy = (int) (height * 0.26f - py * 0.25f);
        drawRing(ctx, cx, cy, 48, 0x1A38BDF8, 12);
        drawRing(ctx, cx, cy, 35, 0x4238BDF8, 6);
        drawRing(ctx, cx, cy, 27, 0xD47DD3FC, 2);
        ctx.fillGradient(cx - 92, cy - 2, cx, cy + 3, 0x0038BDF8, 0x997DD3FC);
        ctx.fillGradient(cx, cy - 2, cx + 92, cy + 3, 0x997DD3FC, 0x0038BDF8);
        fillCircle(ctx, cx, cy, 24, 0xFF010206);

        for (int i = 0; i < STAR_COUNT; i++) {
            float sx = (STAR_X[i] * width - px * STAR_DEPTH[i] + width) % width;
            float sy = (STAR_Y[i] * height - py * STAR_DEPTH[i] + height) % height;
            double twinkle = 0.42 + 0.58 * Math.sin(t * (1.2 + STAR_DEPTH[i] * 1.9) + STAR_PHASE[i]);
            int alpha = Math.max(24, Math.min(255, (int) (twinkle * 220 * STAR_DEPTH[i])));
            int rgb = STAR_CYAN[i] ? 0xBAE6FD : 0xFFFFFF;
            int sz = STAR_SIZE[i];
            ctx.fill((int) sx, (int) sy, (int) sx + sz, (int) sy + sz, (alpha << 24) | rgb);
        }
    }

    private static void drawRing(DrawContext ctx, int cx, int cy, int r, int color, int thickness) {
        int steps = Math.max(36, r * 3);
        for (int i = 0; i < steps; i++) {
            double a = (i / (double) steps) * Math.PI * 2.0;
            int x = cx + (int) Math.round(Math.cos(a) * r);
            int y = cy + (int) Math.round(Math.sin(a) * r * 0.42);
            ctx.fill(x - thickness / 2, y - 1, x + thickness / 2 + 1, y + 2, color);
        }
    }

    private static void fillCircle(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int span = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - span, cy + dy, cx + span, cy + dy + 1, color);
        }
    }
}
`;

  const widgetsJava = `package gg.voidclient.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * 3D extruded beveled obsidian glass widgets with gentle levitation bobbing.
 */
public final class VoidWidgets {
    public static final int VOID_CARD = 0xD40A1324;
    public static final int VOID_CARD_HOVER = 0xF2122646;
    public static final int VOID_BORDER = 0x8038BDF8;
    public static final int VOID_BORDER_BRIGHT = 0xF0BAE6FD;
    public static final int VOID_EXTRUDE_DARK = 0xF0030812;
    public static final int VOID_EXTRUDE_CYAN = 0xEE0C4A6E;
    public static final int VOID_CYAN = 0xFF7DD3FC;
    public static final int VOID_CYAN_HOVER = 0xFFBAE6FD;
    public static final int VOID_DARK_TEXT = 0xFF030712;
    public static final int VOID_DANGER_BG = 0xC4351319;
    public static final int VOID_DANGER_BG_HOVER = 0xE6511D26;
    public static final int VOID_DANGER_EXTRUDE = 0xEE220A0F;
    public static final int VOID_DANGER_BORDER = 0x88FB7185;
    public static final int VOID_DANGER_TEXT = 0xFFFDA4AF;

    private VoidWidgets() {}

    public static int floatOffset(float phase, float amplitude) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        return (int) Math.round(Math.sin(t * 2.1 + phase) * amplitude);
    }

    public static void draw3DPanel(DrawContext ctx, int x, int y, int w, int h, int fill, int extrude, int border, int depth) {
        // Soft floating shadow underneath
        ctx.fill(x + 2, y + h + depth + 1, x + w - 2, y + h + depth + 4, 0x44000000);
        // 3D bottom extrusion thickness
        ctx.fill(x + 1, y + h - 1, x + w - 1, y + h + depth, extrude);
        ctx.fill(x + 1, y + h + depth - 1, x + w - 1, y + h + depth, 0x66000000);
        // Main top face
        ctx.fill(x + 2, y, x + w - 2, y + h, fill);
        ctx.fill(x, y + 2, x + 2, y + h - 2, fill);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, fill);
        // Top specular glass highlight
        ctx.fill(x + 3, y + 1, x + w - 3, y + Math.max(2, h / 3), 0x16E0F2FE);
        // Hairline cyan perimeter border
        ctx.fill(x + 2, y, x + w - 2, y + 1, border);
        ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, border);
        ctx.fill(x, y + 2, x + 1, y + h - 2, border);
        ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, border);
    }

    public static void drawChip3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 5;
        int valW = tr.getWidth(value);
        int w = 12 + labelW + valW;
        int h = 16;
        draw3DPanel(ctx, x, y, w, h, 0xCC050B18, VOID_EXTRUDE_DARK, 0x6638BDF8, 2);
        int tx = x + 6;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, 0xFF7DD3FC);
            tx += labelW;
        }
        ctx.drawTextWithShadow(tr, value, tx, y + 4, 0xFFF1F5F9);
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

        public Void3DButton(int x, int y, int width, int height, Text message, Style style, float phase, Runnable onPress) {
            super(x, y, width, height, message);
            this.style = style;
            this.phase = phase;
            this.onPress = onPress;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int dy = floatOffset(phase, this.isHovered() ? 0.5f : 1.6f) - (this.isHovered() ? 2 : 0);
            int depth = this.isHovered() ? 4 : 3;
            int ry = getY() + dy;

            int bg;
            int extrude;
            int border;
            int textColor;

            if (style == Style.PRIMARY) {
                bg = this.isHovered() ? VOID_CYAN_HOVER : VOID_CYAN;
                extrude = VOID_EXTRUDE_CYAN;
                border = this.isHovered() ? 0xFFFFFFFF : 0xCCBAE6FD;
                textColor = VOID_DARK_TEXT;
            } else if (style == Style.DANGER) {
                bg = this.isHovered() ? VOID_DANGER_BG_HOVER : VOID_DANGER_BG;
                extrude = VOID_DANGER_EXTRUDE;
                border = this.isHovered() ? 0xCCFB7185 : VOID_DANGER_BORDER;
                textColor = VOID_DANGER_TEXT;
            } else {
                bg = this.isHovered() ? VOID_CARD_HOVER : VOID_CARD;
                extrude = VOID_EXTRUDE_DARK;
                border = this.isHovered() ? VOID_BORDER_BRIGHT : VOID_BORDER;
                textColor = this.isHovered() ? 0xFFFFFFFF : 0xFFE2E8F0;
            }

            draw3DPanel(ctx, getX(), ry, getWidth(), getHeight(), bg, extrude, border, depth);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int tx = getX() + (getWidth() - tr.getWidth(label)) / 2;
            int ty = ry + (getHeight() - tr.fontHeight) / 2 + 1;
            if (style == Style.PRIMARY) {
                ctx.drawText(tr, label, tx, ty, textColor, false);
            } else {
                ctx.drawTextWithShadow(tr, label, tx, ty, textColor);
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
        private final float phase;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;

        public Void3DToggleCard(
            int x,
            int y,
            int width,
            int height,
            String title,
            float phase,
            java.util.function.BooleanSupplier getter,
            java.util.function.Consumer<Boolean> setter
        ) {
            super(x, y, width, height, Text.literal(title));
            this.title = title;
            this.phase = phase;
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean on = getter.getAsBoolean();
            int dy = floatOffset(phase, this.isHovered() ? 0.4f : 1.5f) - (this.isHovered() ? 2 : 0);
            int ry = getY() + dy;
            int bg = this.isHovered() ? VOID_CARD_HOVER : VOID_CARD;
            int border = on ? 0xCC38BDF8 : (this.isHovered() ? 0x8094A3B8 : 0x3AFFFFFF);
            draw3DPanel(ctx, getX(), ry, getWidth(), getHeight(), bg, on ? 0xEE082F49 : VOID_EXTRUDE_DARK, border, 3);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            ctx.drawTextWithShadow(tr, title, getX() + 9, ry + (getHeight() - tr.fontHeight) / 2 + 1, on ? 0xFFFFFFFF : 0xFFCBD5E1);

            int sw = 22;
            int sh = 10;
            int sx = getX() + getWidth() - sw - 8;
            int sy = ry + (getHeight() - sh) / 2;
            draw3DPanel(ctx, sx, sy, sw, sh, on ? 0xFF38BDF8 : 0xFF1E293B, VOID_EXTRUDE_DARK, on ? 0xFFBAE6FD : 0x4494A3B8, 1);
            int knobX = on ? sx + sw - 9 : sx + 2;
            ctx.fill(knobX, sy + 2, knobX + 7, sy + sh - 2, on ? 0xFFFFFFFF : 0xFF94A3B8);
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
}
`;

  const titleScreenJava = `package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/**
 * Compact Lunar-style VOID CLIENT main menu with floating 3D glass buttons over cosmic space.
 */
public final class VoidTitleScreen extends TitleScreen {
    @Override
    protected void init() {
        this.clearChildren();
        int btnW = 166;
        int btnH = 22;
        int cx = (this.width - btnW) / 2;
        int y = (int) (this.height * 0.52f);

        addDrawableChild(new Void3DButton(
            cx, y, btnW, btnH,
            Text.literal("▶  Graj"),
            Style.PRIMARY, 0.0f,
            () -> { if (this.client != null) this.client.setScreen(new SelectWorldScreen(this)); }
        ));
        y += 31;

        addDrawableChild(new Void3DButton(
            cx, y, btnW, btnH,
            Text.literal("Serwery"),
            Style.GLASS, 0.8f,
            () -> { if (this.client != null) this.client.setScreen(new MultiplayerScreen(this)); }
        ));
        y += 33;

        int iconSize = 24;
        int gap = 7;
        int dockW = iconSize * 4 + gap * 3;
        int dx = (this.width - dockW) / 2;

        addDrawableChild(new Void3DButton(
            dx, y, iconSize, iconSize, Text.literal("⚙"), Style.ICON, 1.4f,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + gap), y, iconSize, iconSize, Text.literal("▦"), Style.ICON, 1.9f,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + gap) * 2, y, iconSize, iconSize, Text.literal("PL"), Style.ICON, 2.4f,
            () -> { if (this.client != null) this.client.setScreen(new LanguageOptionsScreen(this, this.client.options, this.client.getLanguageManager())); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + gap) * 3, y, iconSize, iconSize, Text.literal("⏻"), Style.DANGER, 2.9f,
            () -> { if (this.client != null) this.client.scheduleStop(); }
        ));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        if (this.client != null) {
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 12, 12, "●", this.client.getSession().getUsername());
        }

        int wordmarkY = (int) (this.height * 0.41f) + VoidWidgets.floatOffset(0.3f, 1.2f);
        String brand = "VOID";
        String sub = "CLIENT · 1.21.4";
        ctx.drawTextWithShadow(this.textRenderer, brand, (this.width - this.textRenderer.getWidth(brand)) / 2, wordmarkY, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, sub, (this.width - this.textRenderer.getWidth(sub)) / 2, wordmarkY + 12, 0xFF7DD3FC);

        ctx.drawTextWithShadow(this.textRenderer, "Void Client " + VoidClientMod.VERSION, 10, this.height - 14, 0x8894A3B8);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
`;

  const pauseScreenJava = `package gg.voidclient.screen;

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
import net.minecraft.text.Text;

/**
 * Frameless 3D floating Void Client ESC pause menu — zero outer box or border frame.
 */
public final class VoidPauseScreen extends GameMenuScreen {
    private int centerX;
    private int topY;

    public VoidPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        this.clearChildren();
        centerX = this.width / 2;
        topY = (this.height - 196) / 2;

        int fullW = 264;
        int halfW = (fullW - 12) / 2;
        int x0 = centerX - fullW / 2;
        int y = topY + 42;

        addDrawableChild(new Void3DButton(
            x0, y, fullW, 26,
            Text.literal("▶  Wróć do gry"),
            Style.PRIMARY, 0.0f,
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
            x0 + halfW + 12, y, halfW, 24, Text.literal("Moduły HUD"), Style.GLASS, 1.0f,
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
            x0 + halfW + 12, y, halfW, 24, Text.literal("Statystyki"), Style.GLASS, 2.0f,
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
            x0 + halfW + 12, y, halfW, 24, Text.literal("Open to LAN"), Style.GLASS, 3.0f,
            () -> {
                if (this.client != null && this.client.isIntegratedServerRunning()) {
                    this.client.setScreen(new OpenToLanScreen(this));
                }
            }
        ));
        y += 38;

        addDrawableChild(new Void3DButton(
            centerX - 88, y, 176, 22,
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
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Pure open translucent backdrop — NO outer rectangular card or border frame
        ctx.fillGradient(0, 0, this.width, this.height, 0x9E02050C, 0xCC030712);

        int hy = topY + VoidWidgets.floatOffset(0.2f, 1.3f);
        String title = "VOID";
        String sub = "CLIENT";
        ctx.drawTextWithShadow(this.textRenderer, title, centerX - this.textRenderer.getWidth(title) / 2, hy, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, sub, centerX - this.textRenderer.getWidth(sub) / 2, hy + 12, 0xFF7DD3FC);

        if (this.client != null) {
            String nick = this.client.getSession().getUsername();
            VoidWidgets.drawChip3D(ctx, this.textRenderer, centerX + 34, hy + 2, "●", nick);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
`;

  const hudScreenJava = `package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import gg.voidclient.screen.VoidWidgets.Void3DToggleCard;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

/**
 * Frameless 4x3 grid of 12 floating 3D Void HUD module cards.
 */
public final class VoidHudModulesScreen extends Screen {
    private final @Nullable Screen parent;
    private int topY;

    public VoidHudModulesScreen(@Nullable Screen parent) {
        super(Text.literal("VOID · Moduły HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cols = 4;
        int cardW = 94;
        int cardH = 30;
        int gapX = 10;
        int gapY = 12;
        int gridW = cols * cardW + (cols - 1) * gapX;
        int x0 = (this.width - gridW) / 2;
        topY = (this.height - 178) / 2;
        int y0 = topY + 34;

        String[] labels = {
            "FPS", "XYZ", "WASD", "Ping",
            "Zegar", "Pancerz", "CPS", "Sprint",
            "Zoom", "Efekty", "Biom", "Celownik+"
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
                i * 0.45f,
                getters[i],
                setters[i]
            ));
        }

        addDrawableChild(new Void3DButton(
            (this.width - 120) / 2,
            y0 + 3 * (cardH + gapY) + 8,
            120,
            22,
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
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0xA602050C, 0xCE030712);
        int hy = topY + VoidWidgets.floatOffset(0.1f, 1.0f);
        String title = "VOID · Moduły HUD";
        ctx.drawTextWithShadow(this.textRenderer, title, (this.width - this.textRenderer.getWidth(title)) / 2, hy, 0xFFFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }
}
`;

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

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        int y = 8;
        if (cfg.showFps) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "FPS", String.valueOf(mc.getCurrentFps()));
            y += 22;
        }
        if (cfg.showCoords) {
            BlockPos p = mc.player.getBlockPos();
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "XYZ", p.getX() + " " + p.getY() + " " + p.getZ());
            y += 22;
        }
        if (cfg.showCps) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "CPS", LEFT_CLICKS.size() + " | " + RIGHT_CLICKS.size());
            y += 22;
        }
        if (cfg.showPing && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            int ping = entry != null ? entry.getLatency() : 0;
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "PING", ping + "ms");
            y += 22;
        }
        if (cfg.showBiome && mc.world != null) {
            Identifier biomeId = mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue()).orElse(null);
            if (biomeId != null) {
                String path = biomeId.getPath().replace('_', ' ');
                VoidWidgets.drawChip3D(ctx, tr, 8, y, "BIOM", path);
                y += 22;
            }
        }
        if (cfg.showSprint) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "SPRINT", VoidClientMod.toggleSprintEnabled ? "ON" : "OFF");
            y += 22;
        }
        if (cfg.showPotions && !mc.player.getStatusEffects().isEmpty()) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "EFEKTY", String.valueOf(mc.player.getStatusEffects().size()));
        }

        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            VoidWidgets.drawChip3D(ctx, tr, w - (12 + tr.getWidth(time)) - 8, 8, "", time);
        }

        if (cfg.showKeystrokes) {
            int kx = w - 68;
            int ky = h - 52;
            drawKey3D(ctx, tr, kx + 20, ky, "W", mc.options.forwardKey.isPressed());
            drawKey3D(ctx, tr, kx, ky + 21, "A", mc.options.leftKey.isPressed());
            drawKey3D(ctx, tr, kx + 20, ky + 21, "S", mc.options.backKey.isPressed());
            drawKey3D(ctx, tr, kx + 40, ky + 21, "D", mc.options.rightKey.isPressed());
        }

        if (cfg.showArmor) {
            int ay = h - 26;
            for (ItemStack stack : mc.player.getArmorItems()) {
                if (!stack.isEmpty() && stack.isDamageable()) {
                    int pct = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    VoidWidgets.drawChip3D(ctx, tr, 8, ay, "ARM", pct + "%");
                    ay -= 21;
                }
            }
        }

        if (cfg.showCrosshair && mc.currentScreen == null) {
            int cx = w / 2;
            int cy = h / 2;
            ctx.fill(cx - 5, cy, cx + 6, cy + 1, 0xCCBAE6FD);
            ctx.fill(cx, cy - 5, cx + 1, cy + 6, 0xCCBAE6FD);
            ctx.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
        }
    }

    private static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, boolean pressed) {
        int bg = pressed ? 0xE638BDF8 : 0xCC050B18;
        int extrude = pressed ? 0xEE0C4A6E : 0xEE020612;
        int border = pressed ? 0xFFFFFFFF : 0x6638BDF8;
        int color = pressed ? 0xFF030712 : 0xFFE2E8F0;
        VoidWidgets.draw3DPanel(ctx, x, y + (pressed ? 1 : 0), 18, 18, bg, extrude, border, pressed ? 1 : 3);
        ctx.drawText(tr, label, x + (18 - tr.getWidth(label)) / 2, y + 5 + (pressed ? 1 : 0), color, false);
    }
}
`;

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
