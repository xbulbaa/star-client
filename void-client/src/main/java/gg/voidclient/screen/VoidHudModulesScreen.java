package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import gg.voidclient.screen.VoidWidgets.Void3DToggleCard;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

/**
 * Frameless 4x3 grid of 12 floating 3D Void HUD module cards.
 */
public final class VoidHudModulesScreen extends Screen {
    private final @Nullable Screen parent;
    private int topY;

    public VoidHudModulesScreen(@Nullable Screen parent) {
        super(Text.literal("VOID · Moduły HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cols = 4;
        int cardW = 94;
        int cardH = 30;
        int gapX = 10;
        int gapY = 12;
        int gridW = cols * cardW + (cols - 1) * gapX;
        int x0 = (this.width - gridW) / 2;
        topY = (this.height - 178) / 2;
        int y0 = topY + 34;

        String[] labels = {
            "FPS", "XYZ", "WASD", "Ping",
            "Zegar", "Pancerz", "CPS", "Sprint",
            "Zoom", "Efekty", "Biom", "Celownik+"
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
                i * 0.45f,
                getters[i],
                setters[i]
            ));
        }

        addDrawableChild(new Void3DButton(
            (this.width - 120) / 2,
            y0 + 3 * (cardH + gapY) + 8,
            120,
            22,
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
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0xA602050C, 0xCE030712);
        int hy = topY + VoidWidgets.floatOffset(0.1f, 1.0f);
        String title = "VOID · Moduły HUD";
        ctx.drawTextWithShadow(this.textRenderer, title, (this.width - this.textRenderer.getWidth(title)) / 2, hy, 0xFFFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }
}
