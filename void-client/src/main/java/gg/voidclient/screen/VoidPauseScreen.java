package gg.voidclient.screen;

import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.OpenToLanScreen;
import net.minecraft.client.gui.screen.StatsScreen;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.text.Text;

/**
 * Frameless 3D floating Void Client ESC pause menu — zero outer box or border frame.
 */
public final class VoidPauseScreen extends GameMenuScreen {
    private int centerX;
    private int topY;

    public VoidPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        this.clearChildren();
        centerX = this.width / 2;
        topY = (this.height - 196) / 2;

        int fullW = 264;
        int halfW = (fullW - 12) / 2;
        int x0 = centerX - fullW / 2;
        int y = topY + 42;

        addDrawableChild(new Void3DButton(
            x0, y, fullW, 26,
            Text.literal("▶  Wróć do gry"),
            Style.PRIMARY, 0.0f,
            () -> {
                if (this.client != null) {
                    this.client.setScreen(null);
                    this.client.mouse.lockCursor();
                }
            }
        ));
        y += 38;

        addDrawableChild(new Void3DButton(
            x0, y, halfW, 24, Text.literal("Ustawienia"), Style.GLASS, 0.5f,
            () -> { if (this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options)); }
        ));
        addDrawableChild(new Void3DButton(
            x0 + halfW + 12, y, halfW, 24, Text.literal("Moduły HUD"), Style.GLASS, 1.0f,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }
        ));
        y += 33;

        addDrawableChild(new Void3DButton(
            x0, y, halfW, 24, Text.literal("Postępy"), Style.GLASS, 1.5f,
            () -> {
                if (this.client != null && this.client.player != null) {
                    this.client.setScreen(new AdvancementsScreen(this.client.player.networkHandler.getAdvancementHandler(), this));
                }
            }
        ));
        addDrawableChild(new Void3DButton(
            x0 + halfW + 12, y, halfW, 24, Text.literal("Statystyki"), Style.GLASS, 2.0f,
            () -> {
                if (this.client != null && this.client.player != null) {
                    this.client.setScreen(new StatsScreen(this, this.client.player.getStatHandler()));
                }
            }
        ));
        y += 33;

        addDrawableChild(new Void3DButton(
            x0, y, halfW, 24, Text.literal("Paczki zasobów"), Style.GLASS, 2.5f,
            () -> {
                if (this.client != null) {
                    this.client.setScreen(new PackScreen(
                        this.client.getResourcePackManager(),
                        manager -> {
                            this.client.options.refreshResourcePacks(manager);
                            this.client.setScreen(this);
                        },
                        this.client.getResourcePackDir(),
                        Text.literal("Paczki zasobów")
                    ));
                }
            }
        ));
        addDrawableChild(new Void3DButton(
            x0 + halfW + 12, y, halfW, 24, Text.literal("Open to LAN"), Style.GLASS, 3.0f,
            () -> {
                if (this.client != null && this.client.isIntegratedServerRunning()) {
                    this.client.setScreen(new OpenToLanScreen(this));
                }
            }
        ));
        y += 38;

        addDrawableChild(new Void3DButton(
            centerX - 88, y, 176, 22,
            Text.literal("Wyjdź do menu"),
            Style.DANGER, 3.5f,
            this::disconnectToMenu
        ));
    }

    private void disconnectToMenu() {
        if (this.client == null) return;
        boolean local = this.client.isInSingleplayer();
        if (this.client.world != null) this.client.world.disconnect();
        this.client.disconnect();
        VoidTitleScreen title = new VoidTitleScreen();
        this.client.setScreen(local ? title : new MultiplayerScreen(title));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Pure open translucent backdrop — NO outer rectangular card or border frame
        ctx.fillGradient(0, 0, this.width, this.height, 0x9E02050C, 0xCC030712);

        int hy = topY + VoidWidgets.floatOffset(0.2f, 1.3f);
        String title = "VOID";
        String sub = "CLIENT";
        ctx.drawTextWithShadow(this.textRenderer, title, centerX - this.textRenderer.getWidth(title) / 2, hy, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, sub, centerX - this.textRenderer.getWidth(sub) / 2, hy + 12, 0xFF7DD3FC);

        if (this.client != null) {
            String nick = this.client.getSession().getUsername();
            VoidWidgets.drawChip3D(ctx, this.textRenderer, centerX + 34, hy + 2, "●", nick);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
