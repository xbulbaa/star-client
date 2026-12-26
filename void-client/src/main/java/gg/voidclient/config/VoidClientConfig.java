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

    public boolean showFps = true;
    public boolean showCoords = true;
    public boolean showKeystrokes = true;
    public boolean showPing = true;
    public boolean showClock = true;
    public boolean showArmor = true;
    public boolean showCps = true;
    public boolean showSprint = true;
    public boolean showZoom = true;
    public boolean showPotions = true;
    public boolean showBiome = true;
    public boolean showCrosshair = true;
    public boolean replaceTitleScreen = true;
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
}
