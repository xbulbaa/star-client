package gg.voidclient.screen;

import net.minecraft.client.gui.DrawContext;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.Identifier;

/**
 * Obsidian Crystal 2.0 menu backdrop:
 *  - Keeps the calm fixed blurred amethyst geode mineshaft with warm lanterns
 *  - NEVER changes with in-game sky/aurora settings & NO black hole in menus
 *  - Crisp obsidian atmospheric veil + feathered side framing + parallax dust motes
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

    public static void renderSpace(DrawContext ctx, int width, int height, int mouseX, int mouseY) {
        ctx.fill(0, 0, width, height, 0xFF07070C);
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
        blit(ctx, TEX_GEODE_BG, (width - dw) / 2, (height - dh) / 2, dw, dh);

        // Clean slate-obsidian veil (less muddy purple, crisper contrast for pearl UI)
        double t = VoidWidgets.animTime();
        int topA = Math.round(78.0f + (float) Math.sin(t * 0.65) * 6.0f);
        int botA = Math.round(118.0f + (float) Math.cos(t * 0.5) * 8.0f);
        ctx.fillGradient(0, 0, width, height, (topA << 24) | 0x07080E, (botA << 24) | 0x05050A);

        // Smooth feathered horizontal vignette
        int sideW = Math.max(28, width / 6);
        int strips = 8;
        for (int i = 0; i < strips; i++) {
            float k = 1.0f - (i + 0.5f) / strips;
            int sa = Math.round(58.0f * k * k);
            if (sa <= 1) continue;
            int col = (sa << 24) | 0x05050A;
            int sx0 = (i * sideW) / strips;
            int sx1 = ((i + 1) * sideW) / strips;
            if (sx1 > sx0) {
                ctx.fill(sx0, 0, sx1, height, col);
                ctx.fill(width - sx1, 0, width - sx0, height, col);
            }
        }

        // Subtle animated drifting crystal dust motes
        VoidWidgets.drawAmbientMotes(ctx, width, height, 0.36f);
    }

    public static void renderCrystalGlow(DrawContext ctx, int cx, int cy, int size) {
        double t = VoidWidgets.animTime();
        float pulse = 1.0f + 0.08f * (float) Math.sin(t * 1.6);
        int s = Math.max(32, Math.round(size * pulse));
        blit(ctx, TEX_CRYSTAL_GLOW, cx - s / 2, cy - s / 2, s, s);
        int ir = Math.max(8, Math.round(size * (0.18f + 0.03f * (float) Math.sin(t * 2.3))));
        int ia = Math.round(24.0f + 12.0f * (float) (0.5 + 0.5 * Math.sin(t * 2.3)));
        VoidWidgets.drawGlowCircle(ctx, cx, cy, ir, (ia << 24) | 0xF5F3FF);
    }
}
