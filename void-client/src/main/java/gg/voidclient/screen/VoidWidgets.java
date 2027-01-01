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
            float targetHover = hovered ? 1.0f : 0.0f;
            hoverAnim += (targetHover - hoverAnim) * 0.24f;
            float gp = genieProgress(phase * 0.25f);
            float genieInv = 1.0f - gp;
            int padX = Math.round(hoverAnim * 3.0f) - Math.round(genieInv * getWidth() * 0.26f);
            int padY = Math.round(hoverAnim * 2.0f) - Math.round(genieInv * getHeight() * 0.22f);
            int genieLift = Math.round(genieInv * 44.0f);
            int dy = floatOffset(phase, hovered ? 0.35f : 1.15f) - Math.round(hoverAnim * 2.0f) + genieLift;
            int depth = hovered ? 4 : 3;
            int rx = getX() - padX;
            int ry = getY() + dy - padY;
            int rw = Math.max(12, getWidth() + padX * 2);
            int rh = Math.max(10, getHeight() + padY * 2);

            int top;
            int bot;
            int extrude;
            int rim;
            int halo;
            int textColor;
            boolean useShadow;

            if (style == Style.PRIMARY) {
                top = hovered ? CYAN_TOP_HOVER : CYAN_TOP;
                bot = hovered ? CYAN_BOT_HOVER : CYAN_BOT;
                extrude = CYAN_EXTRUDE;
                rim = hovered ? 0xFFFFFFFF : 0xE6EDE9FE;
                halo = hovered ? 0x58A78BFA : 0x38C4B5FD;
                textColor = CYAN_DARK_TEXT;
                useShadow = false;
            } else if (style == Style.DANGER) {
                top = hovered ? DANGER_TOP_HOVER : DANGER_TOP;
                bot = hovered ? DANGER_BOT_HOVER : DANGER_BOT;
                extrude = DANGER_EXTRUDE;
                rim = hovered ? 0xFFFB7185 : DANGER_RIM;
                halo = hovered ? 0x3AFB7185 : 0x20FB7185;
                textColor = 0xFFFFE4E6;
                useShadow = true;
            } else {
                top = hovered ? VOID_TOP_HOVER : VOID_TOP;
                bot = hovered ? VOID_BOT_HOVER : VOID_BOT;
                extrude = VOID_EXTRUDE;
                rim = hovered ? VOID_RIM_BRIGHT : VOID_RIM;
                halo = hovered ? VOID_HALO_HOVER : VOID_HALO;
                textColor = hovered ? 0xFFFFFFFF : 0xFFEDE9FE;
                useShadow = true;
            }

            float btnOp = ((style == Style.PRIMARY) ? Math.max(0.45f, VoidClientMod.CONFIG.guiOpacity) : VoidClientMod.CONFIG.guiOpacity) * Math.max(0.05f, gp);
            drawGlassPanelAlpha(ctx, rx, ry, rw, rh, top, bot, extrude, rim, halo, depth, true, btnOp);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconColor = (style == Style.PRIMARY) ? CYAN_DARK_TEXT : (style == Style.DANGER ? 0xFFFDA4AF : (hovered ? 0xFFEDE9FE : 0xFFC4B5FD));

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
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean on = getter.getAsBoolean();
            boolean hovered = this.isHovered();
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.24f;
            float gp = genieProgress(phase * 0.25f);
            float genieInv = 1.0f - gp;
            int padX = Math.round(hoverAnim * 2.0f) - Math.round(genieInv * getWidth() * 0.18f);
            int genieLift = Math.round(genieInv * 34.0f);
            int dy = floatOffset(phase, hovered ? 0.35f : 1.05f) - Math.round(hoverAnim * 1.5f) + genieLift;
            int rx = getX() - padX;
            int ry = getY() + dy;
            int rw = Math.max(20, getWidth() + padX * 2);

            int top = hovered ? VOID_TOP_HOVER : (on ? 0xDE221638 : 0xC8110C1B);
            int bot = hovered ? VOID_BOT_HOVER : (on ? 0xEB0E091A : 0xD809060F);
            int rim = on ? (hovered ? 0xFFEDE9FE : 0xCCC4B5FD) : (hovered ? 0x99A79CB8 : 0x44FFFFFF);
            int halo = on ? (hovered ? 0x48A78BFA : 0x2AC4B5FD) : 0x10000000;
            int extrude = on ? 0xEE3C1E6E : VOID_EXTRUDE;

            drawGlassPanelAlpha(ctx, rx, ry, rw, getHeight(), top, bot, extrude, rim, halo, 3, true, VoidClientMod.CONFIG.guiOpacity * Math.max(0.05f, gp));

            boolean compact = getWidth() < 110;
            // Left crisp vector icon
            int iconColor = on ? 0xFFD8CBFF : 0xFF7E7394;
            int iconX = rx + (compact ? 10 : 14);
            drawIcon(ctx, iconId, iconX, ry + getHeight() / 2, iconColor);

            // Rounded glowing pill toggle switch on the right
            int sw = compact ? 18 : 22;
            int sh = compact ? 10 : 12;
            int sx = rx + rw - sw - (compact ? 6 : 8);
            int sy = ry + (getHeight() - sh) / 2;
            drawRoundedPill(ctx, sx, sy, sw, sh, on ? 0xFFA78BFA : 0xFF281F3A, on ? 0xFFEDE9FE : 0x557E7394);
            int kw = compact ? 6 : 8;
            int knobX = on ? sx + sw - kw - 2 : sx + 2;
            ctx.fill(knobX, sy + 2, knobX + kw, sy + sh - 2, on ? 0xFFFFFFFF : 0xFFB0A6C4);
            ctx.fill(knobX + 1, sy + 1, knobX + kw - 1, sy + 2, on ? 0xFFF3EEFF : 0xFFD8D0E6);
            ctx.fill(knobX + 1, sy + sh - 2, knobX + kw - 1, sy + sh - 1, on ? 0xFFD8CBFF : 0xFF7E7394);

            // Title text scaled down smoothly if card is narrow so it NEVER overlaps the switch
            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int textX = rx + (compact ? 19 : 25);
            int maxTextW = Math.max(20, sx - textX - 4);
            int rawW = tr.getWidth(title);
            float tScale = rawW > maxTextW ? Math.max(0.72f, maxTextW / (float) rawW) : 1.0f;
            int textY = ry + Math.round((getHeight() - tr.fontHeight * tScale) / 2f) + 1;
            drawScaledText(ctx, tr, title, textX, textY, tScale, on ? 0xFFFFFFFF : 0xFFA89EBC, true);
        }

        private static void drawRoundedPill(DrawContext ctx, int x, int y, int w, int h, int fill, int rim) {
            ctx.fill(x + 3, y, x + w - 3, y + h, rim);
            ctx.fill(x + 1, y + 2, x + w - 1, y + h - 2, rim);
            ctx.fill(x + 3, y + 1, x + w - 3, y + h - 1, fill);
            ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, fill);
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

        // Soft drop shadow beneath
        if (r >= 2) {
            ctx.fill(x + r, y + h, x + w - r, y + h + 2, scaleAlpha(0x36000000, op));
        }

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
                int rimSpan = Math.max(1, prevInset - inset);
                ctx.fill(lx, y + row, Math.min(rx, lx + rimSpan), y + row + 1, rc);
                ctx.fill(Math.max(lx, rx - rimSpan), y + row, rx, y + row + 1, rc);
            }
            // Subtle top inner glass specular highlight
            if (row == 1 && rx - lx > 6) {
                ctx.fill(lx + 2, y + row, rx - 2, y + row + 1, scaleAlpha(0x38FFFFFF, op));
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
        if (on) {
            // Soft outer glow
            drawRoundedRect(ctx, x - 1, y - 1, w + 2, h + 2, (h + 2) / 2, 0x36C4B5FD, 0x368B5CF6, 0x00000000, 1.0f);
            drawCapsule(ctx, x, y, w, h, 0xFFD8B4FE, 0xFF8B5CF6, 0xDDE9D5FF, 1.0f);
        } else {
            drawCapsule(ctx, x, y, w, h, 0xAA3B2F52, 0xBB251C36, 0x55A79CB8, 1.0f);
        }
        int kd = Math.max(4, h - 4);
        int ky = y + (h - kd) / 2;
        int kx = on ? (x + w - kd - 2) : (x + 2);
        // Circular knob
        int r = kd / 2;
        int knobTop = on ? 0xFFFFFFFF : 0xFFC7BCD9;
        int knobBot = on ? 0xFFEDE9FE : 0xFF9689AD;
        drawRoundedRect(ctx, kx, ky, kd, kd, Math.max(2, r), knobTop, knobBot, on ? 0xFFFFFFFF : 0x44FFFFFF, 1.0f);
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
            hoverAnim += ((hovered ? 1.0f : 0.0f) - hoverAnim) * 0.28f;
            int growX = Math.round(hoverAnim * 1.5f);
            int rx = getX() - growX;
            int ry = getY();
            int rw = getWidth() + growX * 2;
            int rh = getHeight();
            int rad = Math.min(cornerRadius, rh / 2);

            int top, bot, rim, textCol;
            boolean shadow;
            if (style == Style.PRIMARY) {
                top = hovered ? 0xFFF3EEFF : 0xFFE9DFFF;
                bot = hovered ? 0xFFC4B5FD : 0xFFA78BFA;
                rim = hovered ? 0xFFFFFFFF : 0xE6EDE9FE;
                textCol = 0xFF130D22;
                shadow = false;
            } else if (style == Style.DANGER) {
                top = hovered ? 0xDD6B434B : 0xCC53353C;
                bot = hovered ? 0xE8442930 : 0xDC342027;
                rim = hovered ? 0xCCE5B8C2 : 0x77C89BA6;
                textCol = 0xFFF7ECEF;
                shadow = true;
            } else {
                top = hovered ? 0xE22B2040 : 0xCE1D152C;
                bot = hovered ? 0xEC181226 : 0xDE110C1B;
                rim = hovered ? 0xCCDDD6FE : 0x66C4B5FD;
                textCol = 0xFFF5F3FF;
                shadow = true;
            }

            if (style == Style.PRIMARY && hovered) {
                drawRoundedRect(ctx, rx - 2, ry - 2, rw + 4, rh + 4, rad + 2, 0x2AC4B5FD, 0x2A8B5CF6, 0x00000000, 1.0f);
            }
            drawRoundedRect(ctx, rx, ry, rw, rh, rad, top, bot, rim, 1.0f);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconCol = style == Style.PRIMARY ? 0xFF130D22 : (hovered ? 0xFFFFFFFF : 0xFFE9D5FF);

            if (style == Style.ICON || label.isEmpty()) {
                if (iconId != ICON_NONE) {
                    drawIcon(ctx, iconId, rx + rw / 2, ry + rh / 2, iconCol);
                }
                return;
            }

            int gap = iconId != ICON_NONE ? 12 : 0;
            int totalW = tr.getWidth(label) + gap;
            int tx = rx + (rw - totalW) / 2;
            int ty = ry + (rh - tr.fontHeight) / 2 + 1;
            if (iconId != ICON_NONE) {
                drawIcon(ctx, iconId, tx + 3, ry + rh / 2, iconCol);
                tx += gap;
            }
            if (shadow) {
                ctx.drawTextWithShadow(tr, label, tx, ty, textCol);
            } else {
                ctx.drawText(tr, label, tx, ty, textCol, false);
            }
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (this.active && this.onPress != null) this.onPress.run();
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    /**
     * Rounded glass module card for the 4x3 Moduły HUD screen:
     * vector icon top-left, rounded iOS purple toggle switch top-right, centered label below.
     */
    public static final class VoidHudCard extends ClickableWidget {
        private final String label;
        private final int iconId;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;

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
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean on = getter.getAsBoolean();
            boolean hov = this.isHovered();
            int rx = getX();
            int ry = getY();
            int rw = getWidth();
            int rh = getHeight();

            int top = hov ? 0xDD281D3D : (on ? 0xCA1F1631 : 0xBA140F20);
            int bot = hov ? 0xE8160F24 : (on ? 0xD8120C1E : 0xCA0B0813);
            int rim = hov ? 0xB8E9D5FF : (on ? 0x80C4B5FD : 0x3DFFFFFF);

            drawRoundedRect(ctx, rx, ry, rw, rh, 6, top, bot, rim, Math.max(0.55f, VoidClientMod.CONFIG.guiOpacity));

            int iconColor = on ? 0xFFF5F3FF : 0xFF9489A8;
            drawIcon(ctx, iconId, rx + 13, ry + 13, iconColor);

            int sw = Math.min(24, Math.max(18, rw / 3));
            int sh = 11;
            int sx = rx + rw - sw - 7;
            int sy = ry + 8;
            drawToggleSwitch(ctx, sx, sy, sw, sh, on);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int tw = tr.getWidth(label);
            int tx = rx + (rw - tw) / 2;
            int ty = ry + rh - tr.fontHeight - 6;
            ctx.drawTextWithShadow(tr, label, tx, ty, on ? 0xFFFFFFFF : 0xFFB7ADCA);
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
}
