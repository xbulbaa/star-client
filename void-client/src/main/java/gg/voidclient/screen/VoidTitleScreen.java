package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/**
 * Compact Lunar-style VOID CLIENT main menu with floating 3D glass buttons over cosmic space.
 */
public final class VoidTitleScreen extends TitleScreen {
    @Override
    protected void init() {
        this.clearChildren();
        int btnW = 166;
        int btnH = 22;
        int cx = (this.width - btnW) / 2;
        int y = (int) (this.height * 0.52f);

        addDrawableChild(new Void3DButton(
            cx, y, btnW, btnH,
            Text.literal("▶  Graj"),
            Style.PRIMARY, 0.0f,
            () -> { if (this.client != null) this.client.setScreen(new SelectWorldScreen(this)); }
        ));
        y += 31;

        addDrawableChild(new Void3DButton(
            cx, y, btnW, btnH,
            Text.literal("Serwery"),
            Style.GLASS, 0.8f,
            () -> { if (this.client != null) this.client.setScreen(new MultiplayerScreen(this)); }
        ));
        y += 33;

        int iconSize = 24;
        int gap = 7;
        int dockW = iconSize * 4 + gap * 3;
        int dx = (this.width - dockW) / 2;

        addDrawableChild(new Void3DButton(
            dx, y, iconSize, iconSize, Text.literal("⚙"), Style.ICON, 1.4f,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + gap), y, iconSize, iconSize, Text.literal("▦"), Style.ICON, 1.9f,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + gap) * 2, y, iconSize, iconSize, Text.literal("PL"), Style.ICON, 2.4f,
            () -> { if (this.client != null) this.client.setScreen(new LanguageOptionsScreen(this, this.client.options, this.client.getLanguageManager())); }
        ));
        addDrawableChild(new Void3DButton(
            dx + (iconSize + gap) * 3, y, iconSize, iconSize, Text.literal("⏻"), Style.DANGER, 2.9f,
            () -> { if (this.client != null) this.client.scheduleStop(); }
        ));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        if (this.client != null) {
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 12, 12, "●", this.client.getSession().getUsername());
        }

        int wordmarkY = (int) (this.height * 0.41f) + VoidWidgets.floatOffset(0.3f, 1.2f);
        String brand = "VOID";
        String sub = "CLIENT · 1.21.4";
        ctx.drawTextWithShadow(this.textRenderer, brand, (this.width - this.textRenderer.getWidth(brand)) / 2, wordmarkY, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, sub, (this.width - this.textRenderer.getWidth(sub)) / 2, wordmarkY + 12, 0xFF7DD3FC);

        ctx.drawTextWithShadow(this.textRenderer, "Void Client " + VoidClientMod.VERSION, 10, this.height - 14, 0x8894A3B8);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
