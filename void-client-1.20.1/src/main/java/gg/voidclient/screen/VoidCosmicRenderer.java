package gg.voidclient.screen;

import net.minecraft.client.gui.DrawContext;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.Identifier;

/**
 * Static Ametyst menu backdrop matching the reference 1:1:
 *  - Always shows the calm blurred amethyst geode mineshaft with warm lanterns
 *  - NEVER changes with in-game sky/aurora settings
 *  - NO black hole in menus (black hole lives exclusively in the 3D in-game sky!)
 */
public final class VoidCosmicRenderer {
    private static final Identifier TEX_GEODE_BG = new Identifier("void_client", "textures/sky/title_geode_bg.png");
    private static final Identifier TEX_CRYSTAL_GLOW = new Identifier("void_client", "textures/sky/crystal_glow.png");

    private VoidCosmicRenderer() {}

    private static void blit(DrawContext ctx, Identifier id, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        ctx.drawTexture(id, x, y, 0.0f, 0.0f, w, h, w, h);
    }

    /**
     * Render the fixed blurred amethyst geode background (scaled smoothly to cover viewport).
     */
    public static void renderSpace(DrawContext ctx, int width, int height, int mouseX, int mouseY) {
        ctx.fill(0, 0, width, height, 0xFF0A0612);
        // Aspect-cover scaling so geode beams & lanterns never stretch awkwardly
        float targetAspect = 16.0f / 9.0f;
        float viewAspect = width / (float) Math.max(1, height);
        int dw, dh;
        if (viewAspect > targetAspect) {
            dw = width;
            dh = Math.round(width / targetAspect);
        } else {
            dh = height;
            dw = Math.round(height * targetAspect);
        }
        int dx = (width - dw) / 2;
        int dy = (height - dh) / 2;
        blit(ctx, TEX_GEODE_BG, dx, dy, dw, dh);
        // Subtle animated atmospheric vignette pulse so frosted glass & white text feel deeply layered
        double t = VoidWidgets.animTime();
        int topA = Math.round(52.0f + (float) Math.sin(t * 0.7) * 6.0f);
        int botA = Math.round(84.0f + (float) Math.cos(t * 0.55) * 8.0f);
        ctx.fillGradient(0, 0, width, height, (topA << 24) | 0x080410, (botA << 24) | 0x05020A);
        // Smooth feathered horizontal side vignette (no hard vertical seam!)
        int sideW = Math.max(24, width / 7);
        int strips = 8;
        for (int i = 0; i < strips; i++) {
            float k = 1.0f - (i + 0.5f) / strips;
            int sa = Math.round(42.0f * k * k);
            if (sa <= 1) continue;
            int col = (sa << 24) | 0x05020A;
            int sx0 = (i * sideW) / strips;
            int sx1 = ((i + 1) * sideW) / strips;
            if (sx1 > sx0) {
                ctx.fill(sx0, 0, sx1, height, col);
                ctx.fill(width - sx1, 0, width - sx0, height, col);
            }
        }
        // Subtle floating ambient amethyst dust motes
        VoidWidgets.drawAmbientMotes(ctx, width, height, 0.34f);
    }

    /**
     * Smooth breathing feathered lavender glow behind the amethyst crystal logo (no stepped circles, no black hole).
     */
    public static void renderCrystalGlow(DrawContext ctx, int cx, int cy, int size) {
        double t = VoidWidgets.animTime();
        float pulse = 1.0f + 0.08f * (float) Math.sin(t * 1.65);
        int s = Math.max(32, Math.round(size * pulse));
        blit(ctx, TEX_CRYSTAL_GLOW, cx - s / 2, cy - s / 2, s, s);
        // Soft inner pearl core shimmer pulsing gently out of phase
        int innerR = Math.max(10, Math.round(size * (0.20f + 0.03f * (float) Math.sin(t * 2.4 + 0.8))));
        int coreA = Math.round(22.0f + 12.0f * (float) (0.5 + 0.5 * Math.sin(t * 2.4)));
        VoidWidgets.drawGlowCircle(ctx, cx, cy, innerR, (coreA << 24) | 0xF5ECFF);
    }
}
