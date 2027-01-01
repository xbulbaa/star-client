package gg.voidclient.config;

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
    private static final Path LAUNCHER_COSMETICS_PATH = FabricLoader.getInstance()
        .getConfigDir()
        .resolve("void-cosmetics.json");

    // Original 12 HUD modules (factory default: only FPS & Coords visible)
    public boolean showFps = true;
    public boolean showCoords = true;
    public boolean showKeystrokes = false;
    public boolean showPing = false;
    public boolean showClock = false;
    public boolean showArmor = false;
    public boolean showCps = false;
    public boolean showSprint = false;
    public boolean showZoom = true;
    public boolean showPotions = true;
    public boolean showBiome = false;
    public boolean showCrosshair = false;

    // Expanded Lunar-style modules
    public boolean showDirection = false;
    public boolean showBps = false;
    public boolean showCombo = false;
    public boolean showReach = false;
    public boolean showHeldItem = false;
    public boolean showMemory = false;
    public boolean showDayCounter = false;
    public boolean showEntities = false;
    public boolean showServerIp = false;
    public boolean showFullbright = false;
    public boolean showLowFire = true;
    public boolean showScoreboard = true;
    public boolean showKeystrokesExtra = true;
    public boolean showHudBg = true;
    public boolean chatClean = false;

    // Scoreboard Editor settings (works on Anarchia.gg and every server!)
    public boolean scoreboardHideNumbers = true;
    public boolean scoreboardHideTitle = false;
    // 0 = Void Glass, 1 = Domyślny (ciemny), 2 = Bez tła, 3 = Przezroczysty
    public int scoreboardStyle = 0;
    public boolean scoreboardTextShadow = true;
    public boolean scoreboardAlignLeft = false;
    public int scoreboardMaxLines = 15;
    // 0 = Cyan, 1 = Fiolet, 2 = Złoty, 3 = Zielony, 4 = Różowy, 5 = Biały
    public int scoreboardAccent = 0;

    // Crosshair & Visuals
    // 0 = Krzyż+, 1 = Kropka, 2 = Kółko, 3 = Pełny+, 4 = Strzałka
    public int crosshairStyle = 0;
    // 0 = Cyan, 1 = Biały, 2 = Zielony, 3 = Czerwony, 4 = Złoty, 5 = Różowy
    public int crosshairColor = 0;
    // 0 = Ice Cyan, 1 = Nebula Purple, 2 = Solar Gold, 3 = Emerald, 4 = Crimson
    public int accentTheme = 1;
    // 0 = Serwer, 1 = Dzień, 2 = Zachód, 3 = Noc (visual client HUD marker / reserved)
    public int zoomFactor = 3;

    // In-game Cosmetics (synced from launcher on startup & live-editable in Right Shift GUI!)
    public boolean cosmeticsEnabled = true;
    public String capeId = "horizon";
    public String headAccessory = "none";
    public String wings = "none";
    public String aura = "ice_ring";
    public long lastLauncherCosmeticsSync = 0L;

    public boolean replaceTitleScreen = true;
    public boolean replaceEscMenu = true;
    public boolean fpsBoostEnabled = true;
    public boolean auroraSky = true;
    public int configVersion = 3;
    public String skyBgStyle = "stars";
    public boolean auroraEnabled = true;
    public String auroraStyle = "blue_green";
    public boolean blackHoleEnabled = true;
    public String blackHoleStyle = "cyan";
    public boolean hideClouds = true;
    public float auroraIntensity = 1.0f;
    public float auroraHeight = 62.0f;
    public float auroraSpeed = 1.0f;
    public boolean genieAnimations = true;
    public String killAnimation = "amethyst_burst";
    public boolean jumpCirclesEnabled = true;
    public String jumpCirclePattern = "amethyst";
    public String jumpCircleStyle = "amethyst_ring";
    public float jumpCircleSize = 1.0f;
    public float jumpCircleDuration = 1.2f;
    public String targetGlowEffect = "birds";

    // Extra Lunar-style toggles
    public boolean showCooldowns = true;
    public boolean showTargetHud = true;
    public boolean showPlaytime = true;
    public boolean showSaturation = false;
    public boolean showNetherCoords = false;
    public boolean showMinFps = false;
    public boolean showTimeChanger = false;
    public boolean showHitColor = false;
    public boolean showHurtCam = false;
    public boolean showTntTimer = false;
    public boolean showPackDisplay = false;
    public boolean showStopwatch = false;
    public boolean showArmorPercent = true;
    public boolean showPingGraph = false;
    public boolean snapEnabled = true;

    // Rebindable keybinds (editable right inside the Right Shift GUI)
    public int menuKeyCode = 344;      // GLFW_KEY_RIGHT_SHIFT
    public int zoomKeyCode = 67;       // GLFW_KEY_C
    public boolean zoomKeyMouse = false;
    public int sprintKeyCode = 71;     // GLFW_KEY_G
    public boolean sprintKeyMouse = false;

    // Normalized [fx, fy] positions in range [0..1] relative to (screenSize - widgetScaledSize)
    public Map<String, float[]> hudPositions = new HashMap<>();
    // Per-widget visual scale in range [0.5..2.0]
    public Map<String, Float> hudScales = new HashMap<>();
    // Per-widget background opacity in range [0.0..1.0] (0.0 = fully transparent)
    public Map<String, Float> hudOpacities = new HashMap<>();
    // Global GUI panel opacity in range [0.2..1.0] (Right Shift, Mod Menu, Accounts, ESC cards)
    public float guiOpacity = 0.78f;

    public static final class LauncherCosmeticsPayload {
        public String capeId;
        public String headAccessory;
        public String wings;
        public String aura;
        public boolean hasCustomCape;
        public long updatedAt;
    }

    public static VoidClientConfig load() {
        VoidClientConfig cfg = null;
        try {
            if (Files.exists(PATH)) {
                String raw = Files.readString(PATH, StandardCharsets.UTF_8);
                cfg = GSON.fromJson(raw, VoidClientConfig.class);
            }
        } catch (Exception ignored) {
        }
        if (cfg == null) {
            cfg = new VoidClientConfig();
        }
        cfg.sanitize();
        cfg.syncFromLauncherCosmetics();
        cfg.save();
        return cfg;
    }

    private void sanitize() {
        if (hudPositions == null) hudPositions = new HashMap<>();
        if (hudScales == null) hudScales = new HashMap<>();
        if (hudOpacities == null) hudOpacities = new HashMap<>();
        if (!Float.isFinite(guiOpacity)) guiOpacity = 1.0f;
        guiOpacity = Math.max(0.2f, Math.min(1.0f, Math.round(guiOpacity * 10f) / 10f));
        if (crosshairStyle < 0 || crosshairStyle > 4) crosshairStyle = 0;
        if (crosshairColor < 0 || crosshairColor > 5) crosshairColor = 0;
        if (accentTheme < 0 || accentTheme > 4) accentTheme = 0;
        if (scoreboardStyle < 0 || scoreboardStyle > 3) scoreboardStyle = 0;
        if (scoreboardAccent < 0 || scoreboardAccent > 5) scoreboardAccent = 0;
        if (scoreboardMaxLines < 3 || scoreboardMaxLines > 15) scoreboardMaxLines = 15;
        if (zoomFactor < 2 || zoomFactor > 6) zoomFactor = 3;
        if (capeId == null || capeId.isEmpty()) capeId = "horizon";
        if (headAccessory == null || headAccessory.isEmpty()) headAccessory = "none";
        if (wings == null || wings.isEmpty()) wings = "none";
        if (aura == null || aura.isEmpty()) aura = "none";
        if (killAnimation == null || killAnimation.isEmpty()) killAnimation = "amethyst_burst";
        if (jumpCircleStyle == null || jumpCircleStyle.isEmpty()) jumpCircleStyle = "amethyst_ring";
        if (!Float.isFinite(jumpCircleSize)) jumpCircleSize = 1.0f;
        jumpCircleSize = Math.max(0.5f, Math.min(2.0f, jumpCircleSize));
        if (!Float.isFinite(jumpCircleDuration)) jumpCircleDuration = 1.2f;
        jumpCircleDuration = Math.max(0.5f, Math.min(2.5f, jumpCircleDuration));
        if (targetGlowEffect == null || targetGlowEffect.isEmpty()) targetGlowEffect = "birds";
        if (configVersion < 3) { auroraSky = true; auroraEnabled = true; skyBgStyle = "stars"; auroraStyle = "blue_green"; blackHoleEnabled = true; blackHoleStyle = "cyan"; hideClouds = true; auroraIntensity = 1.0f; if (jumpCirclePattern == null || jumpCirclePattern.isEmpty()) jumpCirclePattern = "amethyst"; configVersion = 3; }
        if (skyBgStyle == null || skyBgStyle.isEmpty()) skyBgStyle = "stars";
        if (blackHoleStyle == null || blackHoleStyle.isEmpty()) blackHoleStyle = "cyan";
        if (jumpCirclePattern == null || jumpCirclePattern.isEmpty()) jumpCirclePattern = "amethyst";
        if (auroraStyle == null || auroraStyle.isEmpty()) auroraStyle = "blue_green";
        if (!Float.isFinite(auroraIntensity)) auroraIntensity = 1.0f;
        auroraIntensity = Math.max(0.2f, Math.min(1.5f, auroraIntensity));
        if (!Float.isFinite(auroraHeight)) auroraHeight = 62.0f;
        auroraHeight = Math.max(35.0f, Math.min(115.0f, auroraHeight));
        if (!Float.isFinite(auroraSpeed)) auroraSpeed = 1.0f;
        auroraSpeed = Math.max(0.2f, Math.min(2.5f, auroraSpeed));
        if (menuKeyCode <= 0) menuKeyCode = 344;
        if (zoomKeyCode < 0) { zoomKeyCode = 67; zoomKeyMouse = false; }
        if (sprintKeyCode < 0) { sprintKeyCode = 71; sprintKeyMouse = false; }
    }

    public void syncFromLauncherCosmetics() {
        try {
            if (!Files.exists(LAUNCHER_COSMETICS_PATH)) return;
            String raw = Files.readString(LAUNCHER_COSMETICS_PATH, StandardCharsets.UTF_8);
            LauncherCosmeticsPayload payload = GSON.fromJson(raw, LauncherCosmeticsPayload.class);
            if (payload == null) return;
            // Apply whenever launcher wrote a newer cosmetics snapshot
            if (payload.updatedAt > lastLauncherCosmeticsSync) {
                if (payload.capeId != null && !payload.capeId.isEmpty()) this.capeId = payload.capeId;
                if (payload.headAccessory != null && !payload.headAccessory.isEmpty()) this.headAccessory = payload.headAccessory;
                if (payload.wings != null && !payload.wings.isEmpty()) this.wings = payload.wings;
                if (payload.aura != null && !payload.aura.isEmpty()) this.aura = payload.aura;
                this.lastLauncherCosmeticsSync = payload.updatedAt;
            }
        } catch (Exception ignored) {
        }
    }

    public int getAccentColor() {
        return switch (accentTheme) {
            case 1 -> 0xFFA78BFA; // Nebula Purple
            case 2 -> 0xFFFBBF24; // Solar Gold
            case 3 -> 0xFF34D399; // Emerald
            case 4 -> 0xFFFB7185; // Crimson
            default -> 0xFF38BDF8; // Ice Cyan
        };
    }

    public int getAccentLightColor() {
        return switch (accentTheme) {
            case 1 -> 0xFFDDD6FE;
            case 2 -> 0xFFFDE68A;
            case 3 -> 0xFFA7F3D0;
            case 4 -> 0xFFFECDD3;
            default -> 0xFF7DD3FC;
        };
    }

    public int getCrosshairColorHex() {
        return switch (crosshairColor) {
            case 1 -> 0xFFFFFFFF;
            case 2 -> 0xFF4ADE80;
            case 3 -> 0xFFF87171;
            case 4 -> 0xFFFACC15;
            case 5 -> 0xFFF472B6;
            default -> 0xFF7DD3FC;
        };
    }

    public int getScoreboardAccentHex() {
        return switch (scoreboardAccent) {
            case 1 -> 0xFFA78BFA;
            case 2 -> 0xFFFBBF24;
            case 3 -> 0xFF34D399;
            case 4 -> 0xFFF472B6;
            case 5 -> 0xFFFFFFFF;
            default -> 0xFF38BDF8;
        };
    }

    public float getHudScale(String id) {
        if (hudScales == null) return 1.0f;
        Float s = hudScales.get(id);
        if (s == null || !Float.isFinite(s)) return 1.0f;
        return Math.max(0.5f, Math.min(2.0f, Math.round(s * 10f) / 10f));
    }

    public void setHudScale(String id, float scale) {
        if (hudScales == null) hudScales = new HashMap<>();
        float clamped = Math.max(0.5f, Math.min(2.0f, Math.round(scale * 10f) / 10f));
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

    public float getHudOpacity(String id) {
        if (hudOpacities == null) return 1.0f;
        Float o = hudOpacities.get(id);
        if (o == null || !Float.isFinite(o)) return 1.0f;
        return Math.max(0.0f, Math.min(1.0f, Math.round(o * 10f) / 10f));
    }

    public void setHudOpacity(String id, float opacity) {
        if (hudOpacities == null) hudOpacities = new HashMap<>();
        float clamped = Math.max(0.0f, Math.min(1.0f, Math.round(opacity * 10f) / 10f));
        hudOpacities.put(id, clamped);
    }

    public float cycleHudOpacity(String id) {
        float cur = getHudOpacity(id);
        float next;
        if (cur > 0.85f) next = 0.7f;
        else if (cur > 0.55f) next = 0.4f;
        else if (cur > 0.25f) next = 0.2f;
        else if (cur > 0.05f) next = 0.0f;
        else next = 1.0f;
        setHudOpacity(id, next);
        save();
        return next;
    }

    public void setAllHudOpacity(float opacity) {
        String[] ids = {
            "fps", "coords", "cps", "ping", "biome", "sprint", "bps", "combo", "reach",
            "memory", "day", "entities", "serverip", "direction", "helditem", "potions",
            "zoom", "clock", "armor", "keystrokes", "scoreboard", "cooldowns", "target", "played"
        };
        float clamped = Math.max(0.0f, Math.min(1.0f, Math.round(opacity * 10f) / 10f));
        if (hudOpacities == null) hudOpacities = new HashMap<>();
        for (String id : ids) hudOpacities.put(id, clamped);
        save();
    }

    public float cycleGuiOpacity() {
        float cur = guiOpacity;
        if (cur > 0.9f) guiOpacity = 0.8f;
        else if (cur > 0.7f) guiOpacity = 0.6f;
        else if (cur > 0.5f) guiOpacity = 0.4f;
        else if (cur > 0.3f) guiOpacity = 0.2f;
        else guiOpacity = 0.78f;
        save();
        return guiOpacity;
    }

    public static int applyAlpha(int argb, float factor) {
        float k = Math.max(0.0f, Math.min(1.0f, factor));
        int a = Math.round(((argb >>> 24) & 0xFF) * k);
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public void resetHudLayout() {
        if (hudPositions == null) hudPositions = new HashMap<>();
        if (hudScales == null) hudScales = new HashMap<>();
        hudPositions.clear();
        if (hudOpacities == null) hudOpacities = new HashMap<>();
        hudScales.clear();
        hudOpacities.clear();
        guiOpacity = 1.0f;
        save();
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
