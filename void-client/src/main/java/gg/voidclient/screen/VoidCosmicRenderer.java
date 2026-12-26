package gg.voidclient.screen;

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
}
