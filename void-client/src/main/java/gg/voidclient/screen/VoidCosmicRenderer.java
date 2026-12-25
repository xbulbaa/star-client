package gg.voidclient.screen;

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
