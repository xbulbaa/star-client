package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.hud.VoidHudRenderer;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Lunar/Feather-grade drag-and-drop HUD layout editor:
 * - Magnetic snapping to center, edges, and other widgets with live glowing guide lines
 * - Scroll wheel over any widget to scale it individually (0.6x - 2.0x)
 * - Arrow keys to nudge selected widget 1px (Shift + Arrow = 5px)
 * - Press R to reset the selected/hovered widget back to default scale & position
 * - Auto-saves normalized coordinates to config/void-client.json
 */
public final class VoidHudEditorScreen extends Screen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int SNAP_PX = 6;
    private final @Nullable Screen parent;
    private final List<HudItem> items = new ArrayList<>();
    private @Nullable HudItem selected = null;
    private @Nullable HudItem dragging = null;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;
    private int snapGuideX = -1;
    private int snapGuideY = -1;

    private static final class HudItem {
        final String id;
        final String displayName;
        final String label;
        final String value;
        final boolean isKeys;
        final int baseW;
        final int baseH;
        final int defaultX;
        final int defaultY;
        float scale;
        int x;
        int y;

        HudItem(String id, String displayName, String label, String value, boolean isKeys, int baseW, int baseH, int defaultX, int defaultY, float scale, int x, int y) {
            this.id = id;
            this.displayName = displayName;
            this.label = label;
            this.value = value;
            this.isKeys = isKeys;
            this.baseW = baseW;
            this.baseH = baseH;
            this.defaultX = defaultX;
            this.defaultY = defaultY;
            this.scale = scale;
            this.x = x;
            this.y = y;
        }

        int w() { return Math.max(8, Math.round(baseW * scale)); }
        int h() { return Math.max(8, Math.round(baseH * scale)); }

        boolean hit(double mx, double my) {
            return mx >= x - 3 && mx <= x + w() + 3 && my >= y - 3 && my <= y + h() + 3;
        }
    }

    public VoidHudEditorScreen(@Nullable Screen parent) {
        super(Text.literal("VOID · Edytor pozycji HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rebuildItems();
        rebuildDock();
    }

    private void rebuildDock() {
        this.clearChildren();
        int btnW = 104;
        int gap = 8;
        int startX = (this.width - (btnW * 3 + gap * 2)) / 2;
        int btnY = this.height - 34;

        addDrawableChild(new Void3DButton(
            startX, btnY, btnW, 22,
            Text.literal("Magnes: " + (VoidClientMod.CONFIG.snapEnabled ? "ON" : "OFF")),
            Style.GLASS, 0.4f,
            () -> {
                VoidClientMod.CONFIG.snapEnabled = !VoidClientMod.CONFIG.snapEnabled;
                VoidClientMod.CONFIG.save();
                rebuildDock();
            }
        ));
        addDrawableChild(new Void3DButton(
            startX + btnW + gap, btnY, btnW, 22,
            Text.literal("Resetuj wszystko"),
            Style.DANGER, 0.2f,
            () -> {
                VoidClientMod.CONFIG.resetHudLayout();
                selected = null;
                dragging = null;
                rebuildItems();
            }
        ));
        addDrawableChild(new Void3DButton(
            startX + (btnW + gap) * 2, btnY, btnW, 22,
            Text.literal("Gotowe"),
            Style.PRIMARY, 0.0f,
            this::close
        ));
    }

    private void rebuildItems() {
        items.clear();
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int w = this.width;
        int h = this.height;

        if (cfg.showFps) addChip("fps", "FPS", "FPS", "240", 8, 8);
        if (cfg.showCoords) addChip("coords", "XYZ", "XYZ", "124 68 -42", 8, 27);
        if (cfg.showCps) addChip("cps", "CPS", "CPS", "12 | 9", 8, 46);
        if (cfg.showPing) addChip("ping", "Ping", "PING", "18ms", 8, 65);
        if (cfg.showBiome) addChip("biome", "Biom", "BIOM", "tajga", 8, 84);
        if (cfg.showSprint) addChip("sprint", "Sprint", "SPRINT", "ON", 8, 103);
        if (cfg.showPotions) addChip("potions", "Efekty", "EFEKTY", "2", 8, 122);
        if (cfg.showZoom) addChip("zoom", "Zoom", "ZOOM", "ON", 8, h - 42);
        if (cfg.showArmor) addChip("armor", "Pancerz", "ARM", "96%", 8, h - 23);
        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            int bw = VoidHudRenderer.chipWidth(this.textRenderer, "", time);
            addChip("clock", "Zegar", "", time, w - Math.round(bw * cfg.getHudScale("clock")) - 8, 8);
        }
        if (cfg.showKeystrokes) {
            float sc = cfg.getHudScale("keystrokes");
            int sw = Math.round(58 * sc);
            int sh = Math.round(39 * sc);
            int[] pos = cfg.getHudPos("keystrokes", w, h, sw, sh, w - sw - 8, h - sh - 8);
            items.add(new HudItem("keystrokes", "Keystrokes", "", "", true, 58, 39, w - 66, h - 47, sc, pos[0], pos[1]));
        }
    }

    private void addChip(String id, String displayName, String label, String sampleVal, int defaultX, int defaultY) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        float sc = cfg.getHudScale(id);
        int bw = VoidHudRenderer.chipWidth(this.textRenderer, label, sampleVal);
        int bh = 15;
        int[] pos = cfg.getHudPos(id, this.width, this.height, Math.round(bw * sc), Math.round(bh * sc), defaultX, defaultY);
        items.add(new HudItem(id, displayName, label, sampleVal, false, bw, bh, defaultX, defaultY, sc, pos[0], pos[1]));
    }

    private @Nullable HudItem findTopAt(double mx, double my) {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).hit(mx, my)) return items.get(i);
        }
        return null;
    }

    private void saveItem(HudItem item) {
        VoidClientMod.CONFIG.setHudScale(item.id, item.scale);
        VoidClientMod.CONFIG.setHudPos(item.id, item.x, item.y, this.width, this.height, item.w(), item.h());
        VoidClientMod.CONFIG.save();
    }

    private void clampItem(HudItem item) {
        int maxX = Math.max(2, this.width - item.w() - 2);
        int maxY = Math.max(2, this.height - item.h() - 2);
        item.x = Math.max(2, Math.min(maxX, item.x));
        item.y = Math.max(2, Math.min(maxY, item.y));
    }

    private void applySnap(HudItem item) {
        snapGuideX = -1;
        snapGuideY = -1;
        if (!VoidClientMod.CONFIG.snapEnabled) return;

        int iw = item.w();
        int ih = item.h();
        int bestDx = SNAP_PX + 1;
        int bestDy = SNAP_PX + 1;
        int snapX = item.x;
        int snapY = item.y;

        // Screen edges & center X
        int[] xTargets = { 8, this.width / 2 - iw / 2, this.width - iw - 8 };
        int[] xLines = { 8, this.width / 2, this.width - 8 };
        for (int i = 0; i < xTargets.length; i++) {
            int d = Math.abs(item.x - xTargets[i]);
            if (d < bestDx) { bestDx = d; snapX = xTargets[i]; snapGuideX = xLines[i]; }
        }
        // Screen edges & center Y
        int[] yTargets = { 8, this.height / 2 - ih / 2, this.height - ih - 8 };
        int[] yLines = { 8, this.height / 2, this.height - 8 };
        for (int i = 0; i < yTargets.length; i++) {
            int d = Math.abs(item.y - yTargets[i]);
            if (d < bestDy) { bestDy = d; snapY = yTargets[i]; snapGuideY = yLines[i]; }
        }

        // Snap to edges of OTHER widgets
        for (HudItem other : items) {
            if (other == item) continue;
            int dLeft = Math.abs(item.x - other.x);
            if (dLeft < bestDx) { bestDx = dLeft; snapX = other.x; snapGuideX = other.x; }
            int dRight = Math.abs((item.x + iw) - (other.x + other.w()));
            if (dRight < bestDx) { bestDx = dRight; snapX = other.x + other.w() - iw; snapGuideX = other.x + other.w(); }
            int dTop = Math.abs(item.y - other.y);
            if (dTop < bestDy) { bestDy = dTop; snapY = other.y; snapGuideY = other.y; }
            int dStack = Math.abs(item.y - (other.y + other.h() + 4));
            if (dStack < bestDy) { bestDy = dStack; snapY = other.y + other.h() + 4; snapGuideY = other.y + other.h() + 4; }
        }

        if (bestDx <= SNAP_PX) item.x = snapX;
        if (bestDy <= SNAP_PX) item.y = snapY;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        HudItem hit = findTopAt(mouseX, mouseY);
        if (button == 0) {
            selected = hit;
            if (hit != null) {
                dragging = hit;
                dragOffsetX = (int) mouseX - hit.x;
                dragOffsetY = (int) mouseY - hit.y;
                return true;
            }
        } else if (button == 2 && hit != null) {
            // Middle-click resets single widget
            hit.scale = 1.0f;
            hit.x = hit.defaultX;
            hit.y = hit.defaultY;
            clampItem(hit);
            saveItem(hit);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging != null && button == 0) {
            dragging.x = (int) mouseX - dragOffsetX;
            dragging.y = (int) mouseY - dragOffsetY;
            applySnap(dragging);
            clampItem(dragging);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging != null && button == 0) {
            saveItem(dragging);
            dragging = null;
            snapGuideX = -1;
            snapGuideY = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        HudItem target = findTopAt(mouseX, mouseY);
        if (target == null) target = selected;
        if (target != null && verticalAmount != 0) {
            float next = target.scale + (verticalAmount > 0 ? 0.1f : -0.1f);
            target.scale = Math.max(0.6f, Math.min(2.0f, Math.round(next * 10f) / 10f));
            selected = target;
            clampItem(target);
            saveItem(target);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            this.close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_S) {
            VoidClientMod.CONFIG.snapEnabled = !VoidClientMod.CONFIG.snapEnabled;
            VoidClientMod.CONFIG.save();
            rebuildDock();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_R && selected != null) {
            selected.scale = 1.0f;
            selected.x = selected.defaultX;
            selected.y = selected.defaultY;
            clampItem(selected);
            saveItem(selected);
            return true;
        }
        if (selected != null) {
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? 5 : 1;
            boolean moved = false;
            if (keyCode == GLFW.GLFW_KEY_LEFT) { selected.x -= step; moved = true; }
            if (keyCode == GLFW.GLFW_KEY_RIGHT) { selected.x += step; moved = true; }
            if (keyCode == GLFW.GLFW_KEY_UP) { selected.y -= step; moved = true; }
            if (keyCode == GLFW.GLFW_KEY_DOWN) { selected.y += step; moved = true; }
            if (moved) {
                clampItem(selected);
                saveItem(selected);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        VoidClientMod.CONFIG.save();
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x4E020612, 0x7A02050D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        // Rule-of-thirds + center subtle alignment grid while dragging
        if (dragging != null) {
            int grid = 0x1A38BDF8;
            ctx.fill(this.width / 3, 0, this.width / 3 + 1, this.height, grid);
            ctx.fill((this.width * 2) / 3, 0, (this.width * 2) / 3 + 1, this.height, grid);
            ctx.fill(0, this.height / 3, this.width, this.height / 3 + 1, grid);
            ctx.fill(0, (this.height * 2) / 3, this.width, (this.height * 2) / 3 + 1, grid);
            ctx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x2C7DD3FC);
            ctx.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x2C7DD3FC);

            // Bright magnetic snap axis lines
            if (snapGuideX >= 0) ctx.fill(snapGuideX, 0, snapGuideX + 1, this.height, 0xCC7DD3FC);
            if (snapGuideY >= 0) ctx.fill(0, snapGuideY, this.width, snapGuideY + 1, 0xCC7DD3FC);
        }

        // Top compact instruction glass bar
        String hint = "Przeciągnij: pozycja  ·  Scroll: rozmiar  ·  Strzałki: 1px  ·  R: reset";
        int hw = this.textRenderer.getWidth(hint) + 18;
        VoidWidgets.drawGlassPanel(ctx, (this.width - hw) / 2, 8, hw, 17, VoidWidgets.VOID_TOP, VoidWidgets.VOID_BOT, VoidWidgets.VOID_EXTRUDE, 0x8838BDF8, 0x1838BDF8, 2, true);
        ctx.drawTextWithShadow(this.textRenderer, hint, (this.width - this.textRenderer.getWidth(hint)) / 2, 13, 0xFFE0F2FE);

        // Live preview of the selected single crosshair in center
        if (VoidClientMod.CONFIG.showCrosshair) {
            VoidHudRenderer.drawCustomCrosshair(ctx, this.width / 2, this.height / 2, VoidClientMod.CONFIG.crosshairStyle);
        }

        // Render every active HUD module at its exact scale & saved position with corner L-brackets
        HudItem hovered = findTopAt(mouseX, mouseY);
        for (HudItem item : items) {
            boolean isActive = item == dragging || item == selected || item == hovered;
            int iw = item.w();
            int ih = item.h();

            ctx.getMatrices().push();
            ctx.getMatrices().translate((float) item.x, (float) item.y, 0.0f);
            ctx.getMatrices().scale(item.scale, item.scale, 1.0f);
            if (item.isKeys) {
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 20, 0, "W", true);
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 0, 21, "A", false);
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 20, 21, "S", false);
                VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 40, 21, "D", false);
            } else {
                VoidWidgets.drawChip3D(ctx, this.textRenderer, 0, 0, item.label, item.value);
            }
            ctx.getMatrices().pop();

            // Crisp selection highlight & L-shaped corner brackets
            int tint = isActive ? 0x2038BDF8 : 0x0A38BDF8;
            int bracket = item == dragging ? 0xFFFFFFFF : (isActive ? 0xFF7DD3FC : 0x6638BDF8);
            ctx.fill(item.x - 2, item.y - 2, item.x + iw + 2, item.y + ih + 2, tint);
            drawCornerBrackets(ctx, item.x - 2, item.y - 2, iw + 4, ih + 4, 5, bracket);
        }

        // Floating precision readout tooltip for active/hovered widget
        HudItem focus = dragging != null ? dragging : (hovered != null ? hovered : selected);
        if (focus != null) {
            String scaleTxt = String.format(java.util.Locale.ROOT, "%.1fx", focus.scale);
            String info = focus.displayName + "  ·  X:" + focus.x + " Y:" + focus.y + "  ·  " + scaleTxt;
            int tw = this.textRenderer.getWidth(info) + 12;
            int tx = Math.max(4, Math.min(this.width - tw - 4, focus.x + focus.w() / 2 - tw / 2));
            int ty = focus.y + focus.h() + 6;
            if (ty + 16 > this.height - 40) ty = Math.max(28, focus.y - 20);
            VoidWidgets.drawGlassPanel(ctx, tx, ty, tw, 15, 0xE60B1D36, 0xF0040914, VoidWidgets.VOID_EXTRUDE, 0xCC7DD3FC, 0x2238BDF8, 1, false);
            ctx.drawTextWithShadow(this.textRenderer, info, tx + 6, ty + 4, 0xFFF8FAFC);
        }
    }

    private static void drawCornerBrackets(DrawContext ctx, int x, int y, int w, int h, int len, int color) {
        int l = Math.max(3, Math.min(len, Math.min(w, h) / 2));
        // Top-left
        ctx.fill(x, y, x + l, y + 1, color);
        ctx.fill(x, y, x + 1, y + l, color);
        // Top-right
        ctx.fill(x + w - l, y, x + w, y + 1, color);
        ctx.fill(x + w - 1, y, x + w, y + l, color);
        // Bottom-left
        ctx.fill(x, y + h - 1, x + l, y + h, color);
        ctx.fill(x, y + h - l, x + 1, y + h, color);
        // Bottom-right
        ctx.fill(x + w - l, y + h - 1, x + w, y + h, color);
        ctx.fill(x + w - 1, y + h - l, x + w, y + h, color);
    }
}
