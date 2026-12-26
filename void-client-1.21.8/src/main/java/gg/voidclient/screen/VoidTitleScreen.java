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
 * Does NOT invoke TitleScreen.render() so vanilla panorama / Minecraft logo / splash
 * never paint over the animated cosmic space, circular black hole ring, and VOID wordmark.
 */
public final class VoidTitleScreen extends TitleScreen {
    @Override
    protected void init() {
        this.clearChildren();
        int gap = Math.min(14, Math.max(8, this.width / 48));
        int btnW = Math.min(132, Math.max(96, (this.width - gap - 32) / 2));
        int btnH = 26;
        int rowW = btnW * 2 + gap;
        int rx = (this.width - rowW) / 2;
        int y = (int) (this.height * 0.62f);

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
            () -> { if (this.client != null) this.client.setScreen(new MultiplayerScreen(this)); }
        ));

        int iconSize = 24;
        int iconGap = 8;
        int dockW = iconSize * 4 + iconGap * 3;
        int dx = (this.width - dockW) / 2;
        int dy = Math.min(this.height - iconSize - 22, y + btnH + 13);

        addDrawableChild(new Void3DButton(
            dx, dy, iconSize, iconSize, Text.empty(), Style.ICON, 1.4f, VoidWidgets.ICON_GEAR,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap), dy, iconSize, iconSize, Text.empty(), Style.ICON, 1.9f, VoidWidgets.ICON_GRID,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + iconGap) * 2, dy, iconSize, iconSize, Text.empty(), Style.ICON, 2.4f, VoidWidgets.ICON_GLOBE,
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
        // Render ONLY our cosmic space, black hole ring, VOID wordmark, badges, and widgets.
        // Never call super.render() (TitleScreen.render) which overwrites with Pale Garden panorama & MC logo.
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        if (this.client != null) {
            VoidWidgets.drawPlayerBadge(ctx, this.textRenderer, 10, 10, this.client.getSession().getUsername());
        }

        int wordmarkY = (int) (this.height * 0.43f) + VoidWidgets.floatOffset(0.3f, 1.2f);
        float titleScale = Math.max(2.1f, Math.min(3.1f, this.height / 100f));
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "VOID", this.width / 2, wordmarkY, titleScale, 0xFFFFFFFF, true);
        int subY = wordmarkY + Math.round(titleScale * 9.5f) + 2;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "CLIENT  ·  1.21.8", this.width / 2, subY, 0.92f, 0xFF7DD3FC, true);

        ctx.drawTextWithShadow(this.textRenderer, "Void Client " + VoidClientMod.VERSION, 10, this.height - 13, 0x8894A3B8);
        if (VoidClientMod.CONFIG.fpsBoostEnabled) {
            String boost = "FPS Boost ON";
            ctx.drawTextWithShadow(this.textRenderer, boost, this.width - this.textRenderer.getWidth(boost) - 10, this.height - 13, 0xBB7DD3FC);
        }

        for (Element child : this.children()) {
            if (child instanceof Drawable drawable) {
                drawable.render(ctx, mouseX, mouseY, delta);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
