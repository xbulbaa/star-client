package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Ametyst Obsidian 2.0 Title Screen — Complete Ground-Up Redesign:
 *  - Split cinematic layout: sleek left frosted-obsidian command rail + open geode showcase
 *  - Keeps fixed blurred amethyst geode background (NO black hole in menus!)
 *  - Vertical architectural nav list with icons, hover wipe, and sliding chevrons
 *  - Anchored bottom profile card (clickable -> Accounts) + compact exit button
 */
public final class VoidTitleScreen extends Screen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] NAV_LABELS = { "Graj", "Serwery", "Ametyst", "Mod Menu", "Konta", "Ustawienia" };
    private static final int[] NAV_ICONS = {
        VoidWidgets.ICON_PLAY,
        VoidWidgets.ICON_GLOBE,
        VoidWidgets.ICON_POTIONS,
        VoidWidgets.ICON_GRID,
        VoidWidgets.ICON_USER,
        VoidWidgets.ICON_GEAR
    };

    private int sideW;
    private int navX, navW, navStartY, navH = 21, navGap = 4;
    private int profX, profY, profW, profH = 26;
    private int exitX, exitY, exitS = 22;
    private final float[] navHover = new float[NAV_LABELS.length];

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
        sideW = Math.min(182, Math.max(142, Math.round(this.width * 0.34f)));
        navX = 12;
        navW = sideW - 24;
        int totalNavH = NAV_LABELS.length * navH + (NAV_LABELS.length - 1) * navGap;
        navStartY = Math.max(76, (this.height - totalNavH) / 2 + 8);
        profX = 12;
        profY = this.height - profH - 12;
        profW = sideW - 24 - exitS - 5;
        exitX = profX + profW + 5;
        exitY = profY + (profH - exitS) / 2;
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void triggerNav(int idx) {
        if (this.client == null) return;
        switch (idx) {
            case 0 -> this.client.setScreen(new SelectWorldScreen(this));
            case 1 -> this.client.setScreen(new VoidMultiplayerScreen(this));
            case 2 -> this.client.setScreen(new VoidAmetystScreen(this));
            case 3 -> this.client.setScreen(new VoidModsScreen(this));
            case 4 -> this.client.setScreen(new VoidAccountsScreen(this));
            case 5 -> this.client.setScreen(new OptionsScreen(this, this.client.options));
            default -> {}
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < NAV_LABELS.length; i++) {
                int ny = navStartY + i * (navH + navGap);
                if (hit(mouseX, mouseY, navX, ny, navW, navH)) {
                    triggerNav(i);
                    return true;
                }
            }
            if (hit(mouseX, mouseY, profX, profY, profW, profH)) {
                if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this));
                return true;
            }
            if (hit(mouseX, mouseY, exitX, exitY, exitS, exitS)) {
                if (this.client != null) this.client.scheduleStop();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            triggerNav(0);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        float openP = VoidWidgets.genieProgress(0.0f);
        int slideX = Math.round((1.0f - openP) * -18.0f);

        // Full-height sleek frosted obsidian command sidebar (left) with soft right falloff
        ctx.fillGradient(0, 0, sideW + slideX, this.height, 0xDF0A0B12, 0xEB07070D);
        // Subtle frosted right border hairline + animated prism edge
        ctx.fill(sideW + slideX - 1, 0, sideW + slideX, this.height, 0x22FFFFFF);
        VoidWidgets.drawActiveRail(ctx, sideW + slideX - 2, Math.max(12, this.height / 5), Math.max(24, this.height * 3 / 5));
        // Soft right outer drop shadow fade
        for (int s = 0; s < 10; s++) {
            int sa = Math.round(36.0f * (1.0f - s / 10.0f));
            ctx.fill(sideW + slideX + s, 0, sideW + slideX + s + 1, this.height, (sa << 24) | 0x000000);
        }

        // Brand lockup at top of sidebar: glowing crystal + bold AMETYST + CLIENT tag
        int bx = navX + slideX;
        int logoBob = Math.round((float) Math.sin(VoidWidgets.animTime() * 1.5) * 1.4f);
        VoidCosmicRenderer.renderCrystalGlow(ctx, bx + 16, 30 + logoBob, 52);
        VoidWidgets.drawAmetystCrystal(ctx, bx + 16, 30 + logoBob, 2);
        VoidWidgets.drawScaledText(ctx, this.textRenderer, "AMETYST", bx + 35, 19, 1.35f, VoidWidgets.TEXT_MAIN, true);
        VoidWidgets.drawScaledText(ctx, this.textRenderer, "CLIENT  ·  " + VoidClientMod.VERSION, bx + 36, 33, 0.72f, 0xB8C4B5FD, false);
        VoidWidgets.drawAuroraAccentBar(ctx, bx, 52, navW, 1);

        // Clean vertical navigation stack
        for (int i = 0; i < NAV_LABELS.length; i++) {
            float st = VoidWidgets.genieProgress(0.4f + i * 0.35f);
            int ny = navStartY + i * (navH + navGap) + Math.round((1.0f - st) * 6.0f);
            int rx = bx;
            boolean hov = hit(mouseX, mouseY, navX, navStartY + i * (navH + navGap), navW, navH);
            navHover[i] += ((hov ? 1.0f : 0.0f) - navHover[i]) * 0.24f;
            float h = navHover[i];
            float op = Math.max(0.08f, st);

            if (i == 0) {
                // Hero pearl-white primary action
                VoidWidgets.drawSoftGlowBorder(ctx, rx, ny, navW, navH, 5, (Math.round((34.0f + 36.0f * h) * op) << 24) | 0xC4B5FD, 3);
                VoidWidgets.drawRoundedRect(ctx, rx, ny, navW, navH, 5,
                    VoidWidgets.lerpArgb(0xFFF6F5FF, 0xFFFFFFFF, h),
                    VoidWidgets.lerpArgb(0xFFD9D3FA, 0xFFEDE9FE, h),
                    0xFFFFFFFF, op);
                float cyc = (float) ((VoidWidgets.animTime() * 0.22) % 1.0);
                if (cyc < 0.35f) {
                    VoidWidgets.drawShimmerSweep(ctx, rx, ny, navW, navH, 5, cyc / 0.35f, 0.65f * op);
                }
                VoidWidgets.drawIcon(ctx, NAV_ICONS[i], rx + 12, ny + navH / 2, VoidWidgets.scaleAlpha(VoidWidgets.INK_DARK, op));
                ctx.drawText(this.textRenderer, NAV_LABELS[i], rx + 24, ny + 7, VoidWidgets.scaleAlpha(VoidWidgets.INK_DARK, op), false);
                VoidWidgets.drawRightChevron(ctx, rx + navW - 10 + Math.round(h * 2.0f), ny + navH / 2, VoidWidgets.scaleAlpha(VoidWidgets.INK_DARK, (0.55f + 0.45f * h) * op));
            } else {
                // Sleek obsidian glass nav item with hover wipe & sliding active bar
                int top = VoidWidgets.lerpArgb(0x6612131C, 0xDC202334, h);
                int bot = VoidWidgets.lerpArgb(0x660B0C13, 0xE6141624, h);
                int rim = VoidWidgets.lerpArgb(0x16FFFFFF, 0x70C4B5FD, h);
                VoidWidgets.drawRoundedRect(ctx, rx, ny, navW, navH, 5, top, bot, rim, op);
                if (h > 0.08f) {
                    VoidWidgets.drawActiveRail(ctx, rx + 1, ny + 4, navH - 8);
                    float hs = (float) ((VoidWidgets.animTime() * 0.65 + i * 0.14) % 1.25) - 0.12f;
                    VoidWidgets.drawShimmerSweep(ctx, rx, ny, navW, navH, 5, hs, h * 0.42f * op);
                }
                int iconCol = VoidWidgets.lerpArgb(VoidWidgets.TEXT_DIM, 0xFFE9D5FF, h);
                int txtCol = VoidWidgets.lerpArgb(VoidWidgets.TEXT_MUTED, VoidWidgets.TEXT_MAIN, h);
                VoidWidgets.drawIcon(ctx, NAV_ICONS[i], rx + 12, ny + navH / 2, VoidWidgets.scaleAlpha(iconCol, op));
                ctx.drawTextWithShadow(this.textRenderer, NAV_LABELS[i], rx + 24, ny + 7, VoidWidgets.scaleAlpha(txtCol, op));
                if (h > 0.05f) {
                    VoidWidgets.drawRightChevron(ctx, rx + navW - 10 + Math.round(h * 2.0f), ny + navH / 2, VoidWidgets.scaleAlpha(0xFFC4B5FD, h * op));
                }
            }
        }

        // Bottom anchored profile chip + compact exit button
        String user = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Gracz";
        boolean hovProf = hit(mouseX, mouseY, profX, profY, profW, profH);
        VoidWidgets.drawRoundedRect(ctx, profX + slideX, profY, profW, profH, 6,
            hovProf ? 0xE01C1E2D : 0xB811121B,
            hovProf ? 0xEA11121D : 0xCC0A0B11,
            hovProf ? 0x77C4B5FD : 0x22FFFFFF, 1.0f);
        VoidWidgets.drawAvatarWithDot(ctx, profX + slideX + 7, profY + 5, 16, true);
        int maxUserW = Math.max(24, profW - 32);
        String shortUser = this.textRenderer.getWidth(user) > maxUserW ? user.substring(0, Math.min(user.length(), 10)) + ".." : user;
        ctx.drawTextWithShadow(this.textRenderer, shortUser, profX + slideX + 28, profY + 5, VoidWidgets.TEXT_MAIN);
        ctx.drawText(this.textRenderer, "Online", profX + slideX + 28, profY + 15, 0xFF34D399, false);

        boolean hovExit = hit(mouseX, mouseY, exitX, exitY, exitS, exitS);
        VoidWidgets.drawRoundedRect(ctx, exitX + slideX, exitY, exitS, exitS, 6,
            hovExit ? 0xE64B1C28 : 0xB8211016,
            hovExit ? 0xEE2B0E17 : 0xCC12080C,
            hovExit ? 0xD8FB7185 : 0x44FB7185, 1.0f);
        VoidWidgets.drawIcon(ctx, VoidWidgets.ICON_POWER, exitX + slideX + exitS / 2, exitY + exitS / 2, hovExit ? 0xFFFFFFFF : 0xFFFB7185);

        // Right-side open geode showcase: minimal floating top-right clock & MC version pill
        String clock = LocalTime.now().format(CLOCK_FMT);
        String meta = clock + "  ·  MC " + VoidIntegrations.getMinecraftVersion();
        int mw = this.textRenderer.getWidth(meta) + 16;
        VoidWidgets.drawCapsule(ctx, this.width - mw - 12, 12, mw, 16, 0x8A0D0E16, 0xA008090E, 0x26FFFFFF, Math.max(0.2f, openP));
        ctx.drawText(this.textRenderer, meta, this.width - mw - 4, 16, VoidWidgets.scaleAlpha(0xDDE4E6F2, Math.max(0.2f, openP)), false);

        // Subtle serene bottom-right mark letting the amethyst geode dominate
        String tag = "AMETYST STUDIO";
        VoidWidgets.drawScaledText(ctx, this.textRenderer, tag, this.width - Math.round(this.textRenderer.getWidth(tag) * 0.72f) - 14, this.height - 14, 0.72f, 0x52FFFFFF, false);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
