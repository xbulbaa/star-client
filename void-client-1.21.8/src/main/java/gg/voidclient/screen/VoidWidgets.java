package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * Ametyst Obsidian Crystal Glass 2.0 UI Engine.
 * Ground-up redesign: ultra-clean dark obsidian glass, crisp pearl-white primary controls,
 * iridescent violet->cyan->mint active edges, frosted micro-grain texture, magnetic hover wipes,
 * and smooth spring-feel switches & sliders. 100% pure 2D DrawContext (Sodium-safe, zero GC).
 */
public final class VoidWidgets {
    // ── Obsidian Crystal 2.0 Design Tokens ───────────────────────────────────
    public static final int OBS_TOP = 0xE60E0F16;
    public static final int OBS_BOT = 0xF008090E;
    public static final int OBS_CARD = 0xCC12131C;
    public static final int OBS_CARD_HOVER = 0xE01B1D2B;
    public static final int OBS_LINE = 0x22FFFFFF;
    public static final int OBS_LINE_HOVER = 0x55FFFFFF;
    public static final int PEARL_TOP = 0xFFFFFFFF;
    public static final int PEARL_BOT = 0xFFE2E0F5;
    public static final int INK_DARK = 0xFF0A0A12;
    public static final int ACCENT_VIOLET = 0xFFA78BFA;
    public static final int ACCENT_MINT = 0xFF6EE7B7;
    public static final int ACCENT_CYAN = 0xFF67E8F9;
    public static final int ACCENT_ROSE = 0xFFFB7185;
    public static final int TEXT_MAIN = 0xFFF7F7FC;
    public static final int TEXT_MUTED = 0xFFB0B3C6;
    public static final int TEXT_DIM = 0xFF6D728A;

    // Legacy public constants kept for VoidHudRenderer & external compatibility
    public static final int VOID_TOP = 0xDC11121B;
    public static final int VOID_BOT = 0xE8090A10;
    public static final int VOID_TOP_HOVER = 0xEA1D1F2E;
    public static final int VOID_BOT_HOVER = 0xF210111A;
    public static final int VOID_RIM = 0x33FFFFFF;
    public static final int VOID_RIM_BRIGHT = 0xCCF5F3FF;
    public static final int VOID_HALO = 0x16A78BFA;
    public static final int VOID_HALO_HOVER = 0x38C4B5FD;
    public static final int VOID_EXTRUDE = 0xF2050509;

    public static final int CYAN_TOP = 0xFFFFFFFF;
    public static final int CYAN_BOT = 0xFFE1DEFA;
    public static final int CYAN_TOP_HOVER = 0xFFFFFFFF;
    public static final int CYAN_BOT_HOVER = 0xFFCFC8FA;
    public static final int CYAN_EXTRUDE = 0xE8544A7C;
    public static final int CYAN_DARK_TEXT = 0xFF0A0A12;

    public static final int DANGER_TOP = 0xDC3A1620;
    public static final int DANGER_BOT = 0xEC1B090F;
    public static final int DANGER_TOP_HOVER = 0xEC541F2E;
    public static final int DANGER_BOT_HOVER = 0xF2280D16;
    public static final int DANGER_RIM = 0x88FB7185;
    public static final int DANGER_EXTRUDE = 0xF2120408;

    // Vector icon IDs
    public static final int ICON_NONE = -1;
    public static final int ICON_FPS = 0;
    public static final int ICON_XYZ = 1;
    public static final int ICON_KEYS = 2;
    public static final int ICON_PING = 3;
    public static final int ICON_CLOCK = 4;
    public static final int ICON_ARMOR = 5;
    public static final int ICON_CPS = 6;
    public static final int ICON_SPRINT = 7;
    public static final int ICON_ZOOM = 8;
    public static final int ICON_POTIONS = 9;
    public static final int ICON_BIOME = 10;
    public static final int ICON_CROSSHAIR = 11;
    public static final int ICON_PLAY = 20;
    public static final int ICON_GLOBE = 21;
    public static final int ICON_GEAR = 22;
    public static final int ICON_GRID = 23;
    public static final int ICON_POWER = 24;
    public static final int ICON_USER = 25;

    private VoidWidgets() {}

    private static long screenOpenedAt = 0L;

    public static void markScreenOpen() {
        screenOpenedAt = System.currentTimeMillis();
    }

    public static double animTime() {
        return (System.currentTimeMillis() % 10_000_000L) / 1000.0;
    }

    public static float easeOutCubic(float t) {
        float k = Math.max(0.0f, Math.min(1.0f, t));
        float inv = 1.0f - k;
        return 1.0f - inv * inv * inv;
    }

    public static float genieProgress(float staggerDelay) {
        if (!VoidClientMod.CONFIG.genieAnimations) return 1.0f;
        float elapsed = (System.currentTimeMillis() - screenOpenedAt) / 1000.0f - staggerDelay * 0.045f;
        if (elapsed <= 0f) return 0.0f;
        float t = Math.min(1.0f, elapsed / 0.28f);
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv * inv;
    }

    public static int floatOffset(float phase, float amplitude) {
        double t = animTime();
        return (int) Math.round(Math.sin(t * 1.65 + phase) * amplitude);
    }

    public static void drawScaledText(DrawContext ctx, TextRenderer tr, String text, int x, int y, float scale, int color, boolean shadow) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate((float) x, (float) y);
        ctx.getMatrices().scale(scale, scale);
        if (shadow) {
            ctx.drawTextWithShadow(tr, text, 0, 0, color);
        } else {
            ctx.drawText(tr, text, 0, 0, color, false);
        }
        ctx.getMatrices().popMatrix();
    }

    public static void drawScaledCenteredText(DrawContext ctx, TextRenderer tr, String text, int centerX, int y, float scale, int color, boolean shadow) {
        int drawW = Math.round(tr.getWidth(text) * scale);
        drawScaledText(ctx, tr, text, centerX - drawW / 2, y, scale, color, shadow);
    }

    public static int scaleAlpha(int color, float factor) {
        int a = Math.max(0, Math.min(255, Math.round(((color >>> 24) & 0xFF) * factor)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int darken(int color, float factor) {
        int a = (color >>> 24) & 0xFF;
        int r = Math.max(0, Math.min(255, Math.round(((color >>> 16) & 0xFF) * factor)));
        int g = Math.max(0, Math.min(255, Math.round(((color >>> 8) & 0xFF) * factor)));
        int b = Math.max(0, Math.min(255, Math.round((color & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int lerpArgb(int c1, int c2, float t) {
        float k = Math.max(0.0f, Math.min(1.0f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        return (Math.round(a1 + (a2 - a1) * k) << 24)
            | (Math.round(r1 + (r2 - r1) * k) << 16)
            | (Math.round(g1 + (g2 - g1) * k) << 8)
            | Math.round(b1 + (b2 - b1) * k);
    }

    private static int roundedInset(int row, int h, int r) {
        if (r <= 0) return 0;
        if (row < r) {
            double dy = r - row - 0.5;
            return Math.max(0, r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy))));
        }
        if (row >= h - r) {
            double dy = row - (h - r) + 0.5;
            return Math.max(0, r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy))));
        }
        return 0;
    }

    /**
     * Core Obsidian Crystal 2.0 rounded surface with subtle Fresnel specular edge,
     * faint frosted micro-sheen texture, and razor 1px border.
     */
    public static void drawRoundedRect(
        DrawContext ctx,
        int x, int y, int w, int h, int radius,
        int topColor, int botColor, int rimColor, float opacity
    ) {
        if (w <= 2 || h <= 2) return;
        float op = Math.max(0.0f, Math.min(1.0f, opacity));
        if (op <= 0.01f) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        int tc = scaleAlpha(topColor, op);
        int bc = scaleAlpha(botColor, op);
        int rc = scaleAlpha(rimColor, Math.min(1.0f, op * 1.12f));

        for (int row = 0; row < h; row++) {
            int inset = roundedInset(row, h, r);
            int lx = x + inset;
            int rx = x + w - inset;
            if (rx <= lx) continue;

            if (row == 0 || row == h - 1) {
                ctx.fill(lx, y + row, rx, y + row + 1, rc);
                continue;
            }
            float t = h <= 1 ? 0f : row / (float) (h - 1);
            int fillCol = lerpArgb(tc, bc, t);
            ctx.fill(lx, y + row, rx, y + row + 1, fillCol);

            // Curved side border edges
            if (((rc >>> 24) & 0xFF) > 0) {
                int prevInset = roundedInset(row - 1, h, r);
                int rimSpan = Math.max(1, Math.min(2, prevInset - inset));
                ctx.fill(lx, y + row, Math.min(rx, lx + rimSpan), y + row + 1, rc);
                ctx.fill(Math.max(lx, rx - rimSpan), y + row, rx, y + row + 1, rc);
            }

            // Ultra-subtle tactile frosted scan sheen every 3rd row on larger dark glass panels
            if (h >= 28 && (row % 3 == 0) && rx - lx > 8) {
                ctx.fill(lx + 2, y + row, rx - 2, y + row + 1, scaleAlpha(0x05FFFFFF, op));
            }
            // Crisp Fresnel top specular highlight
            if (row == 1 && rx - lx > 6) {
                ctx.fill(lx + 2, y + row, rx - 2, y + row + 1, scaleAlpha(0x38FFFFFF, op));
            } else if (row == 2 && h >= 18 && rx - lx > 10) {
                ctx.fill(lx + 3, y + row, rx - 3, y + row + 1, scaleAlpha(0x14FFFFFF, op));
            } else if (row == h - 2 && h >= 12 && rx - lx > 6) {
                ctx.fill(lx + 2, y + row, rx - 2, y + row + 1, scaleAlpha(0x30000000, op));
            }
        }
    }

    public static void drawCapsule(DrawContext ctx, int x, int y, int w, int h, int topColor, int botColor, int rimColor, float opacity) {
        drawRoundedRect(ctx, x, y, w, h, h / 2, topColor, botColor, rimColor, opacity);
    }

    /** Floating frosted obsidian dashboard/modal window with feathered drop shadow. */
    public static void drawObsidianWindow(DrawContext ctx, int x, int y, int w, int h, int radius, float opacity) {
        float op = Math.max(0.0f, Math.min(1.0f, opacity));
        drawSoftGlowBorder(ctx, x, y + 3, w, h, radius, (Math.round(78.0f * op) << 24) | 0x000000, 4);
        drawSoftGlowBorder(ctx, x, y, w, h, radius, (Math.round(28.0f * op) << 24) | 0xA78BFA, 2);
        drawRoundedRect(ctx, x, y, w, h, radius, OBS_TOP, OBS_BOT, 0x2EFFFFFF, op);
    }

    /** Multi-layer feathered ambient bloom outside a rounded shape. */
    public static void drawSoftGlowBorder(DrawContext ctx, int x, int y, int w, int h, int radius, int color, int spread) {
        int baseA = (color >>> 24) & 0xFF;
        if (baseA <= 2 || spread <= 0 || w <= 2 || h <= 2) return;
        int rgb = color & 0x00FFFFFF;
        int maxR = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        for (int s = spread; s >= 1; s--) {
            float k = 1.0f - (s - 0.5f) / (spread + 0.4f);
            int ringA = Math.round(baseA * k * k * 0.52f);
            if (ringA <= 1) continue;
            int col = (ringA << 24) | rgb;
            int gx = x - s, gy = y - s, gw = w + s * 2, gh = h + s * 2;
            int gr = Math.min(maxR + s, Math.min(gw, gh) / 2);
            for (int row = 0; row < gh; row++) {
                int inset = roundedInset(row, gh, gr);
                int lx = gx + inset, rx = gx + gw - inset;
                if (rx <= lx) continue;
                if (row < s || row >= gh - s) {
                    ctx.fill(lx, gy + row, rx, gy + row + 1, col);
                } else {
                    int ii = roundedInset(row - s, h, maxR);
                    int ilx = x + ii, irx = x + w - ii;
                    if (ilx > lx) ctx.fill(lx, gy + row, ilx, gy + row + 1, col);
                    if (rx > irx) ctx.fill(irx, gy + row, rx, gy + row + 1, col);
                }
            }
        }
    }

    /** Diagonal specular liquid-glass shimmer sweep clipped to rounded silhouette. */
    public static void drawShimmerSweep(DrawContext ctx, int x, int y, int w, int h, int radius, float progress, float intensity) {
        if (intensity <= 0.01f || w <= 6 || h <= 4) return;
        if (progress < -0.4f || progress > 1.4f) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        float bandW = Math.max(10.0f, w * 0.22f);
        float centerBase = x + progress * (w + bandW * 0.9f) - bandW * 0.45f;
        float skew = 0.52f;
        int peakA = Math.min(105, Math.round(52.0f * intensity));
        if (peakA <= 1) return;

        for (int row = 1; row < h - 1; row++) {
            int inset = roundedInset(row, h, r);
            int lx = x + inset + 1, rx = x + w - inset - 1;
            if (rx <= lx) continue;
            float rc = centerBase - (row - h * 0.5f) * skew;
            int sx0 = Math.max(lx, (int) Math.floor(rc - bandW));
            int sx1 = Math.min(rx, (int) Math.ceil(rc + bandW));
            if (sx1 <= sx0) continue;
            int core0 = Math.max(sx0, (int) Math.floor(rc - bandW * 0.25f));
            int core1 = Math.min(sx1, (int) Math.ceil(rc + bandW * 0.25f));
            int mid0 = Math.max(sx0, (int) Math.floor(rc - bandW * 0.60f));
            int mid1 = Math.min(sx1, (int) Math.ceil(rc + bandW * 0.60f));
            int colO = (Math.max(1, peakA / 4) << 24) | 0xFFFFFF;
            int colM = (Math.max(2, peakA / 2) << 24) | 0xF4F2FF;
            int colC = (peakA << 24) | 0xFFFFFF;
            if (mid0 > sx0) ctx.fill(sx0, y + row, mid0, y + row + 1, colO);
            if (sx1 > mid1) ctx.fill(mid1, y + row, sx1, y + row + 1, colO);
            if (core0 > mid0) ctx.fill(mid0, y + row, core0, y + row + 1, colM);
            if (mid1 > core1) ctx.fill(core1, y + row, mid1, y + row + 1, colM);
            if (core1 > core0) ctx.fill(core0, y + row, core1, y + row + 1, colC);
        }
    }

    /** Animated thin iridescent prism hairline (violet -> pearl -> cyan -> mint) with faded ends. */
    public static void drawAuroraAccentBar(DrawContext ctx, int x, int y, int w, int h) {
        if (w <= 6 || h <= 0) return;
        double t = animTime();
        int segs = Math.min(52, Math.max(12, w / 3));
        for (int i = 0; i < segs; i++) {
            float u = (i + 0.5f) / segs;
            int x0 = x + (i * w) / segs;
            int x1 = x + ((i + 1) * w) / segs;
            if (x1 <= x0) continue;
            float edge = (float) Math.sin(u * Math.PI);
            edge = edge * edge;
            float w1 = (float) (0.5 + 0.5 * Math.sin(u * 6.28318 * 1.1 - t * 1.35));
            float w2 = (float) (0.5 + 0.5 * Math.sin(u * 6.28318 * 1.9 - t * 2.1 + 1.4));
            int c1 = lerpArgb(0xFFA78BFA, 0xFF67E8F9, w1);
            int c2 = lerpArgb(c1, 0xFF6EE7B7, w2 * 0.45f);
            int a = Math.max(0, Math.min(255, Math.round(edge * (115 + 100 * w1))));
            if (a <= 2) continue;
            ctx.fill(x0, y, x1, y + h, (a << 24) | (c2 & 0x00FFFFFF));
        }
    }

    /** Ultra-thin subtle silver-to-violet horizontal divider with faded ends. */
    public static void drawPrismDivider(DrawContext ctx, int x, int y, int w) {
        if (w <= 4) return;
        int segs = Math.min(36, Math.max(8, w / 6));
        for (int i = 0; i < segs; i++) {
            float u = (i + 0.5f) / segs;
            float edge = (float) Math.sin(u * Math.PI);
            int a = Math.max(0, Math.min(255, Math.round(edge * 42.0f)));
            int x0 = x + (i * w) / segs;
            int x1 = x + ((i + 1) * w) / segs;
            if (x1 > x0) ctx.fill(x0, y, x1, y + 1, (a << 24) | 0xD8D4FA);
        }
    }

    /** Vertical glowing active indicator rail for sidebars & selected rows. */
    public static void drawActiveRail(DrawContext ctx, int x, int y, int h) {
        if (h <= 2) return;
        double t = animTime();
        for (int row = 0; row < h; row++) {
            float u = row / (float) Math.max(1, h - 1);
            float edge = (float) Math.sin(u * Math.PI);
            float wv = (float) (0.5 + 0.5 * Math.sin(u * 4.5 - t * 2.2));
            int col = lerpArgb(0xFFA78BFA, 0xFF67E8F9, wv);
            int a = Math.max(0, Math.min(255, Math.round(edge * 245.0f)));
            ctx.fill(x, y + row, x + 2, y + row + 1, (a << 24) | (col & 0x00FFFFFF));
        }
    }

    /** Subtle 3-layer parallax crystal dust particles drifting over obsidian backgrounds. */
    public static void drawAmbientMotes(DrawContext ctx, int width, int height, float alpha) {
        if (alpha <= 0.01f || width <= 40 || height <= 40) return;
        double t = animTime();
        for (int i = 0; i < 24; i++) {
            float sx = (i * 0.6180339f) % 1.0f;
            float sy = (i * 0.3819660f + 0.09f) % 1.0f;
            int layer = i % 3;
            float speed = layer == 0 ? 0.010f : (layer == 1 ? 0.017f : 0.025f);
            float drift = (float) Math.sin(t * (0.28 + layer * 0.14) + i * 1.9) * (9.0f + layer * 4.0f);
            float pyN = (sy - (float) (t * speed)) % 1.0f;
            if (pyN < 0.0f) pyN += 1.0f;
            int mx = Math.round(sx * width + drift);
            int my = Math.round(pyN * height);
            if (mx < 3 || mx > width - 3 || my < 3 || my > height - 3) continue;
            float fade = Math.min(1.0f, Math.min(pyN, 1.0f - pyN) * 4.5f);
            float tw = (float) (0.4 + 0.6 * Math.sin(t * (0.95 + (i % 5) * 0.28) + i * 2.1));
            int a = Math.min(210, Math.round(145.0f * alpha * fade * tw));
            if (a <= 3) continue;
            int rgb = (i % 6 == 0) ? 0x67E8F9 : ((i % 4 == 0) ? 0x6EE7B7 : ((i % 2 == 0) ? 0xFFFFFF : 0xC4B5FD));
            if (layer == 2) {
                ctx.fill(mx - 1, my - 1, mx + 2, my + 2, ((a / 5) << 24) | rgb);
                ctx.fill(mx, my, mx + 1, my + 1, (a << 24) | 0xFFFFFF);
            } else {
                ctx.fill(mx, my, mx + 1, my + 1, (a << 24) | rgb);
            }
        }
    }

    /** Ultra-crisp slim toggle switch with smooth thumb glide and glowing active ring. */
    public static void drawAnimatedToggle(DrawContext ctx, int x, int y, int w, int h, float animT) {
        float k = Math.max(0.0f, Math.min(1.0f, animT));
        float e = k * k * (3.0f - 2.0f * k);
        if (e > 0.05f) {
            drawSoftGlowBorder(ctx, x, y, w, h, h / 2, (Math.round(55.0f * e) << 24) | 0xA78BFA, 2);
        }
        int trackTop = lerpArgb(0xCC1E202E, 0xFFC4B5FD, e);
        int trackBot = lerpArgb(0xDD141520, 0xFF7C3AED, e);
        int trackRim = lerpArgb(0x40FFFFFF, 0xEEEDE9FE, e);
        drawCapsule(ctx, x, y, w, h, trackTop, trackBot, trackRim, 1.0f);

        int kd = Math.max(4, h - 4);
        int ky = y + (h - kd) / 2;
        int kx = Math.round((x + 2) + (w - kd - 4) * e);
        drawRoundedRect(ctx, kx, ky, kd, kd, Math.max(2, kd / 2),
            lerpArgb(0xFFB8BCD0, 0xFFFFFFFF, e),
            lerpArgb(0xFF7E8299, 0xFFEAE6FF, e),
            lerpArgb(0x44FFFFFF, 0xFFFFFFFF, e), 1.0f);
    }

    public static void drawToggleSwitch(DrawContext ctx, int x, int y, int w, int h, boolean on) {
        drawAnimatedToggle(ctx, x, y, w, h, on ? 1.0f : 0.0f);
    }

    /** Sleek razor slider with violet->cyan gradient fill and glowing pearl knob. */
    public static void drawCleanSlider(DrawContext ctx, int x, int y, int w, float frac, boolean hovered) {
        float k = Math.max(0.0f, Math.min(1.0f, frac));
        drawCapsule(ctx, x, y, w, 4, 0x2EFFFFFF, 0x22FFFFFF, 0x1AFFFFFF, 1.0f);
        int fw = Math.max(4, Math.round(w * k));
        for (int px = 0; px < fw; px++) {
            float u = px / (float) Math.max(1, fw - 1);
            int col = lerpArgb(0xFF8B5CF6, 0xFF67E8F9, u);
            ctx.fill(x + px, y, x + px + 1, y + 4, col);
        }
        int kx = Math.max(x + 2, Math.min(x + w - 2, x + Math.round(w * k)));
        int ky = y + 2;
        drawGlowCircle(ctx, kx, ky, hovered ? 7 : 5, hovered ? 0x5567E8F9 : 0x38A78BFA);
        drawGlowCircle(ctx, kx, ky, 3, 0xFFFFFFFF);
    }

    /** Deterministic modern colored monogram badge for mods & servers. */
    private static final int[] MONO_TOP = { 0xFF6D28D9, 0xFF0E7490, 0xFF047857, 0xFF4338CA, 0xFFBE185D, 0xFF0F766E, 0xFF6B21A8, 0xFF1D4ED8 };
    private static final int[] MONO_BOT = { 0xFF3B0764, 0xFF083344, 0xFF022C22, 0xFF1E1B4B, 0xFF500724, 0xFF042F2E, 0xFF2E1065, 0xFF172554 };

    public static void drawMonogramTile(DrawContext ctx, TextRenderer tr, int x, int y, int size, String seed, String letter) {
        int hash = seed == null ? 0 : Math.abs(seed.hashCode());
        int idx = hash % MONO_TOP.length;
        int r = Math.max(3, size / 4);
        drawRoundedRect(ctx, x, y, size, size, r, MONO_TOP[idx], MONO_BOT[idx], 0x55FFFFFF, 1.0f);
        String ch = (letter == null || letter.isEmpty()) ? "A" : letter.substring(0, 1).toUpperCase();
        float sc = size >= 30 ? 1.5f : (size >= 22 ? 1.0f : 0.85f);
        int ty = y + Math.round((size - tr.fontHeight * sc) / 2.0f) + 1;
        drawScaledCenteredText(ctx, tr, ch, x + size / 2, ty, sc, 0xFFFFFFFF, true);
    }

    public static void drawBadgePill(DrawContext ctx, TextRenderer tr, int x, int y, String text, int textCol, int bgTop, int rimCol) {
        int w = tr.getWidth(text) + 10;
        drawCapsule(ctx, x, y, w, 12, bgTop, darken(bgTop, 0.8f), rimCol, 1.0f);
        ctx.drawText(tr, text, x + 5, y + 2, textCol, false);
    }

    /** Figma-style corner selection brackets for the Studio HUD Editor. */
    public static void drawCornerBrackets(DrawContext ctx, int x, int y, int w, int h, int len, int color) {
        int l = Math.min(len, Math.min(w, h) / 2);
        // TL
        ctx.fill(x - 1, y - 1, x + l, y, color);
        ctx.fill(x - 1, y - 1, x, y + l, color);
        // TR
        ctx.fill(x + w - l, y - 1, x + w + 1, y, color);
        ctx.fill(x + w, y - 1, x + w + 1, y + l, color);
        // BL
        ctx.fill(x - 1, y + h, x + l, y + h + 1, color);
        ctx.fill(x - 1, y + h - l, x, y + h + 1, color);
        // BR
        ctx.fill(x + w - l, y + h, x + w + 1, y + h + 1, color);
        ctx.fill(x + w, y + h - l, x + w + 1, y + h + 1, color);
    }

    /** Crisp higher-detail diagonal amethyst crystal emblem with animated specular glint. */
    private static final int[] CRYSTAL_PAL = {
        0xFF5B3B99, 0xFFFCE7F3, 0xFF422873, 0xFFFFFFE6, 0xFFD8B4FE, 0xFFA78BFA, 0xFF7C3AED
    };
    private static final String[] CRYSTAL_MAP = {
        ".......00000.",
        ".......11112.",
        "......011342.",
        ".....0153462.",
        "....04140662.",
        "...05416062..",
        "..05543602...",
        ".06661562....",
        ".2065652.....",
        ".222065......",
        ".220262......",
        "..2260.......",
        "...00........"
    };

    public static void drawAmetystCrystal(DrawContext ctx, int cx, int cy, int pxSize) {
        int ox = cx - (13 * pxSize) / 2;
        int oy = cy - (13 * pxSize) / 2;
        double t = animTime();
        float glintPos = (float) ((t * 0.45) % 1.8) - 0.4f;
        for (int y = 0; y < CRYSTAL_MAP.length; y++) {
            String row = CRYSTAL_MAP[y];
            for (int x = 0; x < row.length(); x++) {
                char ch = row.charAt(x);
                if (ch == '.') continue;
                int idx = ch - '0';
                if (idx >= 0 && idx < CRYSTAL_PAL.length) {
                    int col = CRYSTAL_PAL[idx];
                    float diag = (x + y) / 24.0f;
                    float dist = Math.abs(diag - glintPos);
                    if (dist < 0.14f) {
                        col = lerpArgb(col, 0xFFFFFFFF, (1.0f - dist / 0.14f) * 0.62f);
                    }
                    ctx.fill(ox + x * pxSize, oy + y * pxSize, ox + x * pxSize + pxSize, oy + y * pxSize + pxSize, col);
                }
            }
        }
    }

    public static void drawGlowCircle(DrawContext ctx, int cx, int cy, int radius, int color) {
        int r = Math.max(1, radius);
        for (int row = -r; row <= r; row++) {
            double inside = r * r - row * row;
            if (inside < 0) continue;
            int half = (int) Math.round(Math.sqrt(inside));
            ctx.fill(cx - half, cy + row, cx + half + 1, cy + row + 1, color);
        }
    }

    public static void drawBackChevron(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx + 1, cy - 3, cx + 2, cy - 2, color);
        ctx.fill(cx, cy - 2, cx + 1, cy - 1, color);
        ctx.fill(cx - 1, cy - 1, cx, cy, color);
        ctx.fill(cx - 2, cy, cx - 1, cy + 1, color);
        ctx.fill(cx - 1, cy + 1, cx, cy + 2, color);
        ctx.fill(cx, cy + 2, cx + 1, cy + 3, color);
        ctx.fill(cx + 1, cy + 3, cx + 2, cy + 4, color);
    }

    public static void drawRightChevron(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 1, cy - 3, cx, cy - 2, color);
        ctx.fill(cx, cy - 2, cx + 1, cy - 1, color);
        ctx.fill(cx + 1, cy - 1, cx + 2, cy, color);
        ctx.fill(cx + 2, cy, cx + 3, cy + 1, color);
        ctx.fill(cx + 1, cy + 1, cx + 2, cy + 2, color);
        ctx.fill(cx, cy + 2, cx + 1, cy + 3, color);
        ctx.fill(cx - 1, cy + 3, cx, cy + 4, color);
    }

    public static void drawSearchIcon(DrawContext ctx, int cx, int cy, int color) {
        ctx.fill(cx - 2, cy - 3, cx + 1, cy - 2, color);
        ctx.fill(cx - 2, cy + 1, cx + 1, cy + 2, color);
        ctx.fill(cx - 3, cy - 2, cx - 2, cy + 1, color);
        ctx.fill(cx + 1, cy - 2, cx + 2, cy + 1, color);
        ctx.fill(cx + 1, cy + 1, cx + 2, cy + 2, color);
        ctx.fill(cx + 2, cy + 2, cx + 4, cy + 3, color);
        ctx.fill(cx + 3, cy + 3, cx + 4, cy + 4, color);
    }

    public static void drawGlassPanel(
        DrawContext ctx, int x, int y, int w, int h,
        int topColor, int botColor, int extrudeColor, int rimColor, int haloColor, int depth, boolean sheen
    ) {
        drawGlassPanelAlpha(ctx, x, y, w, h, topColor, botColor, extrudeColor, rimColor, haloColor, depth, sheen, 1.0f);
    }

    public static void drawGlassPanelAlpha(
        DrawContext ctx, int x, int y, int w, int h,
        int topColor, int botColor, int extrudeColor, int rimColor, int haloColor, int depth, boolean sheen, float opacity
    ) {
        float op = Math.max(0.0f, Math.min(1.0f, opacity));
        if (op <= 0.01f) return;
        if (((haloColor >>> 24) & 0xFF) > 12) {
            drawSoftGlowBorder(ctx, x, y, w, h, 5, scaleAlpha(haloColor, op), 2);
        }
        drawRoundedRect(ctx, x, y, w, h, 5, topColor, botColor, rimColor, op);
    }

    public static void draw3DPanel(DrawContext ctx, int x, int y, int w, int h, int fill, int extrude, int border, int depth) {
        drawRoundedRect(ctx, x, y, w, h, 5, fill, darken(fill, 0.76f), border, 1.0f);
    }

    public static void drawMiniFace(DrawContext ctx, int x, int y, int size) {
        int px = Math.max(1, size / 8);
        int s = px * 8;
        drawRoundedRect(ctx, x - 1, y - 1, s + 2, s + 2, 2, 0x44FFFFFF, 0x22FFFFFF, 0x55FFFFFF, 1.0f);
        ctx.fill(x, y, x + s, y + s, 0xFFD9A077);
        ctx.fill(x, y, x + s, y + px * 2, 0xFF4A2E1B);
        ctx.fill(x, y + px * 2, x + px, y + px * 3, 0xFF4A2E1B);
        ctx.fill(x + s - px, y + px * 2, x + s, y + px * 3, 0xFF4A2E1B);
        ctx.fill(x + px, y + px * 4, x + px * 2, y + px * 5, 0xFFFFFFFF);
        ctx.fill(x + px * 2, y + px * 4, x + px * 3, y + px * 5, 0xFF2B3A67);
        ctx.fill(x + px * 5, y + px * 4, x + px * 6, y + px * 5, 0xFF2B3A67);
        ctx.fill(x + px * 6, y + px * 4, x + px * 7, y + px * 5, 0xFFFFFFFF);
        ctx.fill(x + px * 3, y + px * 5, x + px * 5, y + px * 6, 0xFFB87F56);
        ctx.fill(x + px * 2, y + px * 6, x + px * 6, y + px * 7, 0xFF6E3B24);
    }

    public static void drawAvatarWithDot(DrawContext ctx, int x, int y, int size, boolean online) {
        drawMiniFace(ctx, x, y, size);
        int s = Math.max(1, size / 8) * 8;
        if (online) {
            drawGlowCircle(ctx, x + s, y + s, 3, 0xFF0A0A12);
            drawGlowCircle(ctx, x + s, y + s, 2, 0xFF34D399);
        }
    }

    public static void drawPlayerBadge(DrawContext ctx, TextRenderer tr, int x, int y, String username) {
        String safe = (username == null || username.isEmpty()) ? "Gracz" : username;
        if (safe.length() > 14) safe = safe.substring(0, 14);
        int w = 22 + tr.getWidth(safe) + 8;
        drawCapsule(ctx, x, y, w, 18, OBS_TOP, OBS_BOT, OBS_LINE_HOVER, 0.92f);
        drawAvatarWithDot(ctx, x + 6, y + 5, 8, true);
        ctx.drawTextWithShadow(tr, safe, x + 19, y + 5, TEXT_MAIN);
    }

    public static void drawKeycapBadge(DrawContext ctx, TextRenderer tr, int x, int y, String label) {
        int w = tr.getWidth(label) + 12;
        drawRoundedRect(ctx, x, y, w, 15, 4, 0xCC12131C, 0xDC0B0C12, 0x33FFFFFF, 1.0f);
        ctx.drawTextWithShadow(tr, label, x + 6, y + 4, TEXT_MUTED);
    }

    public static void drawChip3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        int valW = tr.getWidth(value);
        int w = 12 + labelW + valW;
        drawRoundedRect(ctx, x, y, w, 15, 4, 0xCC10111A, 0xDC08090F, 0x38C4B5FD, 1.0f);
        int tx = x + 6;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, 0xFFC4B5FD);
            tx += labelW;
        }
        ctx.drawTextWithShadow(tr, value, tx, y + 4, TEXT_MAIN);
    }

    public static void drawIcon(DrawContext ctx, int iconId, int cx, int cy, int color) {
        switch (iconId) {
            case ICON_PLAY -> {
                ctx.fill(cx - 2, cy - 4, cx - 1, cy + 4, color);
                ctx.fill(cx - 1, cy - 3, cx, cy + 3, color);
                ctx.fill(cx, cy - 2, cx + 1, cy + 2, color);
                ctx.fill(cx + 1, cy - 1, cx + 2, cy + 1, color);
                ctx.fill(cx + 2, cy, cx + 3, cy + 1, color);
            }
            case ICON_GLOBE -> {
                ctx.fill(cx - 2, cy - 4, cx + 3, cy - 3, color);
                ctx.fill(cx - 2, cy + 3, cx + 3, cy + 4, color);
                ctx.fill(cx - 4, cy - 2, cx - 3, cy + 2, color);
                ctx.fill(cx + 3, cy - 2, cx + 4, cy + 2, color);
                ctx.fill(cx - 3, cy - 3, cx - 2, cy - 2, color);
                ctx.fill(cx + 2, cy - 3, cx + 3, cy - 2, color);
                ctx.fill(cx - 3, cy + 2, cx - 2, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
                ctx.fill(cx - 3, cy, cx + 4, cy + 1, color);
                ctx.fill(cx, cy - 3, cx + 1, cy + 3, color);
            }
            case ICON_GEAR -> {
                ctx.fill(cx - 1, cy - 4, cx + 2, cy - 3, color);
                ctx.fill(cx - 1, cy + 4, cx + 2, cy + 5, color);
                ctx.fill(cx - 4, cy - 1, cx - 3, cy + 2, color);
                ctx.fill(cx + 4, cy - 1, cx + 5, cy + 2, color);
                ctx.fill(cx - 3, cy - 3, cx + 4, cy + 4, color);
                ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF0E0F16);
            }
            case ICON_GRID -> {
                for (int r = -1; r <= 1; r++) {
                    for (int c = -1; c <= 1; c++) {
                        int gx = cx + c * 3;
                        int gy = cy + r * 3;
                        ctx.fill(gx - 1, gy - 1, gx + 1, gy + 1, color);
                    }
                }
            }
            case ICON_POWER -> {
                ctx.fill(cx, cy - 4, cx + 1, cy + 1, color);
                ctx.fill(cx - 3, cy - 2, cx - 2, cy + 2, color);
                ctx.fill(cx + 3, cy - 2, cx + 4, cy + 2, color);
                ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
                ctx.fill(cx - 1, cy + 3, cx + 2, cy + 4, color);
            }
            case ICON_USER -> {
                ctx.fill(cx - 1, cy - 4, cx + 2, cy - 1, color);
                ctx.fill(cx - 2, cy - 3, cx + 3, cy - 2, color);
                ctx.fill(cx - 3, cy + 1, cx + 4, cy + 4, color);
                ctx.fill(cx - 2, cy, cx + 3, cy + 1, color);
            }
            case ICON_FPS -> {
                ctx.fill(cx - 4, cy - 3, cx + 4, cy - 1, color);
                ctx.fill(cx - 4, cy - 1, cx - 3, cy + 4, color);
                ctx.fill(cx + 3, cy - 1, cx + 4, cy + 4, color);
                ctx.fill(cx - 4, cy + 3, cx + 4, cy + 4, color);
                ctx.fill(cx - 2, cy + 1, cx - 1, cy + 3, color);
                ctx.fill(cx, cy, cx + 1, cy + 3, color);
                ctx.fill(cx + 2, cy - 1, cx + 3, cy + 3, color);
            }
            case ICON_XYZ -> {
                ctx.fill(cx - 4, cy, cx + 5, cy + 1, color);
                ctx.fill(cx, cy - 4, cx + 1, cy + 5, color);
                ctx.fill(cx - 1, cy - 3, cx + 2, cy - 2, color);
                ctx.fill(cx - 1, cy + 3, cx + 2, cy + 4, color);
                ctx.fill(cx - 3, cy - 1, cx - 2, cy + 2, color);
                ctx.fill(cx + 3, cy - 1, cx + 4, cy + 2, color);
            }
            case ICON_KEYS -> {
                ctx.fill(cx - 4, cy - 2, cx + 5, cy - 1, color);
                ctx.fill(cx - 4, cy + 2, cx + 5, cy + 3, color);
                ctx.fill(cx - 4, cy - 2, cx - 3, cy + 3, color);
                ctx.fill(cx + 4, cy - 2, cx + 5, cy + 3, color);
                ctx.fill(cx - 2, cy, cx - 1, cy + 1, color);
                ctx.fill(cx, cy, cx + 1, cy + 1, color);
                ctx.fill(cx + 2, cy, cx + 3, cy + 1, color);
            }
            case ICON_PING -> {
                ctx.fill(cx - 4, cy + 2, cx - 2, cy + 4, color);
                ctx.fill(cx - 1, cy, cx + 1, cy + 4, color);
                ctx.fill(cx + 2, cy - 2, cx + 4, cy + 4, color);
            }
            case ICON_CLOCK -> {
                ctx.fill(cx - 2, cy - 4, cx + 3, cy - 3, color);
                ctx.fill(cx - 2, cy + 3, cx + 3, cy + 4, color);
                ctx.fill(cx - 4, cy - 2, cx - 3, cy + 3, color);
                ctx.fill(cx + 3, cy - 2, cx + 4, cy + 3, color);
                ctx.fill(cx, cy - 2, cx + 1, cy + 1, color);
                ctx.fill(cx, cy, cx + 3, cy + 1, color);
            }
            case ICON_ARMOR -> {
                ctx.fill(cx - 4, cy - 3, cx - 1, cy - 1, color);
                ctx.fill(cx + 1, cy - 3, cx + 4, cy - 1, color);
                ctx.fill(cx - 2, cy - 2, cx + 2, cy + 4, color);
                ctx.fill(cx - 3, cy - 1, cx + 3, cy + 2, color);
            }
            case ICON_CPS -> {
                ctx.fill(cx - 4, cy - 3, cx - 2, cy - 2, color);
                ctx.fill(cx - 4, cy - 3, cx - 3, cy + 4, color);
                ctx.fill(cx - 4, cy + 3, cx - 2, cy + 4, color);
                ctx.fill(cx + 2, cy - 3, cx + 4, cy - 2, color);
                ctx.fill(cx + 3, cy - 3, cx + 4, cy + 4, color);
                ctx.fill(cx + 2, cy + 3, cx + 4, cy + 4, color);
            }
            case ICON_SPRINT -> {
                ctx.fill(cx, cy - 4, cx + 2, cy - 1, color);
                ctx.fill(cx - 2, cy - 1, cx + 3, cy + 1, color);
                ctx.fill(cx - 1, cy + 1, cx + 1, cy + 4, color);
            }
            case ICON_ZOOM -> {
                ctx.fill(cx - 3, cy - 3, cx + 1, cy + 1, color);
                ctx.fill(cx - 2, cy - 2, cx, cy, 0xFF0E0F16);
                ctx.fill(cx + 1, cy + 1, cx + 3, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 4, cy + 4, color);
            }
            case ICON_POTIONS -> {
                ctx.fill(cx, cy - 4, cx + 1, cy + 5, color);
                ctx.fill(cx - 4, cy, cx + 5, cy + 1, color);
                ctx.fill(cx - 2, cy - 2, cx - 1, cy - 1, color);
                ctx.fill(cx + 2, cy - 2, cx + 3, cy - 1, color);
                ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
            }
            case ICON_BIOME -> {
                ctx.fill(cx - 4, cy + 3, cx + 5, cy + 4, color);
                ctx.fill(cx - 3, cy + 1, cx + 1, cy + 3, color);
                ctx.fill(cx - 2, cy - 1, cx, cy + 1, color);
                ctx.fill(cx + 1, cy, cx + 4, cy + 3, color);
                ctx.fill(cx + 2, cy - 2, cx + 3, cy, color);
            }
            case ICON_CROSSHAIR -> {
                ctx.fill(cx - 4, cy, cx + 5, cy + 1, color);
                ctx.fill(cx, cy - 4, cx + 1, cy + 5, color);
                ctx.fill(cx - 2, cy - 2, cx - 1, cy - 1, color);
                ctx.fill(cx + 2, cy - 2, cx + 3, cy - 1, color);
                ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
            }
            default -> {}
        }
    }

    public enum Style {
        PRIMARY,
        GLASS,
        DANGER,
        ICON
    }

    /** Crisp Obsidian Crystal 2.0 architectural button with magnetic hover wipe. */
    public static final class VoidCapsuleButton extends ClickableWidget {
        private final Style style;
        private final Runnable onPress;
        private final int iconId;
        private final int cornerRadius;
        private float hoverAnim = 0.0f;
        private float pressAnim = 0.0f;

        public VoidCapsuleButton(int x, int y, int width, int height, Text message, Style style, int iconId, Runnable onPress) {
            this(x, y, width, height, message, style, iconId, Math.min(6, height / 2), onPress);
        }

        public VoidCapsuleButton(int x, int y, int width, int height, Text message, Style style, int iconId, int cornerRadius, Runnable onPress) {
            super(x, y, width, height, message);
            this.style = style;
            this.iconId = iconId;
            this.cornerRadius = cornerRadius;
            this.onPress = onPress;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean hovered = this.isHovered();
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.24f;
            pressAnim *= 0.74f;
            if (pressAnim < 0.01f) pressAnim = 0.0f;

            float stagger = ((getY() % 240) / 48.0f) + ((getX() % 220) / 140.0f);
            float gp = genieProgress(stagger * 0.35f);
            float lift = (1.0f - gp) * 6.0f + pressAnim * 1.0f - hoverAnim * 0.7f;
            int rx = getX();
            int ry = getY() + Math.round(lift);
            int rw = getWidth();
            int rh = getHeight();
            int rad = Math.min(cornerRadius, rh / 2);
            float op = Math.max(0.06f, gp);

            int top, bot, rim, textCol;
            boolean shadow;
            if (style == Style.PRIMARY) {
                top = lerpArgb(0xFFF6F5FF, 0xFFFFFFFF, hoverAnim);
                bot = lerpArgb(0xFFDAD5FA, 0xFFEDE9FE, hoverAnim);
                rim = 0xFFFFFFFF;
                textCol = INK_DARK;
                shadow = false;
            } else if (style == Style.DANGER) {
                top = lerpArgb(0xC02A1219, 0xE6461A26, hoverAnim);
                bot = lerpArgb(0xD0190A0F, 0xEE2B0E17, hoverAnim);
                rim = lerpArgb(0x55FB7185, 0xD8FB7185, hoverAnim);
                textCol = lerpArgb(0xFFFCA5A5, 0xFFFFFFFF, hoverAnim);
                shadow = true;
            } else {
                top = lerpArgb(0xB812131C, 0xE41F2233, hoverAnim);
                bot = lerpArgb(0xCC0A0B11, 0xEE131521, hoverAnim);
                rim = lerpArgb(0x28FFFFFF, 0x80C4B5FD, hoverAnim);
                textCol = lerpArgb(0xFFD8DAEA, 0xFFFFFFFF, hoverAnim);
                shadow = true;
            }

            if (style == Style.PRIMARY) {
                drawSoftGlowBorder(ctx, rx, ry, rw, rh, rad, (Math.round((32.0f + 34.0f * hoverAnim) * op) << 24) | 0xC4B5FD, 3);
            } else if (hoverAnim > 0.06f) {
                int gc = style == Style.DANGER ? 0xFB7185 : 0xA78BFA;
                drawSoftGlowBorder(ctx, rx, ry, rw, rh, rad, (Math.round(38.0f * hoverAnim * op) << 24) | gc, 2);
            }

            drawRoundedRect(ctx, rx, ry, rw, rh, rad, top, bot, rim, op);

            if (gp > 0.65f) {
                float cyc = (float) ((animTime() * 0.20 + (getX() + getY()) * 0.002) % 1.0);
                if (style == Style.PRIMARY && cyc < 0.34f) {
                    drawShimmerSweep(ctx, rx, ry, rw, rh, rad, cyc / 0.34f, 0.72f * op);
                } else if (hoverAnim > 0.08f) {
                    float hs = (float) ((animTime() * 0.75 + getY() * 0.01) % 1.25) - 0.12f;
                    drawShimmerSweep(ctx, rx, ry, rw, rh, rad, hs, hoverAnim * 0.55f * op);
                }
            }

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconCol = style == Style.PRIMARY ? INK_DARK : lerpArgb(style == Style.DANGER ? 0xFFFB7185 : 0xFFB7BCD4, 0xFFFFFFFF, hoverAnim);
            int tf = scaleAlpha(textCol, op);
            int ifc = scaleAlpha(iconCol, op);

            if (style == Style.ICON || label.isEmpty()) {
                if (iconId != ICON_NONE) drawIcon(ctx, iconId, rx + rw / 2, ry + rh / 2, ifc);
                return;
            }
            int gap = iconId != ICON_NONE ? 12 : 0;
            int totalW = tr.getWidth(label) + gap;
            int tx = rx + (rw - totalW) / 2;
            int ty = ry + (rh - tr.fontHeight) / 2 + 1;
            if (iconId != ICON_NONE) {
                drawIcon(ctx, iconId, tx + 3, ry + rh / 2, ifc);
                tx += gap;
            }
            if (shadow) ctx.drawTextWithShadow(tr, label, tx, ty, tf);
            else ctx.drawText(tr, label, tx, ty, tf, false);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            this.pressAnim = 1.0f;
            if (this.active && this.onPress != null) this.onPress.run();
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    /** Sleek Obsidian Crystal 2.0 action button (kept API-compatible with Void3DButton). */
    public static final class Void3DButton extends ClickableWidget {
        private final Style style;
        private final Runnable onPress;
        private final float phase;
        private final int iconId;
        private float hoverAnim = 0.0f;
        private float pressAnim = 0.0f;

        public Void3DButton(int x, int y, int width, int height, Text message, Style style, float phase, Runnable onPress) {
            this(x, y, width, height, message, style, phase, ICON_NONE, onPress);
        }

        public Void3DButton(int x, int y, int width, int height, Text message, Style style, float phase, int iconId, Runnable onPress) {
            super(x, y, width, height, message);
            this.style = style;
            this.phase = phase;
            this.iconId = iconId;
            this.onPress = onPress;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean hovered = this.isHovered();
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.24f;
            pressAnim *= 0.74f;
            if (pressAnim < 0.01f) pressAnim = 0.0f;

            float gp = genieProgress(phase * 0.25f);
            int rx = getX();
            int ry = getY() + Math.round((1.0f - gp) * 7.0f - hoverAnim * 1.0f + pressAnim * 1.0f);
            int rw = getWidth();
            int rh = getHeight();
            float op = Math.max(0.06f, gp);

            int top, bot, rim, textCol;
            boolean shadow;
            if (style == Style.PRIMARY) {
                top = lerpArgb(PEARL_TOP, 0xFFFFFFFF, hoverAnim);
                bot = lerpArgb(0xFFDAD5FA, 0xFFEDE9FE, hoverAnim);
                rim = 0xFFFFFFFF;
                textCol = INK_DARK;
                shadow = false;
            } else if (style == Style.DANGER) {
                top = lerpArgb(DANGER_TOP, DANGER_TOP_HOVER, hoverAnim);
                bot = lerpArgb(DANGER_BOT, DANGER_BOT_HOVER, hoverAnim);
                rim = lerpArgb(DANGER_RIM, 0xFFFFA8B8, hoverAnim);
                textCol = lerpArgb(0xFFFCA5A5, 0xFFFFFFFF, hoverAnim);
                shadow = true;
            } else {
                top = lerpArgb(OBS_CARD, OBS_CARD_HOVER, hoverAnim);
                bot = lerpArgb(0xD80A0B12, 0xEA121420, hoverAnim);
                rim = lerpArgb(OBS_LINE, 0x88C4B5FD, hoverAnim);
                textCol = lerpArgb(0xFFD6DAE9, 0xFFFFFFFF, hoverAnim);
                shadow = true;
            }

            if (style == Style.PRIMARY || hoverAnim > 0.08f) {
                int gc = style == Style.DANGER ? 0xFB7185 : 0xA78BFA;
                int ga = Math.round(((style == Style.PRIMARY) ? (30 + 30 * hoverAnim) : (36 * hoverAnim)) * op);
                if (ga > 2) drawSoftGlowBorder(ctx, rx, ry, rw, rh, 6, (ga << 24) | gc, 2);
            }
            drawRoundedRect(ctx, rx, ry, rw, rh, 6, top, bot, rim, op);
            if (hoverAnim > 0.08f && gp > 0.65f) {
                float hs = (float) ((animTime() * 0.72 + phase * 0.25) % 1.25) - 0.12f;
                drawShimmerSweep(ctx, rx, ry, rw, rh, 6, hs, hoverAnim * 0.52f * op);
            }

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconCol = style == Style.PRIMARY ? INK_DARK : lerpArgb(style == Style.DANGER ? 0xFFFB7185 : 0xFFB0B5CE, 0xFFFFFFFF, hoverAnim);

            if (style == Style.ICON || label.isEmpty()) {
                if (iconId != ICON_NONE) drawIcon(ctx, iconId, rx + rw / 2, ry + rh / 2, scaleAlpha(iconCol, op));
                return;
            }
            if (rh >= 36 && iconId != ICON_NONE) {
                // Stacked modern tile layout for big square dashboard tiles
                drawIcon(ctx, iconId, rx + rw / 2, ry + rh / 2 - 6, scaleAlpha(iconCol, op));
                int tx = rx + (rw - tr.getWidth(label)) / 2;
                int ty = ry + rh / 2 + 5;
                if (shadow) ctx.drawTextWithShadow(tr, label, tx, ty, scaleAlpha(textCol, op));
                else ctx.drawText(tr, label, tx, ty, scaleAlpha(textCol, op), false);
                return;
            }
            int gap = iconId != ICON_NONE ? 12 : 0;
            int totalW = tr.getWidth(label) + gap;
            int sx = rx + (rw - totalW) / 2;
            int sy = ry + (rh - tr.fontHeight) / 2 + 1;
            if (iconId != ICON_NONE) {
                drawIcon(ctx, iconId, sx + 3, ry + rh / 2, scaleAlpha(iconCol, op));
                sx += gap;
            }
            if (shadow) ctx.drawTextWithShadow(tr, label, sx, sy, scaleAlpha(textCol, op));
            else ctx.drawText(tr, label, sx, sy, scaleAlpha(textCol, op), false);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            this.pressAnim = 1.0f;
            if (this.active && this.onPress != null) this.onPress.run();
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    /** Sleek Obsidian Crystal 2.0 toggle card (API-compatible with Void3DToggleCard). */
    public static final class Void3DToggleCard extends ClickableWidget {
        private final String title;
        private final int iconId;
        private final float phase;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;
        private float hoverAnim = 0.0f;
        private float toggleAnim;

        public Void3DToggleCard(
            int x, int y, int width, int height, String title, int iconId, float phase,
            java.util.function.BooleanSupplier getter, java.util.function.Consumer<Boolean> setter
        ) {
            super(x, y, width, height, Text.literal(title));
            this.title = title;
            this.iconId = iconId;
            this.phase = phase;
            this.getter = getter;
            this.setter = setter;
            this.toggleAnim = getter.getAsBoolean() ? 1.0f : 0.0f;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean on = getter.getAsBoolean();
            boolean hovered = this.isHovered();
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.24f;
            toggleAnim += ((on ? 1.0f : 0.0f) - toggleAnim) * 0.26f;

            float gp = genieProgress(phase * 0.22f);
            int rx = getX();
            int ry = getY() + Math.round((1.0f - gp) * 6.0f - hoverAnim * 0.8f);
            int rw = getWidth();
            int rh = getHeight();
            float op = Math.max(0.06f, gp);

            int top = lerpArgb(lerpArgb(0xC0101119, 0xD81A1829, toggleAnim), 0xE6222336, hoverAnim * 0.7f);
            int bot = lerpArgb(lerpArgb(0xCC090A10, 0xE2100F1B, toggleAnim), 0xEE141522, hoverAnim * 0.7f);
            int rim = lerpArgb(lerpArgb(0x22FFFFFF, 0x66C4B5FD, toggleAnim), 0xB8EDE9FE, hoverAnim);
            drawRoundedRect(ctx, rx, ry, rw, rh, 6, top, bot, rim, op);
            if (toggleAnim > 0.15f) {
                drawActiveRail(ctx, rx + 1, ry + 5, rh - 10);
            }
            if (hoverAnim > 0.08f && gp > 0.65f) {
                float hs = (float) ((animTime() * 0.65 + phase * 0.2) % 1.3) - 0.15f;
                drawShimmerSweep(ctx, rx, ry, rw, rh, 6, hs, hoverAnim * 0.45f * op);
            }

            boolean compact = rw < 110;
            drawIcon(ctx, iconId, rx + (compact ? 11 : 14), ry + rh / 2, lerpArgb(TEXT_DIM, 0xFFE9D5FF, Math.max(toggleAnim, hoverAnim * 0.6f)));
            int sw = compact ? 18 : 22, sh = compact ? 10 : 12;
            int sx = rx + rw - sw - (compact ? 6 : 8);
            drawAnimatedToggle(ctx, sx, ry + (rh - sh) / 2, sw, sh, toggleAnim);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int tx = rx + (compact ? 20 : 25);
            int maxW = Math.max(20, sx - tx - 4);
            float tScale = tr.getWidth(title) > maxW ? Math.max(0.72f, maxW / (float) tr.getWidth(title)) : 1.0f;
            int ty = ry + Math.round((rh - tr.fontHeight * tScale) / 2.0f) + 1;
            drawScaledText(ctx, tr, title, tx, ty, tScale, lerpArgb(TEXT_MUTED, TEXT_MAIN, Math.max(toggleAnim, hoverAnim * 0.7f)), true);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            setter.accept(!getter.getAsBoolean());
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    /** Sleek Bento HUD Module card with glowing left active indicator & slim switch. */
    public static final class VoidHudCard extends ClickableWidget {
        private final String label;
        private final int iconId;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;
        private float hoverAnim = 0.0f;
        private float toggleAnim;
        private float pressAnim = 0.0f;

        public VoidHudCard(
            int x, int y, int width, int height, String label, int iconId,
            java.util.function.BooleanSupplier getter, java.util.function.Consumer<Boolean> setter
        ) {
            super(x, y, width, height, Text.literal(label));
            this.label = label;
            this.iconId = iconId;
            this.getter = getter;
            this.setter = setter;
            this.toggleAnim = getter.getAsBoolean() ? 1.0f : 0.0f;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean on = getter.getAsBoolean();
            boolean hov = this.isHovered();
            hoverAnim += ((hov ? 1.0f : 0.0f) - hoverAnim) * 0.24f;
            toggleAnim += ((on ? 1.0f : 0.0f) - toggleAnim) * 0.25f;
            pressAnim *= 0.74f;

            float stagger = ((getY() % 180) / 36.0f) + ((getX() % 240) / 110.0f);
            float gp = genieProgress(stagger * 0.3f);
            int rx = getX();
            int ry = getY() + Math.round((1.0f - gp) * 7.0f - hoverAnim * 1.0f + pressAnim * 1.0f);
            int rw = getWidth();
            int rh = getHeight();
            float op = Math.max(0.06f, gp);

            int top = lerpArgb(lerpArgb(0xC011121B, 0xDC1C182D, toggleAnim), 0xE824213A, hoverAnim * 0.8f);
            int bot = lerpArgb(lerpArgb(0xCC0A0B11, 0xE6110F1D, toggleAnim), 0xF0151326, hoverAnim * 0.8f);
            int rim = lerpArgb(lerpArgb(0x22FFFFFF, 0x70C4B5FD, toggleAnim), 0xCCF5F3FF, hoverAnim);

            if (toggleAnim > 0.1f || hoverAnim > 0.1f) {
                int ga = Math.round((20.0f * toggleAnim + 28.0f * hoverAnim) * op);
                if (ga > 2) drawSoftGlowBorder(ctx, rx, ry, rw, rh, 6, (ga << 24) | 0xA78BFA, 2);
            }
            drawRoundedRect(ctx, rx, ry, rw, rh, 6, top, bot, rim, op);
            if (toggleAnim > 0.2f) {
                drawActiveRail(ctx, rx + 1, ry + 6, rh - 12);
            }
            if (hoverAnim > 0.08f && gp > 0.6f) {
                float hs = (float) ((animTime() * 0.72 + (getX() + getY()) * 0.004) % 1.3) - 0.15f;
                drawShimmerSweep(ctx, rx, ry, rw, rh, 6, hs, hoverAnim * 0.5f * op);
            }

            // Icon top-left, slim switch top-right, crisp name + ON/OFF micro dot bottom
            drawIcon(ctx, iconId, rx + 13, ry + 13, scaleAlpha(lerpArgb(TEXT_DIM, 0xFFF3EEFF, Math.max(toggleAnim, hoverAnim * 0.7f)), op));
            int sw = Math.min(22, Math.max(16, rw / 3));
            drawAnimatedToggle(ctx, rx + rw - sw - 6, ry + 8, sw, 10, toggleAnim);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int ty = ry + rh - tr.fontHeight - 6;
            ctx.drawTextWithShadow(tr, label, rx + 8, ty, scaleAlpha(lerpArgb(TEXT_MUTED, TEXT_MAIN, Math.max(toggleAnim, hoverAnim * 0.7f)), op));
            // Tiny emerald/slate status dot bottom-right
            int dotCol = lerpArgb(0xFF475569, 0xFF34D399, toggleAnim);
            ctx.fill(rx + rw - 10, ty + 2, rx + rw - 7, ty + 5, scaleAlpha(dotCol, op));
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            this.pressAnim = 1.0f;
            setter.accept(!getter.getAsBoolean());
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}
