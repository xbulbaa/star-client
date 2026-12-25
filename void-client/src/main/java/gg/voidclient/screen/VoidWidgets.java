package gg.voidclient.screen;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/**
 * 3D extruded beveled obsidian glass widgets with gentle levitation bobbing.
 */
public final class VoidWidgets {
    public static final int VOID_CARD = 0xD40A1324;
    public static final int VOID_CARD_HOVER = 0xF2122646;
    public static final int VOID_BORDER = 0x8038BDF8;
    public static final int VOID_BORDER_BRIGHT = 0xF0BAE6FD;
    public static final int VOID_EXTRUDE_DARK = 0xF0030812;
    public static final int VOID_EXTRUDE_CYAN = 0xEE0C4A6E;
    public static final int VOID_CYAN = 0xFF7DD3FC;
    public static final int VOID_CYAN_HOVER = 0xFFBAE6FD;
    public static final int VOID_DARK_TEXT = 0xFF030712;
    public static final int VOID_DANGER_BG = 0xC4351319;
    public static final int VOID_DANGER_BG_HOVER = 0xE6511D26;
    public static final int VOID_DANGER_EXTRUDE = 0xEE220A0F;
    public static final int VOID_DANGER_BORDER = 0x88FB7185;
    public static final int VOID_DANGER_TEXT = 0xFFFDA4AF;

    private VoidWidgets() {}

    public static int floatOffset(float phase, float amplitude) {
        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        return (int) Math.round(Math.sin(t * 2.1 + phase) * amplitude);
    }

    public static void draw3DPanel(DrawContext ctx, int x, int y, int w, int h, int fill, int extrude, int border, int depth) {
        // Soft floating shadow underneath
        ctx.fill(x + 2, y + h + depth + 1, x + w - 2, y + h + depth + 4, 0x44000000);
        // 3D bottom extrusion thickness
        ctx.fill(x + 1, y + h - 1, x + w - 1, y + h + depth, extrude);
        ctx.fill(x + 1, y + h + depth - 1, x + w - 1, y + h + depth, 0x66000000);
        // Main top face
        ctx.fill(x + 2, y, x + w - 2, y + h, fill);
        ctx.fill(x, y + 2, x + 2, y + h - 2, fill);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, fill);
        // Top specular glass highlight
        ctx.fill(x + 3, y + 1, x + w - 3, y + Math.max(2, h / 3), 0x16E0F2FE);
        // Hairline cyan perimeter border
        ctx.fill(x + 2, y, x + w - 2, y + 1, border);
        ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, border);
        ctx.fill(x, y + 2, x + 1, y + h - 2, border);
        ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, border);
    }

    public static void drawChip3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 5;
        int valW = tr.getWidth(value);
        int w = 12 + labelW + valW;
        int h = 16;
        draw3DPanel(ctx, x, y, w, h, 0xCC050B18, VOID_EXTRUDE_DARK, 0x6638BDF8, 2);
        int tx = x + 6;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, 0xFF7DD3FC);
            tx += labelW;
        }
        ctx.drawTextWithShadow(tr, value, tx, y + 4, 0xFFF1F5F9);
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

        public Void3DButton(int x, int y, int width, int height, Text message, Style style, float phase, Runnable onPress) {
            super(x, y, width, height, message);
            this.style = style;
            this.phase = phase;
            this.onPress = onPress;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            int dy = floatOffset(phase, this.isHovered() ? 0.5f : 1.6f) - (this.isHovered() ? 2 : 0);
            int depth = this.isHovered() ? 4 : 3;
            int ry = getY() + dy;

            int bg;
            int extrude;
            int border;
            int textColor;

            if (style == Style.PRIMARY) {
                bg = this.isHovered() ? VOID_CYAN_HOVER : VOID_CYAN;
                extrude = VOID_EXTRUDE_CYAN;
                border = this.isHovered() ? 0xFFFFFFFF : 0xCCBAE6FD;
                textColor = VOID_DARK_TEXT;
            } else if (style == Style.DANGER) {
                bg = this.isHovered() ? VOID_DANGER_BG_HOVER : VOID_DANGER_BG;
                extrude = VOID_DANGER_EXTRUDE;
                border = this.isHovered() ? 0xCCFB7185 : VOID_DANGER_BORDER;
                textColor = VOID_DANGER_TEXT;
            } else {
                bg = this.isHovered() ? VOID_CARD_HOVER : VOID_CARD;
                extrude = VOID_EXTRUDE_DARK;
                border = this.isHovered() ? VOID_BORDER_BRIGHT : VOID_BORDER;
                textColor = this.isHovered() ? 0xFFFFFFFF : 0xFFE2E8F0;
            }

            draw3DPanel(ctx, getX(), ry, getWidth(), getHeight(), bg, extrude, border, depth);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            String label = getMessage().getString();
            int tx = getX() + (getWidth() - tr.getWidth(label)) / 2;
            int ty = ry + (getHeight() - tr.fontHeight) / 2 + 1;
            if (style == Style.PRIMARY) {
                ctx.drawText(tr, label, tx, ty, textColor, false);
            } else {
                ctx.drawTextWithShadow(tr, label, tx, ty, textColor);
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
        private final float phase;
        private final java.util.function.BooleanSupplier getter;
        private final java.util.function.Consumer<Boolean> setter;

        public Void3DToggleCard(
            int x,
            int y,
            int width,
            int height,
            String title,
            float phase,
            java.util.function.BooleanSupplier getter,
            java.util.function.Consumer<Boolean> setter
        ) {
            super(x, y, width, height, Text.literal(title));
            this.title = title;
            this.phase = phase;
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
            boolean on = getter.getAsBoolean();
            int dy = floatOffset(phase, this.isHovered() ? 0.4f : 1.5f) - (this.isHovered() ? 2 : 0);
            int ry = getY() + dy;
            int bg = this.isHovered() ? VOID_CARD_HOVER : VOID_CARD;
            int border = on ? 0xCC38BDF8 : (this.isHovered() ? 0x8094A3B8 : 0x3AFFFFFF);
            draw3DPanel(ctx, getX(), ry, getWidth(), getHeight(), bg, on ? 0xEE082F49 : VOID_EXTRUDE_DARK, border, 3);

            TextRenderer tr = MinecraftClient.getInstance().textRenderer;
            ctx.drawTextWithShadow(tr, title, getX() + 9, ry + (getHeight() - tr.fontHeight) / 2 + 1, on ? 0xFFFFFFFF : 0xFFCBD5E1);

            int sw = 22;
            int sh = 10;
            int sx = getX() + getWidth() - sw - 8;
            int sy = ry + (getHeight() - sh) / 2;
            draw3DPanel(ctx, sx, sy, sw, sh, on ? 0xFF38BDF8 : 0xFF1E293B, VOID_EXTRUDE_DARK, on ? 0xFFBAE6FD : 0x4494A3B8, 1);
            int knobX = on ? sx + sw - 9 : sx + 2;
            ctx.fill(knobX, sy + 2, knobX + 7, sy + sh - 2, on ? 0xFFFFFFFF : 0xFF94A3B8);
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
