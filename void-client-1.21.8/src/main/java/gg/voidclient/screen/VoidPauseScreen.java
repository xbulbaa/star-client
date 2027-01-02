package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;

/**
 * Classic Compact Vertical Ametyst ESC Pause Menu:
 *  - Top-right "Ametyst / client" wordmark
 *  - Centered vertical 5-button stack: Wróć do gry, Ametyst, Ustawienia, Mod Menu, Wyjdź
 *  - Bottom-right "Klasyczne GUI" toggle pill back to vanilla ESC menu
 */
public final class VoidPauseScreen extends GameMenuScreen {
    private static final String[] LABELS = {
        "▸ Wróć do gry",
        "Ametyst",
        "Ustawienia",
        "Mod Menu",
        "Wyjdź"
    };

    private int btnX, btnW = 164, btnH = 22, gap = 7, startY;
    private int toggleX, toggleY, toggleW, toggleH = 18;
    private final float[] hovers = new float[LABELS.length];

    public VoidPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();

        btnW = Math.min(172, Math.max(132, this.width / 3));
        btnX = (this.width - btnW) / 2;
        int totalH = LABELS.length * btnH + (LABELS.length - 1) * gap;
        startY = (this.height - totalH) / 2;

        toggleW = Math.max(92, this.textRenderer.getWidth("Klasyczne GUI") + 20);
        toggleX = this.width - toggleW - 10;
        toggleY = this.height - toggleH - 10;
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < LABELS.length; i++) {
                int by = startY + i * (btnH + gap);
                if (hit(mouseX, mouseY, btnX, by, btnW, btnH)) {
                    if (i == 0 && this.client != null) {
                        this.client.setScreen(null);
                        this.client.mouse.lockCursor();
                    } else if (i == 1 && this.client != null) {
                        this.client.setScreen(new VoidAmetystScreen(this));
                    } else if (i == 2 && this.client != null) {
                        this.client.setScreen(new OptionsScreen(this, this.client.options));
                    } else if (i == 3 && this.client != null) {
                        this.client.setScreen(new VoidModsScreen(this));
                    } else if (i == 4) {
                        disconnectToMenu();
                    }
                    return true;
                }
            }
            if (hit(mouseX, mouseY, toggleX, toggleY, toggleW, toggleH)) {
                VoidClientMod.CONFIG.replaceEscMenu = false;
                VoidClientMod.CONFIG.save();
                if (this.client != null) this.client.setScreen(new GameMenuScreen(true));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x620A0812, 0x9E080610);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        // Top-right "Ametyst / client" wordmark
        String w1 = "Ametyst";
        String w2 = "client";
        ctx.drawTextWithShadow(this.textRenderer, w1, this.width - this.textRenderer.getWidth(w1) - 12, 10, 0xFFFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, w2, this.width - this.textRenderer.getWidth(w2) - 12, 20, 0xFFC4B5FD);

        // Centered vertical 5-button stack
        for (int i = 0; i < LABELS.length; i++) {
            int by = startY + i * (btnH + gap);
            boolean hov = hit(mouseX, mouseY, btnX, by, btnW, btnH);
            hovers[i] += ((hov ? 1.0f : 0.0f) - hovers[i]) * 0.24f;
            float h = hovers[i];
            int dy = by - Math.round(h * 1.0f);

            if (i == 0) {
                VoidWidgets.drawSoftGlowBorder(ctx, btnX, dy, btnW, btnH, 9, (Math.round(30.0f + 38.0f * h) << 24) | 0xC4B5FD, 3);
                VoidWidgets.drawCapsule(ctx, btnX, dy, btnW, btnH,
                    VoidWidgets.lerpArgb(0xFFF6F5FF, 0xFFFFFFFF, h),
                    VoidWidgets.lerpArgb(0xFFCFC6FA, 0xFFE6E0FE, h),
                    0xFFFFFFFF, 1.0f);
                ctx.drawText(this.textRenderer, LABELS[i], btnX + (btnW - this.textRenderer.getWidth(LABELS[i])) / 2, dy + 7, VoidWidgets.INK_DARK, false);
            } else if (i == 4) {
                VoidWidgets.drawCapsule(ctx, btnX, dy, btnW, btnH,
                    VoidWidgets.lerpArgb(0xCC3C232A, 0xE6542E38, h),
                    VoidWidgets.lerpArgb(0xD829171C, 0xEE3C2028, h),
                    VoidWidgets.lerpArgb(0x66FCA5A5, 0xCCFCA5A5, h), 1.0f);
                ctx.drawCenteredTextWithShadow(this.textRenderer, LABELS[i], btnX + btnW / 2, dy + 7, 0xFFFFEFEF);
            } else {
                VoidWidgets.drawCapsule(ctx, btnX, dy, btnW, btnH,
                    VoidWidgets.lerpArgb(0xCC1E182B, 0xE42C2440, h),
                    VoidWidgets.lerpArgb(0xD814101F, 0xEE1F1830, h),
                    VoidWidgets.lerpArgb(0x44FFFFFF, 0x99C4B5FD, h), 1.0f);
                ctx.drawCenteredTextWithShadow(this.textRenderer, LABELS[i], btnX + btnW / 2, dy + 7, 0xFFF5F3FF);
            }
        }

        // Bottom-right "Klasyczne GUI" toggle pill
        boolean hTog = hit(mouseX, mouseY, toggleX, toggleY, toggleW, toggleH);
        VoidWidgets.drawCapsule(ctx, toggleX, toggleY, toggleW, toggleH,
            hTog ? 0xE02A2240 : 0xC41A1526,
            hTog ? 0xEA1B162B : 0xD4100D18,
            hTog ? 0x99C4B5FD : 0x55FFFFFF, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Klasyczne GUI", toggleX + toggleW / 2, toggleY + 5, 0xFFF5F3FF);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
