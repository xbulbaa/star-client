package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Classic Centered Frameless Ametyst Title Screen:
 *  - Fixed blurred amethyst geode background (NO black hole in menus!)
 *  - Top-left clickable "Logged in as <nick>" pill
 *  - Centered glowing amethyst crystal + bold "Ametyst" + spaced "CLIENT"
 *  - Side-by-side Pearl-lavender "Graj" + dark rounded "Serwery"
 *  - 4 rounded icon squares below: Konta, Mod Menu, Ustawienia, Ametyst
 *  - Bottom-left version label, bottom-right compact exit button
 */
public final class VoidTitleScreen extends Screen {
    private static final int[] ICON_IDS = {
        VoidWidgets.ICON_USER,
        VoidWidgets.ICON_GRID,
        VoidWidgets.ICON_GEAR,
        VoidWidgets.ICON_POTIONS
    };
    private static final String[] ICON_TIPS = {
        "Konta",
        "Mod Menu",
        "Ustawienia",
        "Ametyst"
    };

    private int badgeX, badgeY, badgeW, badgeH = 20;
    private int playX, playY, srvX, srvY, mainBtnW = 104, mainBtnH = 22;
    private final int[] sqX = new int[4];
    private int sqY, sqSize = 24;
    private int exitX, exitY, exitSize = 22;
    private int centerX, crystalY, titleY, subY;

    private float playHover = 0.0f;
    private float srvHover = 0.0f;
    private final float[] sqHover = new float[4];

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

        centerX = this.width / 2;
        int cy = this.height / 2;
        crystalY = Math.max(46, cy - 58);
        titleY = crystalY + 26;
        subY = titleY + 21;

        int gap = 8;
        mainBtnW = Math.min(108, Math.max(82, (this.width - 64) / 3));
        int rowW = mainBtnW * 2 + gap;
        playX = centerX - rowW / 2;
        playY = subY + 22;
        srvX = playX + mainBtnW + gap;
        srvY = playY;

        int sqGap = 7;
        int sqTotal = sqSize * 4 + sqGap * 3;
        int sqStart = centerX - sqTotal / 2;
        sqY = playY + mainBtnH + 10;
        for (int i = 0; i < 4; i++) {
            sqX[i] = sqStart + i * (sqSize + sqGap);
        }

        badgeX = 10;
        badgeY = 10;
        exitX = this.width - exitSize - 10;
        exitY = this.height - exitSize - 10;
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private String getUsername() {
        if (this.client != null && this.client.getSession() != null) {
            String u = this.client.getSession().getUsername();
            if (u != null && !u.isEmpty()) return u;
        }
        return "Gracz";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.client != null) {
            if (hit(mouseX, mouseY, badgeX, badgeY, badgeW, badgeH)) {
                this.client.setScreen(new VoidAccountsScreen(this));
                return true;
            }
            if (hit(mouseX, mouseY, playX, playY, mainBtnW, mainBtnH)) {
                this.client.setScreen(new SelectWorldScreen(this));
                return true;
            }
            if (hit(mouseX, mouseY, srvX, srvY, mainBtnW, mainBtnH)) {
                this.client.setScreen(new VoidMultiplayerScreen(this));
                return true;
            }
            for (int i = 0; i < 4; i++) {
                if (hit(mouseX, mouseY, sqX[i], sqY, sqSize, sqSize)) {
                    switch (i) {
                        case 0 -> this.client.setScreen(new VoidAccountsScreen(this));
                        case 1 -> this.client.setScreen(new VoidModsScreen(this));
                        case 2 -> this.client.setScreen(new OptionsScreen(this, this.client.options));
                        case 3 -> this.client.setScreen(new VoidAmetystScreen(this));
                        default -> {}
                    }
                    return true;
                }
            }
            if (hit(mouseX, mouseY, exitX, exitY, exitSize, exitSize)) {
                this.client.scheduleStop();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && this.client != null) {
            this.client.setScreen(new SelectWorldScreen(this));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        // Top-left clickable "Logged in as <nick>" pill
        String user = getUsername();
        String badgeText = "Logged in as " + user;
        badgeW = 24 + this.textRenderer.getWidth(badgeText) + 10;
        boolean hovBadge = hit(mouseX, mouseY, badgeX, badgeY, badgeW, badgeH);
        VoidWidgets.drawCapsule(ctx, badgeX, badgeY, badgeW, badgeH,
            hovBadge ? 0xD8241C38 : 0xB8141022,
            hovBadge ? 0xE6181228 : 0xCC0D0A17,
            hovBadge ? 0x88C4B5FD : 0x44FFFFFF, 1.0f);
        VoidWidgets.drawMiniFace(ctx, badgeX + 7, badgeY + 6, 8);
        ctx.drawTextWithShadow(this.textRenderer, badgeText, badgeX + 20, badgeY + 6, 0xFFF3F0FF);

        // Centered glowing amethyst crystal + wordmark
        int bob = Math.round((float) Math.sin(VoidWidgets.animTime() * 1.4) * 1.5f);
        VoidCosmicRenderer.renderCrystalGlow(ctx, centerX, crystalY + bob, 68);
        VoidWidgets.drawAmetystCrystal(ctx, centerX, crystalY + bob, 3);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Ametyst", centerX, titleY, 2.05f, 0xFFFFFFFF, true);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "C  L  I  E  N  T", centerX, subY, 0.85f, 0xFFC4B5FD, false);

        // Side-by-side main buttons: Pearl "Graj" + dark rounded "Serwery"
        boolean hPlay = hit(mouseX, mouseY, playX, playY, mainBtnW, mainBtnH);
        playHover += ((hPlay ? 1.0f : 0.0f) - playHover) * 0.24f;
        int py = playY - Math.round(playHover * 1.0f);
        VoidWidgets.drawSoftGlowBorder(ctx, playX, py, mainBtnW, mainBtnH, 6, (Math.round(32.0f + 36.0f * playHover) << 24) | 0xC4B5FD, 3);
        VoidWidgets.drawRoundedRect(ctx, playX, py, mainBtnW, mainBtnH, 6,
            VoidWidgets.lerpArgb(0xFFF6F5FF, 0xFFFFFFFF, playHover),
            VoidWidgets.lerpArgb(0xFFD5CEF8, 0xFFEDE9FE, playHover),
            0xFFFFFFFF, 1.0f);
        ctx.drawText(this.textRenderer, "Graj", playX + (mainBtnW - this.textRenderer.getWidth("Graj")) / 2, py + 7, VoidWidgets.INK_DARK, false);

        boolean hSrv = hit(mouseX, mouseY, srvX, srvY, mainBtnW, mainBtnH);
        srvHover += ((hSrv ? 1.0f : 0.0f) - srvHover) * 0.24f;
        int sy = srvY - Math.round(srvHover * 1.0f);
        VoidWidgets.drawRoundedRect(ctx, srvX, sy, mainBtnW, mainBtnH, 6,
            VoidWidgets.lerpArgb(0xCC1C162B, 0xE629203E, srvHover),
            VoidWidgets.lerpArgb(0xD8110D1C, 0xEE1B142B, srvHover),
            VoidWidgets.lerpArgb(0x44FFFFFF, 0x99C4B5FD, srvHover), 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Serwery", srvX + mainBtnW / 2, sy + 7, 0xFFF5F3FF);

        // 4 centered rounded icon squares below: Konta, Mod Menu, Ustawienia, Ametyst
        String hoveredTip = null;
        for (int i = 0; i < 4; i++) {
            boolean hv = hit(mouseX, mouseY, sqX[i], sqY, sqSize, sqSize);
            sqHover[i] += ((hv ? 1.0f : 0.0f) - sqHover[i]) * 0.24f;
            float h = sqHover[i];
            int y = sqY - Math.round(h * 1.0f);
            VoidWidgets.drawRoundedRect(ctx, sqX[i], y, sqSize, sqSize, 6,
                VoidWidgets.lerpArgb(0xCC1C162B, 0xE62B2242, h),
                VoidWidgets.lerpArgb(0xD8110D1C, 0xEE1B142B, h),
                VoidWidgets.lerpArgb(0x38FFFFFF, 0x99C4B5FD, h), 1.0f);
            VoidWidgets.drawIcon(ctx, ICON_IDS[i], sqX[i] + sqSize / 2, y + sqSize / 2,
                VoidWidgets.lerpArgb(0xFFD8D0F0, 0xFFFFFFFF, h));
            if (hv) hoveredTip = ICON_TIPS[i];
        }
        if (hoveredTip != null) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, hoveredTip, centerX, sqY + sqSize + 7, 0xFFD8B4FE);
        }

        // Bottom-left subtle version mark
        String ver = "Ametyst " + VoidClientMod.VERSION + " · " + VoidIntegrations.getMinecraftVersion();
        ctx.drawTextWithShadow(this.textRenderer, ver, 10, this.height - 15, 0x99E4E0F5);

        // Bottom-right compact exit button
        boolean hovExit = hit(mouseX, mouseY, exitX, exitY, exitSize, exitSize);
        VoidWidgets.drawRoundedRect(ctx, exitX, exitY, exitSize, exitSize, 6,
            hovExit ? 0xE64B1C28 : 0xB8211016,
            hovExit ? 0xEE2B0E17 : 0xCC12080C,
            hovExit ? 0xD8FB7185 : 0x55FB7185, 1.0f);
        VoidWidgets.drawIcon(ctx, VoidWidgets.ICON_POWER, exitX + exitSize / 2, exitY + exitSize / 2, hovExit ? 0xFFFFFFFF : 0xFFFB7185);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
