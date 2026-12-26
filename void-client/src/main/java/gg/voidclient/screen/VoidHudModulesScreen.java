package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.hud.VoidHudRenderer;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import gg.voidclient.screen.VoidWidgets.Void3DToggleCard;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Frameless 4x3 grid of 12 floating 3D Void HUD module cards matching the Settings preview,
 * plus one-click drag-and-drop position editor and crosshair style switcher.
 */
public final class VoidHudModulesScreen extends Screen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] CROSSHAIR_NAMES = { "Krzyż+", "Kropka", "Kółko" };
    private final @Nullable Screen parent;
    private int topY;

    public VoidHudModulesScreen(@Nullable Screen parent) {
        super(Text.literal("VOID · Moduły HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cols = 4;
        int cardW = 122;
        int cardH = 32;
        int gapX = 10;
        int gapY = 12;
        int gridW = cols * cardW + (cols - 1) * gapX;
        int x0 = (this.width - gridW) / 2;
        topY = Math.max(20, (this.height - 196) / 2);
        int y0 = topY + 38;

        String[] labels = {
            "FPS", "XYZ", "Keystrokes", "Ping",
            "Zegar", "Pancerz", "CPS", "Sprint",
            "Zoom", "Efekty", "Biom", "Celownik+"
        };
        int[] icons = {
            VoidWidgets.ICON_FPS, VoidWidgets.ICON_XYZ, VoidWidgets.ICON_KEYS, VoidWidgets.ICON_PING,
            VoidWidgets.ICON_CLOCK, VoidWidgets.ICON_ARMOR, VoidWidgets.ICON_CPS, VoidWidgets.ICON_SPRINT,
            VoidWidgets.ICON_ZOOM, VoidWidgets.ICON_POTIONS, VoidWidgets.ICON_BIOME, VoidWidgets.ICON_CROSSHAIR
        };
        java.util.function.BooleanSupplier[] getters = {
            () -> cfg.showFps, () -> cfg.showCoords, () -> cfg.showKeystrokes, () -> cfg.showPing,
            () -> cfg.showClock, () -> cfg.showArmor, () -> cfg.showCps, () -> cfg.showSprint,
            () -> cfg.showZoom, () -> cfg.showPotions, () -> cfg.showBiome, () -> cfg.showCrosshair
        };
        @SuppressWarnings("unchecked")
        java.util.function.Consumer<Boolean>[] setters = new java.util.function.Consumer[] {
            (java.util.function.Consumer<Boolean>) v -> { cfg.showFps = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showCoords = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showKeystrokes = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showPing = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showClock = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showArmor = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showCps = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showSprint = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showZoom = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showPotions = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showBiome = v; cfg.save(); },
            (java.util.function.Consumer<Boolean>) v -> { cfg.showCrosshair = v; cfg.save(); }
        };

        for (int i = 0; i < 12; i++) {
            int col = i % cols;
            int row = i / cols;
            addDrawableChild(new Void3DToggleCard(
                x0 + col * (cardW + gapX),
                y0 + row * (cardH + gapY),
                cardW,
                cardH,
                labels[i],
                icons[i],
                i * 0.42f,
                getters[i],
                setters[i]
            ));
        }

        int btnW = 128;
        int btnGap = 10;
        int bx = (this.width - (btnW * 3 + btnGap * 2)) / 2;
        int by = y0 + 3 * (cardH + gapY) + 12;

        addDrawableChild(new Void3DButton(
            bx, by, btnW, 24,
            Text.literal("Edytuj pozycje"),
            Style.GLASS, 0.5f, VoidWidgets.ICON_XYZ,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudEditorScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            bx + btnW + btnGap, by, btnW, 24,
            Text.literal("Celownik: " + CROSSHAIR_NAMES[cfg.crosshairStyle % 3]),
            Style.GLASS, 0.8f, VoidWidgets.ICON_CROSSHAIR,
            () -> {
                cfg.crosshairStyle = (cfg.crosshairStyle + 1) % 3;
                cfg.save();
                init();
            }
        ));
        addDrawableChild(new Void3DButton(
            bx + (btnW + btnGap) * 2, by, btnW, 24,
            Text.literal("Gotowe"),
            Style.PRIMARY, 0.2f,
            this::close
        ));
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x7E020612, 0xB802050D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int hy = topY + VoidWidgets.floatOffset(0.1f, 0.9f);
        String heading = "VOID · Moduły HUD";
        String keyLabel = "Prawy Shift";
        int headingW = Math.round(this.textRenderer.getWidth(heading) * 1.45f);
        int badgeW = this.textRenderer.getWidth(keyLabel) + 12;
        int totalW = headingW + 10 + badgeW;
        int startX = (this.width - totalW) / 2;
        VoidWidgets.drawScaledText(ctx, this.textRenderer, heading, startX, hy + 2, 1.45f, 0xFFFFFFFF, true);
        VoidWidgets.drawKeycapBadge(ctx, this.textRenderer, startX + headingW + 10, hy + 1, keyLabel);

        if (this.client != null) {
            String t = LocalTime.now().format(CLOCK_FMT);
            VoidWidgets.drawChip3D(ctx, this.textRenderer, this.width - (12 + this.textRenderer.getWidth(t)) - 8, 8, "", t);
            VoidWidgets.drawChip3D(ctx, this.textRenderer, 8, 8, "FPS", String.valueOf(this.client.getCurrentFps()));
            if (VoidClientMod.CONFIG.showCrosshair) {
                VoidHudRenderer.drawCustomCrosshair(ctx, this.width - 22, this.height - 22, VoidClientMod.CONFIG.crosshairStyle);
            }
        }
    }
}
