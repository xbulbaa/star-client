package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.Random;

/**
 * Smooth high-resolution Ametyst cosmic backdrop:
 *  - True pitch-black night sky with crisp pure white twinkling stars
 *  - Silky blue-green Aurora Borealis curtains (zero rectangular bands!)
 *  - Smooth Interstellar-style glowing Black Hole (zero stepped bullseye rings!)
 */
public final class VoidCosmicRenderer {
    private static final Identifier TEX_BACKDROP = new Identifier("void_client", "textures/sky/title_backdrop.png");
    private static final Identifier TEX_STARS = new Identifier("void_client", "textures/sky/sky_stars.png");
    private static final Identifier TEX_AURORA = new Identifier("void_client", "textures/sky/aurora_blue_green.png");
    private static final Identifier TEX_BLACK_HOLE = new Identifier("void_client", "textures/sky/black_hole.png");

    private static final int STAR_COUNT = 130;
    private static final float[] STAR_X = new float[STAR_COUNT];
    private static final float[] STAR_Y = new float[STAR_COUNT];
    private static final float[] STAR_DEPTH = new float[STAR_COUNT];
    private static final float[] STAR_PHASE = new float[STAR_COUNT];
    private static final int[] STAR_SIZE = new int[STAR_COUNT];
    private static final boolean[] STAR_SPARKLE = new boolean[STAR_COUNT];

    static {
        Random rng = new Random(20270102L);
        for (int i = 0; i < STAR_COUNT; i++) {
            STAR_X[i] = rng.nextFloat();
            STAR_Y[i] = rng.nextFloat();
            STAR_DEPTH[i] = 0.25f + rng.nextFloat() * 0.75f;
            STAR_PHASE[i] = rng.nextFloat() * (float) (Math.PI * 2);
            STAR_SIZE[i] = rng.nextFloat() > 0.90f ? 2 : 1;
            STAR_SPARKLE[i] = rng.nextFloat() > 0.94f;
        }
    }

    private VoidCosmicRenderer() {}

    private static void blit(DrawContext ctx, Identifier id, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        ctx.drawTexture(id, x, y, 0.0f, 0.0f, w, h, w, h);
    }

    public static void renderSpace(DrawContext ctx, int width, int height, int mouseX, int mouseY) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        float px = ((mouseX / (float) Math.max(1, width)) - 0.5f) * 10f;
        float py = ((mouseY / (float) Math.max(1, height)) - 0.5f) * 6f;

        // True pitch-black base so no border gap ever shows during parallax
        ctx.fill(0, 0, width, height, 0xFF000000);

        if (VoidClientMod.CONFIG.auroraSky) {
            // Crisp high-res black sky + white stars + blue-green aurora (zero vertical strips!)
            blit(ctx, TEX_BACKDROP, 0, 0, width, height);

            // Subtle drifting secondary blue-green aurora veil across top sky
            float spd = Math.max(0.2f, Math.min(2.5f, VoidClientMod.CONFIG.auroraSpeed));
            int driftX = (int) Math.round(Math.sin(t * 0.28 * spd) * Math.max(12, width * 0.04)) - Math.round(px * 0.5f);
            int driftY = (int) Math.round(Math.cos(t * 0.22 * spd) * 4.0) - Math.round(py * 0.4f);
            int aw = (int) Math.round(width * 1.18);
            int ah = (int) Math.round(height * 0.44);
            blit(ctx, TEX_AURORA, (width - aw) / 2 + driftX, driftY - 4, aw, ah);
        } else {
            // Pure pitch-black starry sky when aurora is turned off
            blit(ctx, TEX_STARS, 0, 0, width, height);
        }

        // Animated twinkling pure white stars on black space
        for (int i = 0; i < STAR_COUNT; i++) {
            float sx = (STAR_X[i] * width - px * STAR_DEPTH[i] + width) % width;
            float sy = (STAR_Y[i] * height - py * STAR_DEPTH[i] + height) % height;
            double twinkle = 0.22 + 0.78 * (0.5 + 0.5 * Math.sin(t * (1.1 + STAR_DEPTH[i] * 1.8) + STAR_PHASE[i]));
            int alpha = Math.max(20, Math.min(255, (int) Math.round(twinkle * 240.0 * STAR_DEPTH[i])));
            int ix = (int) sx;
            int iy = (int) sy;
            int sz = STAR_SIZE[i];
            ctx.fill(ix, iy, ix + sz, iy + sz, (alpha << 24) | 0xFFFFFF);
            if (STAR_SPARKLE[i]) {
                int spCol = ((alpha / 3) << 24) | 0xFFFFFF;
                ctx.fill(ix - 2, iy, ix + sz + 2, iy + 1, spCol);
                ctx.fill(ix, iy - 2, ix + 1, iy + sz + 2, spCol);
            }
        }
    }

    /**
     * Draw our ultra-smooth Interstellar-style black hole (pure black event horizon + glowing aqua/white ring).
     */
    public static void renderBlackHole(DrawContext ctx, int cx, int cy, int size) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        int pulse = (int) Math.round(Math.sin(t * 0.9) * Math.max(2, size * 0.015));
        int s = Math.max(48, size + pulse);
        blit(ctx, TEX_BLACK_HOLE, cx - s / 2, cy - s / 2, s, s);
    }
}
