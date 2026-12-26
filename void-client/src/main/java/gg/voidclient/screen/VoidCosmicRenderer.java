package gg.voidclient.screen;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/**
 * Animated outer-space backdrop with diagonal teal nebula, sparkling 4-point stars,
 * and a luminous circular cold-quasar black hole ring matching the Void Client preview.
 */
public final class VoidCosmicRenderer {
    private static final int STAR_COUNT = 240;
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
            STAR_CYAN[i] = rng.nextFloat() > 0.52f;
            STAR_SPARKLE[i] = roll > 0.94f;
        }
    }

    private VoidCosmicRenderer() {}

    public static void renderSpace(DrawContext ctx, int width, int height, int mouseX, int mouseY) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        float px = ((mouseX / (float) Math.max(1, width)) - 0.5f) * 14f;
        float py = ((mouseY / (float) Math.max(1, height)) - 0.5f) * 10f;

        // Deep void vertical backdrop
        ctx.fillGradient(0, 0, width, height, 0xFF010308, 0xFF040D1B);

        // Soft layered teal/cyan nebula clouds matching the preview
        drawGlowDisc(ctx, (int) (width * 0.20f - px * 0.12f), (int) (height * 0.62f), Math.max(90, width / 4), 0x1614B8A6);
        drawGlowDisc(ctx, (int) (width * 0.78f - px * 0.16f), (int) (height * 0.42f), Math.max(100, width / 3), 0x1A0284C7);
        drawGlowDisc(ctx, (int) (width * 0.50f), (int) (height * 0.28f), Math.max(70, width / 5), 0x2238BDF8);

        // Twinkling parallax stars & 4-point cross sparkles
        for (int i = 0; i < STAR_COUNT; i++) {
            float sx = (STAR_X[i] * width - px * STAR_DEPTH[i] + width) % width;
            float sy = (STAR_Y[i] * height - py * STAR_DEPTH[i] + height) % height;
            double twinkle = 0.35 + 0.65 * Math.sin(t * (1.0 + STAR_DEPTH[i] * 1.8) + STAR_PHASE[i]);
            int alpha = Math.max(22, Math.min(255, (int) (twinkle * 235 * STAR_DEPTH[i])));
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

        // Luminous circular cold-quasar black hole ring above VOID title
        int cx = (int) (width / 2f - px * 0.22f);
        int cy = (int) (height * 0.25f - py * 0.22f);
        int baseR = Math.max(20, Math.min(34, Math.min(width, height) / 11));

        drawGlowDisc(ctx, cx, cy, baseR + 28, 0x1638BDF8);
        drawGlowDisc(ctx, cx, cy, baseR + 14, 0x2E38BDF8);
        drawGlowDisc(ctx, cx, cy, baseR + 6, 0x557DD3FC);

        // Swirling dual glowing accretion ring arcs
        double rot = t * 0.9;
        drawArcRing(ctx, cx, cy, baseR + 3, 2, 0xC838BDF8, rot);
        drawArcRing(ctx, cx, cy, baseR + 1, 2, 0xE8BAE6FD, -rot * 0.65);
        drawArcRing(ctx, cx, cy, baseR, 2, 0xFFFFFFFF, rot * 0.35);

        // Pitch-black event horizon core
        fillCircle(ctx, cx, cy, baseR - 2, 0xFF010206);
    }

    private static void drawGlowDisc(DrawContext ctx, int cx, int cy, int r, int color) {
        int aMax = (color >>> 24) & 0xFF;
        int rgb = color & 0xFFFFFF;
        int bands = 5;
        for (int b = bands; b >= 1; b--) {
            int br = (r * b) / bands;
            int ba = Math.max(2, aMax / (b * 2));
            fillCircle(ctx, cx, cy, br, (ba << 24) | rgb);
        }
    }

    private static void drawArcRing(DrawContext ctx, int cx, int cy, int r, int thickness, int color, double offset) {
        int steps = Math.max(72, r * 4);
        int aBase = (color >>> 24) & 0xFF;
        int rgb = color & 0xFFFFFF;
        for (int i = 0; i < steps; i++) {
            double ang = (i / (double) steps) * Math.PI * 2.0 + offset;
            double shimmer = 0.62 + 0.38 * Math.sin(ang * 2.0 + offset * 1.4);
            int a = Math.max(25, Math.min(255, (int) (aBase * shimmer)));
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
}
