package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/**
 * Compact Lunar-style VOID CLIENT title screen:
 * Cosmic space + circular black hole + VOID wordmark + custom Konta (IAS) & Mody (Mod Menu) buttons.
 */
public final class VoidTitleScreen extends TitleScreen {
    private int[][] dockBounds = new int[0][];
    private String[] dockTooltips = new String[0];

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        int gap = Math.min(14, Math.max(8, this.width / 48));
        int btnW = Math.min(132, Math.max(96, (this.width - gap - 32) / 2));
        int btnH = 24;
        int rowW = btnW * 2 + gap;
        int rx = (this.width - rowW) / 2;
        int y = (int) (this.height * 0.59f);

        addDrawableChild(new Void3DButton(
            rx, y, btnW, btnH,
            Text.literal("Graj"),
            Style.PRIMARY, 0.0f, VoidWidgets.ICON_PLAY,
            () -> { if (this.client != null) this.client.setScreen(new SelectWorldScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            rx + btnW + gap, y, btnW, btnH,
            Text.literal("Serwery"),
            Style.GLASS, 0.8f, VoidWidgets.ICON_GLOBE,
            () -> { if (this.client != null) this.client.setScreen(new VoidMultiplayerScreen(this)); }
        ));

        // Second row: dedicated Void-styled Konta (IAS) & Mody (Mod Menu) buttons
        int row2Y = y + btnH + 6;
        addDrawableChild(new Void3DButton(
            10, 34, 72, 18,
            Text.literal("Ametyst"),
            Style.GLASS, 0.4f, VoidWidgets.ICON_POTIONS,
            () -> { if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            rx, row2Y, btnW, 22,
            Text.literal("Konta"),
            Style.GLASS, 1.1f, VoidWidgets.ICON_USER,
            () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            rx + btnW + gap, row2Y, btnW, 22,
            Text.literal("Mody"),
            Style.GLASS, 1.4f, VoidWidgets.ICON_GRID,
            () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }
        ));

        int iconSize = 24;
        int iconGap = 8;
        int dockW = iconSize * 4 + iconGap * 3;
        int dx = (this.width - dockW) / 2;
        int dy = Math.min(this.height - iconSize - 22, row2Y + 32);

        dockBounds = new int[][] {
            { dx, dy, iconSize, iconSize },
            { dx + (iconSize + iconGap), dy, iconSize, iconSize },
            { dx + (iconSize + iconGap) * 2, dy, iconSize, iconSize },
            { dx + (iconSize + iconGap) * 3, dy, iconSize, iconSize },
        };
        dockTooltips = new String[] { "Ustawienia", "Menu HUD (Prawy Shift)", "Język", "Wyjdź z gry" };

        addDrawableChild(new Void3DButton(
            dx, dy, iconSize, iconSize, Text.empty(), Style.ICON, 1.7f, VoidWidgets.ICON_GEAR,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap), dy, iconSize, iconSize, Text.empty(), Style.ICON, 2.1f, VoidWidgets.ICON_CROSSHAIR,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap) * 2, dy, iconSize, iconSize, Text.empty(), Style.ICON, 2.5f, VoidWidgets.ICON_GLOBE,
            () -> { if (this.client != null) this.client.setScreen(new LanguageOptionsScreen(this, this.client.options, this.client.getLanguageManager())); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap) * 3, dy, iconSize, iconSize, Text.empty(), Style.DANGER, 2.9f, VoidWidgets.ICON_POWER,
            () -> { if (this.client != null) this.client.scheduleStop(); }
        ));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Space backdrop rendered directly in render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        if (this.client != null) {
            VoidWidgets.drawPlayerBadge(ctx, this.textRenderer, 10, 10, this.client.getSession().getUsername());
        }

        String brandTop = "Ametyst";
        String brandSub = "client";
        ctx.drawTextWithShadow(this.textRenderer, brandTop, this.width - this.textRenderer.getWidth(brandTop) - 10, 9, 0xEEF7F5FA);
        ctx.drawText(this.textRenderer, brandSub, this.width - this.textRenderer.getWidth(brandSub) - 10, 19, 0xB8C4B5FD, false);

        drawTitleCrystal(ctx, this.width / 2, (int) (this.height * 0.25f) + VoidWidgets.floatOffset(0.1f, 2.0f));
        int wordmarkY = (int) (this.height * 0.40f) + VoidWidgets.floatOffset(0.3f, 1.2f);
        float titleScale = Math.max(2.0f, Math.min(2.75f, this.height / 108f));
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "AMETYST", this.width / 2, wordmarkY, titleScale, 0xFFFFFFFF, true);
        int subY = wordmarkY + Math.round(titleScale * 9.5f) + 2;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "client  ·  " + VoidIntegrations.getMinecraftVersion(), this.width / 2, subY, 0.92f, VoidClientMod.CONFIG.getAccentLightColor(), true);

        ctx.drawTextWithShadow(this.textRenderer, "Ametyst " + VoidClientMod.VERSION, 10, this.height - 13, 0x66C4B5FD);
        if (VoidClientMod.CONFIG.fpsBoostEnabled) {
            String boost = "FPS Boost";
            ctx.drawTextWithShadow(this.textRenderer, boost, this.width - this.textRenderer.getWidth(boost) - 10, this.height - 13, 0xBBD8CBFF);
        }

        for (Element child : this.children()) {
            if (child instanceof Drawable drawable) {
                drawable.render(ctx, mouseX, mouseY, delta);
            }
        }

        // Crisp hover tooltip for icon dock
        for (int i = 0; i < dockBounds.length; i++) {
            int[] b = dockBounds[i];
            if (mouseX >= b[0] && mouseX <= b[0] + b[2] && mouseY >= b[1] && mouseY <= b[1] + b[3]) {
                String tip = dockTooltips[i];
                int tw = this.textRenderer.getWidth(tip) + 10;
                int tx = Math.max(4, Math.min(this.width - tw - 4, b[0] + b[2] / 2 - tw / 2));
                int ty = b[1] + b[3] + 4;
                if (ty + 14 > this.height - 4) ty = b[1] - 16;
                VoidWidgets.drawGlassPanel(ctx, tx, ty, tw, 13, 0xE6140D22, 0xF00B0714, VoidWidgets.VOID_EXTRUDE, 0xAAC4B5FD, 0x1AC4B5FD, 1, false);
                ctx.drawText(this.textRenderer, tip, tx + 5, ty + 3, 0xFFF7F5FA, false);
                break;
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void drawTitleCrystal(DrawContext ctx, int cx, int cy) {
        ctx.fill(cx - 22, cy - 22, cx + 22, cy + 22, 0x18C4B5FD);
        drawAmetystShardLogo(ctx, cx, cy, 3);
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
        int totalW = 13 * pxSize;
        int totalH = 13 * pxSize;
        int ox = cx - totalW / 2;
        int oy = cy - totalH / 2;
        for (int y = 0; y < AMETYST_SPRITE.length; y++) {
            String row = AMETYST_SPRITE[y];
            for (int x = 0; x < row.length(); x++) {
                char ch = row.charAt(x);
                if (ch == '.') continue;
                int idx = ch - '0';
                if (idx >= 0 && idx < AMETYST_PALETTE.length) {
                    int px = ox + x * pxSize;
                    int py = oy + y * pxSize;
                    ctx.fill(px, py, px + pxSize, py + pxSize, AMETYST_PALETTE[idx]);
                }
            }
        }
    }

}
