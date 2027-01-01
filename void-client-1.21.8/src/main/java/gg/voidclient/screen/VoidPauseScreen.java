package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.VoidCapsuleButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;

/**
 * Compact 5-button capsule ESC pause menu:
 *   1. Wróć do gry (soft lavender->white pill, dark text + play icon)
 *   2. Ametyst     (dark frosted capsule -> opens VoidAmetystScreen menu)
 *   3. Ustawienia  (dark frosted capsule)
 *   4. Mod Menu    (dark frosted capsule)
 *   5. Wyjdź       (muted warm rose-brown capsule)
 */
public final class VoidPauseScreen extends GameMenuScreen {
    public VoidPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();

        int btnW = 148;
        int btnH = 20;
        int gap = 6;
        int totalH = btnH * 5 + gap * 4;
        int x = (this.width - btnW) / 2;
        int y = (this.height - totalH) / 2;

        addDrawableChild(new VoidCapsuleButton(
            x, y, btnW, btnH,
            Text.literal("Wróć do gry"),
            Style.PRIMARY, VoidWidgets.ICON_PLAY,
            () -> {
                if (this.client != null) {
                    this.client.setScreen(null);
                    this.client.mouse.lockCursor();
                }
            }
        ));
        y += btnH + gap;

        addDrawableChild(new VoidCapsuleButton(
            x, y, btnW, btnH,
            Text.literal("Ametyst"),
            Style.GLASS, VoidWidgets.ICON_POTIONS,
            () -> { if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this)); }
        ));
        y += btnH + gap;

        addDrawableChild(new VoidCapsuleButton(
            x, y, btnW, btnH,
            Text.literal("Ustawienia"),
            Style.GLASS, VoidWidgets.ICON_NONE,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        y += btnH + gap;

        addDrawableChild(new VoidCapsuleButton(
            x, y, btnW, btnH,
            Text.literal("Mod Menu"),
            Style.GLASS, VoidWidgets.ICON_NONE,
            () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }
        ));
        y += btnH + gap;

        addDrawableChild(new VoidCapsuleButton(
            x, y, btnW, btnH,
            Text.literal("Wyjdź"),
            Style.DANGER, VoidWidgets.ICON_NONE,
            this::disconnectToMenu
        ));

        int toggleW = Math.max(96, this.textRenderer.getWidth("Klasyczne GUI") + 22);
        int toggleH = 17;
        addDrawableChild(new VoidCapsuleButton(
            this.width - toggleW - 10,
            this.height - toggleH - 10,
            toggleW, toggleH,
            Text.literal("Klasyczne GUI"),
            Style.GLASS, VoidWidgets.ICON_NONE,
            () -> {
                VoidClientMod.CONFIG.replaceEscMenu = false;
                VoidClientMod.CONFIG.save();
                if (this.client != null) {
                    this.client.setScreen(new GameMenuScreen(true));
                }
            }
        ));
    }

    private void disconnectToMenu() {
        if (this.client == null) return;
        boolean local = this.client.isInSingleplayer();
        if (this.client.world != null) {
            this.client.world.disconnect(Text.translatable("multiplayer.disconnect.generic"));
        }
        this.client.disconnect(new MessageScreen(Text.translatable("menu.savingLevel")), false);
        VoidTitleScreen title = new VoidTitleScreen();
        this.client.setScreen(local ? title : new VoidMultiplayerScreen(title));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x44020509, 0x7E000205);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        // Subtle floating ambient amethyst dust motes over the pause backdrop
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.28f);

        String brandTop = "Ametyst";
        String brandSub = "client";
        int bTopW = this.textRenderer.getWidth(brandTop);
        int bxRight = this.width - 10;
        ctx.drawTextWithShadow(this.textRenderer, brandTop, bxRight - bTopW, 9, 0xF2F7F5FA);
        ctx.drawText(this.textRenderer, brandSub, bxRight - this.textRenderer.getWidth(brandSub), 19, 0xC8D4BBFF, false);
        VoidWidgets.drawAuroraAccentBar(ctx, bxRight - Math.max(bTopW, 42), 29, Math.max(bTopW, 42), 1);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
