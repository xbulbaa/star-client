package gg.voidclient.config;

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
