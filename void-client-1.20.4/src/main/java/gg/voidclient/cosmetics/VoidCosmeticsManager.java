package gg.voidclient.cosmetics;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Generates and caches procedural Minecraft cape textures (matching every launcher preset)
 * plus custom PNG capes (config/void-cape.png) and a solid white texture for 3D cosmetics.
 */
public final class VoidCosmeticsManager {
    public static final String[] CAPE_IDS = {
        "none", "horizon", "quasar", "obsidian", "migrator", "creeper", "phoenix",
        "amethyst", "aurora", "blizzard", "eclipse", "enderman", "nether",
        "diamond", "sakura", "emerald", "galaxy", "custom"
    };
    public static final String[] HEAD_IDS = { "none", "halo", "crown", "visor" };
    public static final String[] WINGS_IDS = { "none", "bp_energy", "bp_midnight", "bp_crimson", "bp_emerald", "bp_cyber", "bp_void_arch", "bp_monster", "bp_ice_volt", "blazing_angel", "blazing_demon", "blazing_gold", "bp_dragon", "bp_galaxy", "bp_ice", "bp_sakura", "bp_gold", "void_wings", "ice_wings" };
    public static final String[] AURA_IDS = { "none", "ice_ring", "stardust" };

    private static final Map<String, Identifier> CAPE_TEX_CACHE = new HashMap<>();
    private static Identifier whiteTex = null;
    private static Identifier customCapeTex = null;
    private static long customCapeMtime = -1L;

    private VoidCosmeticsManager() {}

    public static String capeDisplayName(String id) {
        if (id == null) return "Brak";
        return switch (id) {
            case "horizon" -> "Horyzont";
            case "quasar" -> "Kwazar";
            case "obsidian" -> "Portal";
            case "migrator" -> "Złoty herb";
            case "creeper" -> "Kriper";
            case "phoenix" -> "Supernowa";
            case "amethyst" -> "Ametyst";
            case "aurora" -> "Zorza";
            case "blizzard" -> "Burza";
            case "eclipse" -> "Zaćmienie";
            case "enderman" -> "Enderman";
            case "nether" -> "Nether";
            case "diamond" -> "Diament";
            case "sakura" -> "Sakura";
            case "emerald" -> "Szmaragd";
            case "galaxy" -> "Galaktyka";
            case "custom" -> "Własna PNG";
            case "official" -> "Oficjalna";
            default -> "Brak";
        };
    }

    public static String headDisplayName(String id) {
        if (id == null) return "Brak";
        return switch (id) {
            case "halo" -> "Aureola";
            case "crown" -> "Korona";
            case "visor" -> "Wizjer";
            default -> "Brak";
        };
    }

    public static String wingsDisplayName(String id) {
        if (id == null) return "Brak";
        return switch (id) {
            case "bp_energy" -> "Red Bull";
            case "bp_midnight" -> "Midnight Arch";
            case "bp_crimson" -> "Crimson Arch";
            case "bp_emerald" -> "Emerald Arch";
            case "bp_cyber" -> "Cyber Arch";
            case "bp_void_arch" -> "Void Seraph";
            case "bp_monster" -> "Toxic Energy";
            case "bp_ice_volt" -> "Ice Volt";
            case "blazing_angel" -> "Blazing Angel";
            case "blazing_demon" -> "Blazing Demon";
            case "blazing_gold" -> "Blazing Phoenix";
            case "bp_dragon" -> "Ender Dragon";
            case "bp_galaxy" -> "Galaxy";
            case "bp_ice" -> "Frost Angel";
            case "bp_sakura" -> "Sakura";
            case "bp_gold" -> "Royal Gold";
            case "void_wings" -> "Skrzydła Void";
            case "ice_wings" -> "Lodowe";
            default -> "Brak";
        };
    }

    public static String auraDisplayName(String id) {
        if (id == null) return "Brak";
        return switch (id) {
            case "ice_ring" -> "Lodowy pierścień";
            case "stardust" -> "Gwiezdny pył";
            default -> "Brak";
        };
    }

    public static Identifier getWhiteTexture() {
        if (whiteTex != null) return whiteTex;
        MinecraftClient mc = MinecraftClient.getInstance();
        NativeImage img = new NativeImage(2, 2, false);
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 2; x++) {
                img.setColor(x, y, 0xFFFFFFFF);
            }
        }
        Identifier id = new Identifier("void_client", "cosmetic_white");
        mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
        whiteTex = id;
        return id;
    }

    public static Identifier getCapeTexture(String capeId) {
        if (capeId == null || capeId.equals("none") || capeId.equals("official")) return null;
        if (capeId.equals("custom")) return getCustomCapeTexture();

        Identifier cached = CAPE_TEX_CACHE.get(capeId);
        if (cached != null) return cached;

        MinecraftClient mc = MinecraftClient.getInstance();
        NativeImage img = generateCapeImage(capeId);
        Identifier id = new Identifier("void_client", "cape_" + capeId.replaceAll("[^a-z0-9_]", ""));
        mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
        CAPE_TEX_CACHE.put(capeId, id);
        return id;
    }

    private static Identifier getCustomCapeTexture() {
        try {
            Path path = FabricLoader.getInstance().getConfigDir().resolve("void-cape.png");
            if (!Files.exists(path)) return null;
            long mtime = Files.getLastModifiedTime(path).toMillis();
            if (customCapeTex != null && mtime == customCapeMtime) return customCapeTex;
            try (InputStream in = Files.newInputStream(path)) {
                NativeImage img = NativeImage.read(in);
                Identifier id = new Identifier("void_client", "cape_custom");
                MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
                customCapeTex = id;
                customCapeMtime = mtime;
                return id;
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static int argbToAbgr(int c) {
        return (c & 0xFF00FF00) | ((c & 0x000000FF) << 16) | ((c >>> 16) & 0x000000FF);
    }

    private static int lerpArgb(int c1, int c2, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = Math.round(a1 + (a2 - a1) * k);
        int r = Math.round(r1 + (r2 - r1) * k);
        int g = Math.round(g1 + (g2 - g1) * k);
        int b = Math.round(b1 + (b2 - b1) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int[] paletteFor(String capeId) {
        // { topBg, bottomBg, accent, emblemCore }
        return switch (capeId) {
            case "quasar" -> new int[] { 0xFF04091A, 0xFF0C2356, 0xFF60A5FA, 0xFFE0F2FE };
            case "obsidian" -> new int[] { 0xFF0B061D, 0xFF180D3A, 0xFF6366F1, 0xFFE0E7FF };
            case "migrator" -> new int[] { 0xFF121216, 0xFF1F1D24, 0xFFD97706, 0xFFFEF08A };
            case "creeper" -> new int[] { 0xFF065F46, 0xFF022C22, 0xFF10B981, 0xFF022C22 };
            case "phoenix" -> new int[] { 0xFF1E0507, 0xFFEA580C, 0xFFF97316, 0xFFFEF08A };
            case "amethyst" -> new int[] { 0xFF14082B, 0xFF3B0764, 0xFFA855F7, 0xFFF3E8FF };
            case "aurora" -> new int[] { 0xFF020617, 0xFF082F49, 0xFF2DD4BF, 0xFFBAE6FD };
            case "blizzard" -> new int[] { 0xFF04182B, 0xFF0369A1, 0xFF38BDF8, 0xFFF0F9FF };
            case "eclipse" -> new int[] { 0xFF050507, 0xFF121016, 0xFFEAB308, 0xFFFEF9C3 };
            case "enderman" -> new int[] { 0xFF090412, 0xFF170A2B, 0xFF9333EA, 0xFFF5D0FE };
            case "nether" -> new int[] { 0xFF1C1917, 0xFF431407, 0xFFEA580C, 0xFFFDE047 };
            case "diamond" -> new int[] { 0xFF083344, 0xFF0E7490, 0xFF22D3EE, 0xFFECFEFF };
            case "sakura" -> new int[] { 0xFF1E1B4B, 0xFF831843, 0xFFF472B6, 0xFFFCE7F3 };
            case "emerald" -> new int[] { 0xFF022C22, 0xFF047857, 0xFF10B981, 0xFFD1FAE5 };
            case "galaxy" -> new int[] { 0xFF020617, 0xFF0F172A, 0xFF2DD4BF, 0xFFC4B5FD };
            default -> new int[] { 0xFF02040A, 0xFF0B2548, 0xFF38BDF8, 0xFFE0F2FE }; // horizon
        };
    }

    private static NativeImage generateCapeImage(String capeId) {
        NativeImage img = new NativeImage(64, 32, false);
        int[] pal = paletteFor(capeId);
        int topBg = pal[0], botBg = pal[1], accent = pal[2], core = pal[3];

        // Fill edge regions
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                img.setColor(x, y, argbToAbgr(accent));
            }
        }
        // Paint front face (1,1)-(10,16) and back face (12,1)-(21,16)
        paintFace(img, 1, 1, capeId, topBg, botBg, accent, core);
        paintFace(img, 12, 1, capeId, topBg, botBg, accent, core);
        return img;
    }

    private static void paintFace(NativeImage img, int ox, int oy, String capeId, int topBg, int botBg, int accent, int core) {
        for (int py = 0; py < 16; py++) {
            float t = py / 15f;
            int bg = lerpArgb(topBg, botBg, t);
            for (int px = 0; px < 10; px++) {
                int c = bg;
                boolean border = px == 0 || px == 9 || py == 0 || py == 15;
                if (border) {
                    c = lerpArgb(accent, core, (px + py) % 3 == 0 ? 0.45f : 0.0f);
                } else {
                    float dx = px - 4.5f;
                    float dy = py - 7.5f;
                    float dist = (float) Math.sqrt(dx * dx + dy * dy);
                    if (capeId.equals("creeper")) {
                        boolean eye = (py >= 4 && py <= 5) && ((px >= 2 && px <= 3) || (px >= 6 && px <= 7));
                        boolean nose = py >= 6 && py <= 8 && px >= 4 && px <= 5;
                        boolean mouth = (py >= 7 && py <= 10) && (px == 3 || px == 6);
                        if (eye || nose || mouth) c = 0xFF022C22;
                    } else if (capeId.equals("enderman")) {
                        if (py == 7 && (px == 2 || px == 3 || px == 6 || px == 7)) c = (px == 3 || px == 6) ? 0xFFFDF4FF : accent;
                    } else if (capeId.equals("horizon") || capeId.equals("eclipse")) {
                        if (dist < 1.9f) c = 0xFF010205;
                        else if (dist < 3.1f) c = core;
                        else if (Math.abs(dy + dx * 0.25f) < 0.7f && Math.abs(dx) < 3.9f) c = accent;
                    } else if (capeId.equals("quasar")) {
                        if (px == 4 || px == 5) c = lerpArgb(accent, core, Math.max(0f, 1f - Math.abs(dy) / 5f));
                        if (py == 7 || py == 8) c = lerpArgb(c, core, Math.max(0f, 1f - Math.abs(dx) / 4f));
                    } else if (capeId.equals("diamond") || capeId.equals("emerald")) {
                        if (Math.abs(dx) + Math.abs(dy) * 0.7f < 3.2f) c = lerpArgb(accent, core, Math.max(0f, 1f - dist / 4f));
                    } else if (capeId.equals("blizzard")) {
                        if (Math.abs(px - (7 - py * 0.35f)) < 1.0f && py >= 2 && py <= 13) c = core;
                    } else if (capeId.equals("phoenix") || capeId.equals("nether")) {
                        if (dist < 3.4f && py >= 4) c = lerpArgb(accent, core, Math.max(0f, 1f - dist / 3.8f));
                    } else {
                        // Crisp glowing emblem core + twinkling star pixels
                        if (dist < 2.2f) c = lerpArgb(accent, core, Math.max(0f, 1f - dist / 2.6f));
                        else if (dist < 3.6f) c = lerpArgb(bg, accent, 0.55f);
                        if (((px * 7 + py * 13) % 19) == 0) c = lerpArgb(c, core, 0.7f);
                    }
                }
                img.setColor(ox + px, oy + py, argbToAbgr(c));
            }
        }
    }

    private static final Map<String, Identifier> WING_TEX_CACHE = new HashMap<>();

    public static boolean isArchWing(String id) {
        if (id == null) return false;
        return id.equals("bp_midnight") || id.equals("bp_crimson") || id.equals("bp_emerald")
            || id.equals("bp_cyber") || id.equals("bp_void_arch");
    }

    public static boolean isEnergyWing(String id) {
        if (id == null) return false;
        return id.equals("bp_energy") || id.equals("bp_monster") || id.equals("bp_ice_volt");
    }

    public static boolean isBlazingWing(String id) {
        if (id == null) return false;
        return isArchWing(id) || isEnergyWing(id)
            || id.equals("blazing_angel") || id.equals("blazing_demon") || id.equals("blazing_gold")
            || id.equals("bp_dragon") || id.equals("bp_galaxy") || id.equals("bp_ice")
            || id.equals("bp_sakura") || id.equals("bp_gold");
    }

    public static Identifier getWingTexture(String wingId) {
        return getWingTexture(wingId, false);
    }

    public static Identifier getWingTexture(String wingId, boolean flipText) {
        if (wingId == null || wingId.equals("none")) return null;
        String cacheKey = (flipText && wingId.equals("bp_energy")) ? wingId + "_flip" : wingId;
        Identifier cached = WING_TEX_CACHE.get(cacheKey);
        if (cached != null) return cached;
        MinecraftClient mc = MinecraftClient.getInstance();
        NativeImage img = generateWingImage(wingId, flipText);
        String safe = cacheKey.replaceAll("[^a-z0-9_]", "");
        Identifier id = new Identifier("void_client", "wing_" + safe);
        mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
        WING_TEX_CACHE.put(cacheKey, id);
        return id;
    }

    private static int withAlpha(int rgb, int a) {
        int ca = Math.max(0, Math.min(255, a));
        return (ca << 24) | (rgb & 0x00FFFFFF);
    }

    private static int lerpRgb(int c1, int c2, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int r = Math.round(r1 + (r2 - r1) * k);
        int g = Math.round(g1 + (g2 - g1) * k);
        int b = Math.round(b1 + (b2 - b1) * k);
        return (r << 16) | (g << 8) | b;
    }

    private static double wingTopEdge(double x, boolean dragon) {
        double u = x / 63.0;
        if (dragon) {
            if (u < 0.40) {
                double k = u / 0.40;
                return 30.0 - Math.sin(k * Math.PI * 0.5) * 24.0;
            }
            double k = (u - 0.40) / 0.60;
            return 6.0 + k * k * 14.0;
        }
        if (u < 0.46) {
            double k = u / 0.46;
            return 29.0 - Math.sin(k * Math.PI * 0.5) * 25.0;
        }
        double k = (u - 0.46) / 0.54;
        return 4.0 + Math.pow(k, 1.35) * 18.0;
    }

    private static double wingBotEdge(double x, boolean dragon) {
        double u = x / 63.0;
        if (dragon) {
            if (u < 0.34) {
                double k = u / 0.34;
                return 46.0 + Math.sin(k * Math.PI) * 10.0 - k * 2.0;
            } else if (u < 0.67) {
                double k = (u - 0.34) / 0.33;
                return 52.0 - Math.sin(k * Math.PI) * 14.0 + (1.0 - k) * 4.0;
            } else {
                double k = (u - 0.67) / 0.33;
                return 44.0 - Math.sin(k * Math.PI) * 13.0 - k * 19.0;
            }
        }
        double env = Math.sin(Math.min(1.0, u * 0.96) * Math.PI * 0.88 + 0.16);
        double base = 24.0 + env * 34.0;
        if (u > 0.72) {
            base -= Math.pow((u - 0.72) / 0.28, 1.2) * 26.0;
        }
        double toothWave = Math.sin(u * Math.PI * 13.0);
        double notch = toothWave < -0.55 ? (toothWave + 0.55) * 10.5 : toothWave * 3.0;
        return Math.min(62.0, Math.max(wingTopEdge(x, false) + 4.0, base + notch));
    }

    private static double[] evalArchPlume(int pIdx, double s) {
        if (pIdx == 0) {
            double x = 1.0 + 60.0 * s;
            double y = 33.0 + 11.0 * Math.sin(s * Math.PI * 0.92) - 31.0 * Math.pow(s, 1.65);
            double hw = 4.6 * (1.0 - s * 0.78);
            return new double[] { x, y, Math.max(0.85, hw) };
        }
        if (pIdx == 1) {
            double x = 2.0 + 57.0 * s;
            double y = 37.0 + 12.0 * Math.sin(s * Math.PI * 0.92) - 21.0 * Math.pow(s, 1.60);
            double hw = 4.3 * (1.0 - s * 0.80);
            return new double[] { x, y, Math.max(0.85, hw) };
        }
        if (pIdx == 2) {
            double x = 3.0 + 50.0 * s;
            double y = 42.0 + 12.0 * Math.sin(s * Math.PI * 0.90) - 11.0 * Math.pow(s, 1.50);
            double hw = 4.0 * (1.0 - s * 0.80);
            return new double[] { x, y, Math.max(0.85, hw) };
        }
        double x = 4.0 + 38.0 * s;
        double y = 47.0 + 10.0 * Math.sin(s * Math.PI * 0.88) - 2.0 * Math.pow(s, 1.40);
        double hw = 3.9 * (1.0 - s * 0.78);
        return new double[] { x, y, Math.max(0.85, hw) };
    }

    private static NativeImage generateWingImage(String wingId, boolean flipText) {
        NativeImage img = new NativeImage(64, 64, false);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                img.setColor(x, y, 0x00000000);
            }
        }

        boolean isArch = isArchWing(wingId);
        boolean isEnergy = isEnergyWing(wingId);
        boolean dragon = wingId.equals("blazing_demon") || wingId.equals("bp_dragon");
        boolean hasHorn = dragon;
        boolean hasStars = wingId.equals("bp_dragon") || wingId.equals("bp_galaxy")
            || wingId.equals("bp_ice") || wingId.equals("bp_sakura") || wingId.equals("bp_void_arch");

        int spine, spineDark, main, sec, tip, glow, baseAlpha;
        switch (wingId) {
            case "bp_energy" -> {
                spine = 0x1E3A8A; spineDark = 0x090D1A; main = 0xF1F5F9; sec = 0xDC2626;
                tip = 0xFACC15; glow = 0xEF4444; baseAlpha = 255;
            }
            case "bp_midnight" -> {
                spine = 0x1D4ED8; spineDark = 0x020617; main = 0x0F2557; sec = 0x071230;
                tip = 0x3B82F6; glow = 0x2563EB; baseAlpha = 255;
            }
            case "bp_crimson" -> {
                spine = 0xEF4444; spineDark = 0x0D0306; main = 0x7F1D1D; sec = 0x3B070E;
                tip = 0xFB923C; glow = 0xEF4444; baseAlpha = 255;
            }
            case "bp_emerald" -> {
                spine = 0x10B981; spineDark = 0x020C08; main = 0x047857; sec = 0x022C22;
                tip = 0x6EE7B7; glow = 0x34D399; baseAlpha = 255;
            }
            case "bp_cyber" -> {
                spine = 0x22D3EE; spineDark = 0x09090B; main = 0x312E81; sec = 0xBE185D;
                tip = 0xF472B6; glow = 0x22D3EE; baseAlpha = 255;
            }
            case "bp_void_arch" -> {
                spine = 0xA855F7; spineDark = 0x070314; main = 0x4C1D95; sec = 0x1E1B4B;
                tip = 0xF5D0FE; glow = 0xC084FC; baseAlpha = 255;
            }
            case "bp_monster" -> {
                spine = 0x111827; spineDark = 0x030504; main = 0x0A0F0C; sec = 0x22C55E;
                tip = 0xBEF264; glow = 0x4ADE80; baseAlpha = 255;
            }
            case "bp_ice_volt" -> {
                spine = 0x0F172A; spineDark = 0x020617; main = 0xF8FAFC; sec = 0x0284C7;
                tip = 0x7DD3FC; glow = 0x38BDF8; baseAlpha = 255;
            }
            case "blazing_demon" -> {
                spine = 0x18090E; spineDark = 0x050204; main = 0xB91C1C; sec = 0x7F1D1D;
                tip = 0xFB923C; glow = 0xEF4444; baseAlpha = 228;
            }
            case "blazing_gold" -> {
                spine = 0xFEF08A; spineDark = 0xC2410C; main = 0xF97316; sec = 0xDC2626;
                tip = 0xFEF08A; glow = 0xFB923C; baseAlpha = 248;
            }
            case "bp_dragon" -> {
                spine = 0x11071F; spineDark = 0x040108; main = 0x6D28D9; sec = 0x3B0764;
                tip = 0xE879F9; glow = 0xC084FC; baseAlpha = 228;
            }
            case "bp_galaxy" -> {
                spine = 0x1E1B4B; spineDark = 0x09071A; main = 0x4C1D95; sec = 0x0F172A;
                tip = 0x67E8F9; glow = 0xA78BFA; baseAlpha = 245;
            }
            case "bp_ice" -> {
                spine = 0xE0F2FE; spineDark = 0x0284C7; main = 0x38BDF8; sec = 0x0369A1;
                tip = 0xF0F9FF; glow = 0x7DD3FC; baseAlpha = 220;
            }
            case "bp_sakura" -> {
                spine = 0xFCE7F3; spineDark = 0x9D174D; main = 0xF472B6; sec = 0xBE185D;
                tip = 0xFFF1F2; glow = 0xF9A8D4; baseAlpha = 246;
            }
            case "bp_gold" -> {
                spine = 0x1C1917; spineDark = 0x0C0A09; main = 0xEAB308; sec = 0xA16207;
                tip = 0xFEF9C3; glow = 0xFDE047; baseAlpha = 250;
            }
            default -> {
                spine = 0xFFFFFF; spineDark = 0xCBD5E1; main = 0xF8FAFC; sec = 0xDBEAFE;
                tip = 0xFFFFFF; glow = 0xBAE6FD; baseAlpha = 252;
            }
        }

        // --- High-arch soaring multi-plume layered wings (Midnight Arch & custom variants) ---
        if (isArch) {
            int[] mask = new int[64 * 64];
            double[] sMap = new double[64 * 64];
            double[] dMap = new double[64 * 64];

            for (int y = 28; y <= 52; y++) {
                for (int x = 0; x <= 14; x++) {
                    double dx = (x - 2.0) / 11.5;
                    double dy = (y - 40.5) / 10.5;
                    if (dx * dx + dy * dy <= 1.0) {
                        int idx = y * 64 + x;
                        mask[idx] = 1;
                        sMap[idx] = x / 64.0;
                        dMap[idx] = dy;
                    }
                }
            }

            for (int p = 0; p < 4; p++) {
                for (int step = 0; step < 260; step++) {
                    double s = step / 259.0;
                    double[] pv = evalArchPlume(p, s);
                    double cx = pv[0], cy = pv[1], hw = pv[2];
                    double barb = 0.0;
                    if (s > 0.22 && s < 0.92) {
                        double bw = Math.sin(s * Math.PI * (12.0 - p * 2.0));
                        if (bw < -0.45) barb = -1.0;
                    }
                    int yMin = Math.max(0, (int) Math.floor(cy - hw - 1.0));
                    int yMax = Math.min(63, (int) Math.ceil(cy + hw + 2.0));
                    int xMin = Math.max(0, (int) Math.floor(cx - 1.0));
                    int xMax = Math.min(63, (int) Math.ceil(cx + 2.0));
                    for (int y = yMin; y <= yMax; y++) {
                        double dy = y - cy;
                        if (dy >= -hw && dy <= hw + barb) {
                            for (int x = xMin; x <= xMax; x++) {
                                int idx = y * 64 + x;
                                mask[idx] = p + 1;
                                sMap[idx] = s;
                                dMap[idx] = dy / Math.max(1.0, hw);
                            }
                        }
                    }
                }
            }

            int[][] dirs = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    int idx = y * 64 + x;
                    int pId = mask[idx];
                    if (pId == 0) continue;

                    boolean isOuterEdge = false;
                    boolean isPlumeSeam = false;
                    for (int[] d : dirs) {
                        int nx = x + d[0], ny = y + d[1];
                        if (nx < 0 || nx >= 64 || ny < 0 || ny >= 64 || mask[ny * 64 + nx] == 0) {
                            isOuterEdge = true;
                            break;
                        }
                        if (mask[ny * 64 + nx] != pId) isPlumeSeam = true;
                    }

                    int rgb;
                    if (isOuterEdge) {
                        rgb = spineDark;
                    } else {
                        double s = sMap[idx];
                        double dn = dMap[idx];
                        boolean isCyberSplit = wingId.equals("bp_cyber") && pId >= 3;
                        int activeSpine = isCyberSplit ? tip : spine;
                        int activeMain = isCyberSplit ? sec : main;

                        if (isPlumeSeam) {
                            rgb = lerpRgb(spineDark, activeMain, 0.25f);
                        } else {
                            double scaleWave = Math.sin(s * 28.0 - Math.abs(dn) * 3.4);
                            boolean isScaleDark = scaleWave < -0.58;
                            boolean isQuill = Math.abs(dn + 0.12) < 0.22;
                            boolean isUpperHi = dn < -0.45 && s > 0.15;

                            rgb = lerpRgb(sec, activeMain, (float) (0.35 + (1.0 - Math.abs(dn)) * 0.65));
                            if (isQuill) rgb = lerpRgb(activeSpine, tip, (float) Math.min(1.0, s * 0.85));
                            else if (isUpperHi) rgb = lerpRgb(activeMain, activeSpine, 0.55f);
                            else if (isScaleDark) rgb = lerpRgb(rgb, spineDark, 0.45f);

                            if (s > 0.72) rgb = lerpRgb(rgb, isCyberSplit ? glow : tip, (float) (((s - 0.72) / 0.28) * 0.65));
                            if (hasStars) {
                                int hash = ((x * 73856093) ^ (y * 19349663));
                                if (hash < 0) hash = -hash;
                                if (hash % 47 == 0) rgb = tip;
                            }
                        }
                    }
                    int argb = withAlpha(rgb, baseAlpha);
                    img.setColor(x, y, argbToAbgr(argb));
                }
            }
            return img;
        }

        // --- Bold graphic Energy wings (Red Bull 1:1 / Toxic Energy / Ice Volt) ---
        if (isEnergy) {
            if (wingId.equals("bp_energy")) {
                String[] bg = {
                    "................................................................",
                    "................................................................",
                    "................................................................",
                    "................................................................",
                    "................................................................",
                    "................................................................",
                    "................................................................",
                    "..........................................................######",
                    "....................................................######RRRRX#",
                    "..............................................######BBBBBRRRRRX#",
                    "........................................######BBBBBBBBBBRRRRRXX#",
                    "..................................######BBBBBBBBBBBBBBBRRRRRRXX#",
                    "............................######BBBBBBBBBBBBBBBBBBBBRRRRRRRX#.",
                    "......................######BBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRRXX#.",
                    "..................####BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRRXX#..",
                    "...............###BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRXX#...",
                    "............###WWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRRXX#...",
                    "..........##WWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRXX#....",
                    "........##WWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRRXX#....",
                    "......##WWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBBBRRRRXX#.....",
                    ".....#WWWWWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBBBBRRRRXX#......",
                    "....#WWWWWWWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBBBBBBBWWWWWRX#.......",
                    "...#WWWWWWWWWWWWWWWWWWWWWWWWBBYYYYYBBBBBBBBBBBBWWWWWWWW#........",
                    "..#WWWWWWWWWWWWWWWWWWWWWWWWWYYYYYYYYYBBBBBBBBWWWWWWWWWW#........",
                    "..#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGYBBBBBWWWWWWWWWWWWW#........",
                    ".#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWWWWWWRR#.........",
                    ".#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWWWWWRRR#.........",
                    ".#WWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWWWRRRRX#.........",
                    "#WWWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWWWRRRRRXX#.........",
                    "#WWWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGGGYYWWWWWWRRRRRRXX#..........",
                    "#WWWWWWWWWWWWWWWWWWWWWWWWWWYYGGGGGGGYYWWWWWRRRRRRRXX#...........",
                    "#WWWWWWWWWWWWWWWWWWWWWWWWWWYYYYYYYYYYWWWWWRRRRRRRXX#............",
                    "#WWWWWWWWWWWWWWWWWWWWWWWWWWWWYYYYYYYWRRRRRRRRRRRXX#.............",
                    "#WWWWWWWWWWWWWWWWWWWWWWWWWWWWBYYYYYRRRRRRRRRRRXXX#..............",
                    "#WWWWWWWWWWWWWWWWWWWWWWWWWBBBBBBBBBRRRRRRRRRXXX##...............",
                    "#WWWWWWWWWWWWWWWWWWWWWWBBBBBBBBBBBRRRRRRRRXXX##.................",
                    "#WWWWWWWWWWWWWWWWWWWBBBBBBBBBBBBBRRRRRRRRXX#....................",
                    "#WWWWWWWWWWWWWWWWBBBBBBBBBBBBBBBRRRRRRRRXX#.....................",
                    "#WWWWWWWWWWWWWBBBBBBBBBBBBBBBBBRRRRRRRXX##......................",
                    "#WWWWWWWWWWBBBBBBBBBBBBBBBBBBBRRRRRRXX##........................",
                    "#WWWWWWWBBBBBBBBBBBBBBBBBBBBBRRRRRXX##..........................",
                    "#WWWWBBBBBBBBBBBBBBBBBBBBBBBRRRRXX##............................",
                    "#WBBBBBBBBBBBBBBBBBBBBBBBBBRRRXX##..............................",
                    "#BBBBBBBBBBBBBBBBBBBBBBBBBRRRX#.................................",
                    "#BBBBBBBBBBBBBBBBBBBBBBBBBRX##..................................",
                    "#BBBBBBBBBBBBBBBBBBBBBBBB###....................................",
                    "#BBBBBBBBBBBBBBBBBBBB#####......................................",
                    "#####################..........................................."
                };
                int yOff = 8;
                for (int ry = 0; ry < bg.length; ry++) {
                    String row = bg[ry];
                    for (int x = 0; x < 64; x++) {
                        char ch = row.charAt(x);
                        if (ch == '.') continue;
                        int rgb = switch (ch) {
                            case '#' -> 0x0A0C16;
                            case 'B' -> 0x1D4ED8;
                            case 'W' -> 0xF8FAFC;
                            case 'R' -> 0xE11D24;
                            case 'X' -> 0xAF121A;
                            case 'Y' -> 0xFACC15;
                            case 'G' -> 0xFEEE5F;
                            default -> 0x000000;
                        };
                        img.setColor(x, ry + yOff, argbToAbgr(withAlpha(rgb, 255)));
                    }
                }
                String[][] redFont = {
                    { "####", "#  #", "####", "# # ", "#  #", "#  #", "#  #" },
                    { "####", "#   ", "#   ", "### ", "#   ", "#   ", "####" },
                    { "### ", "#  #", "#  #", "#  #", "#  #", "#  #", "### " }
                };
                String[][] bullFont = {
                    { "### ", "#  #", "#  #", "### ", "#  #", "#  #", "### " },
                    { "#  #", "#  #", "#  #", "#  #", "#  #", "#  #", "####" },
                    { "#   ", "#   ", "#   ", "#   ", "#   ", "#   ", "####" },
                    { "#   ", "#   ", "#   ", "#   ", "#   ", "#   ", "####" }
                };
                int twR = redFont.length * 5 - 1;
                for (int ci = 0; ci < redFont.length; ci++) {
                    for (int r = 0; r < 7; r++) {
                        for (int c = 0; c < 4; c++) {
                            if (redFont[ci][r].charAt(c) != '#') continue;
                            int lx = flipText ? (twR - 1 - (ci * 5 + c)) : (ci * 5 + c);
                            int px = 31 + lx, py = 15 + r + yOff;
                            if (px >= 0 && px < 64 && py >= 0 && py < 64) {
                                img.setColor(px, py, argbToAbgr(withAlpha(0xEB1C26, 255)));
                            }
                        }
                    }
                }
                int twB = bullFont.length * 5 - 1;
                for (int ci = 0; ci < bullFont.length; ci++) {
                    for (int r = 0; r < 7; r++) {
                        for (int c = 0; c < 4; c++) {
                            if (bullFont[ci][r].charAt(c) != '#') continue;
                            int lx = flipText ? (twB - 1 - (ci * 5 + c)) : (ci * 5 + c);
                            int px = 4 + lx, py = 25 + r + yOff;
                            if (px >= 0 && px < 64 && py >= 0 && py < 64) {
                                img.setColor(px, py, argbToAbgr(withAlpha(0xEB1C26, 255)));
                            }
                        }
                    }
                }
                return img;
            }
            int[] mask = new int[64 * 64];
            double[] ytArr = new double[64];
            double[] ybArr = new double[64];
            for (int x = 0; x < 64; x++) {
                double u = x / 63.0;
                double yt;
                if (u < 0.44) {
                    double k = u / 0.44;
                    yt = 26.0 - Math.sin(k * Math.PI * 0.5) * 14.0;
                } else {
                    double k = (u - 0.44) / 0.56;
                    yt = 12.0 - k * 3.5;
                }
                double yb;
                if (u < 0.36) {
                    double k = u / 0.36;
                    yb = 46.0 + Math.sin(k * Math.PI) * 4.5;
                } else if (u < 0.72) {
                    double k = (u - 0.36) / 0.36;
                    yb = 49.0 - k * 14.0 + Math.sin(k * Math.PI * 3.0) * 1.9;
                } else {
                    double k = (u - 0.72) / 0.28;
                    yb = 35.0 - k * 19.0 + Math.sin(k * Math.PI * 2.0) * 1.6;
                }
                if (x >= 62) {
                    yt += 1.5;
                    yb -= 1.5;
                }
                ytArr[x] = yt;
                ybArr[x] = yb;
                for (int y = (int) Math.round(yt); y <= (int) Math.round(yb); y++) {
                    if (y >= 0 && y < 64) mask[y * 64 + x] = 1;
                }
            }

            boolean isMonster = wingId.equals("bp_monster");
            boolean isIceVolt = wingId.equals("bp_ice_volt");
            int[][] dirs = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    if (mask[y * 64 + x] == 0) continue;
                    boolean isEdge = false;
                    for (int[] d : dirs) {
                        int nx = x + d[0], ny = y + d[1];
                        if (nx < 0 || nx >= 64 || ny < 0 || ny >= 64 || mask[ny * 64 + nx] == 0) {
                            isEdge = true;
                            break;
                        }
                    }
                    double yt = ytArr[x], yb = ybArr[x];
                    int rgb;
                    if (isEdge || y - yt < 1.8 || yb - y < 1.8 || x <= 1) {
                        rgb = spineDark;
                    } else {
                        double u = x / 63.0;
                        double v = (y - yt) / Math.max(1.0, yb - yt);
                        if (isMonster) {
                            rgb = lerpRgb(main, spine, (float) (v * 0.4));
                            double s1 = Math.abs((x - 16.0) * 0.9 - (y - 26.0) * 0.55);
                            double s2 = Math.abs((x - 28.0) * 0.9 - (y - 22.0) * 0.55);
                            double s3 = Math.abs((x - 40.0) * 0.9 - (y - 19.0) * 0.55);
                            boolean inSlash = (x > 10 && x < 24 && s1 < 2.2)
                                || (x > 20 && x < 38 && s2 < 2.5)
                                || (x > 33 && x < 50 && s3 < 2.1);
                            if (inSlash) rgb = lerpRgb(sec, tip, (float) (0.45 + 0.5 * (1.0 - v)));
                            else if (u > 0.78 || v > 0.80) rgb = lerpRgb(sec, glow, 0.5f);
                            else if (v < 0.20) rgb = lerpRgb(main, sec, 0.55f);
                            if (u > 0.56 && v > 0.62 && Math.sin(u * Math.PI * 12.0) < -0.55) rgb = spineDark;
                        } else {
                            double sunCx = 18.0, sunCy = 30.0;
                            double sunDist = Math.hypot(x - sunCx, y - sunCy);
                            double sunR = 9.5;
                            boolean isBottomAccent = v > 0.85 || (u > 0.85 && v > 0.34);
                            boolean isUpperBand = v < 0.25 - (u - 0.3) * 0.08;
                            boolean isShoulderSlash = x >= 4 && x <= 12 && Math.abs((y - 26.0) - (x - 4.0) * 1.15) < 1.8 && v > 0.56;
                            if (sunDist < sunR) {
                                rgb = sunDist < sunR - 2.6
                                    ? (isIceVolt ? 0xE0F2FE : 0xFEF08A)
                                    : lerpRgb(tip, isIceVolt ? glow : 0xF59E0B, 0.45f);
                            } else if (isBottomAccent || isShoulderSlash) {
                                rgb = (yb - y < 4.2 || x >= 58) ? lerpRgb(sec, spineDark, 0.22f) : sec;
                                if (u > 0.54 && Math.sin(u * Math.PI * 13.0) < -0.72) rgb = spineDark;
                            } else if (isUpperBand) {
                                rgb = lerpRgb(spine, isIceVolt ? 0x1E293B : 0x1D4ED8, (float) Math.min(1.0, v * 1.6));
                                if (y - yt < 4.0) rgb = lerpRgb(rgb, isIceVolt ? glow : 0x60A5FA, 0.42f);
                            } else {
                                rgb = lerpRgb(0xFFFFFF, 0xE2E8F0, (float) Math.max(0.0, (v - 0.42) * 0.75));
                            }
                        }
                    }
                    int argb = withAlpha(rgb, 255);
                    img.setColor(x, y, argbToAbgr(argb));
                }
            }
            if (!isMonster) {
                String[] bullRows = {
                    "#    #                  ##",
                    "##  #                   # ",
                    " ###     #######       #  ",
                    " ####  ###########    ##  ",
                    "###################   #   ",
                    " #####################    ",
                    "  ####################    ",
                    "   ###################    ",
                    "   ####   ####  ######    ",
                    "  ###      ##   ### ###   ",
                    "  ##            ##   ###  ",
                    "   ##          ##     ##  ",
                    "    ##         ##     ##  "
                };
                int bx0 = 20, by0 = 21;
                int bullMain = isIceVolt ? 0x0284C7 : 0xDC2626;
                int bullHi = isIceVolt ? 0x7DD3FC : 0xEF4444;
                int bullDark = isIceVolt ? 0x0C4A6E : 0x7F1D1D;
                int outlineCol = isIceVolt ? 0x020617 : 0x190A12;
                for (int r = 0; r < bullRows.length; r++) {
                    for (int c = 0; c < bullRows[r].length(); c++) {
                        if (bullRows[r].charAt(c) != '#') continue;
                        int px = bx0 + c, py = by0 + r;
                        for (int[] d : dirs) {
                            int nx = px + d[0], ny = py + d[1];
                            if (nx < 0 || nx >= 64 || ny < 0 || ny >= 64 || mask[ny * 64 + nx] == 0) continue;
                            int nr = r + d[1], nc = c + d[0];
                            boolean inBull = nr >= 0 && nr < bullRows.length && nc >= 0 && nc < bullRows[nr].length() && bullRows[nr].charAt(nc) == '#';
                            if (!inBull && Math.hypot(nx - 18.0, ny - 30.0) >= 9.5) {
                                img.setColor(nx, ny, argbToAbgr(withAlpha(outlineCol, 210)));
                            }
                        }
                    }
                }
                for (int r = 0; r < bullRows.length; r++) {
                    for (int c = 0; c < bullRows[r].length(); c++) {
                        if (bullRows[r].charAt(c) != '#') continue;
                        int px = bx0 + c, py = by0 + r;
                        if (px < 0 || px >= 64 || py < 0 || py >= 64 || mask[py * 64 + px] == 0) continue;
                        int col = r <= 3 ? bullHi : (r >= 8 ? bullDark : bullMain);
                        img.setColor(px, py, argbToAbgr(withAlpha(col, 255)));
                    }
                }
            }
            return img;
        }

        // --- Classic BlazingPack Feathered & Dragon-Bat wings ---
        for (int x = 0; x < 64; x++) {
            double u = x / 63.0;
            double yt = wingTopEdge(x, dragon);
            double yb = wingBotEdge(x, dragon);
            if (yb <= yt) continue;
            double span = Math.max(1.0, yb - yt);

            for (int y = (int) Math.floor(yt); y <= (int) Math.ceil(yb); y++) {
                if (y < 0 || y >= 64) continue;
                double v = Math.max(0.0, Math.min(1.0, (y - yt) / span));
                int rgb;
                int a = baseAlpha;

                if (dragon) {
                    double boneThick = u < 0.42 ? 4.2 : 3.4 - (u - 0.42) * 2.2;
                    boolean isTopBone = (y - yt) < boneThick;
                    double dF1 = Math.abs((x - 25.0) * 0.92 - (y - 6.0) * 0.18);
                    double dF2 = Math.abs((x - 25.0) * 0.70 - (y - 6.0) * 0.72);
                    double dF3 = Math.abs((x - 25.0) * 0.25 - (y - 6.0) * 0.96);
                    boolean isFinger = (x >= 23 && y >= 6 && (dF1 < 1.35 || dF2 < 1.25 || (x < 42 && dF3 < 1.2)));
                    boolean isBotRim = (yb - y) < 1.65;
                    boolean isInner = (x <= 1 && y >= yt && y <= yb);
                    if (isTopBone || isFinger || isInner) {
                        int ridge = (y - yt < 1.5 || isFinger) ? spine : spineDark;
                        rgb = (y - yt < 1.1) ? lerpRgb(spine, glow, 0.35f) : ridge;
                        a = 255;
                    } else if (isBotRim) {
                        rgb = lerpRgb(tip, glow, 0.55f);
                        a = 248;
                    } else {
                        double vein = Math.sin(u * 38.0 + v * 12.0) * 0.5 + 0.5;
                        rgb = lerpRgb(sec, main, (float) (Math.pow(v, 0.75) * 0.85 + 0.15));
                        if (v > 0.72) rgb = lerpRgb(rgb, tip, (float) (((v - 0.72) / 0.28) * 0.75));
                        if (vein > 0.90) rgb = lerpRgb(rgb, glow, 0.28f);
                        if (y - yt < boneThick + 2.5) rgb = lerpRgb(rgb, spineDark, 0.45f);
                    }
                } else {
                    double boneThick = 4.2 - u * 1.8;
                    boolean isTopEdge = (y - yt) < boneThick;
                    double fIdx = u * 7.2 + v * 1.35;
                    double frac = fIdx - Math.floor(fIdx);
                    boolean isSeam = frac < 0.08 || frac > 0.93;
                    boolean tierMid = Math.abs(v - 0.34) < 0.06 || Math.abs(v - 0.62) < 0.05;
                    boolean isBotTip = (yb - y) < 2.8;
                    boolean isOuterHi = (x >= 61) || (y - yt < 1.3);
                    if (isOuterHi) {
                        rgb = lerpRgb(tip, glow, 0.5f);
                        a = Math.min(255, baseAlpha + 12);
                    } else if (isTopEdge) {
                        rgb = lerpRgb(spine, spineDark, (float) ((y - yt) / Math.max(1.0, boneThick)));
                        a = 255;
                    } else if (isBotTip) {
                        rgb = lerpRgb(tip, glow, 0.35f);
                        a = Math.min(255, baseAlpha + 8);
                    } else {
                        rgb = v < 0.36 ? lerpRgb(spine, main, (float) (v / 0.36)) : lerpRgb(main, sec, (float) ((v - 0.36) / 0.64));
                        if (v > 0.68) rgb = lerpRgb(rgb, tip, (float) (((v - 0.68) / 0.32) * 0.55));
                        if (isSeam) rgb = lerpRgb(rgb, spineDark, 0.46f);
                        else if (tierMid) rgb = lerpRgb(rgb, glow, 0.25f);
                        if (Math.abs(frac - 0.5) < 0.09 && v > 0.14 && v < 0.90) {
                            rgb = lerpRgb(rgb, tip, 0.38f);
                        }
                    }
                }

                if (hasStars) {
                    int hash = ((x * 73856093) ^ (y * 19349663));
                    if (hash < 0) hash = -hash;
                    if (hash % 53 == 0 && v > 0.15 && v < 0.88) {
                        rgb = tip; a = 255;
                    } else if (hash % 97 == 0 && v > 0.2 && v < 0.82) {
                        rgb = glow; a = 240;
                    }
                }

                int argb = withAlpha(rgb, a);
                img.setColor(x, y, argbToAbgr(argb));
            }
        }

        if (hasHorn) {
            int hx = 25;
            int hy = (int) Math.round(wingTopEdge(hx, true));
            for (int i = 0; i < 6; i++) {
                int px1 = hx - (int) (i * 0.35);
                int py = hy - i;
                if (px1 >= 0 && px1 < 64 && py >= 0 && py < 64) {
                    int argb = withAlpha(i >= 4 ? tip : spine, 255);
                    img.setColor(px1, py, argbToAbgr(argb));
                }
                int px2 = px1 + 1;
                if (px2 >= 0 && px2 < 64 && py >= 0 && py < 64) {
                    int argb = withAlpha(i >= 3 ? tip : spineDark, 255);
                    img.setColor(px2, py, argbToAbgr(argb));
                }
            }
        }

        return img;
    }

    public static Identifier getRedBullEmblemTexture() {
        Identifier cached = WING_TEX_CACHE.get("rb_emblem");
        if (cached != null) return cached;
        MinecraftClient mc = MinecraftClient.getInstance();
        NativeImage img = generateRedBullEmblemImage();
        Identifier id = new Identifier("void_client", "rb_emblem");
        mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
        WING_TEX_CACHE.put("rb_emblem", id);
        return id;
    }

    private static NativeImage generateRedBullEmblemImage() {
        int W = 48, H = 20;
        NativeImage img = new NativeImage(W, H, false);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                img.setColor(x, y, 0x00000000);
            }
        }
        String[] halfBull = {
            "                     ",
            "                     ",
            "                     ",
            "                     ",
            "            #       #",
            "      ###  ##      # ",
            "   ##### ####     ## ",
            "  ###########     #  ",
            "  ############## ##  ",
            "  ################   ",
            "   ###############   ",
            "    ##############   ",
            "   #### ### #####    ",
            "  ###        # ###   ",
            "  ##          #  ##  ",
            "              #   ## ",
            "                     ",
            "                     ",
            "                     ",
            "                     "
        };
        int[] mask = new int[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (Math.hypot(x - 23.5, y - 9.5) <= 6.8) mask[y * W + x] = 1;
            }
        }
        for (int y = 0; y < H; y++) {
            String row = halfBull[y];
            for (int c = 0; c < row.length(); c++) {
                if (row.charAt(c) != '#') continue;
                int rx = 24 + c, lx = 23 - c;
                if (rx >= 0 && rx < W) mask[y * W + rx] = 2;
                if (lx >= 0 && lx < W) mask[y * W + lx] = 2;
            }
        }
        int[][] dirs = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int m = mask[y * W + x];
                if (m == 0) {
                    boolean touches = false;
                    for (int[] d : dirs) {
                        int nx = x + d[0], ny = y + d[1];
                        if (nx >= 0 && nx < W && ny >= 0 && ny < H && mask[ny * W + nx] != 0) {
                            touches = true;
                            break;
                        }
                    }
                    if (touches) {
                        int col = 0x0C0A18, a = 210;
                        img.setColor(x, y, argbToAbgr(withAlpha(col, a)));
                    }
                } else if (m == 1) {
                    double dist = Math.hypot(x - 23.5, y - 9.5);
                    int col = dist < 4.5 ? 0xFEEB5A : 0xFACC15, a = 255;
                    img.setColor(x, y, argbToAbgr(withAlpha(col, a)));
                } else if (m == 2) {
                    int col = y <= 6 ? 0xEF343E : (y >= 13 ? 0xA81220 : 0xDC1C26), a = 255;
                    img.setColor(x, y, argbToAbgr(withAlpha(col, a)));
                }
            }
        }
        return img;
    }
}
