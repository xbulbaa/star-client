package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Clean modern Ametyst backdrop (no harsh black-hole circle):
 * Deep obsidian-plum twilight sky, silky animated Aurora Borealis ribbons
 * honoring the player's editable auroraStyle / auroraIntensity / auroraSpeed,
 * ambient amethyst haze clouds, and parallax twinkling crystal stars.
 */
public final class VoidCosmicRenderer {
    private static final int STAR_COUNT = 220;
    private static final float[] STAR_X = new float[STAR_COUNT];
    private static final float[] STAR_Y = new float[STAR_COUNT];
    private static final float[] STAR_DEPTH = new float[STAR_COUNT];
    private static final float[] STAR_PHASE = new float[STAR_COUNT];
    private static final int[] STAR_SIZE = new int[STAR_COUNT];
    private static final boolean[] STAR_MINT = new boolean[STAR_COUNT];
    private static final boolean[] STAR_SPARKLE = new boolean[STAR_COUNT];

    static {
        Random rng = new Random(20270101L);
        for (int i = 0; i < STAR_COUNT; i++) {
            STAR_X[i] = rng.nextFloat();
            STAR_Y[i] = rng.nextFloat();
            STAR_DEPTH[i] = 0.25f + rng.nextFloat() * 0.75f;
            STAR_PHASE[i] = rng.nextFloat() * (float) (Math.PI * 2);
            float roll = rng.nextFloat();
            STAR_SIZE[i] = roll > 0.88f ? 2 : 1;
            STAR_MINT[i] = roll > 0.72f;
            STAR_SPARKLE[i] = roll > 0.94f;
        }
    }

    private VoidCosmicRenderer() {}

    private static int[] auroraColors(String style) {
        if (style == null) style = "violet_mint";
        return switch (style) {
            case "emerald" -> new int[] { 0x34D399, 0x6EE7B7, 0x38BDF8 };
            case "cosmic" -> new int[] { 0x6366F1, 0xC4B5FD, 0xF472B6 };
            case "rose" -> new int[] { 0xF472B6, 0xC4B5FD, 0xFB7185 };
            case "gold" -> new int[] { 0xFBBF24, 0xFDE047, 0xC4B5FD };
            default -> new int[] { 0x6EE7B7, 0xA78BFA, 0xD8B4FE };
        };
    }

    public static void renderSpace(DrawContext ctx, int width, int height, int mouseX, int mouseY) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        float px = ((mouseX / (float) Math.max(1, width)) - 0.5f) * 14f;
        float py = ((mouseY / (float) Math.max(1, height)) - 0.5f) * 10f;

        // Deep smooth obsidian-amethyst sky gradient
        ctx.fillGradient(0, 0, width, height, 0xFF06040B, 0xFF150D26);

        // Soft ambient horizon glow behind bottom silhouette
        ctx.fillGradient(0, height / 2, width, height, 0x00000000, 0x362C1B4E);

        // Smooth layered twilight nebula clouds (soft, non-neon)
        drawGlowDisc(ctx, (int) (width * 0.18f - px * 0.14f), (int) (height * 0.72f), Math.max(110, width / 3), 0x1E6D28D9);
        drawGlowDisc(ctx, (int) (width * 0.82f - px * 0.16f), (int) (height * 0.30f), Math.max(115, width / 3), 0x208B5CF6);
        drawGlowDisc(ctx, (int) (width * 0.50f - px * 0.10f), (int) (height * 0.33f), Math.max(96, width / 4), 0x1BA78BFA);

        // Silky animated Aurora Borealis curtains respecting user aurora settings
        if (VoidClientMod.CONFIG.auroraSky) {
            int[] pal = auroraColors(VoidClientMod.CONFIG.auroraStyle);
            float spd = Math.max(0.2f, Math.min(2.5f, VoidClientMod.CONFIG.auroraSpeed));
            float inten = Math.max(0.2f, Math.min(1.5f, VoidClientMod.CONFIG.auroraIntensity));
            int bands = 18;
            for (int i = 0; i < bands; i++) {
                double u = i / (double) Math.max(1, bands - 1);
                double phase = t * 0.38 * spd + i * 0.58;
                int bx = (int) (u * width + Math.sin(phase) * 26 - px * 0.12f);
                int bw = Math.max(22, width / 7);
                int topY = (int) (height * (0.02 + 0.08 * Math.sin(phase * 0.9)));
                int bh = (int) (height * (0.38 + 0.16 * Math.sin(phase * 1.25)));
                float edge = (float) Math.sin(u * Math.PI);
                int alpha = Math.max(8, Math.min(48, (int) Math.round(edge * (20 + 14 * Math.sin(phase * 1.7)) * inten)));
                int col = (alpha << 24) | pal[i % pal.length];
                ctx.fillGradient(bx - bw / 2, topY, bx + bw / 2, topY + bh, col, 0x00000000);
            }
        }

        // Crisp parallax twinkling starfield & subtle drifting sparkles
        for (int i = 0; i < STAR_COUNT; i++) {
            float sx = (STAR_X[i] * width - px * STAR_DEPTH[i] + width) % width;
            float sy = (STAR_Y[i] * height - py * STAR_DEPTH[i] + height) % height;
            double drift = Math.sin(t * 0.5 + STAR_PHASE[i]) * 2.5 * STAR_DEPTH[i];
            double twinkle = 0.36 + 0.64 * Math.sin(t * (0.9 + STAR_DEPTH[i] * 1.55) + STAR_PHASE[i]);
            int alpha = Math.max(22, Math.min(245, (int) (twinkle * 225 * STAR_DEPTH[i])));
            int rgb = STAR_MINT[i] ? 0xDDD6FE : 0xFAF5FF;
            int ix = (int) sx;
            int iy = (int) (sy + drift);
            int sz = STAR_SIZE[i];
            ctx.fill(ix, iy, ix + sz, iy + sz, (alpha << 24) | rgb);
            if (STAR_SPARKLE[i]) {
                int spCol = ((alpha / 2) << 24) | 0xC4B5FD;
                ctx.fill(ix - 2, iy, ix + sz + 2, iy + 1, spCol);
                ctx.fill(ix, iy - 2, ix + 1, iy + sz + 2, spCol);
            }
        }
    }

    private static void drawGlowDisc(DrawContext ctx, int cx, int cy, int r, int color) {
        int aMax = (color >>> 24) & 0xFF;
        int rgb = color & 0xFFFFFF;
        int bands = 10;
        for (int b = bands; b >= 1; b--) {
            int br = (r * b) / bands;
            float f = 1.0f - ((float) b / (bands + 1));
            int ba = Math.max(1, Math.round(aMax * f * f * 0.62f));
            fillCircle(ctx, cx, cy, br, (ba << 24) | rgb);
        }
    }

    private static void fillCircle(DrawContext ctx, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int span = (int) Math.sqrt(r * r - dy * dy);
            ctx.fill(cx - span, cy + dy, cx + span, cy + dy + 1, color);
        }
    }
}
