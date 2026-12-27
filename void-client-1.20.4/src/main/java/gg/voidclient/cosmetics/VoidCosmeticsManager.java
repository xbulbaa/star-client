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
    public static final String[] WINGS_IDS = { "none", "void_wings", "ice_wings" };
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
}
