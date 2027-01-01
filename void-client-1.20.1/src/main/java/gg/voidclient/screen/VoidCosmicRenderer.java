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
        // Subtle soft dark vignette so white typography & frosted glass buttons stay ultra-readable
        ctx.fillGradient(0, 0, width, height, 0x38080410, 0x5205020A);
    }

    /**
     * Smooth feathered lavender glow behind the amethyst crystal logo (no stepped circles, no black hole).
     */
    public static void renderCrystalGlow(DrawContext ctx, int cx, int cy, int size) {
        int s = Math.max(32, size);
        blit(ctx, TEX_CRYSTAL_GLOW, cx - s / 2, cy - s / 2, s, s);
    }
}
