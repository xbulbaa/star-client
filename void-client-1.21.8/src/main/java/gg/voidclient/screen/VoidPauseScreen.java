package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;

/**
 * Compact minimalist Ametyst ESC pause menu:
 * Wróć do gry, Ustawienia, Mod Menu, muted-red Wyjdź + small bottom-right
 * button to switch live back to classic Minecraft ESC GUI.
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
        int primaryH = 22;
        int secondaryH = 20;
        int gap = 6;
        int totalH = primaryH + gap + (secondaryH + gap) * 3 + secondaryH;
        int x = (this.width - btnW) / 2;
        int y = (this.height - totalH) / 2;

        addDrawableChild(new Void3DButton(
            x, y, btnW, primaryH,
            Text.literal("Wróć do gry"),
            Style.PRIMARY, 0.0f, VoidWidgets.ICON_PLAY,
            () -> {
                if (this.client != null) {
                    this.client.setScreen(null);
                    this.client.mouse.lockCursor();
                }
            }
        ));
        y += primaryH + gap;

        addDrawableChild(new Void3DButton(
            x, y, btnW, secondaryH,
            Text.literal("Ametyst"),
            Style.GLASS, 0.2f, VoidWidgets.ICON_POTIONS,
            () -> { if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this)); }
        ));
        y += secondaryH + gap;

        addDrawableChild(new Void3DButton(
            x, y, btnW, secondaryH,
            Text.literal("Ustawienia"),
            Style.GLASS, 0.35f,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        y += secondaryH + gap;

        addDrawableChild(new Void3DButton(
            x, y, btnW, secondaryH,
            Text.literal("Mod Menu"),
            Style.GLASS, 0.7f, VoidWidgets.ICON_GRID,
            () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }
        ));
        y += secondaryH + gap;

        addDrawableChild(new Void3DButton(
            x, y, btnW, secondaryH,
            Text.literal("Wyjdź"),
            Style.DANGER, 1.05f,
            this::disconnectToMenu
        ));

        int toggleW = 88;
        int toggleH = 18;
        addDrawableChild(new Void3DButton(
            this.width - toggleW - 10,
            this.height - toggleH - 10,
            toggleW, toggleH,
            Text.literal("Klasyczne GUI"),
            Style.GLASS, 1.4f,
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
        if (local) {
            this.client.disconnect(new MessageScreen(Text.translatable("menu.savingLevel")), false);
        } else {
            this.client.disconnect(new MessageScreen(Text.translatable("menu.disconnect")), false);
        }
        VoidTitleScreen title = new VoidTitleScreen();
        this.client.setScreen(local ? title : new VoidMultiplayerScreen(title));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x620B0714, 0x9A06030D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        String brandTop = "Ametyst";
        String brandSub = "client";
        ctx.drawTextWithShadow(this.textRenderer, brandTop, this.width - this.textRenderer.getWidth(brandTop) - 10, 9, 0xEEF7F5FA);
        ctx.drawText(this.textRenderer, brandSub, this.width - this.textRenderer.getWidth(brandSub) - 10, 19, 0xB8C4B5FD, false);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
