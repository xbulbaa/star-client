package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * Rounded beveled frosted amethyst glass 3D widgets matching the Ametyst launcher theme:
 * outer lavender glow halo, diagonal specular glass sheen, crisp amethyst rims, vector icons,
 * and smooth rounded pill toggle switches.
 */
public final class VoidWidgets {
    // Frosted obsidian-plum glass colors
    public static final int VOID_TOP = 0xD81A1229;
    public static final int VOID_BOT = 0xE60D0916;
    public static final int VOID_TOP_HOVER = 0xE8281B3F;
    public static final int VOID_BOT_HOVER = 0xF0140E22;
    public static final int VOID_RIM = 0x99C4B5FD;
    public static final int VOID_RIM_BRIGHT = 0xFFEDE9FE;
    public static final int VOID_HALO = 0x26A78BFA;
    public static final int VOID_HALO_HOVER = 0x45C4B5FD;
    public static final int VOID_EXTRUDE = 0xF207040C;

    // Primary luminous amethyst button colors
    public static final int CYAN_TOP = 0xFFE6DCFF;
    public static final int CYAN_BOT = 0xFFA78BFA;
    public static final int CYAN_TOP_HOVER = 0xFFF3EEFF;
    public static final int CYAN_BOT_HOVER = 0xFFC4B5FD;
    public static final int CYAN_EXTRUDE = 0xF25B319C;
    public static final int CYAN_DARK_TEXT = 0xFF110B20;

    // Rose danger button colors
    public static final int DANGER_TOP = 0xDE431325;
    public static final int DANGER_BOT = 0xEB1D0711;
    public static final int DANGER_TOP_HOVER = 0xEB5B1B33;
    public static final int DANGER_BOT_HOVER = 0xF2290A17;
    public static final int DANGER_RIM = 0xAAFB7185;
    public static final int DANGER_EXTRUDE = 0xF215040A;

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

    /**
     * Smooth 0.0 -> 1.0 macOS Genie suction progress over ~340ms after opening any GUI.
     */
    public static float genieProgress(float staggerDelay) {
        if (!VoidClientMod.CONFIG.genieAnimations) return 1.0f;
        float elapsed = (System.currentTimeMillis() - screenOpenedAt) / 1000.0f - staggerDelay * 0.05f;
        if (elapsed <= 0f) return 0.0f;
        float t = Math.min(1.0f, elapsed / 0.34f);
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv * inv;
    }

    public static int floatOffset(float phase, float amplitude) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        return (int) Math.round(Math.sin(t * 2.0 + phase) * amplitude);
    }

    public static void drawScaledText(DrawContext ctx, TextRenderer tr, String text, int x, int y, float scale, int color, boolean shadow) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) x, (float) y, 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        if (shadow) {
            ctx.drawTextWithShadow(tr, text, 0, 0, color);
        } else {
            ctx.drawText(tr, text, 0, 0, color, false);
        }
        ctx.getMatrices().pop();
    }

    public static void drawScaledCenteredText(DrawContext ctx, TextRenderer tr, String text, int centerX, int y, float scale, int color, boolean shadow) {
        int drawW = Math.round(tr.getWidth(text) * scale);
        drawScaledText(ctx, tr, text, centerX - drawW / 2, y, scale, color, shadow);
    }

    /**
     * Draw a rounded glass panel with outer glow halo, vertical gradient, diagonal glass sheen,
     * 3D bottom bevel lip, and bright crisp perimeter rim.
     */
    public static void drawGlassPanel(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h,
        int topColor,
        int botColor,
        int extrudeColor,
        int rimColor,
        int haloColor,
        int depth,
        boolean sheen
    ) {
        drawGlassPanelAlpha(ctx, x, y, w, h, topColor, botColor, extrudeColor, rimColor, haloColor, depth, sheen, 1.0f);
    }

    public static void drawGlassPanelAlpha(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h,
        int topColor,
        int botColor,
        int extrudeColor,
        int rimColor,
        int haloColor,
        int depth,
        boolean sheen,
        float opacity
    ) {
        float op = Math.max(0.0f, Math.min(1.0f, opacity));
        if (op <= 0.01f) return;
        topColor = scaleAlpha(topColor, op);
        botColor = scaleAlpha(botColor, op);
        extrudeColor = scaleAlpha(extrudeColor, op);
        rimColor = scaleAlpha(rimColor, Math.min(1.0f, op * 1.1f));
        haloColor = scaleAlpha(haloColor, op);

        // Soft drop shadow underneath
        ctx.fill(x + 3, y + h + depth + 1, x + w - 3, y + h + depth + 4, scaleAlpha(0x4A000000, op));
        // Subtle glowing perimeter halo
        ctx.fill(x + 1, y - 1, x + w - 1, y, haloColor);
        ctx.fill(x + 1, y + h + depth, x + w - 1, y + h + depth + 1, haloColor);
        ctx.fill(x - 1, y + 2, x, y + h + depth - 1, haloColor);
        ctx.fill(x + w, y + 2, x + w + 1, y + h + depth - 1, haloColor);

        // 3D beveled bottom lip
        if (depth > 0) {
            ctx.fill(x + 2, y + h - 1, x + w - 2, y + h + depth, extrudeColor);
            ctx.fill(x + 1, y + h - 2, x + 2, y + h + depth - 1, extrudeColor);
            ctx.fill(x + w - 2, y + h - 2, x + w - 1, y + h + depth - 1, extrudeColor);
            // Bottom lip specular line
            ctx.fill(x + 3, y + h + depth - 1, x + w - 3, y + h + depth, scaleAlpha(0x40000000, op));
        }

        // Rounded main body gradient (chamfered 3px corners)
        ctx.fillGradient(x + 2, y + 1, x + w - 2, y + h - 1, topColor, botColor);
        ctx.fill(x + 1, y + 2, x + 2, y + h - 2, blendMid(topColor, botColor));
        ctx.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, blendMid(topColor, botColor));

        // Subtle diagonal specular glass sheen (top-left reflection triangle)
        if (sheen && h >= 16 && w >= 28 && op >= 0.15f) {
            int bandH = Math.max(4, h - 6);
            int maxSpan = Math.min(w / 2 + 12, Math.max(14, w - 14));
            for (int row = 0; row < bandH; row++) {
                int span = maxSpan - (row * maxSpan) / Math.max(1, bandH + 6);
                if (span <= 2) break;
                int a = Math.round(Math.max(6, 26 - row * 22 / bandH) * op);
                if (a > 0) {
                    ctx.fill(x + 3, y + 2 + row, x + 3 + span, y + 3 + row, (a << 24) | 0xEDE9FE);
                }
            }
        }

        // Top glossy highlight edge inside rim
        ctx.fill(x + 3, y + 1, x + w - 3, y + 2, scaleAlpha(0x45EDE9FE, op));

        // Crisp rounded perimeter rim
        ctx.fill(x + 3, y, x + w - 3, y + 1, rimColor);
        ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, rimColor);
        ctx.fill(x, y + 3, x + 1, y + h - 3, rimColor);
        ctx.fill(x + w - 1, y + 3, x + w, y + h - 3, rimColor);
        // Rounded corner pixels
        ctx.fill(x + 1, y + 1, x + 3, y + 2, rimColor);
        ctx.fill(x + 1, y + 2, x + 2, y + 3, rimColor);
        ctx.fill(x + w - 3, y + 1, x + w - 1, y + 2, rimColor);
        ctx.fill(x + w - 2, y + 2, x + w - 1, y + 3, rimColor);
        ctx.fill(x + 1, y + h - 2, x + 3, y + h - 1, rimColor);
        ctx.fill(x + 1, y + h - 3, x + 2, y + h - 2, rimColor);
        ctx.fill(x + w - 3, y + h - 2, x + w - 1, y + h - 1, rimColor);
        ctx.fill(x + w - 2, y + h - 3, x + w - 1, y + h - 2, rimColor);
    }

    public static void draw3DPanel(DrawContext ctx, int x, int y, int w, int h, int fill, int extrude, int border, int depth) {
        drawGlassPanel(ctx, x, y, w, h, fill, darken(fill, 0.72f), extrude, border, 0x24A78BFA, depth, true);
    }

    public static int scaleAlpha(int color, float factor) {
        int a = Math.max(0, Math.min(255, Math.round(((color >>> 24) & 0xFF) * factor)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    private static int blendMid(int c1, int c2) {
        int a = (((c1 >>> 24) & 0xFF) + ((c2 >>> 24) & 0xFF)) / 2;
        int r = (((c1 >>> 16) & 0xFF) + ((c2 >>> 16) & 0xFF)) / 2;
        int g = (((c1 >>> 8) & 0xFF) + ((c2 >>> 8) & 0xFF)) / 2;
        int b = ((c1 & 0xFF) + (c2 & 0xFF)) / 2;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int darken(int color, float factor) {
        int a = (color >>> 24) & 0xFF;
        int r = Math.max(0, Math.min(255, Math.round(((color >>> 16) & 0xFF) * factor)));
        int g = Math.max(0, Math.min(255, Math.round(((color >>> 8) & 0xFF) * factor)));
        int b = Math.max(0, Math.min(255, Math.round((color & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void drawMiniFace(DrawContext ctx, int x, int y, int size) {
        int px = Math.max(1, size / 8);
        int s = px * 8;
        ctx.fill(x - 1, y - 1, x + s + 1, y + s + 1, 0x80C4B5FD);
        // Hair & skin (stylized Minecraft player head)
        ctx.fill(x, y, x + s, y + s, 0xFFD9A077);
        ctx.fill(x, y, x + s, y + px * 2, 0xFF4A2E1B);
        ctx.fill(x, y + px * 2, x + px, y + px * 3, 0xFF4A2E1B);
        ctx.fill(x + s - px, y + px * 2, x + s, y + px * 3, 0xFF4A2E1B);
        // Eyes
        ctx.fill(x + px, y + px * 4, x + px * 2, y + px * 5, 0xFFFFFFFF);
        ctx.fill(x + px * 2, y + px * 4, x + px * 3, y + px * 5, 0xFF2B3A67);
        ctx.fill(x + px * 5, y + px * 4, x + px * 6, y + px * 5, 0xFF2B3A67);
        ctx.fill(x + px * 6, y + px * 4, x + px * 7, y + px * 5, 0xFFFFFFFF);
        // Nose & mouth
        ctx.fill(x + px * 3, y + px * 5, x + px * 5, y + px * 6, 0xFFB87F56);
        ctx.fill(x + px * 2, y + px * 6, x + px * 6, y + px * 7, 0xFF6E3B24);
    }

    public static void drawPlayerBadge(DrawContext ctx, TextRenderer tr, int x, int y, String username) {
        String safe = (username == null || username.isEmpty()) ? "Gracz" : username;
        if (safe.length() > 14) safe = safe.substring(0, 14);
        int w = 22 + tr.getWidth(safe) + 8;
        int h = 18;
        drawGlassPanel(ctx, x, y, w, h, VOID_TOP, VOID_BOT, VOID_EXTRUDE, 0x80C4B5FD, 0x1EA78BFA, 2, true);
        drawMiniFace(ctx, x + 6, y + 5, 8);
        ctx.drawTextWithShadow(tr, safe, x + 19, y + 5, 0xFFF5F3FF);
    }

    public static void drawKeycapBadge(DrawContext ctx, TextRenderer tr, int x, int y, String label) {
        int w = tr.getWidth(label) + 12;
        int h = 15;
        drawGlassPanel(ctx, x, y, w, h, 0xC81A1228, 0xDC0D0916, VOID_EXTRUDE, 0x66A79CB8, 0x14000000, 1, false);
        ctx.drawTextWithShadow(tr, label, x + 6, y + 4, 0xFFE4DDF2);
    }

    public static void drawChip3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        int valW = tr.getWidth(value);
        int w = 12 + labelW + valW;
        int h = 15;
        drawGlassPanel(ctx, x, y, w, h, 0xC8171024, 0xDC0C0815, VOID_EXTRUDE, 0x70C4B5FD, 0x1AA78BFA, 1, false);
        int tx = x + 6;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, 0xFFD8CBFF);
            tx += labelW;
        }
        ctx.drawTextWithShadow(tr, value, tx, y + 4, 0xFFF8FAFC);
    }

    /**
     * Draw crisp vector icons inside Void Client cards & buttons (100% pure Java, no missing Unicode glyphs).
     */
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
                ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF140D22);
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
                ctx.fill(cx - 2, cy - 2, cx, cy, 0xFF140D22);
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
                ctx.fill(cx - 3, cy - 3, cx - 2, cy - 2, color);
            }
            case ICON_CROSSHAIR -> {
                ctx.fill(cx - 4, cy, cx + 5, cy + 1, color);
                ctx.fill(cx, cy - 4, cx + 1, cy + 5, color);
                ctx.fill(cx - 2, cy - 2, cx - 1, cy - 1, color);
                ctx.fill(cx + 2, cy - 2, cx + 3, cy - 1, color);
                ctx.fill(cx - 2, cy + 2, cx - 1, cy + 3, color);
                ctx.fill(cx + 2, cy + 2, cx + 3, cy + 3, color);
            }
            default -> {
            }
        }
    }

    public enum Style {
        PRIMARY,
        GLASS,
        DANGER,
        ICON
    }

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
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.22f;
            pressAnim *= 0.78f;
            if (pressAnim < 0.01f) pressAnim = 0.0f;

            float gp = genieProgress(phase * 0.22f);
            float genieInv = 1.0f - gp;
            int padX = Math.round(hoverAnim * 2.5f - pressAnim * 1.5f) - Math.round(genieInv * getWidth() * 0.22f);
            int padY = Math.round(hoverAnim * 1.5f - pressAnim * 1.0f) - Math.round(genieInv * getHeight() * 0.18f);
            int genieLift = Math.round(genieInv * 34.0f);
            int dy = floatOffset(phase, hovered ? 0.25f : 0.9f) - Math.round(hoverAnim * 1.5f - pressAnim * 1.5f) + genieLift;
            int depth = pressAnim > 0.2f ? 1 : (hovered ? 4 : 3);
            int rx = getX() - padX;
            int ry = getY() + dy - padY;
            int rw = Math.max(12, getWidth() + padX * 2);
            int rh = Math.max(10, getHeight() + padY * 2);

            int top, bot, extrude, rim, halo, textColor;
            boolean useShadow;
            if (style == Style.PRIMARY) {
                top = lerpArgb(CYAN_TOP, CYAN_TOP_HOVER, hoverAnim);
                bot = lerpArgb(CYAN_BOT, CYAN_BOT_HOVER, hoverAnim);
                extrude = CYAN_EXTRUDE;
                rim = lerpArgb(0xE6EDE9FE, 0xFFFFFFFF, hoverAnim);
                halo = lerpArgb(0x38C4B5FD, 0x62A78BFA, hoverAnim);
                textColor = CYAN_DARK_TEXT;
                useShadow = false;
            } else if (style == Style.DANGER) {
                top = lerpArgb(DANGER_TOP, DANGER_TOP_HOVER, hoverAnim);
                bot = lerpArgb(DANGER_BOT, DANGER_BOT_HOVER, hoverAnim);
                extrude = DANGER_EXTRUDE;
                rim = lerpArgb(DANGER_RIM, 0xFFFF99AA, hoverAnim);
                halo = lerpArgb(0x20FB7185, 0x48FB7185, hoverAnim);
                textColor = lerpArgb(0xFFFDE4E8, 0xFFFFFFFF, hoverAnim);
                useShadow = true;
            } else {
                top = lerpArgb(VOID_TOP, VOID_TOP_HOVER, hoverAnim);
                bot = lerpArgb(VOID_BOT, VOID_BOT_HOVER, hoverAnim);
                extrude = VOID_EXTRUDE;
                rim = lerpArgb(VOID_RIM, VOID_RIM_BRIGHT, hoverAnim);
                halo = lerpArgb(VOID_HALO, VOID_HALO_HOVER, hoverAnim);
                textColor = lerpArgb(0xFFE2DAF2, 0xFFFFFFFF, hoverAnim);
                useShadow = true;
            }

            float btnOp = ((style == Style.PRIMARY) ? Math.max(0.55f, VoidClientMod.CONFIG.guiOpacity) : VoidClientMod.CONFIG.guiOpacity) * Math.max(0.05f, gp);
            if (style == Style.PRIMARY || hoverAnim > 0.08f) {
                int glowCol = (style == Style.DANGER) ? 0xFB7185 : 0xC4B5FD;
                int glowA = Math.round(((style == Style.PRIMARY) ? (42 + 28 * hoverAnim) : (48 * hoverAnim)) * Math.max(0.0f, gp));
                if (glowA > 2) drawSoftGlowBorder(ctx, rx, ry, rw, rh, 4, (glowA << 24) | glowCol, 3);
            }
            drawGlassPanelAlpha(ctx, rx, ry, rw, rh, top, bot, extrude, rim, halo, depth, true, btnOp);

            // Continuous gentle sheen on PRIMARY, crisp hover sheen on others
            if (gp > 0.65f) {
                float sweepCycle = (float) ((animTime() * 0.24 + phase * 0.31) % 1.0);
                if (style == Style.PRIMARY && sweepCycle < 0.42f) {
                    drawShimmerSweep(ctx, rx, ry, rw, rh, 4, sweepCycle / 0.42f, 0.72f + hoverAnim * 0.28f);
                } else if (hoverAnim > 0.08f) {
                    float hSweep = (float) ((animTime() * 0.65 + phase * 0.2) % 1.25) - 0.12f;
                    drawShimmerSweep(ctx, rx, ry, rw, rh, 4, hSweep, hoverAnim * 0.62f);
                }
            }

            if (pressAnim > 0.08f) {
                drawRoundedRect(ctx, rx + 1, ry + 1, rw - 2, rh - 2, 3, scaleAlpha(0x38FFFFFF, pressAnim), scaleAlpha(0x18FFFFFF, pressAnim), 0x00000000, 1.0f);
            }

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconColor = (style == Style.PRIMARY) ? CYAN_DARK_TEXT : (style == Style.DANGER ? lerpArgb(0xFFFDA4AF, 0xFFFFFFFF, hoverAnim) : lerpArgb(0xFFC4B5FD, 0xFFFFFFFF, hoverAnim));

            if (style == Style.ICON || label.isEmpty()) {
                if (iconId != ICON_NONE) {
                    drawIcon(ctx, iconId, rx + rw / 2, ry + rh / 2, iconColor);
                }
                return;
            }

            int gap = (iconId != ICON_NONE) ? 14 : 0;
            int totalW = tr.getWidth(label) + gap;
            int startX = rx + (rw - totalW) / 2;
            int ty = ry + (rh - tr.fontHeight) / 2 + 1;

            if (iconId != ICON_NONE) {
                drawIcon(ctx, iconId, startX + 4, ry + rh / 2, iconColor);
                startX += gap;
            }

            if (useShadow) {
                ctx.drawTextWithShadow(tr, label, startX, ty, textColor);
            } else {
                ctx.drawText(tr, label, startX, ty, textColor, false);
            }
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            this.pressAnim = 1.0f;
            if (this.active && this.onPress != null) {
                this.onPress.run();
            }
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    public static final class Void3DToggleCard extends ClickableWidget {
        private final String title;
        private final int iconId;
        private final float phase;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;
        private float hoverAnim = 0.0f;
        private float toggleAnim;

        public Void3DToggleCard(
            int x,
            int y,
            int width,
            int height,
            String title,
            int iconId,
            float phase,
            java.util.function.BooleanSupplier getter,
            java.util.function.Consumer<Boolean> setter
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
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.22f;
            toggleAnim += ((on ? 1.0f : 0.0f) - toggleAnim) * 0.25f;

            float gp = genieProgress(phase * 0.22f);
            float genieInv = 1.0f - gp;
            int padX = Math.round(hoverAnim * 2.0f) - Math.round(genieInv * getWidth() * 0.16f);
            int genieLift = Math.round(genieInv * 28.0f);
            int dy = floatOffset(phase, hovered ? 0.25f : 0.85f) - Math.round(hoverAnim * 1.5f) + genieLift;
            int rx = getX() - padX;
            int ry = getY() + dy;
            int rw = Math.max(20, getWidth() + padX * 2);

            int baseTop = lerpArgb(0xC8110C1B, 0xDE24173B, toggleAnim);
            int baseBot = lerpArgb(0xD809060F, 0xEB0F091B, toggleAnim);
            int top = lerpArgb(baseTop, VOID_TOP_HOVER, hoverAnim * 0.72f);
            int bot = lerpArgb(baseBot, VOID_BOT_HOVER, hoverAnim * 0.72f);
            int rim = lerpArgb(lerpArgb(0x44FFFFFF, 0xCCC4B5FD, toggleAnim), 0xFFEDE9FE, hoverAnim);
            int halo = lerpArgb(lerpArgb(0x10000000, 0x2AC4B5FD, toggleAnim), 0x48A78BFA, hoverAnim);
            int extrude = lerpArgb(VOID_EXTRUDE, 0xEE3C1E6E, toggleAnim);

            float cardOp = VoidClientMod.CONFIG.guiOpacity * Math.max(0.05f, gp);
            if (toggleAnim > 0.06f || hoverAnim > 0.08f) {
                int glowA = Math.round((26.0f * toggleAnim + 28.0f * hoverAnim) * gp);
                if (glowA > 2) drawSoftGlowBorder(ctx, rx, ry, rw, getHeight(), 4, (glowA << 24) | 0xA78BFA, 2);
            }
            drawGlassPanelAlpha(ctx, rx, ry, rw, getHeight(), top, bot, extrude, rim, halo, 3, true, cardOp);
            if (hoverAnim > 0.08f && gp > 0.65f) {
                float hSweep = (float) ((animTime() * 0.6 + phase * 0.15) % 1.3) - 0.15f;
                drawShimmerSweep(ctx, rx, ry, rw, getHeight(), 4, hSweep, hoverAnim * 0.5f);
            }

            boolean compact = getWidth() < 110;
            int iconColor = lerpArgb(0xFF7E7394, 0xFFE9D5FF, Math.max(toggleAnim, hoverAnim * 0.6f));
            int iconX = rx + (compact ? 10 : 14);
            drawIcon(ctx, iconId, iconX, ry + getHeight() / 2, iconColor);

            int sw = compact ? 18 : 22;
            int sh = compact ? 10 : 12;
            int sx = rx + rw - sw - (compact ? 6 : 8);
            int sy = ry + (getHeight() - sh) / 2;
            drawAnimatedToggle(ctx, sx, sy, sw, sh, toggleAnim);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int textX = rx + (compact ? 19 : 25);
            int maxTextW = Math.max(20, sx - textX - 4);
            int rawW = tr.getWidth(title);
            float tScale = rawW > maxTextW ? Math.max(0.72f, maxTextW / (float) rawW) : 1.0f;
            int textY = ry + Math.round((getHeight() - tr.fontHeight * tScale) / 2f) + 1;
            int txtCol = lerpArgb(0xFFA89EBC, 0xFFFFFFFF, Math.max(toggleAnim, hoverAnim * 0.7f));
            drawScaledText(ctx, tr, title, textX, textY, tScale, txtCol, true);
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

    // ── Mini-Shader & Smooth Animation Helpers (pure 2D DrawContext, zero GC, Sodium-safe) ──

    public static double animTime() {
        return (System.currentTimeMillis() % 10_000_000L) / 1000.0;
    }

    public static float easeOutCubic(float t) {
        float k = Math.max(0.0f, Math.min(1.0f, t));
        float inv = 1.0f - k;
        return 1.0f - inv * inv * inv;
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
     * Multi-layer feathered ambient bloom outside a rounded rectangle (soft shader-like glow).
     */
    public static void drawSoftGlowBorder(DrawContext ctx, int x, int y, int w, int h, int radius, int color, int spread) {
        int baseA = (color >>> 24) & 0xFF;
        if (baseA <= 2 || spread <= 0 || w <= 2 || h <= 2) return;
        int rgb = color & 0x00FFFFFF;
        int maxR = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        for (int s = spread; s >= 1; s--) {
            float k = 1.0f - (s - 0.5f) / (spread + 0.4f);
            int ringA = Math.round(baseA * k * k * 0.55f);
            if (ringA <= 1) continue;
            int col = (ringA << 24) | rgb;
            int gx = x - s;
            int gy = y - s;
            int gw = w + s * 2;
            int gh = h + s * 2;
            int gr = Math.min(maxR + s, Math.min(gw, gh) / 2);
            for (int row = 0; row < gh; row++) {
                int inset = roundedInset(row, gh, gr);
                int lx = gx + inset;
                int rx = gx + gw - inset;
                if (rx <= lx) continue;
                if (row < s || row >= gh - s) {
                    ctx.fill(lx, gy + row, rx, gy + row + 1, col);
                } else {
                    int innerInset = roundedInset(row - s, h, maxR);
                    int ilx = x + innerInset;
                    int irx = x + w - innerInset;
                    if (ilx > lx) ctx.fill(lx, gy + row, ilx, gy + row + 1, col);
                    if (rx > irx) ctx.fill(irx, gy + row, rx, gy + row + 1, col);
                }
            }
        }
    }

    /**
     * Diagonal liquid-glass specular shimmer sweep clipped cleanly to a rounded silhouette.
     * progress in [-0.35, 1.35] sweeps left-to-right smoothly.
     */
    public static void drawShimmerSweep(DrawContext ctx, int x, int y, int w, int h, int radius, float progress, float intensity) {
        if (intensity <= 0.01f || w <= 6 || h <= 4) return;
        if (progress < -0.4f || progress > 1.4f) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        float bandW = Math.max(10.0f, w * 0.24f);
        float centerBase = x + progress * (w + bandW * 0.9f) - bandW * 0.45f;
        float skew = 0.55f;
        int peakA = Math.min(115, Math.round(58.0f * intensity));
        if (peakA <= 1) return;

        for (int row = 1; row < h - 1; row++) {
            int inset = roundedInset(row, h, r);
            int lx = x + inset + 1;
            int rx = x + w - inset - 1;
            if (rx <= lx) continue;

            float rowCenter = centerBase - (row - h * 0.5f) * skew;
            int sx0 = Math.max(lx, (int) Math.floor(rowCenter - bandW));
            int sx1 = Math.min(rx, (int) Math.ceil(rowCenter + bandW));
            if (sx1 <= sx0) continue;

            // 3 smooth sub-bands for feathered cosine-like falloff with zero banding
            int core0 = Math.max(sx0, (int) Math.floor(rowCenter - bandW * 0.26f));
            int core1 = Math.min(sx1, (int) Math.ceil(rowCenter + bandW * 0.26f));
            int mid0 = Math.max(sx0, (int) Math.floor(rowCenter - bandW * 0.62f));
            int mid1 = Math.min(sx1, (int) Math.ceil(rowCenter + bandW * 0.62f));

            int aOuter = Math.max(1, peakA / 4);
            int aMid = Math.max(2, peakA / 2);
            int colOuter = (aOuter << 24) | 0xEDE9FE;
            int colMid = (aMid << 24) | 0xF5F3FF;
            int colCore = (peakA << 24) | 0xFFFFFF;

            if (mid0 > sx0) ctx.fill(sx0, y + row, mid0, y + row + 1, colOuter);
            if (sx1 > mid1) ctx.fill(mid1, y + row, sx1, y + row + 1, colOuter);
            if (core0 > mid0) ctx.fill(mid0, y + row, core0, y + row + 1, colMid);
            if (mid1 > core1) ctx.fill(core1, y + row, mid1, y + row + 1, colMid);
            if (core1 > core0) ctx.fill(core0, y + row, core1, y + row + 1, colCore);
        }
    }

    /**
     * Animated flowing aurora hairline (lavender -> violet -> pearl -> mint) with soft faded edges.
     */
    public static void drawAuroraAccentBar(DrawContext ctx, int x, int y, int w, int h) {
        if (w <= 6 || h <= 0) return;
        double t = animTime();
        int segs = Math.min(48, Math.max(12, w / 3));
        for (int i = 0; i < segs; i++) {
            float u = (i + 0.5f) / segs;
            int x0 = x + (i * w) / segs;
            int x1 = x + ((i + 1) * w) / segs;
            if (x1 <= x0) continue;
            // Smooth feathered edge fade
            float edge = (float) Math.sin(u * Math.PI);
            edge = edge * edge;
            float wave = (float) (0.5 + 0.5 * Math.sin(u * 6.28318 * 1.15 - t * 1.55));
            float sparkle = (float) (0.5 + 0.5 * Math.sin(u * 6.28318 * 2.1 - t * 2.35 + 1.2));
            int c1 = lerpArgb(0xFF8B5CF6, 0xFFE9D5FF, wave);
            int c2 = lerpArgb(c1, 0xFF6EE7B7, sparkle * 0.42f);
            int a = Math.max(0, Math.min(255, Math.round(edge * (135 + 95 * wave))));
            if (a <= 2) continue;
            ctx.fill(x0, y, x1, y + h, (a << 24) | (c2 & 0x00FFFFFF));
        }
    }

    /**
     * Delicate slow drifting amethyst & pearl dust motes for living menu depth (deterministic, zero GC).
     */
    public static void drawAmbientMotes(DrawContext ctx, int width, int height, float alpha) {
        if (alpha <= 0.01f || width <= 40 || height <= 40) return;
        double t = animTime();
        final int count = 22;
        for (int i = 0; i < count; i++) {
            // Deterministic golden-ratio seed per mote
            float seedX = (i * 0.6180339f) % 1.0f;
            float seedY = (i * 0.3819660f + 0.13f) % 1.0f;
            float speed = 0.014f + (i % 5) * 0.0045f;
            float driftX = (float) Math.sin(t * (0.35 + (i % 4) * 0.11) + i * 1.7) * 14.0f;
            float pyNorm = (seedY - (float) (t * speed)) % 1.0f;
            if (pyNorm < 0.0f) pyNorm += 1.0f;

            int mx = Math.round(seedX * width + driftX);
            int my = Math.round(pyNorm * height);
            if (mx < 4 || mx > width - 4 || my < 4 || my > height - 4) continue;

            // Gentle twinkle envelope & fade near top/bottom borders
            float edgeFade = Math.min(1.0f, Math.min(pyNorm, 1.0f - pyNorm) * 5.0f);
            float twinkle = (float) (0.45 + 0.55 * Math.sin(t * (1.1 + (i % 6) * 0.24) + i * 2.3));
            float aNorm = alpha * edgeFade * twinkle;
            int coreA = Math.min(220, Math.round(165.0f * aNorm));
            if (coreA <= 3) continue;

            int rgb = (i % 5 == 0) ? 0x6EE7B7 : ((i % 3 == 0) ? 0xFFFFFF : 0xD8B4FE);
            int glowA = Math.max(2, coreA / 5);
            if (i % 4 == 0) {
                // Slightly larger soft pearl spark
                ctx.fill(mx - 2, my - 1, mx + 3, my + 2, (glowA << 24) | rgb);
                ctx.fill(mx - 1, my - 2, mx + 2, my + 3, (glowA << 24) | rgb);
                ctx.fill(mx, my, mx + 1, my + 1, (coreA << 24) | 0xFFFFFF);
                ctx.fill(mx - 1, my, mx + 2, my + 1, ((coreA / 2) << 24) | rgb);
                ctx.fill(mx, my - 1, mx + 1, my + 2, ((coreA / 2) << 24) | rgb);
            } else {
                ctx.fill(mx - 1, my - 1, mx + 2, my + 2, (glowA << 24) | rgb);
                ctx.fill(mx, my, mx + 1, my + 1, (coreA << 24) | rgb);
            }
        }
    }

    /**
     * Smoothly animated iOS/macOS pill toggle switch (animT in 0.0 -> 1.0).
     */
    public static void drawAnimatedToggle(DrawContext ctx, int x, int y, int w, int h, float animT) {
        float k = Math.max(0.0f, Math.min(1.0f, animT));
        float eased = k * k * (3.0f - 2.0f * k); // smoothstep
        if (eased > 0.04f) {
            int ga = Math.round(62.0f * eased);
            drawSoftGlowBorder(ctx, x, y, w, h, h / 2, (ga << 24) | 0xA78BFA, 2);
        }
        int trackTop = lerpArgb(0xAA3B2F52, 0xFFE2C4FF, eased);
        int trackBot = lerpArgb(0xBB251C36, 0xFF8B5CF6, eased);
        int trackRim = lerpArgb(0x55A79CB8, 0xEEEDE9FE, eased);
        drawCapsule(ctx, x, y, w, h, trackTop, trackBot, trackRim, 1.0f);

        int kd = Math.max(4, h - 4);
        int ky = y + (h - kd) / 2;
        int minKx = x + 2;
        int maxKx = x + w - kd - 2;
        int kx = Math.round(minKx + (maxKx - minKx) * eased);
        int r = Math.max(2, kd / 2);
        int knobTop = lerpArgb(0xFFD0C6E0, 0xFFFFFFFF, eased);
        int knobBot = lerpArgb(0xFF9689AD, 0xFFE9E2FF, eased);
        int knobRim = lerpArgb(0x55FFFFFF, 0xFFFFFFFF, eased);
        drawRoundedRect(ctx, kx, ky, kd, kd, r, knobTop, knobBot, knobRim, 1.0f);
    }

    /**
     * Draw a smooth rounded rectangle (true circular corners) with vertical gradient fill and crisp 1px rim.
     */
    public static void drawRoundedRect(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h,
        int radius,
        int topColor,
        int botColor,
        int rimColor,
        float opacity
    ) {
        if (w <= 2 || h <= 2) return;
        float op = Math.max(0.0f, Math.min(1.0f, opacity));
        if (op <= 0.01f) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        int tc = scaleAlpha(topColor, op);
        int bc = scaleAlpha(botColor, op);
        int rc = scaleAlpha(rimColor, Math.min(1.0f, op * 1.1f));

        // Clean frameless capsule silhouette (no flat protruding bottom bar)

        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < r) {
                double dy = r - row - 0.5;
                inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            } else if (row >= h - r) {
                double dy = row - (h - r) + 0.5;
                inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            }
            int lx = x + inset;
            int rx = x + w - inset;
            if (rx <= lx) continue;

            float t = h <= 1 ? 0f : row / (float) (h - 1);
            int fillCol = lerpArgb(tc, bc, t);

            // Outer top/bottom rim rows
            if (row == 0 || row == h - 1) {
                ctx.fill(lx, y + row, rx, y + row + 1, rc);
                continue;
            }
            ctx.fill(lx, y + row, rx, y + row + 1, fillCol);
            // Side rim edges matching rounded curvature
            if (((rc >>> 24) & 0xFF) > 0) {
                int prevInset = 0;
                int prevRow = row - 1;
                if (prevRow < r) {
                    double dy = r - prevRow - 0.5;
                    prevInset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
                } else if (prevRow >= h - r) {
                    double dy = prevRow - (h - r) + 0.5;
                    prevInset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
                }
                int rimSpan = Math.max(1, Math.min(2, prevInset - inset));
                ctx.fill(lx, y + row, Math.min(rx, lx + rimSpan), y + row + 1, rc);
                ctx.fill(Math.max(lx, rx - rimSpan), y + row, rx, y + row + 1, rc);
            }
            // Subtle liquid-glass inner bevel (bright top edge + soft upper sheen + faint inner bottom lip)
            if (row == 1 && rx - lx > 6) {
                ctx.fill(lx + 2, y + row, rx - 2, y + row + 1, scaleAlpha(0x46FFFFFF, op));
            } else if (row == 2 && h >= 14 && rx - lx > 10) {
                ctx.fill(lx + 3, y + row, rx - 3, y + row + 1, scaleAlpha(0x1CFFFFFF, op));
            } else if (row == h - 2 && h >= 10 && rx - lx > 6) {
                ctx.fill(lx + 2, y + row, rx - 2, y + row + 1, scaleAlpha(0x28000000, op));
            }
        }
    }

    /**
     * Draw a full semicircular capsule pill button/chip.
     */
    public static void drawCapsule(
        DrawContext ctx,
        int x,
        int y,
        int w,
        int h,
        int topColor,
        int botColor,
        int rimColor,
        float opacity
    ) {
        drawRoundedRect(ctx, x, y, w, h, h / 2, topColor, botColor, rimColor, opacity);
    }

    /**
     * Draw a sleek rounded iOS/macOS purple toggle switch matching the Moduły HUD mockup.
     */
    public static void drawToggleSwitch(DrawContext ctx, int x, int y, int w, int h, boolean on) {
        drawAnimatedToggle(ctx, x, y, w, h, on ? 1.0f : 0.0f);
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

    public static int lerpArgb(int c1, int c2, float t) {
        float k = Math.max(0.0f, Math.min(1.0f, t));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = Math.round(a1 + (a2 - a1) * k);
        int r = Math.round(r1 + (r2 - r1) * k);
        int g = Math.round(g1 + (g2 - g1) * k);
        int b = Math.round(b1 + (b2 - b1) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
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

    public static final class VoidCapsuleButton extends ClickableWidget {
        private final Style style;
        private final Runnable onPress;
        private final int iconId;
        private final int cornerRadius;
        private float hoverAnim = 0.0f;
        private float pressAnim = 0.0f;

        public VoidCapsuleButton(int x, int y, int width, int height, Text message, Style style, int iconId, Runnable onPress) {
            this(x, y, width, height, message, style, iconId, height / 2, onPress);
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
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.22f;
            pressAnim *= 0.76f;
            if (pressAnim < 0.01f) pressAnim = 0.0f;

            // Deterministic gentle staggered entrance based on button screen position
            float stagger = ((getY() % 240) / 42.0f) + ((getX() % 200) / 140.0f);
            float gp = genieProgress(stagger * 0.35f);
            float genieInv = 1.0f - gp;

            int growX = Math.round(hoverAnim * 1.8f - pressAnim * 1.2f);
            int rx = getX() - growX;
            int ry = getY() + Math.round(genieInv * 7.5f + pressAnim * 1.0f - hoverAnim * 0.6f);
            int rw = getWidth() + growX * 2;
            int rh = getHeight();
            int rad = Math.min(cornerRadius, rh / 2);

            int top, bot, rim, textCol;
            boolean shadow;
            if (style == Style.PRIMARY) {
                top = lerpArgb(0xFFE9DFFF, 0xFFF7F2FF, hoverAnim);
                bot = lerpArgb(0xFFA78BFA, 0xFFCBB8FF, hoverAnim);
                rim = lerpArgb(0xE6EDE9FE, 0xFFFFFFFF, hoverAnim);
                textCol = 0xFF130D22;
                shadow = false;
            } else if (style == Style.DANGER) {
                top = lerpArgb(0xCC53353C, 0xE275454F, hoverAnim);
                bot = lerpArgb(0xDC342027, 0xEA4A2A32, hoverAnim);
                rim = lerpArgb(0x77C89BA6, 0xE0F2BAC6, hoverAnim);
                textCol = lerpArgb(0xFFF3E4E8, 0xFFFFFFFF, hoverAnim);
                shadow = true;
            } else {
                top = lerpArgb(0xA81E1A26, 0xDC342848, hoverAnim);
                bot = lerpArgb(0xB814111B, 0xE81E172B, hoverAnim);
                rim = lerpArgb(0x3DFFFFFF, 0xBCE9D5FF, hoverAnim);
                textCol = lerpArgb(0xFFEBE6F5, 0xFFFFFFFF, hoverAnim);
                shadow = true;
            }

            float op = Math.max(0.06f, gp);
            // Smooth multi-layer ambient bloom (always soft on PRIMARY, fades in on hover for others)
            if (style == Style.PRIMARY) {
                int ga = Math.round((46.0f + 36.0f * hoverAnim) * op);
                if (ga > 2) drawSoftGlowBorder(ctx, rx, ry, rw, rh, rad, (ga << 24) | 0xB89EFF, 3);
            } else if (hoverAnim > 0.06f) {
                int glowRgb = (style == Style.DANGER) ? 0xFB7185 : 0xC4B5FD;
                int ga = Math.round(48.0f * hoverAnim * op);
                if (ga > 2) drawSoftGlowBorder(ctx, rx, ry, rw, rh, rad, (ga << 24) | glowRgb, 2);
            }

            drawRoundedRect(ctx, rx, ry, rw, rh, rad, top, bot, rim, op);

            // Liquid-glass diagonal shimmer sweep (slow ambient pulse on PRIMARY, crisp sweep on hover)
            if (gp > 0.6f) {
                float cycle = (float) ((animTime() * 0.22 + (getX() + getY()) * 0.0017) % 1.0);
                if (style == Style.PRIMARY && cycle < 0.36f) {
                    drawShimmerSweep(ctx, rx, ry, rw, rh, rad, cycle / 0.36f, (0.68f + hoverAnim * 0.32f) * op);
                } else if (hoverAnim > 0.08f) {
                    float hSweep = (float) ((animTime() * 0.72 + getY() * 0.01) % 1.25) - 0.12f;
                    drawShimmerSweep(ctx, rx, ry, rw, rh, rad, hSweep, hoverAnim * 0.58f * op);
                }
            }

            // Crisp micro-flash on press
            if (pressAnim > 0.08f) {
                drawRoundedRect(ctx, rx, ry, rw, rh, rad, scaleAlpha(0x36FFFFFF, pressAnim), scaleAlpha(0x14FFFFFF, pressAnim), 0x00000000, 1.0f);
            }

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconCol = style == Style.PRIMARY ? 0xFF130D22 : lerpArgb(style == Style.DANGER ? 0xFFF2BAC6 : 0xFFD9CCF5, 0xFFFFFFFF, hoverAnim);
            int txtFinal = scaleAlpha(textCol, op);
            int iconFinal = scaleAlpha(iconCol, op);

            if (style == Style.ICON || label.isEmpty()) {
                if (iconId != ICON_NONE) {
                    drawIcon(ctx, iconId, rx + rw / 2, ry + rh / 2, iconFinal);
                }
                return;
            }

            int gap = iconId != ICON_NONE ? 12 : 0;
            int totalW = tr.getWidth(label) + gap;
            int tx = rx + (rw - totalW) / 2;
            int ty = ry + (rh - tr.fontHeight) / 2 + 1;
            if (iconId != ICON_NONE) {
                drawIcon(ctx, iconId, tx + 3, ry + rh / 2, iconFinal);
                tx += gap;
            }
            if (shadow) {
                ctx.drawTextWithShadow(tr, label, tx, ty, txtFinal);
            } else {
                ctx.drawText(tr, label, tx, ty, txtFinal, false);
            }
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

    /**
     * Rounded glass module card for the 4x3 Moduły HUD screen:
     * vector icon top-left, smoothly animated iOS purple toggle switch top-right, centered label below.
     */
    public static final class VoidHudCard extends ClickableWidget {
        private final String label;
        private final int iconId;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;
        private float hoverAnim = 0.0f;
        private float toggleAnim;
        private float pressAnim = 0.0f;

        public VoidHudCard(
            int x, int y, int width, int height,
            String label, int iconId,
            java.util.function.BooleanSupplier getter,
            java.util.function.Consumer<Boolean> setter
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
            hoverAnim += ((hov ? 1.0f : 0.0f) - hoverAnim) * 0.22f;
            toggleAnim += ((on ? 1.0f : 0.0f) - toggleAnim) * 0.24f;
            pressAnim *= 0.76f;
            if (pressAnim < 0.01f) pressAnim = 0.0f;

            float stagger = ((getY() % 200) / 38.0f) + ((getX() % 240) / 96.0f);
            float gp = genieProgress(stagger * 0.35f);
            float genieInv = 1.0f - gp;

            int rx = getX();
            int ry = getY() + Math.round(genieInv * 8.0f - hoverAnim * 1.2f + pressAnim * 1.0f);
            int rw = getWidth();
            int rh = getHeight();

            int baseTop = lerpArgb(0xBA140F20, 0xCC211635, toggleAnim);
            int baseBot = lerpArgb(0xCA0B0813, 0xDA130C20, toggleAnim);
            int top = lerpArgb(baseTop, 0xE02F2147, hoverAnim * 0.8f);
            int bot = lerpArgb(baseBot, 0xEA181028, hoverAnim * 0.8f);
            int rim = lerpArgb(lerpArgb(0x3DFFFFFF, 0x86C4B5FD, toggleAnim), 0xDCE9D5FF, hoverAnim);

            float cardOp = Math.max(0.55f, VoidClientMod.CONFIG.guiOpacity) * Math.max(0.06f, gp);
            if (toggleAnim > 0.08f || hoverAnim > 0.08f) {
                int ga = Math.round((24.0f * toggleAnim + 30.0f * hoverAnim) * gp);
                if (ga > 2) drawSoftGlowBorder(ctx, rx, ry, rw, rh, 6, (ga << 24) | 0xA78BFA, 2);
            }
            drawRoundedRect(ctx, rx, ry, rw, rh, 6, top, bot, rim, cardOp);

            if (hoverAnim > 0.08f && gp > 0.6f) {
                float hSweep = (float) ((animTime() * 0.65 + (getX() + getY()) * 0.004) % 1.3) - 0.15f;
                drawShimmerSweep(ctx, rx, ry, rw, rh, 6, hSweep, hoverAnim * 0.55f * gp);
            }
            if (pressAnim > 0.08f) {
                drawRoundedRect(ctx, rx, ry, rw, rh, 6, scaleAlpha(0x30FFFFFF, pressAnim), scaleAlpha(0x10FFFFFF, pressAnim), 0x00000000, 1.0f);
            }

            int iconColor = scaleAlpha(lerpArgb(0xFF9489A8, 0xFFF5F3FF, Math.max(toggleAnim, hoverAnim * 0.7f)), Math.max(0.1f, gp));
            drawIcon(ctx, iconId, rx + 13, ry + 13, iconColor);

            int sw = Math.min(24, Math.max(18, rw / 3));
            int sh = 11;
            int sx = rx + rw - sw - 7;
            int sy = ry + 8;
            drawAnimatedToggle(ctx, sx, sy, sw, sh, toggleAnim);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int tw = tr.getWidth(label);
            int tx = rx + (rw - tw) / 2;
            int ty = ry + rh - tr.fontHeight - 6;
            int lblCol = scaleAlpha(lerpArgb(0xFFB7ADCA, 0xFFFFFFFF, Math.max(toggleAnim, hoverAnim * 0.75f)), Math.max(0.1f, gp));
            ctx.drawTextWithShadow(tr, label, tx, ty, lblCol);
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
