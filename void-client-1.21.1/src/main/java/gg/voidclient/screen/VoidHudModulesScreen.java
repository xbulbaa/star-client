package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.hud.VoidHudRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ametyst Right-Shift HUD Editor matching the reference screenshot 1:1:
 * - Top-left: "Ametyst / 0 ms / 149 FPS" pill + "X 15 Y -60 Z -30 N" pill (emerald N)
 * - Target HUD: brown rounded "D" square + "Dream" + emerald "20.0" + lavender->mint bar
 * - Cooldowns: clock icon + "Ender Pearl" 14.2s purple pill + "Wind Charge" 0.5s indigo pill
 * - Potions: sparkle icon + Strength II (inf), Fire Res I (1:06), Speed II (3:12) dark rounded pills
 * - Played 8:45 bottom-left pill
 * - Center: diagonal pixel-art Ametyst shard + dark capsule "ametyst" + 4 rounded-square icon buttons
 * - Bottom draggable "Wygląd elementu" card with "Na wszystkie" purple pill, "Ukryj", reset, close,
 *   and glowing purple sliders for "Przezroczystość" and "Rozmiar".
 */
public final class VoidHudModulesScreen extends Screen {
    private static final long SESSION_STARTED_AT = System.currentTimeMillis();

    private final @Nullable Screen parent;
    private final List<DraggableHud> widgets = new ArrayList<>();
    private @Nullable DraggableHud dragging = null;
    private @Nullable String selectedId = "fps";
    private int dragOffX = 0;
    private int dragOffY = 0;

    private int mainBtnX, mainBtnY, mainBtnW, mainBtnH;
    private final int[] iconBtnX = new int[4];
    private int iconBtnY, iconBtnSize = 22;

    // Draggable "Wygląd elementu" inspector bar
    private int tbX, tbY, tbW, tbH = 42;
    private boolean draggingEditor = false;
    private int editorDragOffX = 0;
    private int editorDragOffY = 0;
    private boolean draggingOpSlider = false;
    private boolean draggingScaleSlider = false;
    private int opSlX, opSlW = 66, opSlY;
    private int scSlX, scSlW = 58, scSlY;
    private int tbAllX, tbAllY, tbAllW, tbBtnH = 15;
    private int tbHideX, tbHideY, tbHideW;
    private int tbResetX, tbResetY, tbResetW = 16;
    private int tbCloseX, tbCloseY, tbCloseW = 16;

    private static final class DraggableHud {
        final String id;
        final String label;
        final int w;
        final int h;
        final String sampleText;
        int x;
        int y;

        DraggableHud(String id, String label, int w, int h, int x, int y, @Nullable String sampleText) {
            this.id = id;
            this.label = label;
            this.w = w;
            this.h = h;
            this.x = x;
            this.y = y;
            this.sampleText = sampleText;
        }

        boolean hit(double mx, double my, float scale) {
            int sw = Math.max(12, Math.round(w * scale));
            int sh = Math.max(12, Math.round(h * scale));
            return mx >= x && mx <= x + sw && my >= y && my <= y + sh;
        }
    }

    public VoidHudModulesScreen(@Nullable Screen parent) {
        super(Text.literal("Ametyst"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        rebuildWidgets();
        layoutCenterpiece();
        if (selectedId == null && !widgets.isEmpty()) {
            selectedId = widgets.get(0).id;
        }
    }

    private void layoutCenterpiece() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        mainBtnW = 104;
        mainBtnH = 24;
        mainBtnX = cx - mainBtnW / 2;
        mainBtnY = cy + 2;

        iconBtnSize = 22;
        int gap = 7;
        int totalW = iconBtnSize * 4 + gap * 3;
        int sx = cx - totalW / 2;
        iconBtnY = mainBtnY + mainBtnH + 8;
        for (int i = 0; i < 4; i++) {
            iconBtnX[i] = sx + i * (iconBtnSize + gap);
        }
    }

    private void rebuildWidgets() {
        widgets.clear();
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int sw = this.width;
        int sh = this.height;

        if (cfg.showFps) addWidget(cfg, "fps", "FPS", 128, 15, 10, 14, sw, sh, null);
        if (cfg.showCoords) addWidget(cfg, "coords", "XYZ", 104, 15, 10, 33, sw, sh, null);
        if (cfg.showCooldowns) addWidget(cfg, "cooldowns", "Cooldowns", 118, 48, Math.max(10, sw - 128), 14, sw, sh, null);
        if (cfg.showPotions) addWidget(cfg, "potions", "Potions", 112, 58, 10, Math.max(66, (int) (sh * 0.30f)), sw, sh, null);
        if (cfg.showTargetHud) addWidget(cfg, "target", "Target HUD", 122, 30, Math.max(10, (sw - 122) / 2), Math.max(36, sh / 2 - 70), sw, sh, null);
        if (cfg.showScoreboard) addWidget(cfg, "scoreboard", "Scoreboard", 108, 56, Math.max(10, sw - 118), Math.max(66, (sh - 56) / 2), sw, sh, null);
        if (cfg.showPlaytime) addWidget(cfg, "played", "Playtime", 72, 15, 10, Math.max(28, sh - 32), sw, sh, null);
        if (cfg.showArmorPercent || cfg.showArmor) addWidget(cfg, "armor", "Armor %", 78, 14, Math.max(10, (sw - 78) / 2), Math.max(48, sh - 72), sw, sh, null);

        int idx = 0;
        if (cfg.showKeystrokes) idx = addChip(cfg, "keystrokes", "Keys", "Keys: WASD", idx, sw, sh);
        if (cfg.showPing) idx = addChip(cfg, "ping", "Ping", "Ping: 24 ms", idx, sw, sh);
        if (cfg.showClock) idx = addChip(cfg, "clock", "Clock", "Clock: 21:37", idx, sw, sh);
        if (cfg.showCps) idx = addChip(cfg, "cps", "CPS", "CPS: 12 | 9", idx, sw, sh);
        if (cfg.showSprint) idx = addChip(cfg, "sprint", "Sprint", "Sprint: ON", idx, sw, sh);
        if (cfg.showBiome) idx = addChip(cfg, "biome", "Biome", "Biome: Geode", idx, sw, sh);
        if (cfg.showDirection) idx = addChip(cfg, "direction", "Compass", "DIR N 0°", idx, sw, sh);
        if (cfg.showBps) idx = addChip(cfg, "bps", "BPS", "BPS 5.6", idx, sw, sh);
        if (cfg.showCombo) idx = addChip(cfg, "combo", "Combo", "Combo 4", idx, sw, sh);
        if (cfg.showReach) idx = addChip(cfg, "reach", "Reach", "Reach 2.94", idx, sw, sh);
        if (cfg.showMemory) idx = addChip(cfg, "memory", "RAM", "RAM 42%", idx, sw, sh);
        if (cfg.showDayCounter) idx = addChip(cfg, "day", "Day", "Day 12", idx, sw, sh);
        if (cfg.showEntities) idx = addChip(cfg, "entities", "Entities", "Ent 34", idx, sw, sh);
        if (cfg.showServerIp) addChip(cfg, "serverip", "Server", "SRV play.ametyst.gg", idx, sw, sh);

        if (selectedId != null && findWidget(selectedId) == null) selectedId = null;
    }

    private int addChip(VoidClientConfig cfg, String key, String label, String sample, int idx, int sw, int sh) {
        int w = Math.max(58, this.textRenderer.getWidth(sample) + 14);
        int col = idx % 3;
        int row = idx / 3;
        int dx = Math.min(Math.max(10, sw - w - 10), 12 + col * 92);
        int dy = Math.max(60, sh - 80 - (row % 3) * 18);
        addWidget(cfg, key, label, w, 15, dx, dy, sw, sh, sample);
        return idx + 1;
    }

    private void addWidget(VoidClientConfig cfg, String id, String label, int w, int h, int dx, int dy, int sw, int sh, @Nullable String sampleText) {
        float sc = cfg.getHudScale(id);
        int[] p = cfg.getHudPos(id, sw, sh, Math.round(w * sc), Math.round(h * sc), dx, dy);
        widgets.add(new DraggableHud(id, label, w, h, p[0], p[1], sampleText));
    }

    private @Nullable DraggableHud findWidget(String id) {
        for (DraggableHud w : widgets) if (w.id.equals(id)) return w;
        return null;
    }

    private void hideWidget(VoidClientConfig cfg, String id) {
        switch (id) {
            case "fps" -> cfg.showFps = false;
            case "coords" -> cfg.showCoords = false;
            case "cooldowns" -> cfg.showCooldowns = false;
            case "potions" -> cfg.showPotions = false;
            case "target" -> cfg.showTargetHud = false;
            case "scoreboard" -> cfg.showScoreboard = false;
            case "played" -> cfg.showPlaytime = false;
            case "armor" -> { cfg.showArmorPercent = false; cfg.showArmor = false; }
            case "keystrokes" -> cfg.showKeystrokes = false;
            case "ping" -> cfg.showPing = false;
            case "clock" -> cfg.showClock = false;
            case "cps" -> cfg.showCps = false;
            case "sprint" -> cfg.showSprint = false;
            case "biome" -> cfg.showBiome = false;
            case "direction" -> cfg.showDirection = false;
            case "bps" -> cfg.showBps = false;
            case "combo" -> cfg.showCombo = false;
            case "reach" -> cfg.showReach = false;
            case "memory" -> cfg.showMemory = false;
            case "day" -> cfg.showDayCounter = false;
            case "entities" -> cfg.showEntities = false;
            case "serverip" -> cfg.showServerIp = false;
            default -> {}
        }
        cfg.save();
        selectedId = null;
        rebuildWidgets();
    }

    private boolean hitRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void updateOpFromMouse(double mx, String id) {
        float frac = (float) Math.max(0.0, Math.min(1.0, (mx - opSlX) / Math.max(1.0, opSlW)));
        VoidClientMod.CONFIG.setHudOpacity(id, frac);
    }

    private void updateScaleFromMouse(double mx, String id) {
        float frac = (float) Math.max(0.0, Math.min(1.0, (mx - scSlX) / Math.max(1.0, scSlW)));
        VoidClientMod.CONFIG.setHudScale(id, 0.5f + frac * 1.5f);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;

            if (selectedId != null) {
                DraggableHud sel = findWidget(selectedId);
                if (sel != null) {
                    if (hitRect(mouseX, mouseY, opSlX - 4, opSlY - 5, opSlW + 8, 15)) {
                        draggingOpSlider = true;
                        updateOpFromMouse(mouseX, sel.id);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, scSlX - 4, scSlY - 5, scSlW + 8, 15)) {
                        draggingScaleSlider = true;
                        updateScaleFromMouse(mouseX, sel.id);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbAllX, tbAllY, tbAllW, tbBtnH)) {
                        cfg.setAllHudOpacity(cfg.getHudOpacity(sel.id));
                        cfg.save();
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbHideX, tbHideY, tbHideW, tbBtnH)) {
                        hideWidget(cfg, sel.id);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbResetX, tbResetY, tbResetW, tbBtnH)) {
                        cfg.setHudOpacity(sel.id, 1.0f);
                        cfg.setHudScale(sel.id, 1.0f);
                        cfg.save();
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbCloseX, tbCloseY, tbCloseW, tbBtnH)) {
                        selectedId = null;
                        return true;
                    }
                    if (tbW > 0 && hitRect(mouseX, mouseY, tbX, tbY, tbW, tbH)) {
                        draggingEditor = true;
                        editorDragOffX = (int) mouseX - tbX;
                        editorDragOffY = (int) mouseY - tbY;
                        return true;
                    }
                }
            }

            if (hitRect(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH)) {
                if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this, 5));
                return true;
            }
            for (int i = 0; i < 4; i++) {
                if (hitRect(mouseX, mouseY, iconBtnX[i], iconBtnY, iconBtnSize, iconBtnSize)) {
                    if (i == 0) {
                        cfg.resetHudLayout();
                        draggingEditor = false;
                        selectedId = null;
                        rebuildWidgets();
                    } else if (i == 1) {
                        if (!VoidIntegrations.openNativeModMenu(this.client, this) && this.client != null) {
                            this.client.setScreen(new VoidModsScreen(this));
                        }
                    } else if (i == 2) {
                        if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this, 3));
                    } else {
                        if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this, 0));
                    }
                    return true;
                }
            }

            for (int i = widgets.size() - 1; i >= 0; i--) {
                DraggableHud w = widgets.get(i);
                float sc = cfg.getHudScale(w.id);
                if (w.hit(mouseX, mouseY, sc)) {
                    selectedId = w.id;
                    dragging = w;
                    dragOffX = (int) mouseX - w.x;
                    dragOffY = (int) mouseY - w.y;
                    return true;
                }
            }
            selectedId = null;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && selectedId != null) {
            if (draggingOpSlider) {
                updateOpFromMouse(mouseX, selectedId);
                return true;
            }
            if (draggingScaleSlider) {
                updateScaleFromMouse(mouseX, selectedId);
                return true;
            }
        }
        if (draggingEditor && button == 0) {
            tbX = Math.max(4, Math.min(this.width - tbW - 4, (int) mouseX - editorDragOffX));
            tbY = Math.max(12, Math.min(this.height - tbH - 4, (int) mouseY - editorDragOffY));
            return true;
        }
        if (dragging != null && button == 0) {
            float sc = VoidClientMod.CONFIG.getHudScale(dragging.id);
            int sw = Math.max(12, Math.round(dragging.w * sc));
            int sh = Math.max(12, Math.round(dragging.h * sc));
            dragging.x = Math.max(2, Math.min(this.width - sw - 2, (int) mouseX - dragOffX));
            dragging.y = Math.max(2, Math.min(this.height - sh - 2, (int) mouseY - dragOffY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && (draggingOpSlider || draggingScaleSlider)) {
            draggingOpSlider = false;
            draggingScaleSlider = false;
            VoidClientMod.CONFIG.save();
            return true;
        }
        if (draggingEditor && button == 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;
            cfg.setHudPos("rs_editor", tbX, tbY, this.width, this.height, Math.max(1, tbW), tbH);
            cfg.save();
            draggingEditor = false;
            return true;
        }
        if (dragging != null && button == 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;
            float sc = cfg.getHudScale(dragging.id);
            cfg.setHudPos(dragging.id, dragging.x, dragging.y, this.width, this.height, Math.round(dragging.w * sc), Math.round(dragging.h * sc));
            cfg.save();
            dragging = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || VoidClientMod.matchesMenuKey(keyCode)) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        int top = VoidClientConfig.applyAlpha(0x66090612, VoidClientMod.CONFIG.guiOpacity);
        int bot = VoidClientConfig.applyAlpha(0xA605030C, VoidClientMod.CONFIG.guiOpacity);
        ctx.fillGradient(0, 0, this.width, this.height, top, bot);
    }

    private int getLivePing() {
        if (this.client != null && this.client.player != null && this.client.getNetworkHandler() != null) {
            var entry = this.client.getNetworkHandler().getPlayerListEntry(this.client.player.getUuid());
            if (entry != null) return Math.max(0, entry.getLatency());
        }
        return 0;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cx = this.width / 2;
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.22f);

        // Top subtle instructional pill matching Screenshot 4
        String hint = "Przeciągnij element · kliknij, aby zmienić przezroczystość i rozmiar";
        int hw = Math.min(this.width - 16, this.textRenderer.getWidth(hint) + 16);
        VoidWidgets.drawCapsule(ctx, cx - hw / 2, 4, hw, 14, 0xCC110D1B, 0xDC0B0812, 0x33FFFFFF, 1.0f);
        float hintScale = Math.min(1.0f, (hw - 12) / (float) Math.max(1, this.textRenderer.getWidth(hint)));
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, hint, cx, 7, hintScale, 0xCCEDE9FE, false);

        String playerName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Dream";
        int fps = (this.client != null) ? this.client.getCurrentFps() : 149;
        long sec = Math.max(0L, (System.currentTimeMillis() - SESSION_STARTED_AT) / 1000L);
        String playedTxt = String.format(Locale.ROOT, "%d:%02d", sec / 60L, sec % 60L);

        // Render live draggable HUD widgets matching Screenshot 4 1:1
        for (DraggableHud w : widgets) {
            float sc = cfg.getHudScale(w.id);
            float op = cfg.getHudOpacity(w.id);
            boolean hov = w == dragging || w.id.equals(selectedId) || w.hit(mouseX, mouseY, sc);
            int rim = hov ? 0xFFC4B5FD : VoidClientConfig.applyAlpha(0x44FFFFFF, Math.max(0.18f, op));
            int bg = VoidClientConfig.applyAlpha(0xDC0D0916, op);
            int drawW = Math.max(12, Math.round(w.w * sc));
            int drawH = Math.max(12, Math.round(w.h * sc));

            switch (w.id) {
                case "fps" -> {
                    String fpsRight = " / " + getLivePing() + " ms / " + fps + " FPS";
                    int fw = Math.max(drawW, 8 + this.textRenderer.getWidth("Ametyst") + this.textRenderer.getWidth(fpsRight) + 8);
                    VoidWidgets.drawCapsule(ctx, w.x, w.y, fw, drawH, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Ametyst", w.x + 8, w.y + 4, 0xFFC4B5FD);
                    ctx.drawTextWithShadow(this.textRenderer, fpsRight, w.x + 8 + this.textRenderer.getWidth("Ametyst"), w.y + 4, 0xFFF1F5F9);
                }
                case "coords" -> {
                    String xyz = "X 15 Y -60 Z -30 ";
                    if (this.client != null && this.client.player != null) {
                        xyz = "X " + this.client.player.getBlockX() + " Y " + this.client.player.getBlockY() + " Z " + this.client.player.getBlockZ() + " ";
                    }
                    int zw = Math.max(drawW, this.textRenderer.getWidth(xyz) + 20);
                    VoidWidgets.drawCapsule(ctx, w.x, w.y, zw, drawH, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, xyz, w.x + 8, w.y + 4, 0xFFF1F5F9);
                    ctx.drawTextWithShadow(this.textRenderer, "N", w.x + 8 + this.textRenderer.getWidth(xyz), w.y + 4, 0xFF6EE7B7);
                }
                case "cooldowns" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 7, bg, bg, rim, 1.0f);
                    VoidWidgets.drawIcon(ctx, VoidWidgets.ICON_CLOCK, w.x + 11, w.y + 9, 0xFFC4B5FD);
                    ctx.drawTextWithShadow(this.textRenderer, "Cooldowns", w.x + 19, w.y + 5, 0xFFE9D5FF);
                    ctx.drawTextWithShadow(this.textRenderer, "Ender Pearl", w.x + 7, w.y + 19, 0xFFE2DAF2);
                    VoidWidgets.drawCapsule(ctx, w.x + drawW - 35, w.y + 17, 29, 11, 0xFF8B5CF6, 0xFF6D28D9, 0x66FFFFFF, 1.0f);
                    ctx.drawText(this.textRenderer, "14.2s", w.x + drawW - 31, w.y + 19, 0xFFFFFFFF, false);
                    ctx.drawTextWithShadow(this.textRenderer, "Wind Charge", w.x + 7, w.y + 33, 0xFFE2DAF2);
                    VoidWidgets.drawCapsule(ctx, w.x + drawW - 35, w.y + 31, 29, 11, 0xFF6366F1, 0xFF4338CA, 0x66FFFFFF, 1.0f);
                    ctx.drawText(this.textRenderer, "0.5s", w.x + drawW - 29, w.y + 33, 0xFFFFFFFF, false);
                }
                case "potions" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 7, VoidClientConfig.applyAlpha(0x330D0916, op), VoidClientConfig.applyAlpha(0x440D0916, op), hov ? 0xFFC4B5FD : 0x00000000, 1.0f);
                    VoidWidgets.drawIcon(ctx, VoidWidgets.ICON_POTIONS, w.x + 9, w.y + 9, 0xFF6EE7B7);
                    ctx.drawTextWithShadow(this.textRenderer, "Potions", w.x + 18, w.y + 5, 0xFFF3E8FF);
                    ctx.drawTextWithShadow(this.textRenderer, "Strength II", w.x + 5, w.y + 19, 0xFFF8FAFC);
                    VoidWidgets.drawCapsule(ctx, w.x + drawW - 23, w.y + 17, 18, 11, 0xCC1E182A, 0xDD120D1B, 0x55FFFFFF, 1.0f);
                    ctx.drawText(this.textRenderer, "∞", w.x + drawW - 17, w.y + 19, 0xFFFFFFFF, false);
                    ctx.drawTextWithShadow(this.textRenderer, "Fire Res I", w.x + 5, w.y + 32, 0xFFF8FAFC);
                    VoidWidgets.drawCapsule(ctx, w.x + drawW - 32, w.y + 30, 27, 11, 0xCC1E182A, 0xDD120D1B, 0x55FFFFFF, 1.0f);
                    ctx.drawText(this.textRenderer, "1:06", w.x + drawW - 29, w.y + 32, 0xFFFFFFFF, false);
                    ctx.drawTextWithShadow(this.textRenderer, "Speed II", w.x + 5, w.y + 45, 0xFFF8FAFC);
                    VoidWidgets.drawCapsule(ctx, w.x + drawW - 32, w.y + 43, 27, 11, 0xCC1E182A, 0xDD120D1B, 0x55FFFFFF, 1.0f);
                    ctx.drawText(this.textRenderer, "3:12", w.x + drawW - 29, w.y + 45, 0xFFFFFFFF, false);
                }
                case "target" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 7, VoidClientConfig.applyAlpha(0xE8100C1A, op), VoidClientConfig.applyAlpha(0xEE0B0812, op), hov ? 0xFFC4B5FD : 0x99C4B5FD, 1.0f);
                    VoidWidgets.drawRoundedRect(ctx, w.x + 6, w.y + 5, 20, 20, 4, 0xFF8C5B39, 0xFF6B4227, 0x66FFFFFF, 1.0f);
                    String ini = playerName.isEmpty() ? "D" : playerName.substring(0, 1).toUpperCase(Locale.ROOT);
                    ctx.drawTextWithShadow(this.textRenderer, ini, w.x + 6 + (20 - this.textRenderer.getWidth(ini)) / 2, w.y + 11, 0xFFFFFFFF);
                    String sn = playerName.length() > 10 ? playerName.substring(0, 10) : playerName;
                    ctx.drawTextWithShadow(this.textRenderer, sn, w.x + 32, w.y + 6, 0xFFFFFFFF);
                    ctx.drawTextWithShadow(this.textRenderer, "20.0", w.x + drawW - this.textRenderer.getWidth("20.0") - 7, w.y + 6, 0xFF6EE7B7);
                    int barX = w.x + 32;
                    int barW = Math.max(20, drawW - 39);
                    VoidWidgets.drawCapsule(ctx, barX, w.y + 19, barW, 5, 0x38FFFFFF, 0x26FFFFFF, 0, 1.0f);
                    int fw = Math.max(6, Math.round(barW * 0.84f));
                    for (int px = 0; px < fw; px++) {
                        int col = VoidWidgets.lerpArgb(0xFFA78BFA, 0xFF6EE7B7, px / (float) Math.max(1, fw - 1));
                        ctx.fill(barX + px, w.y + 19, barX + px + 1, w.y + 24, col);
                    }
                }
                case "scoreboard" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 7, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "AMETYST", w.x + drawW / 2 - 20, w.y + 5, 0xFFE9D5FF);
                    String line = playerName.length() > 10 ? playerName.substring(0, 10) : playerName;
                    ctx.drawTextWithShadow(this.textRenderer, "Gracz: " + line, w.x + 7, w.y + 19, 0xFFE2E8F0);
                    ctx.drawTextWithShadow(this.textRenderer, "Coins: 1,250", w.x + 7, w.y + 30, 0xFF6EE7B7);
                    ctx.drawTextWithShadow(this.textRenderer, "ametyst.gg", w.x + 7, w.y + 42, 0xFFC4B5FD);
                }
                case "played" -> {
                    VoidWidgets.drawCapsule(ctx, w.x, w.y, drawW, drawH, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Played " + playedTxt, w.x + 8, w.y + 4, 0xFFF1F5F9);
                }
                case "armor" -> {
                    VoidWidgets.drawCapsule(ctx, w.x, w.y, drawW, drawH, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Armor 100%", w.x + 8, w.y + 3, 0xFF86EFAC);
                }
                default -> {
                    if (w.sampleText != null) {
                        VoidWidgets.drawCapsule(ctx, w.x, w.y, drawW, drawH, bg, bg, rim, 1.0f);
                        ctx.drawTextWithShadow(this.textRenderer, w.sampleText, w.x + 8, w.y + 4, 0xFFE9D5FF);
                    }
                }
            }
        }

        // Gently floating diagonal pixel-art Ametyst shard logo with breathing halo
        int shardBob = Math.round((float) Math.sin(VoidWidgets.animTime() * 1.55) * 1.6f);
        drawAmetystShardLogo(ctx, cx, mainBtnY - 24 + shardBob, 3);

        // Big smooth capsule "ametyst" button with soft ambient bloom & hover shimmer
        boolean hovMain = hitRect(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH);
        if (hovMain) VoidWidgets.drawSoftGlowBorder(ctx, mainBtnX - 2, mainBtnY - 1, mainBtnW + 4, mainBtnH + 2, (mainBtnH + 2) / 2, 0x44C4B5FD, 3);
        VoidWidgets.drawCapsule(
            ctx,
            mainBtnX - (hovMain ? 2 : 0),
            mainBtnY - (hovMain ? 1 : 0),
            mainBtnW + (hovMain ? 4 : 0),
            mainBtnH + (hovMain ? 2 : 0),
            VoidClientConfig.applyAlpha(hovMain ? 0xEE261C3C : 0xEA13111C, Math.max(0.55f, cfg.guiOpacity)),
            VoidClientConfig.applyAlpha(hovMain ? 0xF0150E22 : 0xEE0B0812, Math.max(0.55f, cfg.guiOpacity)),
            hovMain ? 0xFFC4B5FD : VoidClientConfig.applyAlpha(0x66FFFFFF, Math.max(0.25f, cfg.guiOpacity)),
            1.0f
        );
        if (hovMain) {
            float hs = (float) ((VoidWidgets.animTime() * 0.65) % 1.3) - 0.15f;
            VoidWidgets.drawShimmerSweep(ctx, mainBtnX - 2, mainBtnY - 1, mainBtnW + 4, mainBtnH + 2, (mainBtnH + 2) / 2, hs, 0.55f);
        }
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "ametyst", cx, mainBtnY + 8, 1.0f, 0xFFFFFFFF, true);

        // 4 rounded-square quick icon buttons below
        for (int i = 0; i < 4; i++) {
            boolean hov = hitRect(mouseX, mouseY, iconBtnX[i], iconBtnY, iconBtnSize, iconBtnSize);
            int bx = iconBtnX[i], by = iconBtnY;
            VoidWidgets.drawRoundedRect(
                ctx, bx, by, iconBtnSize, iconBtnSize, 6,
                VoidClientConfig.applyAlpha(hov ? 0xEE2A1E42 : 0xE613111C, Math.max(0.55f, cfg.guiOpacity)),
                VoidClientConfig.applyAlpha(hov ? 0xF0160F24 : 0xEC0C0913, Math.max(0.55f, cfg.guiOpacity)),
                hov ? (i == 3 ? 0xFF6EE7B7 : 0xFFC4B5FD) : 0x55FFFFFF,
                1.0f
            );
            drawQuickIcon(ctx, i, bx + iconBtnSize / 2, by + iconBtnSize / 2, hov ? 0xFFFFFFFF : 0xFFE2DAF2);
            if (hov) {
                String tip = switch (i) {
                    case 0 -> "Resetuj układ HUD";
                    case 1 -> "Mod Menu";
                    case 2 -> "Szafa";
                    default -> "Ametyst";
                };
                int tw = this.textRenderer.getWidth(tip) + 10;
                VoidWidgets.drawRoundedRect(ctx, bx + iconBtnSize / 2 - tw / 2, by + iconBtnSize + 4, tw, 13, 4, 0xEE0D0916, 0xF208050E, 0x88C4B5FD, 1.0f);
                ctx.drawText(this.textRenderer, tip, bx + iconBtnSize / 2 - tw / 2 + 5, by + iconBtnSize + 6, 0xFFFFFFFF, false);
            }
        }

        // Draggable "Wygląd elementu" inspector card matching Screenshot 4 1:1
        if (selectedId != null) {
            DraggableHud sel = findWidget(selectedId);
            if (sel != null) {
                float op = cfg.getHudOpacity(sel.id);
                float sc = cfg.getHudScale(sel.id);
                int opPct = Math.round(op * 100f);

                tbW = Math.min(this.width - 12, 356);
                tbH = 42;
                int defX = Math.max(6, cx - tbW / 2);
                int defY = Math.max(24, this.height - tbH - 6);
                if (!draggingEditor) {
                    int[] pos = cfg.getHudPos("rs_editor", this.width, this.height, tbW, tbH, defX, defY);
                    tbX = Math.max(4, Math.min(this.width - tbW - 4, pos[0]));
                    tbY = Math.max(20, Math.min(this.height - tbH - 4, pos[1]));
                }

                VoidWidgets.drawSoftGlowBorder(ctx, tbX, tbY, tbW, tbH, 8, draggingEditor ? 0x44C084FC : 0x28A78BFA, 3);
                VoidWidgets.drawRoundedRect(ctx, tbX, tbY, tbW, tbH, 8, 0xF0140E24, 0xF40B0714, draggingEditor ? 0xFFC084FC : 0x88A78BFA, 1.0f);
                VoidWidgets.drawAuroraAccentBar(ctx, tbX + 12, tbY + 21, tbW - 24, 1);

                // Row 1: 6-dot grip + "Wygląd elementu" + "Na wszystkie" + "Ukryj" + reset + close
                int gx = tbX + 9;
                for (int gy = 0; gy < 3; gy++) {
                    for (int g = 0; g < 2; g++) {
                        ctx.fill(gx + g * 3, tbY + 7 + gy * 3, gx + g * 3 + 2, tbY + 9 + gy * 3, 0x99C4B5FD);
                    }
                }
                ctx.drawTextWithShadow(this.textRenderer, "Wygląd elementu", tbX + 19, tbY + 7, 0xFFFFFFFF);

                tbCloseX = tbX + tbW - 22;
                tbCloseY = tbY + 4;
                VoidWidgets.drawRoundedRect(ctx, tbCloseX, tbCloseY, tbCloseW, tbBtnH, 4, hitRect(mouseX, mouseY, tbCloseX, tbCloseY, tbCloseW, tbBtnH) ? 0xEE382756 : 0xCC1E152E, 0xDD110C1B, 0x55FFFFFF, 1.0f);
                ctx.drawText(this.textRenderer, "×", tbCloseX + 5, tbCloseY + 3, 0xFFFFFFFF, false);

                tbResetX = tbCloseX - 20;
                tbResetY = tbY + 4;
                VoidWidgets.drawRoundedRect(ctx, tbResetX, tbResetY, tbResetW, tbBtnH, 4, hitRect(mouseX, mouseY, tbResetX, tbResetY, tbResetW, tbBtnH) ? 0xEE382756 : 0xCC1E152E, 0xDD110C1B, 0x66C4B5FD, 1.0f);
                ctx.drawText(this.textRenderer, "↺", tbResetX + 4, tbResetY + 3, 0xFFD8B4FE, false);

                tbHideW = this.textRenderer.getWidth("Ukryj") + 16;
                tbHideX = tbResetX - tbHideW - 4;
                tbHideY = tbY + 4;
                VoidWidgets.drawCapsule(ctx, tbHideX, tbHideY, tbHideW, tbBtnH, hitRect(mouseX, mouseY, tbHideX, tbHideY, tbHideW, tbBtnH) ? 0xEE4A2535 : 0xCC241622, 0xDD160E16, 0x77E2DAF2, 1.0f);
                ctx.drawText(this.textRenderer, "Ukryj", tbHideX + 8, tbHideY + 3, 0xFFF5F3FF, false);

                tbAllW = this.textRenderer.getWidth("Na wszystkie") + 14;
                tbAllX = tbHideX - tbAllW - 4;
                tbAllY = tbY + 4;
                VoidWidgets.drawCapsule(ctx, tbAllX, tbAllY, tbAllW, tbBtnH, hitRect(mouseX, mouseY, tbAllX, tbAllY, tbAllW, tbBtnH) ? 0xEE4B2E7A : 0xCC352059, 0xDD211338, 0x99C4B5FD, 1.0f);
                ctx.drawText(this.textRenderer, "Na wszystkie", tbAllX + 7, tbAllY + 3, 0xFFF5F3FF, false);

                // Row 2: glowing purple sliders for "Przezroczystość" & "Rozmiar"
                int r2y = tbY + 26;
                String opLbl = "Przezroczystość";
                int opLblW = this.textRenderer.getWidth(opLbl);
                ctx.drawText(this.textRenderer, opLbl, tbX + 10, r2y, 0xFFE9D5FF, false);

                String opPctTxt = opPct + "%";
                String scLbl = "Rozmiar";
                String scValTxt = String.format(Locale.ROOT, "%.1f×", sc);

                int rightMargin = tbX + tbW - 10;
                int scValX = rightMargin - this.textRenderer.getWidth(scValTxt);
                scSlW = Math.max(34, Math.min(68, (tbW - 224) / 2 + 12));
                scSlX = scValX - 6 - scSlW;
                scSlY = r2y + 2;
                int scLblX = scSlX - 6 - this.textRenderer.getWidth(scLbl);

                int opPctX = scLblX - 10 - this.textRenderer.getWidth(opPctTxt);
                opSlX = tbX + 10 + opLblW + 6;
                opSlY = r2y + 2;
                opSlW = Math.max(32, opPctX - 6 - opSlX);

                drawPurpleSlider(ctx, opSlX, opSlY, opSlW, op);
                ctx.drawText(this.textRenderer, opPctTxt, opPctX, r2y, 0xFFF3E8FF, false);
                ctx.drawText(this.textRenderer, scLbl, scLblX, r2y, 0xFFE9D5FF, false);
                drawPurpleSlider(ctx, scSlX, scSlY, scSlW, (sc - 0.5f) / 1.5f);
                ctx.drawText(this.textRenderer, scValTxt, scValX, r2y, 0xFFF3E8FF, false);
            }
        }
    }

    private void drawPurpleSlider(DrawContext ctx, int x, int y, int w, float frac) {
        float k = Math.max(0f, Math.min(1f, frac));
        VoidWidgets.drawCapsule(ctx, x, y, w, 4, 0x44FFFFFF, 0x33FFFFFF, 0, 1.0f);
        int fw = Math.max(4, Math.round(w * k));
        for (int px = 0; px < fw; px++) {
            int col = VoidWidgets.lerpArgb(0xFF7C3AED, 0xFFD8B4FE, px / (float) Math.max(1, fw - 1));
            ctx.fill(x + px, y, x + px + 1, y + 4, col);
        }
        int kx = Math.max(x + 2, Math.min(x + w - 2, x + Math.round(w * k)));
        int ky = y + 2;
        VoidWidgets.drawGlowCircle(ctx, kx, ky, 6, 0x44C4B5FD);
        VoidWidgets.drawGlowCircle(ctx, kx, ky, 4, 0xFF7C3AED);
        VoidWidgets.drawGlowCircle(ctx, kx, ky, 3, 0xFFF5F3FF);
    }

    private static final int[] AMETYST_PALETTE = {
        0xFF6F4FAB, 0xFFFECBE6, 0xFF54398A, 0xFFFFFDD5, 0xFFCFA0F3, 0xFFB38EF3, 0xFF8D6ACC
    };
    private static final String[] AMETYST_SPRITE = {
        ".......00000.",
        ".......11112.",
        "......011342.",
        ".....0153462.",
        "....04140662.",
        "...05416062..",
        "..05543602...",
        ".06661562....",
        ".2065652.....",
        ".222065......",
        ".220262......",
        "..2260.......",
        "...00........"
    };

    private void drawAmetystShardLogo(DrawContext ctx, int cx, int cy, int pxSize) {
        int ox = cx - (13 * pxSize) / 2;
        int oy = cy - (13 * pxSize) / 2;
        double gt = VoidWidgets.animTime();
        int gr = 20 + Math.round((float) Math.sin(gt * 1.8) * 2.5f);
        int ga = Math.round(28.0f + 14.0f * (float) (0.5 + 0.5 * Math.sin(gt * 1.8)));
        VoidWidgets.drawGlowCircle(ctx, cx, cy, gr, (ga << 24) | 0xC4B5FD);
        for (int y = 0; y < AMETYST_SPRITE.length; y++) {
            String row = AMETYST_SPRITE[y];
            for (int x = 0; x < row.length(); x++) {
                char ch = row.charAt(x);
                if (ch == '.') continue;
                int idx = ch - '0';
                if (idx >= 0 && idx < AMETYST_PALETTE.length) {
                    ctx.fill(ox + x * pxSize, oy + y * pxSize, ox + x * pxSize + pxSize, oy + y * pxSize + pxSize, AMETYST_PALETTE[idx]);
                }
            }
        }
    }

    private void drawQuickIcon(DrawContext ctx, int idx, int cx, int cy, int col) {
        switch (idx) {
            case 0 -> {
                ctx.fill(cx - 5, cy - 4, cx - 1, cy - 2, col);
                ctx.fill(cx - 5, cy - 2, cx + 5, cy + 4, col);
                ctx.fill(cx - 4, cy - 1, cx + 4, cy + 3, 0xFF13111C);
            }
            case 1 -> {
                ctx.fill(cx - 5, cy - 4, cx + 5, cy - 2, col);
                ctx.fill(cx - 5, cy - 1, cx + 5, cy + 1, col);
                ctx.fill(cx - 5, cy + 2, cx + 3, cy + 4, col);
            }
            case 2 -> {
                ctx.fill(cx - 1, cy - 5, cx + 1, cy - 3, col);
                ctx.fill(cx - 4, cy - 3, cx + 4, cy - 1, col);
                ctx.fill(cx - 5, cy - 1, cx - 3, cy + 2, col);
                ctx.fill(cx + 3, cy - 1, cx + 5, cy + 2, col);
                ctx.fill(cx - 3, cy - 1, cx + 3, cy + 5, col);
            }
            default -> {
                ctx.fill(cx - 4, cy - 4, cx + 4, cy + 4, col);
                ctx.fill(cx - 5, cy - 1, cx + 5, cy + 1, col);
                ctx.fill(cx - 1, cy - 5, cx + 1, cy + 5, col);
                ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFF13111C);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
