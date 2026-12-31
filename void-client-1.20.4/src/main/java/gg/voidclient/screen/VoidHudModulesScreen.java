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
 * Ametyst Right-Shift HUD Editor matching screenshots 1:1:
 * - Shares exact widget keys ("fps", "coords", "cooldowns", "potions", "target", "scoreboard", "played", "armor", etc.)
 *   with VoidHudRenderer so dragging/scaling/fading immediately updates the real in-game HUD!
 * - Purple gradient sliders inside the draggable "Edycja" inspector bar (no white bars, no "Cooldowns" typo).
 * - Exact 13x13 pixel-art Ametyst shard logo from ametyst_logo.png.
 */
public final class VoidHudModulesScreen extends Screen {
    private static final long SESSION_STARTED_AT = System.currentTimeMillis();

    private final @Nullable Screen parent;
    private final List<DraggableHud> widgets = new ArrayList<>();
    private @Nullable DraggableHud dragging = null;
    private @Nullable String selectedId = null;
    private int dragOffX = 0;
    private int dragOffY = 0;

    private int mainBtnX, mainBtnY, mainBtnW, mainBtnH;
    private final int[] iconBtnX = new int[4];
    private int iconBtnY, iconBtnSize = 22;

    // Draggable bottom inspector bar with interactive purple sliders
    private int tbX, tbY, tbW, tbH = 38;
    private boolean draggingEditor = false;
    private int editorDragOffX = 0;
    private int editorDragOffY = 0;
    private boolean draggingOpSlider = false;
    private boolean draggingScaleSlider = false;
    private int opSlX, opSlW = 54, opSlY;
    private int scSlX, scSlW = 54, scSlY;
    private int tbHideX, tbHideY, tbHideW, tbBtnH = 14;
    private int tbGuiX, tbGuiY, tbGuiW;
    private int tbResetX, tbResetY, tbResetW = 16;
    private int tbCloseX, tbCloseY, tbCloseW = 16;
    private int tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW;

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
    }

    private void layoutCenterpiece() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        mainBtnW = 112;
        mainBtnH = 22;
        mainBtnX = cx - mainBtnW / 2;
        mainBtnY = cy + 6;

        iconBtnSize = 22;
        int gap = 6;
        int totalW = iconBtnSize * 4 + gap * 3;
        int sx = cx - totalW / 2;
        iconBtnY = mainBtnY + mainBtnH + 7;
        for (int i = 0; i < 4; i++) {
            iconBtnX[i] = sx + i * (iconBtnSize + gap);
        }
    }

    private void rebuildWidgets() {
        widgets.clear();
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int sw = this.width;
        int sh = this.height;

        if (cfg.showFps) addWidget(cfg, "fps", "FPS", 122, 15, 10, 10, sw, sh, null);
        if (cfg.showCoords) addWidget(cfg, "coords", "XYZ", 104, 15, 10, 29, sw, sh, null);
        if (cfg.showCooldowns) addWidget(cfg, "cooldowns", "Cooldowns", 112, 48, Math.max(10, sw - 122), 10, sw, sh, null);
        if (cfg.showPotions) addWidget(cfg, "potions", "Potions", 112, 58, 10, Math.max(66, (int) (sh * 0.30f)), sw, sh, null);
        if (cfg.showTargetHud) addWidget(cfg, "target", "Target HUD", 124, 30, Math.max(10, (sw - 124) / 2), Math.max(36, sh / 2 - 68), sw, sh, null);
        if (cfg.showScoreboard) addWidget(cfg, "scoreboard", "Scoreboard", 108, 56, Math.max(10, sw - 118), Math.max(66, (sh - 56) / 2), sw, sh, null);
        if (cfg.showPlaytime) addWidget(cfg, "played", "Playtime", 74, 15, 10, Math.max(28, sh - 26), sw, sh, null);
        if (cfg.showArmorPercent || cfg.showArmor) addWidget(cfg, "armor", "Armor %", 78, 14, Math.max(10, (sw - 78) / 2), Math.max(48, sh - 68), sw, sh, null);

        int idx = 0;
        if (cfg.showKeystrokes) idx = addChip(cfg, "keystrokes", "Keys", "W A S D · LPM", idx, sw, sh);
        if (cfg.showPing) idx = addChip(cfg, "ping", "Ping", "Ping 24 ms", idx, sw, sh);
        if (cfg.showClock) idx = addChip(cfg, "clock", "Clock", "21:37", idx, sw, sh);
        if (cfg.showCps) idx = addChip(cfg, "cps", "CPS", "CPS 12 | 9", idx, sw, sh);
        if (cfg.showSprint) idx = addChip(cfg, "sprint", "Sprint", "Sprint ON", idx, sw, sh);
        if (cfg.showBiome) idx = addChip(cfg, "biome", "Biome", "Biome Geode", idx, sw, sh);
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
        int w = Math.max(54, this.textRenderer.getWidth(sample) + 14);
        int col = idx % 3;
        int row = idx / 3;
        int dx = Math.min(Math.max(10, sw - w - 10), 12 + col * 92);
        int dy = Math.max(60, sh - 70 - (row % 3) * 18);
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
                    if (hitRect(mouseX, mouseY, opSlX - 3, opSlY - 5, opSlW + 6, 14)) {
                        draggingOpSlider = true;
                        updateOpFromMouse(mouseX, sel.id);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, scSlX - 3, scSlY - 5, scSlW + 6, 14)) {
                        draggingScaleSlider = true;
                        updateScaleFromMouse(mouseX, sel.id);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbHideX, tbHideY, tbHideW, tbBtnH)) {
                        hideWidget(cfg, sel.id);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbGuiX, tbGuiY, tbGuiW, tbBtnH)) {
                        cfg.cycleGuiOpacity();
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

            if (selectedId == null && tbGlobalGuiW > 0 && hitRect(mouseX, mouseY, tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW, 18)) {
                cfg.cycleGuiOpacity();
                return true;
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
            tbY = Math.max(24, Math.min(this.height - tbH - 4, (int) mouseY - editorDragOffY));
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

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cx = this.width / 2;

        String playerName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Dream";
        int fps = (this.client != null) ? this.client.getCurrentFps() : 149;
        long sec = Math.max(0L, (System.currentTimeMillis() - SESSION_STARTED_AT) / 1000L);
        String playedTxt = String.format(Locale.ROOT, "%d:%02d", sec / 60L, sec % 60L);

        // Render live draggable HUD widgets matching screenshots 1:1
        for (DraggableHud w : widgets) {
            float sc = cfg.getHudScale(w.id);
            float op = cfg.getHudOpacity(w.id);
            boolean hov = w == dragging || w.id.equals(selectedId) || w.hit(mouseX, mouseY, sc);
            int rim = hov ? 0xFFC4B5FD : VoidClientConfig.applyAlpha(0x55FFFFFF, Math.max(0.18f, op));
            int bg = VoidClientConfig.applyAlpha(0xDC0D0916, op);
            int drawW = Math.max(12, Math.round(w.w * sc));
            int drawH = Math.max(12, Math.round(w.h * sc));

            switch (w.id) {
                case "fps" -> {
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Ametyst", w.x + 7, w.y + 4, 0xFFC4B5FD);
                    ctx.drawTextWithShadow(this.textRenderer, " / 0 ms / " + fps + " FPS", w.x + 48, w.y + 4, 0xFFF1F5F9);
                }
                case "coords" -> {
                    String xyz = "X 15 Y -60 Z -30 ";
                    if (this.client != null && this.client.player != null) {
                        xyz = "X " + this.client.player.getBlockX() + " Y " + this.client.player.getBlockY() + " Z " + this.client.player.getBlockZ() + " ";
                    }
                    int zw = Math.max(drawW, this.textRenderer.getWidth(xyz) + 20);
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, zw, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, xyz, w.x + 7, w.y + 4, 0xFFF1F5F9);
                    ctx.drawTextWithShadow(this.textRenderer, "N", w.x + 7 + this.textRenderer.getWidth(xyz), w.y + 4, 0xFF6EE7B7);
                }
                case "cooldowns" -> {
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Cooldowns", w.x + 7, w.y + 5, 0xFFE9D5FF);
                    ctx.drawTextWithShadow(this.textRenderer, "Ender Pearl", w.x + 7, w.y + 19, 0xFFE2DAF2);
                    VoidHudRenderer.drawPill(ctx, w.x + drawW - 33, w.y + 17, 27, 11, 0xFF7C3AED, 0x44FFFFFF);
                    ctx.drawText(this.textRenderer, "14s", w.x + drawW - 28, w.y + 19, 0xFFFFFFFF, false);
                    ctx.drawTextWithShadow(this.textRenderer, "Wind Charge", w.x + 7, w.y + 33, 0xFFE2DAF2);
                    VoidHudRenderer.drawPill(ctx, w.x + drawW - 33, w.y + 31, 27, 11, 0xFF059669, 0x44FFFFFF);
                    ctx.drawText(this.textRenderer, "0.5s", w.x + drawW - 29, w.y + 33, 0xFFFFFFFF, false);
                }
                case "potions" -> {
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Potions", w.x + 7, w.y + 5, 0xFFE9D5FF);
                    ctx.drawTextWithShadow(this.textRenderer, "Strength II", w.x + 7, w.y + 19, 0xFFF8FAFC);
                    VoidHudRenderer.drawPill(ctx, w.x + drawW - 24, w.y + 17, 18, 11, 0xFF059669, 0x44FFFFFF);
                    ctx.drawText(this.textRenderer, "∞", w.x + drawW - 18, w.y + 19, 0xFFFFFFFF, false);
                    ctx.drawTextWithShadow(this.textRenderer, "Fire Res", w.x + 7, w.y + 32, 0xFFF8FAFC);
                    VoidHudRenderer.drawPill(ctx, w.x + drawW - 33, w.y + 30, 27, 11, 0xFF5B21B6, 0x44FFFFFF);
                    ctx.drawText(this.textRenderer, "1:06", w.x + drawW - 30, w.y + 32, 0xFFFFFFFF, false);
                    ctx.drawTextWithShadow(this.textRenderer, "Speed II", w.x + 7, w.y + 45, 0xFFF8FAFC);
                    VoidHudRenderer.drawPill(ctx, w.x + drawW - 33, w.y + 43, 27, 11, 0xFF5B21B6, 0x44FFFFFF);
                    ctx.drawText(this.textRenderer, "3:12", w.x + drawW - 30, w.y + 45, 0xFFFFFFFF, false);
                }
                case "target" -> {
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, VoidClientConfig.applyAlpha(0xE60E0A18, op), hov ? 0xFF6EE7B7 : 0xB8C4B5FD);
                    VoidHudRenderer.drawPill(ctx, w.x + 6, w.y + 5, 20, 20, 0xFF7C5032, 0x55FFFFFF);
                    String ini = playerName.isEmpty() ? "D" : playerName.substring(0, 1).toUpperCase(Locale.ROOT);
                    ctx.drawTextWithShadow(this.textRenderer, ini, w.x + 6 + (20 - this.textRenderer.getWidth(ini)) / 2, w.y + 11, 0xFFFFFFFF);
                    String sn = playerName.length() > 10 ? playerName.substring(0, 10) : playerName;
                    ctx.drawTextWithShadow(this.textRenderer, sn, w.x + 32, w.y + 6, 0xFFFFFFFF);
                    ctx.drawTextWithShadow(this.textRenderer, "20.0", w.x + drawW - this.textRenderer.getWidth("20.0") - 7, w.y + 6, 0xFF6EE7B7);
                    int barX = w.x + 32;
                    int barW = Math.max(20, drawW - 39);
                    VoidHudRenderer.drawPill(ctx, barX, w.y + 19, barW, 5, 0x38FFFFFF, 0);
                    int fw = Math.round(barW * 0.84f);
                    ctx.fillGradient(barX + 1, w.y + 19, barX + fw - 1, w.y + 24, 0xFFA78BFA, 0xFF6EE7B7);
                    ctx.fill(barX, w.y + 20, barX + fw, w.y + 23, 0xFFA78BFA);
                }
                case "scoreboard" -> {
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "AMETYST", w.x + drawW / 2 - 20, w.y + 5, 0xFFE9D5FF);
                    String line = playerName.length() > 10 ? playerName.substring(0, 10) : playerName;
                    ctx.drawTextWithShadow(this.textRenderer, "Gracz: " + line, w.x + 7, w.y + 19, 0xFFE2E8F0);
                    ctx.drawTextWithShadow(this.textRenderer, "Coins: 1,250", w.x + 7, w.y + 30, 0xFF6EE7B7);
                    ctx.drawTextWithShadow(this.textRenderer, "ametyst.gg", w.x + 7, w.y + 42, 0xFFC4B5FD);
                }
                case "played" -> {
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Played " + playedTxt, w.x + 7, w.y + 4, 0xFFF1F5F9);
                }
                case "armor" -> {
                    VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Armor 100%", w.x + 7, w.y + 3, 0xFF86EFAC);
                }
                default -> {
                    if (w.sampleText != null) {
                        VoidHudRenderer.drawPill(ctx, w.x, w.y, drawW, drawH, bg, rim);
                        ctx.drawTextWithShadow(this.textRenderer, w.sampleText, w.x + 7, w.y + 4, 0xFFE9D5FF);
                    }
                }
            }
        }

        // Exact 1:1 pixel-art Ametyst shard logo from ametyst_logo.png
        drawAmetystShardLogo(ctx, cx, mainBtnY - 22, 3);

        // Main "ametyst" pill button -> opens Lunar-style modules screen (page 5)
        boolean hovMain = hitRect(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH);
        VoidHudRenderer.drawPill(
            ctx,
            mainBtnX - (hovMain ? 2 : 0),
            mainBtnY - (hovMain ? 1 : 0),
            mainBtnW + (hovMain ? 4 : 0),
            mainBtnH + (hovMain ? 2 : 0),
            VoidClientConfig.applyAlpha(hovMain ? 0xEE261C3C : 0xE613111C, cfg.guiOpacity),
            hovMain ? 0xFFC4B5FD : VoidClientConfig.applyAlpha(0x66FFFFFF, Math.max(0.18f, cfg.guiOpacity))
        );
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "ametyst", cx, mainBtnY + 7, 1.0f, 0xFFFFFFFF, true);

        // 4 quick square icon pills below
        for (int i = 0; i < 4; i++) {
            boolean hov = hitRect(mouseX, mouseY, iconBtnX[i], iconBtnY, iconBtnSize, iconBtnSize);
            int bx = iconBtnX[i], by = iconBtnY;
            VoidHudRenderer.drawPill(
                ctx, bx, by, iconBtnSize, iconBtnSize,
                VoidClientConfig.applyAlpha(hov ? 0xEE2A1E42 : 0xE213111C, cfg.guiOpacity),
                hov ? (i == 3 ? 0xFF6EE7B7 : 0xFFC4B5FD) : VoidClientConfig.applyAlpha(0x44FFFFFF, Math.max(0.18f, cfg.guiOpacity))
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
                VoidHudRenderer.drawPill(ctx, bx + iconBtnSize / 2 - tw / 2, by + iconBtnSize + 4, tw, 13, 0xEE0D0916, 0x88C4B5FD);
                ctx.drawText(this.textRenderer, tip, bx + iconBtnSize / 2 - tw / 2 + 5, by + iconBtnSize + 6, 0xFFFFFFFF, false);
            }
        }

        // Draggable "Edycja" inspector card matching Screenshot 1 & 3 (purple sliders!)
        if (selectedId != null) {
            DraggableHud sel = findWidget(selectedId);
            if (sel != null) {
                float op = cfg.getHudOpacity(sel.id);
                float sc = cfg.getHudScale(sel.id);
                int opPct = Math.round(op * 100f);
                String guiTxt = "GUI " + Math.round(cfg.guiOpacity * 100f) + "%";

                tbW = 248;
                tbH = 38;
                int defX = Math.max(4, cx - tbW / 2);
                int defY = Math.max(24, this.height - tbH - 8);
                if (!draggingEditor) {
                    int[] pos = cfg.getHudPos("rs_editor", this.width, this.height, tbW, tbH, defX, defY);
                    tbX = Math.max(4, Math.min(this.width - tbW - 4, pos[0]));
                    tbY = Math.max(24, Math.min(this.height - tbH - 4, pos[1]));
                }

                VoidHudRenderer.drawPill(ctx, tbX, tbY, tbW, tbH, 0xEE0D0916, draggingEditor ? 0xFFC084FC : 0xAAA78BFA);

                // Row 1: grip + "Edycja" + "GUI" + "Ukryj" + reset + close
                int gx = tbX + 8;
                for (int gy = 0; gy < 3; gy++) {
                    for (int g = 0; g < 2; g++) {
                        ctx.fill(gx + g * 3, tbY + 6 + gy * 3, gx + g * 3 + 2, tbY + 8 + gy * 3, 0x99C4B5FD);
                    }
                }
                ctx.drawTextWithShadow(this.textRenderer, "Edycja", tbX + 18, tbY + 6, 0xFFFFFFFF);
                ctx.drawText(this.textRenderer, sel.label, tbX + 56, tbY + 6, 0xFFC4B5FD, false);

                tbCloseX = tbX + tbW - 22;
                tbCloseY = tbY + 4;
                VoidHudRenderer.drawPill(ctx, tbCloseX, tbCloseY, tbCloseW, tbBtnH, hitRect(mouseX, mouseY, tbCloseX, tbCloseY, tbCloseW, tbBtnH) ? 0xDD382756 : 0xCC1C142B, 0x66FFFFFF);
                ctx.drawText(this.textRenderer, "×", tbCloseX + 5, tbCloseY + 3, 0xFFFFFFFF, false);

                tbResetX = tbCloseX - 20;
                tbResetY = tbY + 4;
                VoidHudRenderer.drawPill(ctx, tbResetX, tbResetY, tbResetW, tbBtnH, hitRect(mouseX, mouseY, tbResetX, tbResetY, tbResetW, tbBtnH) ? 0xDD382756 : 0xCC1C142B, 0x66C4B5FD);
                ctx.drawText(this.textRenderer, "↺", tbResetX + 4, tbResetY + 3, 0xFFD8B4FE, false);

                tbHideW = 36;
                tbHideX = tbResetX - tbHideW - 4;
                tbHideY = tbY + 4;
                VoidHudRenderer.drawPill(ctx, tbHideX, tbHideY, tbHideW, tbBtnH, hitRect(mouseX, mouseY, tbHideX, tbHideY, tbHideW, tbBtnH) ? 0xDD5A2030 : 0xCC261420, 0x88FDA4AF);
                ctx.drawText(this.textRenderer, "Ukryj", tbHideX + 6, tbHideY + 3, 0xFFFECDD3, false);

                tbGuiW = this.textRenderer.getWidth(guiTxt) + 10;
                tbGuiX = tbHideX - tbGuiW - 4;
                tbGuiY = tbY + 4;
                VoidHudRenderer.drawPill(ctx, tbGuiX, tbGuiY, tbGuiW, tbBtnH, hitRect(mouseX, mouseY, tbGuiX, tbGuiY, tbGuiW, tbBtnH) ? 0xDD2E2148 : 0xCC1A132B, 0x776EE7B7);
                ctx.drawText(this.textRenderer, guiTxt, tbGuiX + 5, tbGuiY + 3, 0xFF6EE7B7, false);

                // Row 2: interactive purple sliders for Tło % and Skala x
                opSlX = tbX + 34;
                opSlY = tbY + 25;
                ctx.drawText(this.textRenderer, "Tło", tbX + 10, tbY + 23, 0xFFC4B5FD, false);
                drawPurpleSlider(ctx, opSlX, opSlY, opSlW, op);
                ctx.drawText(this.textRenderer, opPct + "%", opSlX + opSlW + 4, tbY + 23, 0xFFE9D5FF, false);

                int scLabelX = opSlX + opSlW + 30;
                ctx.drawText(this.textRenderer, "Skala", scLabelX, tbY + 23, 0xFFC4B5FD, false);
                scSlX = scLabelX + 30;
                scSlY = tbY + 25;
                drawPurpleSlider(ctx, scSlX, scSlY, scSlW, (sc - 0.5f) / 1.5f);
                ctx.drawText(this.textRenderer, String.format(Locale.ROOT, "%.1fx", sc), scSlX + scSlW + 4, tbY + 23, 0xFFE9D5FF, false);
            }
        } else {
            String gTxt = "GUI: " + Math.round(cfg.guiOpacity * 100f) + "%";
            tbGlobalGuiW = this.textRenderer.getWidth(gTxt) + 14;
            tbGlobalGuiX = this.width - tbGlobalGuiW - 8;
            tbGlobalGuiY = this.height - 24;
            boolean gHov = hitRect(mouseX, mouseY, tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW, 18);
            VoidHudRenderer.drawPill(ctx, tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW, 18, gHov ? 0xEE2B1B48 : 0xCC0D0916, 0xAAA855F7);
            ctx.drawText(this.textRenderer, gTxt, tbGlobalGuiX + 7, tbGlobalGuiY + 5, 0xFFE9D5FF, false);
        }
    }

    private void drawPurpleSlider(DrawContext ctx, int x, int y, int w, float frac) {
        float k = Math.max(0f, Math.min(1f, frac));
        VoidHudRenderer.drawPill(ctx, x, y, w, 4, 0x44FFFFFF, 0);
        int fw = Math.max(4, Math.round(w * k));
        ctx.fillGradient(x, y, x + fw, y + 4, 0xFF8B5CF6, 0xFFC4B5FD);
        int thumbX = Math.max(x, Math.min(x + w - 4, x + Math.round(w * k) - 2));
        VoidHudRenderer.drawPill(ctx, thumbX, y - 2, 6, 8, 0xFFF3E8FF, 0xFF7C3AED);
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
        int totalW = 13 * pxSize;
        int totalH = 13 * pxSize;
        int ox = cx - totalW / 2;
        int oy = cy - totalH / 2;
        for (int y = 0; y < AMETYST_SPRITE.length; y++) {
            String row = AMETYST_SPRITE[y];
            for (int x = 0; x < row.length(); x++) {
                char ch = row.charAt(x);
                if (ch == '.') continue;
                int idx = ch - '0';
                if (idx >= 0 && idx < AMETYST_PALETTE.length) {
                    int px = ox + x * pxSize;
                    int py = oy + y * pxSize;
                    ctx.fill(px, py, px + pxSize, py + pxSize, AMETYST_PALETTE[idx]);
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
