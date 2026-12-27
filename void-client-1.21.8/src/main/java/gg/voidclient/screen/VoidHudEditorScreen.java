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
 * Upgraded Lunar-grade drag-and-drop HUD layout editor (1.21.8):
 * Includes ALL Void Client HUD chips, enhanced Keystrokes, AND draggable/scalable server Scoreboard!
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
        final int kind; // 0 = chip, 1 = keystrokes, 2 = scoreboard
        final int baseW;
        final int baseH;
        final int defaultX;
        final int defaultY;
        float scale;
        int x;
        int y;

        HudItem(String id, String displayName, String label, String value, int kind, int baseW, int baseH, int defaultX, int defaultY, float scale, int x, int y) {
            this.id = id;
            this.displayName = displayName;
            this.label = label;
            this.value = value;
            this.kind = kind;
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
        int btnW = 90;
        int gap = 6;
        int startX = (this.width - (btnW * 4 + gap * 3)) / 2;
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
        String opLabel = selected != null
            ? ("Tło: " + Math.round(VoidClientMod.CONFIG.getHudOpacity(selected.id) * 100f) + "%")
            : "Tło HUD";
        addDrawableChild(new Void3DButton(
            startX + btnW + gap, btnY, btnW, 22,
            Text.literal(opLabel),
            Style.GLASS, 0.3f,
            () -> {
                if (selected != null) {
                    VoidClientMod.CONFIG.cycleHudOpacity(selected.id);
                } else {
                    float cur = VoidClientMod.CONFIG.getHudOpacity("fps");
                    float next = cur > 0.85f ? 0.7f : (cur > 0.55f ? 0.4f : (cur > 0.25f ? 0.2f : (cur > 0.05f ? 0.0f : 1.0f)));
                    VoidClientMod.CONFIG.setAllHudOpacity(next);
                }
                rebuildDock();
            }
        ));
        addDrawableChild(new Void3DButton(
            startX + (btnW + gap) * 2, btnY, btnW, 22,
            Text.literal("Reset"),
            Style.DANGER, 0.2f,
            () -> {
                VoidClientMod.CONFIG.resetHudLayout();
                selected = null;
                dragging = null;
                rebuildItems();
                rebuildDock();
            }
        ));
        addDrawableChild(new Void3DButton(
            startX + (btnW + gap) * 3, btnY, btnW, 22,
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
        if (cfg.showBps) addChip("bps", "Prędkość (BPS)", "BPS", "5.6", 8, 122);
        if (cfg.showCombo) addChip("combo", "Combo PvP", "COMBO", "4", 8, 141);
        if (cfg.showReach) addChip("reach", "Reach", "REACH", "2.94", 8, 160);
        if (cfg.showPotions) {
            float pScale = cfg.getHudScale("potions");
            int pbw = Math.round(VoidHudRenderer.chipWidth(this.textRenderer, "Siła II", "1:45") * pScale);
            int pbh = Math.round(15 * pScale);
            int ksOff = 0;
            if (cfg.showKeystrokes) {
                float ksScale = cfg.getHudScale("keystrokes");
                int ksRawH = cfg.showKeystrokesExtra ? 75 : 39;
                ksOff = Math.round(ksRawH * ksScale) + 6;
            }
            addChip("potions", "Potki", "Siła II", "1:45", w - pbw - 8, Math.max(8, h - pbh - 8 - ksOff));
        }
        if (cfg.showZoom) addChip("zoom", "Zoom", "ZOOM", cfg.zoomFactor + "x", 8, h - 42);
        if (cfg.showArmor) addChip("armor", "Pancerz", "ARM", "96%", 8, h - 23);
        if (cfg.showMemory) addChip("memory", "Pamięć RAM", "RAM", "42%", w - 76, 27);
        if (cfg.showDayCounter) addChip("day", "Dzień", "DZIEŃ", "14", w - 76, 46);
        if (cfg.showEntities) addChip("entities", "Enty", "ENT", "38", w - 76, 65);
        if (cfg.showDirection) {
            int bw = Math.round(VoidHudRenderer.chipWidth(this.textRenderer, "DIR", "N  180°") * cfg.getHudScale("direction"));
            addChip("direction", "Kompas", "DIR", "N  180°", (w - bw) / 2, 8);
        }
        if (cfg.showServerIp) {
            int bw = Math.round(VoidHudRenderer.chipWidth(this.textRenderer, "SRV", "anarchia.gg") * cfg.getHudScale("serverip"));
            addChip("serverip", "IP serwera", "SRV", "anarchia.gg", (w - bw) / 2, 27);
        }
        if (cfg.showHeldItem) {
            int bw = Math.round(VoidHudRenderer.chipWidth(this.textRenderer, "ITEM", "Miecz 1561") * cfg.getHudScale("helditem"));
            addChip("helditem", "Przedmiot", "ITEM", "Miecz 1561", (w - bw) / 2, h - 54);
        }
        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            int bw = VoidHudRenderer.chipWidth(this.textRenderer, "", time);
            addChip("clock", "Zegar", "", time, w - Math.round(bw * cfg.getHudScale("clock")) - 8, 8);
        }
        if (cfg.showKeystrokes) {
            float sc = cfg.getHudScale("keystrokes");
            int rawH = cfg.showKeystrokesExtra ? 75 : 39;
            int sw = Math.round(58 * sc);
            int sh = Math.round(rawH * sc);
            int[] pos = cfg.getHudPos("keystrokes", w, h, sw, sh, w - sw - 8, h - sh - 8);
            items.add(new HudItem("keystrokes", "Keystrokes", "", "", 1, 58, rawH, w - 66, h - rawH - 8, sc, pos[0], pos[1]));
        }
        if (cfg.showScoreboard) {
            int[] sz = VoidHudRenderer.sampleScoreboardSize(this.textRenderer, cfg);
            float sc = cfg.getHudScale("scoreboard");
            int sw = Math.round(sz[0] * sc);
            int sh = Math.round(sz[1] * sc);
            int defX = w - sw - 6;
            int defY = Math.max(30, (h - sh) / 2);
            int[] pos = cfg.getHudPos("scoreboard", w, h, sw, sh, defX, defY);
            items.add(new HudItem("scoreboard", "Scoreboard serwera", "", "", 2, sz[0], sz[1], defX, defY, sc, pos[0], pos[1]));
        }
    }

    private void addChip(String id, String displayName, String label, String sampleVal, int defaultX, int defaultY) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        float sc = cfg.getHudScale(id);
        int bw = VoidHudRenderer.chipWidth(this.textRenderer, label, sampleVal);
        int bh = 15;
        int[] pos = cfg.getHudPos(id, this.width, this.height, Math.round(bw * sc), Math.round(bh * sc), defaultX, defaultY);
        items.add(new HudItem(id, displayName, label, sampleVal, 0, bw, bh, defaultX, defaultY, sc, pos[0], pos[1]));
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

        int[] xTargets = { 8, this.width / 2 - iw / 2, this.width - iw - 8 };
        int[] xLines = { 8, this.width / 2, this.width - 8 };
        for (int i = 0; i < xTargets.length; i++) {
            int d = Math.abs(item.x - xTargets[i]);
            if (d < bestDx) { bestDx = d; snapX = xTargets[i]; snapGuideX = xLines[i]; }
        }
        int[] yTargets = { 8, this.height / 2 - ih / 2, this.height - ih - 8 };
        int[] yLines = { 8, this.height / 2, this.height - 8 };
        for (int i = 0; i < yTargets.length; i++) {
            int d = Math.abs(item.y - yTargets[i]);
            if (d < bestDy) { bestDy = d; snapY = yTargets[i]; snapGuideY = yLines[i]; }
        }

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
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        HudItem hit = findTopAt(mouseX, mouseY);
        if (button == 0) {
            selected = hit;
            if (hit != null) {
                dragging = hit;
                dragOffsetX = (int) mouseX - hit.x;
                dragOffsetY = (int) mouseY - hit.y;
                rebuildDock();
                return true;
            }
            rebuildDock();
        } else if (button == 1 && hit != null) {
            selected = hit;
            VoidClientMod.CONFIG.cycleHudOpacity(hit.id);
            rebuildDock();
            return true;
        } else if (button == 2 && hit != null) {
            hit.scale = 1.0f;
            hit.x = hit.defaultX;
            hit.y = hit.defaultY;
            VoidClientMod.CONFIG.setHudOpacity(hit.id, 1.0f);
            clampItem(hit);
            saveItem(hit);
            rebuildDock();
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
            boolean shift = this.client != null
                && (GLFW.glfwGetKey(this.client.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(this.client.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS);
            if (shift) {
                float curOp = VoidClientMod.CONFIG.getHudOpacity(target.id);
                float nextOp = curOp + (verticalAmount > 0 ? 0.1f : -0.1f);
                VoidClientMod.CONFIG.setHudOpacity(target.id, nextOp);
                VoidClientMod.CONFIG.save();
                selected = target;
                rebuildDock();
                return true;
            }
            float next = target.scale + (verticalAmount > 0 ? 0.1f : -0.1f);
            target.scale = Math.max(0.5f, Math.min(2.0f, Math.round(next * 10f) / 10f));
            selected = target;
            clampItem(target);
            saveItem(target);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (VoidClientMod.matchesMenuKey(keyCode)) {
            this.close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_S) {
            VoidClientMod.CONFIG.snapEnabled = !VoidClientMod.CONFIG.snapEnabled;
            VoidClientMod.CONFIG.save();
            rebuildDock();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_T && selected != null) {
            VoidClientMod.CONFIG.cycleHudOpacity(selected.id);
            rebuildDock();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_R && selected != null) {
            selected.scale = 1.0f;
            selected.x = selected.defaultX;
            selected.y = selected.defaultY;
            VoidClientMod.CONFIG.setHudOpacity(selected.id, 1.0f);
            clampItem(selected);
            saveItem(selected);
            rebuildDock();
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
        VoidClientConfig cfg = VoidClientMod.CONFIG;

        if (dragging != null) {
            int grid = 0x1A38BDF8;
            ctx.fill(this.width / 3, 0, this.width / 3 + 1, this.height, grid);
            ctx.fill((this.width * 2) / 3, 0, (this.width * 2) / 3 + 1, this.height, grid);
            ctx.fill(0, this.height / 3, this.width, this.height / 3 + 1, grid);
            ctx.fill(0, (this.height * 2) / 3, this.width, (this.height * 2) / 3 + 1, grid);
            ctx.fill(this.width / 2, 0, this.width / 2 + 1, this.height, 0x2C7DD3FC);
            ctx.fill(0, this.height / 2, this.width, this.height / 2 + 1, 0x2C7DD3FC);
            if (snapGuideX >= 0) ctx.fill(snapGuideX, 0, snapGuideX + 1, this.height, 0xCC7DD3FC);
            if (snapGuideY >= 0) ctx.fill(0, snapGuideY, this.width, snapGuideY + 1, 0xCC7DD3FC);
        }

        String hint = "Przeciągnij  ·  PPM/T/Shift+Scroll: przezroczystość  ·  Scroll: skala  ·  R: reset";
        int hw = Math.min(this.width - 12, this.textRenderer.getWidth(hint) + 18);
        VoidWidgets.drawGlassPanelAlpha(ctx, (this.width - hw) / 2, 8, hw, 17, VoidWidgets.VOID_TOP, VoidWidgets.VOID_BOT, VoidWidgets.VOID_EXTRUDE, 0x8838BDF8, 0x1838BDF8, 2, true, cfg.guiOpacity);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, hint, this.width / 2, 13, this.textRenderer.getWidth(hint) > hw - 12 ? 0.8f : 1.0f, 0xFFE0F2FE, true);

        if (cfg.showCrosshair) {
            VoidHudRenderer.drawCustomCrosshair(ctx, this.width / 2, this.height / 2, cfg.crosshairStyle, cfg.getCrosshairColorHex());
        }

        HudItem hovered = findTopAt(mouseX, mouseY);
        for (HudItem item : items) {
            boolean isActive = item == dragging || item == selected || item == hovered;
            int iw = item.w();
            int ih = item.h();

            if (item.kind == 2) {
                VoidHudRenderer.renderSampleScoreboard(ctx, this.textRenderer, cfg, this.width, this.height, new int[] { item.x, item.y });
            } else {
                float itemOp = cfg.getHudOpacity(item.id);
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate((float) item.x, (float) item.y);
                ctx.getMatrices().scale(item.scale, item.scale);
                if (item.kind == 1) {
                    VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 20, 0, 18, 18, "W", true, itemOp);
                    VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 0, 20, 18, 18, "A", false, itemOp);
                    VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 20, 20, 18, 18, "S", false, itemOp);
                    VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 40, 20, 18, 18, "D", false, itemOp);
                    if (cfg.showKeystrokesExtra) {
                        VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 0, 40, 28, 16, "LPM", false, itemOp);
                        VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 30, 40, 28, 16, "PPM", false, itemOp);
                        VoidHudRenderer.drawKey3D(ctx, this.textRenderer, 0, 58, 58, 14, "───", false, itemOp);
                    }
                } else {
                    VoidHudRenderer.drawChipThemed(ctx, this.textRenderer, cfg, 0, 0, item.label, item.value, itemOp);
                }
                ctx.getMatrices().popMatrix();
            }

            int tint = isActive ? 0x2038BDF8 : 0x0A38BDF8;
            int bracket = item == dragging ? 0xFFFFFFFF : (isActive ? 0xFF7DD3FC : 0x6638BDF8);
            ctx.fill(item.x - 2, item.y - 2, item.x + iw + 2, item.y + ih + 2, tint);
            drawCornerBrackets(ctx, item.x - 2, item.y - 2, iw + 4, ih + 4, 5, bracket);
        }

        HudItem focus = dragging != null ? dragging : (hovered != null ? hovered : selected);
        if (focus != null) {
            String scaleTxt = String.format(java.util.Locale.ROOT, "%.1fx", focus.scale);
            int opPct = Math.round(cfg.getHudOpacity(focus.id) * 100f);
            String info = focus.displayName + "  ·  X:" + focus.x + " Y:" + focus.y + "  ·  " + scaleTxt + "  ·  Tło:" + opPct + "%";
            int tw = this.textRenderer.getWidth(info) + 12;
            int tx = Math.max(4, Math.min(this.width - tw - 4, focus.x + focus.w() / 2 - tw / 2));
            int ty = focus.y + focus.h() + 6;
            if (ty + 16 > this.height - 40) ty = Math.max(28, focus.y - 20);
            VoidWidgets.drawGlassPanelAlpha(ctx, tx, ty, tw, 15, 0xE60B1D36, 0xF0040914, VoidWidgets.VOID_EXTRUDE, 0xCC7DD3FC, 0x2238BDF8, 1, false, Math.max(0.4f, cfg.guiOpacity));
            ctx.drawTextWithShadow(this.textRenderer, info, tx + 6, ty + 4, 0xFFF8FAFC);
        }
    }

    private static void drawCornerBrackets(DrawContext ctx, int x, int y, int w, int h, int len, int color) {
        int l = Math.max(3, Math.min(len, Math.min(w, h) / 2));
        ctx.fill(x, y, x + l, y + 1, color);
        ctx.fill(x, y, x + 1, y + l, color);
        ctx.fill(x + w - l, y, x + w, y + 1, color);
        ctx.fill(x + w - 1, y, x + w, y + l, color);
        ctx.fill(x, y + h - 1, x + l, y + h, color);
        ctx.fill(x, y + h - l, x + 1, y + h, color);
        ctx.fill(x + w - l, y + h - 1, x + w, y + h, color);
        ctx.fill(x + w - 1, y + h - l, x + w, y + h, color);
    }
}
