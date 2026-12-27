package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * Rounded beveled obsidian glass 3D widgets matching the Void Client launcher previews:
 * outer cyan glow halo, diagonal specular glass sheen, crisp cyan rims, vector icons,
 * and smooth rounded pill toggle switches.
 */
public final class VoidWidgets {
    // Obsidian glass colors
    public static final int VOID_TOP = 0xDE0E2038;
    public static final int VOID_BOT = 0xE8040914;
    public static final int VOID_TOP_HOVER = 0xEC163052;
    public static final int VOID_BOT_HOVER = 0xF0081326;
    public static final int VOID_RIM = 0x9938BDF8;
    public static final int VOID_RIM_BRIGHT = 0xFFBAE6FD;
    public static final int VOID_HALO = 0x2638BDF8;
    public static final int VOID_HALO_HOVER = 0x4238BDF8;
    public static final int VOID_EXTRUDE = 0xF202060E;

    // Primary ice-cyan button colors
    public static final int CYAN_TOP = 0xFFC5EEFF;
    public static final int CYAN_BOT = 0xFF38BDF8;
    public static final int CYAN_TOP_HOVER = 0xFFE6F8FF;
    public static final int CYAN_BOT_HOVER = 0xFF5FCBF9;
    public static final int CYAN_EXTRUDE = 0xF2045C8F;
    public static final int CYAN_DARK_TEXT = 0xFF03101F;

    // Crimson danger button colors
    public static final int DANGER_TOP = 0xDE43131E;
    public static final int DANGER_BOT = 0xEB1D070D;
    public static final int DANGER_TOP_HOVER = 0xEB5B1B29;
    public static final int DANGER_BOT_HOVER = 0xF2290A13;
    public static final int DANGER_RIM = 0xAAFB7185;
    public static final int DANGER_EXTRUDE = 0xF2150408;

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
                    ctx.fill(x + 3, y + 2 + row, x + 3 + span, y + 3 + row, (a << 24) | 0xE0F2FE);
                }
            }
        }

        // Top glossy highlight edge inside rim
        ctx.fill(x + 3, y + 1, x + w - 3, y + 2, scaleAlpha(0x45E0F2FE, op));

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
        drawGlassPanel(ctx, x, y, w, h, fill, darken(fill, 0.72f), extrude, border, 0x2238BDF8, depth, true);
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
        ctx.fill(x - 1, y - 1, x + s + 1, y + s + 1, 0x8038BDF8);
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
        drawGlassPanel(ctx, x, y, w, h, VOID_TOP, VOID_BOT, VOID_EXTRUDE, 0x8038BDF8, 0x1E38BDF8, 2, true);
        drawMiniFace(ctx, x + 6, y + 5, 8);
        ctx.drawTextWithShadow(tr, safe, x + 19, y + 5, 0xFFF1F5F9);
    }

    public static void drawKeycapBadge(DrawContext ctx, TextRenderer tr, int x, int y, String label) {
        int w = tr.getWidth(label) + 12;
        int h = 15;
        drawGlassPanel(ctx, x, y, w, h, 0xC80D1B2E, 0xDC050A14, VOID_EXTRUDE, 0x6694A3B8, 0x14000000, 1, false);
        ctx.drawTextWithShadow(tr, label, x + 6, y + 4, 0xFFCBD5E1);
    }

    public static void drawChip3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        int valW = tr.getWidth(value);
        int w = 12 + labelW + valW;
        int h = 15;
        drawGlassPanel(ctx, x, y, w, h, 0xC80A1628, 0xDC040914, VOID_EXTRUDE, 0x7038BDF8, 0x1838BDF8, 1, false);
        int tx = x + 6;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, 0xFF7DD3FC);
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
                ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF0A1426);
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
                ctx.fill(cx - 2, cy - 2, cx, cy, 0xFF0A1426);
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
            int dy = floatOffset(phase, hovered ? 0.4f : 1.3f) - (hovered ? 2 : 0);
            int depth = hovered ? 4 : 3;
            int ry = getY() + dy;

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
                rim = hovered ? 0xFFFFFFFF : 0xE6E0F2FE;
                halo = hovered ? 0x5538BDF8 : 0x3638BDF8;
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
                textColor = hovered ? 0xFFFFFFFF : 0xFFE2E8F0;
                useShadow = true;
            }

            float btnOp = (style == Style.PRIMARY) ? Math.max(0.45f, VoidClientMod.CONFIG.guiOpacity) : VoidClientMod.CONFIG.guiOpacity;
            drawGlassPanelAlpha(ctx, getX(), ry, getWidth(), getHeight(), top, bot, extrude, rim, halo, depth, true, btnOp);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int iconColor = (style == Style.PRIMARY) ? CYAN_DARK_TEXT : (style == Style.DANGER ? 0xFFFDA4AF : (hovered ? 0xFFBAE6FD : 0xFF7DD3FC));

            if (style == Style.ICON || label.isEmpty()) {
                if (iconId != ICON_NONE) {
                    drawIcon(ctx, iconId, getX() + getWidth() / 2, ry + getHeight() / 2, iconColor);
                }
                return;
            }

            int gap = (iconId != ICON_NONE) ? 14 : 0;
            int totalW = tr.getWidth(label) + gap;
            int startX = getX() + (getWidth() - totalW) / 2;
            int ty = ry + (getHeight() - tr.fontHeight) / 2 + 1;

            if (iconId != ICON_NONE) {
                drawIcon(ctx, iconId, startX + 4, ry + getHeight() / 2, iconColor);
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
            int dy = floatOffset(phase, hovered ? 0.4f : 1.2f) - (hovered ? 2 : 0);
            int ry = getY() + dy;

            int top = hovered ? VOID_TOP_HOVER : (on ? 0xDE0E223D : 0xC808111F);
            int bot = hovered ? VOID_BOT_HOVER : (on ? 0xEB040A16 : 0xD803060E);
            int rim = on ? (hovered ? 0xFFE0F2FE : 0xCC38BDF8) : (hovered ? 0x9994A3B8 : 0x44FFFFFF);
            int halo = on ? (hovered ? 0x4838BDF8 : 0x2A38BDF8) : 0x10000000;
            int extrude = on ? 0xEE062B47 : VOID_EXTRUDE;

            drawGlassPanelAlpha(ctx, getX(), ry, getWidth(), getHeight(), top, bot, extrude, rim, halo, 3, true, VoidClientMod.CONFIG.guiOpacity);

            boolean compact = getWidth() < 110;
            // Left crisp vector icon
            int iconColor = on ? 0xFF7DD3FC : 0xFF64748B;
            int iconX = getX() + (compact ? 10 : 14);
            drawIcon(ctx, iconId, iconX, ry + getHeight() / 2, iconColor);

            // Rounded glowing pill toggle switch on the right
            int sw = compact ? 18 : 22;
            int sh = compact ? 10 : 12;
            int sx = getX() + getWidth() - sw - (compact ? 6 : 8);
            int sy = ry + (getHeight() - sh) / 2;
            drawRoundedPill(ctx, sx, sy, sw, sh, on ? 0xFF38BDF8 : 0xFF1E293B, on ? 0xFFBAE6FD : 0x5564748B);
            int kw = compact ? 6 : 8;
            int knobX = on ? sx + sw - kw - 2 : sx + 2;
            ctx.fill(knobX, sy + 2, knobX + kw, sy + sh - 2, on ? 0xFFFFFFFF : 0xFF94A3B8);
            ctx.fill(knobX + 1, sy + 1, knobX + kw - 1, sy + 2, on ? 0xFFE0F2FE : 0xFFCBD5E1);
            ctx.fill(knobX + 1, sy + sh - 2, knobX + kw - 1, sy + sh - 1, on ? 0xFFBAE6FD : 0xFF64748B);

            // Title text scaled down smoothly if card is narrow so it NEVER overlaps the switch
            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            int textX = getX() + (compact ? 19 : 25);
            int maxTextW = Math.max(20, sx - textX - 4);
            int rawW = tr.getWidth(title);
            float tScale = rawW > maxTextW ? Math.max(0.72f, maxTextW / (float) rawW) : 1.0f;
            int textY = ry + Math.round((getHeight() - tr.fontHeight * tScale) / 2f) + 1;
            drawScaledText(ctx, tr, title, textX, textY, tScale, on ? 0xFFFFFFFF : 0xFF94A3B8, true);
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
}
