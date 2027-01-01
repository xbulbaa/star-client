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
 * Glowing pixel-art amethyst crystal + "Ametyst" + spaced "CLIENT",
 * row 1 = Graj (lavender->white primary) + Serwery (dark frosted glass),
 * row 2 = 4 compact rounded-square icon buttons directly below.
 */
public final class VoidTitleScreen extends Screen {
    public VoidTitleScreen() {
        super(Text.literal("Ametyst"));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
    private int[][] dockBounds = new int[0][];
    private String[] dockTooltips = new String[0];

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();

        int gap = 8;
        int btnW = Math.min(112, Math.max(88, (this.width - gap - 60) / 2));
        int btnH = 22;
        int rowW = btnW * 2 + gap;
        int rx = (this.width - rowW) / 2;
        int y = (int) (this.height * 0.59f);

        addDrawableChild(new VoidCapsuleButton(
            rx, y, btnW, btnH,
            Text.literal("Graj"),
            Style.PRIMARY, VoidWidgets.ICON_NONE, 6,
            () -> { if (this.client != null) this.client.setScreen(new SelectWorldScreen(this)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            rx + btnW + gap, y, btnW, btnH,
            Text.literal("Serwery"),
            Style.GLASS, VoidWidgets.ICON_NONE, 6,
            () -> { if (this.client != null) this.client.setScreen(new VoidMultiplayerScreen(this)); }
        ));

        int iconSize = 21;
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
            dx, dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_USER, 6,
            () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            dx + (iconSize + iconGap), dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_GRID, 6,
            () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            dx + (iconSize + iconGap) * 2, dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_GEAR, 6,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new VoidCapsuleButton(
            dx + (iconSize + iconGap) * 3, dy, iconSize, iconSize, Text.empty(), Style.ICON, VoidWidgets.ICON_POTIONS, 6,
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

        if (this.client != null) {
            String user = this.client.getSession() != null ? this.client.getSession().getUsername() : "Gracz";
            String label = "Logged in as " + user;
            int bw = 18 + this.textRenderer.getWidth(label) + 10;
            VoidWidgets.drawCapsule(ctx, 10, 9, bw, 18, 0xB8070B12, 0xCC030508, 0x55FFFFFF, 1.0f);
            VoidWidgets.drawMiniFace(ctx, 16, 14, 8);
            ctx.drawTextWithShadow(this.textRenderer, label, 28, 14, 0xFFEFEAFF);
        }

        // Subtle glowing pixel-art Ametyst crystal centered above wordmark
        int cx = this.width / 2;
        int cy = (int) (this.height * 0.30f) + VoidWidgets.floatOffset(0.1f, 1.5f);
        int bhSize = Math.max(128, Math.min(200, Math.round(this.height * 0.56f)));
        VoidCosmicRenderer.renderBlackHole(ctx, cx, cy, bhSize);
        drawAmetystShardLogo(ctx, cx, cy, 3);

        // Bold white "Ametyst" wordmark + spaced lavender "C L I E N T"
        int wordmarkY = (int) (this.height * 0.43f);
        float titleScale = Math.max(2.0f, Math.min(2.65f, this.height / 110f));
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Ametyst", cx, wordmarkY, titleScale, 0xFFFFFFFF, true);
        int subY = wordmarkY + Math.round(titleScale * 9.5f) + 3;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "C  L  I  E  N  T", cx, subY, 0.85f, 0xD0A5F3FC, false);

        // Subtle bottom-left version text
        ctx.drawText(this.textRenderer, "Ametyst " + VoidClientMod.VERSION + " · " + VoidIntegrations.getMinecraftVersion(), 10, this.height - 14, 0x88E2E8F0, false);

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
