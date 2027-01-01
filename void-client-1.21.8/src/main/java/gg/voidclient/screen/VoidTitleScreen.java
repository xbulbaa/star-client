package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.VoidCapsuleButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/**
 * Minimal frameless Ametyst title screen matching the reference 1:1:
 *  - Fixed blurred amethyst geode mineshaft background (never changes, no black hole!)
 *  - Clean borderless circular avatar + "Logged in as <user>" top-left
 *  - Glowing amethyst crystal + "Ametyst" + spaced lavender "C L I E N T"
 *  - Graj (luminous lavender) + Serwery (dark frosted glass) + 4 clean icon buttons
 */
public final class VoidTitleScreen extends Screen {
    private int[][] dockBounds = new int[0][];
    private String[] dockTooltips = new String[0];

    public VoidTitleScreen() {
        super(Text.literal("Ametyst"));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();

        int gap = 7;
        int btnW = Math.min(108, Math.max(86, (this.width - gap - 64) / 2));
        int btnH = 22;
        int rowW = btnW * 2 + gap;
        int rx = (this.width - rowW) / 2;
        int y = (int) (this.height * 0.60f);

        addDrawableChild(new VoidCapsuleButton(
            rx, y, btnW, btnH,
            Text.literal("Graj"),
            Style.PRIMARY, VoidWidgets.ICON_NONE, 5,
            () -> { if (this.client != null) this.client.setScreen(new SelectWorldScreen(this)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            rx + btnW + gap, y, btnW, btnH,
            Text.literal("Serwery"),
            Style.GLASS, VoidWidgets.ICON_NONE, 5,
            () -> { if (this.client != null) this.client.setScreen(new VoidMultiplayerScreen(this)); }
        ));

        int iconSize = 20;
        int iconGap = 6;
        int dockW = iconSize * 4 + iconGap * 3;
        int dx = (this.width - dockW) / 2;
        int dy = y + btnH + 7;

        dockBounds = new int[][] {
            { dx, dy, iconSize, iconSize },
            { dx + (iconSize + iconGap), dy, iconSize, iconSize },
            { dx + (iconSize + iconGap) * 2, dy, iconSize, iconSize },
            { dx + (iconSize + iconGap) * 3, dy, iconSize, iconSize },
        };
        dockTooltips = new String[] { "Konta", "Mody", "Ustawienia", "Ametyst" };

        addDrawableChild(new VoidCapsuleButton(
            dx, dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_USER, 5,
            () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            dx + (iconSize + iconGap), dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_GRID, 5,
            () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            dx + (iconSize + iconGap) * 2, dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_GEAR, 5,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            dx + (iconSize + iconGap) * 3, dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_POTIONS, 5,
            () -> { if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this)); }
        ));

        // Subtle tiny bottom-right exit icon button
        addDrawableChild(new VoidCapsuleButton(
            this.width - 28, this.height - 26, 18, 18, Text.empty(), Style.DANGER, VoidWidgets.ICON_POWER, 5,
            () -> { if (this.client != null) this.client.scheduleStop(); }
        ));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        // Clean borderless top-left user badge matching reference 1:1 (no heavy capsule box!)
        if (this.client != null) {
            String user = this.client.getSession() != null ? this.client.getSession().getUsername() : "Gracz";
            VoidWidgets.drawMiniFace(ctx, 13, 13, 8);
            int tx = 27;
            String prefix = "Logged in as ";
            ctx.drawTextWithShadow(this.textRenderer, prefix, tx, 13, 0xB8E5E0EE);
            ctx.drawTextWithShadow(this.textRenderer, user, tx + this.textRenderer.getWidth(prefix), 13, 0xFFFFFFFF);
        }

        // Smooth lavender halo + crisp pixel-art Ametyst crystal (NO black hole!)
        int cx = this.width / 2;
        int cy = (int) (this.height * 0.28f);
        VoidCosmicRenderer.renderCrystalGlow(ctx, cx, cy, 86);
        drawAmetystShardLogo(ctx, cx, cy, 3);

        // Bold white "Ametyst" wordmark + spaced lavender "C L I E N T"
        int wordmarkY = (int) (this.height * 0.42f);
        float titleScale = Math.max(2.0f, Math.min(2.6f, this.height / 108f));
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Ametyst", cx, wordmarkY, titleScale, 0xFFFFFFFF, true);
        int subY = wordmarkY + Math.round(titleScale * 9.5f) + 4;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "C  L  I  E  N  T", cx, subY, 0.85f, 0xD8D4BBFF, false);

        // Ultra-subtle bottom-left version label
        ctx.drawText(this.textRenderer, "Ametyst " + VoidClientMod.VERSION, 10, this.height - 13, 0x4CE2DCF0, false);

        for (Element child : this.children()) {
            if (child instanceof Drawable drawable) {
                drawable.render(ctx, mouseX, mouseY, delta);
            }
        }

        // Hover tooltip under 4-icon dock
        for (int i = 0; i < dockBounds.length; i++) {
            int[] b = dockBounds[i];
            if (mouseX >= b[0] && mouseX <= b[0] + b[2] && mouseY >= b[1] && mouseY <= b[1] + b[3]) {
                String tip = dockTooltips[i];
                int tw = this.textRenderer.getWidth(tip) + 10;
                int tx = Math.max(4, Math.min(this.width - tw - 4, b[0] + b[2] / 2 - tw / 2));
                int ty = b[1] + b[3] + 5;
                if (ty + 14 > this.height - 4) ty = b[1] - 16;
                VoidWidgets.drawRoundedRect(ctx, tx, ty, tw, 13, 4, 0xEE171024, 0xF20D0916, 0x77C4B5FD, 1.0f);
                ctx.drawText(this.textRenderer, tip, tx + 5, ty + 3, 0xFFF7F5FA, false);
                break;
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static final int[] AMETYST_PALETTE = {
        0xFF6F4FAB, 0xFFFECBE6, 0xFF54398A, 0xFFFFFDD5, 0xFFCFA0F3, 0xFFB38EF3, 0xFF8D6ACC
    };
    private static final String[] AMETYST_SPRITE = {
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

    private void drawAmetystShardLogo(DrawContext ctx, int cx, int cy, int pxSize) {
        int ox = cx - (13 * pxSize) / 2;
        int oy = cy - (13 * pxSize) / 2;
        for (int y = 0; y < AMETYST_SPRITE.length; y++) {
            String row = AMETYST_SPRITE[y];
            for (int x = 0; x < row.length(); x++) {
                char ch = row.charAt(x);
                if (ch == '.') continue;
                int idx = ch - '0';
                if (idx >= 0 && idx < AMETYST_PALETTE.length) {
                    ctx.fill(ox + x * pxSize, oy + y * pxSize, ox + x * pxSize + pxSize, oy + y * pxSize + pxSize, AMETYST_PALETTE[idx]);
                }
            }
        }
    }
}
