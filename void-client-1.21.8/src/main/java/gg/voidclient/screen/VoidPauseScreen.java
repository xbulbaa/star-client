package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.OpenToLanScreen;
import net.minecraft.client.gui.screen.StatsScreen;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Frameless 3D floating Void Client ESC pause menu matching the Settings preview:
 * blurred world behind, zero outer box, bold scaled VOID CLIENT + avatar badge,
 * cyan Wróć do gry, 2x3 obsidian glass buttons, crimson Wyjdź do menu, and corner HUD chips.
 */
public final class VoidPauseScreen extends GameMenuScreen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private int centerX;
    private int topY;

    public VoidPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        this.clearChildren();
        centerX = this.width / 2;
        topY = Math.max(22, (this.height - 216) / 2);

        int fullW = 264;
        int halfW = (fullW - 10) / 2;
        int x0 = centerX - fullW / 2;
        int y = topY + 46;

        addDrawableChild(new Void3DButton(
            x0, y, fullW, 26,
            Text.literal("Wróć do gry"),
            Style.PRIMARY, 0.0f, VoidWidgets.ICON_PLAY,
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
            x0 + halfW + 10, y, halfW, 24, Text.literal("Moduły HUD"), Style.GLASS, 1.0f,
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
            x0 + halfW + 10, y, halfW, 24, Text.literal("Statystyki"), Style.GLASS, 2.0f,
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
            x0 + halfW + 10, y, halfW, 24, Text.literal("Open to LAN"), Style.GLASS, 3.0f,
            () -> {
                if (this.client != null && this.client.isIntegratedServerRunning()) {
                    this.client.setScreen(new OpenToLanScreen(this));
                }
            }
        ));
        y += 38;

        int modCount = VoidModsScreen.countVisibleMods();
        addDrawableChild(new Void3DButton(
            x0, y, halfW, 23,
            Text.literal("Mody (" + modCount + ")"),
            Style.GLASS, 3.3f, VoidWidgets.ICON_GRID,
            () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            x0 + halfW + 10, y, halfW, 23,
            Text.literal("Wyjdź do menu"),
            Style.DANGER, 3.7f,
            this::disconnectToMenu
        ));
    }

    private void disconnectToMenu() {
        if (this.client == null) return;
        boolean local = this.client.isInSingleplayer();
        if (this.client.world != null) {
            this.client.world.disconnect(Text.translatable("multiplayer.disconnect.generic"));
        }
        VoidTitleScreen title = new VoidTitleScreen();
        if (local) {
            this.client.disconnect(new MessageScreen(Text.translatable("menu.savingLevel")), false);
            this.client.setScreen(title);
        } else {
            this.client.disconnect(new MessageScreen(Text.translatable("menu.disconnect")), false);
            this.client.setScreen(new MultiplayerScreen(title));
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        // Subtle dark cold-quasar tint over blurred world — ZERO outer box/border frame
        ctx.fillGradient(0, 0, this.width, this.height, 0x6E020612, 0xA802050D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int hy = topY + VoidWidgets.floatOffset(0.2f, 1.1f);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "VOID", centerX - 18, hy, 2.3f, 0xFFFFFFFF, true);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "CLIENT", centerX - 18, hy + 22, 0.9f, 0xFF7DD3FC, true);

        if (this.client != null) {
            VoidWidgets.drawPlayerBadge(ctx, this.textRenderer, centerX + 34, hy + 4, this.client.getSession().getUsername());
            renderCornerChips(ctx);
        }
    }

    private void renderCornerChips(DrawContext ctx) {
        if (this.client == null) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cy = 8;
        if (cfg.showFps) {
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, cy, "FPS", String.valueOf(this.client.getCurrentFps()));
            cy += 20;
        }
        if (cfg.showCoords && this.client.player != null) {
            BlockPos p = this.client.player.getBlockPos();
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, cy, "XYZ", p.getX() + " " + p.getY() + " " + p.getZ());
            cy += 20;
        }
        if (cfg.showClock) {
            String t = LocalTime.now().format(CLOCK_FMT);
            VoidWidgets.drawChip3D(ctx, this.textRenderer, this.width - (12 + this.textRenderer.getWidth(t)) - 8, 8, "", t);
        }
        if (cfg.showArmor && this.client.player != null) {
            EquipmentSlot[] armorSlots = { EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD };
            for (EquipmentSlot slot : armorSlots) {
                ItemStack stack = this.client.player.getEquippedStack(slot);
                if (!stack.isEmpty() && stack.isDamageable()) {
                    int pct = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, this.height - 23, "ARM", pct + "%");
                    break;
                }
            }
        }
        if (cfg.fpsBoostEnabled) {
            String label = "ON";
            int bx = this.width - (12 + this.textRenderer.getWidth("FPS BOOST") + 4 + this.textRenderer.getWidth(label)) - 8;
            VoidWidgets.drawChip3D(ctx, this.textRenderer, bx, this.height - 23, "FPS BOOST", label);
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
