package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.text.Text;

/**
 * Ametyst Obsidian 2.0 ESC Pause Menu — Complete Bento Redesign:
 *  - Floating top status pill (brand + live FPS)
 *  - Left tall luminous pearl hero card ("Wróć do gry")
 *  - Right 2x2 sleek glass tile grid (Ametyst, Ustawienia, Mod Menu, Wyjdź)
 *  - Bottom compact switcher back to vanilla ESC ("Klasyczne GUI")
 */
public final class VoidPauseScreen extends GameMenuScreen {
    private static final String[] TILE_TITLES = { "Ametyst", "Ustawienia", "Mod Menu", "Wyjdź" };
    private static final String[] TILE_SUBS = { "Hub klienta", "Opcje gry", "Biblioteka", "Rozłącz" };
    private static final int[] TILE_ICONS = {
        VoidWidgets.ICON_POTIONS,
        VoidWidgets.ICON_GEAR,
        VoidWidgets.ICON_GRID,
        VoidWidgets.ICON_POWER
    };

    private int shellX, shellY, shellW, shellH;
    private int heroX, heroY, heroW, heroH;
    private final int[] tileX = new int[4];
    private final int[] tileY = new int[4];
    private int tileW, tileH;
    private int toggleX, toggleY, toggleW, toggleH = 18;

    private float heroHover = 0.0f;
    private final float[] tileHover = new float[4];

    public VoidPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();

        shellW = Math.min(344, Math.max(250, this.width - 36));
        shellH = 114;
        shellX = (this.width - shellW) / 2;
        shellY = (this.height - shellH) / 2 + 8;

        int pad = 9;
        int gap = 7;
        heroX = shellX + pad;
        heroY = shellY + pad;
        heroW = Math.round((shellW - pad * 2 - gap) * 0.38f);
        heroH = shellH - pad * 2;

        int gridX = heroX + heroW + gap;
        int gridW = shellW - pad * 2 - heroW - gap;
        tileW = (gridW - gap) / 2;
        tileH = (heroH - gap) / 2;
        for (int i = 0; i < 4; i++) {
            int c = i % 2;
            int r = i / 2;
            tileX[i] = gridX + c * (tileW + gap);
            tileY[i] = heroY + r * (tileH + gap);
        }

        toggleW = Math.max(92, this.textRenderer.getWidth("Klasyczne GUI") + 20);
        toggleX = (this.width - toggleW) / 2;
        toggleY = Math.min(this.height - toggleH - 10, shellY + shellH + 10);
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
            if (hit(mouseX, mouseY, heroX, heroY, heroW, heroH)) {
                if (this.client != null) {
                    this.client.setScreen(null);
                    this.client.mouse.lockCursor();
                }
                return true;
            }
            for (int i = 0; i < 4; i++) {
                if (hit(mouseX, mouseY, tileX[i], tileY[i], tileW, tileH)) {
                    if (i == 0 && this.client != null) this.client.setScreen(new VoidAmetystScreen(this));
                    else if (i == 1 && this.client != null) this.client.setScreen(new OptionsScreen(this, this.client.options));
                    else if (i == 2 && this.client != null) this.client.setScreen(new VoidModsScreen(this));
                    else if (i == 3) disconnectToMenu();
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
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x6206070C, 0xA805050A);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.24f);

        float openP = VoidWidgets.genieProgress(0.0f);
        int lift = Math.round((1.0f - openP) * 10.0f);

        // Top floating status pill: AMETYST · Wstrzymano · live FPS
        int fps = this.client != null ? this.client.getCurrentFps() : 0;
        String pillTxt = "AMETYST  ·  Wstrzymano  ·  " + fps + " FPS";
        int pw = this.textRenderer.getWidth(pillTxt) + 22;
        int px = (this.width - pw) / 2;
        int py = Math.max(12, shellY - 28) + lift;
        VoidWidgets.drawCapsule(ctx, px, py, pw, 18, VoidWidgets.OBS_TOP, VoidWidgets.OBS_BOT, 0x33FFFFFF, Math.max(0.15f, openP));
        ctx.fill(px + 7, py + 7, px + 11, py + 11, 0xFF34D399);
        ctx.drawTextWithShadow(this.textRenderer, pillTxt, px + 15, py + 5, VoidWidgets.TEXT_MAIN);

        // Outer floating obsidian Bento dock
        VoidWidgets.drawObsidianWindow(ctx, shellX, shellY + lift, shellW, shellH, 10, Math.max(0.12f, openP));
        VoidWidgets.drawAuroraAccentBar(ctx, shellX + 18, shellY + lift, shellW - 36, 1);

        // Left tall Pearl-White Hero Card: Wróć do gry
        boolean hHero = hit(mouseX, mouseY, heroX, heroY, heroW, heroH);
        heroHover += ((hHero ? 1.0f : 0.0f) - heroHover) * 0.24f;
        int hy = heroY + lift - Math.round(heroHover * 1.2f);
        VoidWidgets.drawSoftGlowBorder(ctx, heroX, hy, heroW, heroH, 7, (Math.round((36.0f + 40.0f * heroHover) * openP) << 24) | 0xC4B5FD, 3);
        VoidWidgets.drawRoundedRect(ctx, heroX, hy, heroW, heroH, 7,
            VoidWidgets.lerpArgb(0xFFF6F5FF, 0xFFFFFFFF, heroHover),
            VoidWidgets.lerpArgb(0xFFD5CEF8, 0xFFECE7FE, heroHover),
            0xFFFFFFFF, Math.max(0.12f, openP));
        float cyc = (float) ((VoidWidgets.animTime() * 0.22) % 1.0);
        if (cyc < 0.36f) {
            VoidWidgets.drawShimmerSweep(ctx, heroX, hy, heroW, heroH, 7, cyc / 0.36f, 0.72f * openP);
        }
        VoidWidgets.drawGlowCircle(ctx, heroX + heroW / 2, hy + heroH / 2 - 11, 13, 0x1A0A0A12);
        VoidWidgets.drawIcon(ctx, VoidWidgets.ICON_PLAY, heroX + heroW / 2 + 1, hy + heroH / 2 - 11, VoidWidgets.INK_DARK);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Wróć do gry", heroX + heroW / 2, hy + heroH / 2 + 8, 1.0f, VoidWidgets.INK_DARK, false);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Kontynuuj", heroX + heroW / 2, hy + heroH / 2 + 20, 0.75f, 0xAA2B2640, false);

        // Right 2x2 Bento Glass Tiles
        for (int i = 0; i < 4; i++) {
            boolean hv = hit(mouseX, mouseY, tileX[i], tileY[i], tileW, tileH);
            tileHover[i] += ((hv ? 1.0f : 0.0f) - tileHover[i]) * 0.24f;
            float h = tileHover[i];
            int tx = tileX[i];
            int ty = tileY[i] + lift - Math.round(h * 1.0f);
            boolean danger = (i == 3);
            int top = danger ? VoidWidgets.lerpArgb(0xCC241117, 0xE6451B27, h) : VoidWidgets.lerpArgb(0xCC141620, 0xE4202334, h);
            int bot = danger ? VoidWidgets.lerpArgb(0xD814080C, 0xEE290D16, h) : VoidWidgets.lerpArgb(0xD80B0C13, 0xEE141622, h);
            int rim = danger ? VoidWidgets.lerpArgb(0x44FB7185, 0xCCFB7185, h) : VoidWidgets.lerpArgb(0x22FFFFFF, 0x80C4B5FD, h);
            if (h > 0.08f) {
                VoidWidgets.drawSoftGlowBorder(ctx, tx, ty, tileW, tileH, 7, (Math.round(36.0f * h * openP) << 24) | (danger ? 0xFB7185 : 0xA78BFA), 2);
            }
            VoidWidgets.drawRoundedRect(ctx, tx, ty, tileW, tileH, 7, top, bot, rim, Math.max(0.12f, openP));
            if (h > 0.08f) {
                float hs = (float) ((VoidWidgets.animTime() * 0.72 + i * 0.19) % 1.25) - 0.12f;
                VoidWidgets.drawShimmerSweep(ctx, tx, ty, tileW, tileH, 7, hs, h * 0.48f * openP);
            }
            int iconCol = danger ? VoidWidgets.lerpArgb(0xFFFB7185, 0xFFFFFFFF, h) : VoidWidgets.lerpArgb(i == 0 ? 0xFFC4B5FD : VoidWidgets.TEXT_MUTED, 0xFFFFFFFF, h);
            VoidWidgets.drawIcon(ctx, TILE_ICONS[i], tx + 13, ty + 14, iconCol);
            ctx.drawTextWithShadow(this.textRenderer, TILE_TITLES[i], tx + 23, ty + 10, danger ? VoidWidgets.lerpArgb(0xFFFCA5A5, 0xFFFFFFFF, h) : VoidWidgets.TEXT_MAIN);
            VoidWidgets.drawScaledText(ctx, this.textRenderer, TILE_SUBS[i], tx + 10, ty + tileH - 13, 0.76f, danger ? 0x99FB7185 : VoidWidgets.TEXT_DIM, false);
        }

        // Bottom pill toggle back to classic vanilla ESC menu
        boolean hTog = hit(mouseX, mouseY, toggleX, toggleY, toggleW, toggleH);
        VoidWidgets.drawCapsule(ctx, toggleX, toggleY + lift, toggleW, toggleH,
            hTog ? 0xE0202334 : 0xB80E0F16,
            hTog ? 0xEA121420 : 0xCC090A10,
            hTog ? 0x77C4B5FD : 0x26FFFFFF, Math.max(0.15f, openP));
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Klasyczne GUI", toggleX + toggleW / 2, toggleY + lift + 5, hTog ? VoidWidgets.TEXT_MAIN : VoidWidgets.TEXT_MUTED);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
