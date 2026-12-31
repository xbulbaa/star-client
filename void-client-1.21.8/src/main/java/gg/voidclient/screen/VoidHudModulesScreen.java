package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Right-Shift HUD arrangement & live editor screen:
 * - Separated draggable FPS and XYZ widgets (no overlapping top pills)
 * - Clean Ametyst logo without blurry purple backdrop blob
 * - Main "ametyst" pill opens Lunar-style modules screen (page 5)
 * - Click any widget to edit background transparency, scale, or hide it
 * - Global GUI opacity toggle persisted in config/void-client.json
 */
public final class VoidHudModulesScreen extends Screen {
    private static final long SESSION_STARTED_AT = System.currentTimeMillis();

    private final @Nullable Screen parent;
    private final List<DraggableHud> widgets = new ArrayList<>();
    private @Nullable DraggableHud dragging = null;
    private @Nullable String selectedId = null;
    private int dragOffX = 0;
    private int dragOffY = 0;

    // Centerpiece interactive rects
    private int mainBtnX, mainBtnY, mainBtnW, mainBtnH;
    private final int[] iconBtnX = new int[4];
    private int iconBtnY, iconBtnSize = 22;

    // Bottom inspector bar buttons (populated during render when selectedId != null)
    private int tbX, tbY, tbW, tbH = 18;
    private boolean draggingEditor = false;
    private int editorDragOffX = 0;
    private int editorDragOffY = 0;
    private int tbOpX, tbOpW;
    private int tbScaleMinusX, tbScalePlusX, tbScaleBtnW = 16;
    private int tbHideX, tbHideW;
    private int tbGuiX, tbGuiW;
    private int tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW;
    private int tbCloseX, tbCloseW = 16;

    private static final class DraggableHud {
        final String id;
        final String label;
        final String opacityKey;
        final int w;
        final int h;
        final String sampleText;
        int x;
        int y;

        DraggableHud(String id, String label, String opacityKey, int w, int h, int x, int y, String sampleText) {
            this.id = id;
            this.label = label;
            this.opacityKey = opacityKey;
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
        mainBtnY = cy + 4;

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

        if (cfg.showFps) addWidget(cfg, "rs_fps", "FPS", "fps", 118, 15, 10, 34, sw, sh, null);
        if (cfg.showCoords) addWidget(cfg, "rs_xyz", "XYZ", "coords", 96, 14, 10, 52, sw, sh, null);
        if (cfg.showCooldowns) addWidget(cfg, "rs_cooldowns", "Cooldowns", "rs_cooldowns", 104, 42, Math.max(10, sw - 114), 34, sw, sh, null);
        if (cfg.showPotions) addWidget(cfg, "rs_potions", "Potions", "potions", 108, 52, 10, Math.max(72, (int) (sh * 0.30f)), sw, sh, null);
        if (cfg.showTargetHud) addWidget(cfg, "rs_target", "Target HUD", "rs_target", 112, 28, Math.max(10, sw / 2 - 56), Math.max(36, sh / 2 - 66), sw, sh, null);
        if (cfg.showScoreboard) addWidget(cfg, "rs_scoreboard", "Scoreboard", "scoreboard", 104, 52, Math.max(10, sw - 114), Math.max(82, (int) (sh * 0.42f)), sw, sh, null);
        if (cfg.showPlaytime) addWidget(cfg, "rs_played", "Playtime", "rs_played", 74, 16, 12, Math.max(28, sh - 32), sw, sh, null);
        if (cfg.showArmorPercent || cfg.showArmor) addWidget(cfg, "rs_hotbar", "Armor %", "armor", 128, 30, Math.max(10, sw / 2 - 64), Math.max(48, sh - 46), sw, sh, null);

        // Additional Lunar-style toggleable chips
        int chipIdx = 0;
        if (cfg.showKeystrokes) chipIdx = addChip(cfg, "keystrokes", "Keys", "W A S D · LMB", chipIdx, sw, sh);
        if (cfg.showPing) chipIdx = addChip(cfg, "ping", "Ping", "24 ms", chipIdx, sw, sh);
        if (cfg.showClock) chipIdx = addChip(cfg, "clock", "Clock", "21:37", chipIdx, sw, sh);
        if (cfg.showCps) chipIdx = addChip(cfg, "cps", "CPS", "12 | 9 CPS", chipIdx, sw, sh);
        if (cfg.showSprint) chipIdx = addChip(cfg, "sprint", "Sprint", "[Sprint: ON]", chipIdx, sw, sh);
        if (cfg.showBiome) chipIdx = addChip(cfg, "biome", "Biome", "Amethyst Geode", chipIdx, sw, sh);
        if (cfg.showDirection) chipIdx = addChip(cfg, "direction", "Compass", "N · 0°", chipIdx, sw, sh);
        if (cfg.showBps) chipIdx = addChip(cfg, "bps", "BPS", "5.62 b/s", chipIdx, sw, sh);
        if (cfg.showCombo) chipIdx = addChip(cfg, "combo", "Combo", "Combo: 4", chipIdx, sw, sh);
        if (cfg.showReach) chipIdx = addChip(cfg, "reach", "Reach", "2.94m", chipIdx, sw, sh);
        if (cfg.showMemory) chipIdx = addChip(cfg, "memory", "RAM", "42% RAM", chipIdx, sw, sh);
        if (cfg.showDayCounter) chipIdx = addChip(cfg, "day", "Day", "Day 12", chipIdx, sw, sh);
        if (cfg.showEntities) chipIdx = addChip(cfg, "entities", "Entities", "E: 34", chipIdx, sw, sh);
        if (cfg.showServerIp) addChip(cfg, "serverip", "Server", "play.ametyst.gg", chipIdx, sw, sh);

        if (selectedId != null && findWidget(selectedId) == null) {
            selectedId = null;
        }
    }

    private int addChip(VoidClientConfig cfg, String key, String label, String sample, int idx, int sw, int sh) {
        String txt = label + ": " + sample;
        int w = Math.max(54, this.textRenderer.getWidth(txt) + 12);
        int col = idx % 3;
        int row = idx / 3;
        int dx = Math.min(Math.max(10, sw - w - 10), 12 + col * 92);
        int dy = Math.max(70, sh - 68 - (row % 3) * 18);
        addWidget(cfg, "rs_chip_" + key, label, key, w, 14, dx, dy, sw, sh, txt);
        return idx + 1;
    }

    private void addWidget(VoidClientConfig cfg, String id, String label, String opacityKey, int w, int h, int dx, int dy, int sw, int sh, @Nullable String sampleText) {
        int[] p = cfg.getHudPos(id, sw, sh, w, h, dx, dy);
        widgets.add(new DraggableHud(id, label, opacityKey, w, h, p[0], p[1], sampleText));
    }

    private @Nullable DraggableHud findWidget(String id) {
        for (DraggableHud w : widgets) {
            if (w.id.equals(id)) return w;
        }
        return null;
    }

    private void hideWidget(VoidClientConfig cfg, String id) {
        switch (id) {
            case "rs_fps" -> cfg.showFps = false;
            case "rs_xyz" -> cfg.showCoords = false;
            case "rs_cooldowns" -> cfg.showCooldowns = false;
            case "rs_potions" -> cfg.showPotions = false;
            case "rs_target" -> cfg.showTargetHud = false;
            case "rs_scoreboard" -> cfg.showScoreboard = false;
            case "rs_played" -> cfg.showPlaytime = false;
            case "rs_hotbar" -> { cfg.showArmorPercent = false; cfg.showArmor = false; }
            case "rs_chip_keystrokes" -> cfg.showKeystrokes = false;
            case "rs_chip_ping" -> cfg.showPing = false;
            case "rs_chip_clock" -> cfg.showClock = false;
            case "rs_chip_cps" -> cfg.showCps = false;
            case "rs_chip_sprint" -> cfg.showSprint = false;
            case "rs_chip_biome" -> cfg.showBiome = false;
            case "rs_chip_direction" -> cfg.showDirection = false;
            case "rs_chip_bps" -> cfg.showBps = false;
            case "rs_chip_combo" -> cfg.showCombo = false;
            case "rs_chip_reach" -> cfg.showReach = false;
            case "rs_chip_memory" -> cfg.showMemory = false;
            case "rs_chip_day" -> cfg.showDayCounter = false;
            case "rs_chip_entities" -> cfg.showEntities = false;
            case "rs_chip_serverip" -> cfg.showServerIp = false;
            default -> {}
        }
        cfg.save();
        selectedId = null;
        rebuildWidgets();
    }

    private boolean hitRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;

            // Bottom inspector toolbar clicks
            if (selectedId != null) {
                DraggableHud sel = findWidget(selectedId);
                if (sel != null) {
                    if (hitRect(mouseX, mouseY, tbOpX, tbY, tbOpW, tbH)) {
                        cfg.cycleHudOpacity(sel.opacityKey);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbScaleMinusX, tbY, tbScaleBtnW, tbH)) {
                        cfg.setHudScale(sel.id, cfg.getHudScale(sel.id) - 0.1f);
                        cfg.save();
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbScalePlusX, tbY, tbScaleBtnW, tbH)) {
                        cfg.setHudScale(sel.id, cfg.getHudScale(sel.id) + 0.1f);
                        cfg.save();
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbHideX, tbY, tbHideW, tbH)) {
                        hideWidget(cfg, sel.id);
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbGuiX, tbY, tbGuiW, tbH)) {
                        cfg.cycleGuiOpacity();
                        return true;
                    }
                    if (hitRect(mouseX, mouseY, tbCloseX, tbY, tbCloseW, tbH)) {
                        selectedId = null;
                        return true;
                    }
                    if (tbW > 0 && hitRect(mouseX, mouseY, tbX - 4, tbY - 2, tbW + 8, tbH + 4)) {
                        draggingEditor = true;
                        editorDragOffX = (int) mouseX - tbX;
                        editorDragOffY = (int) mouseY - tbY;
                        return true;
                    }
                }
            }

            if (selectedId == null && tbGlobalGuiW > 0 && hitRect(mouseX, mouseY, tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW, tbH)) {
                cfg.cycleGuiOpacity();
                return true;
            }

            // Main "ametyst" pill button -> opens Lunar-style mods screen directly (page 5)
            if (hitRect(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH)) {
                if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this, 5));
                return true;
            }
            // 4 quick icon buttons below "ametyst"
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
                    } else if (i == 3) {
                        if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this, 0));
                    }
                    return true;
                }
            }
            // Start dragging top-most HUD widget & select it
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
        if (draggingEditor && button == 0) {
            tbX = Math.max(4, Math.min(this.width - tbW - 4, (int) mouseX - editorDragOffX));
            tbY = Math.max(28, Math.min(this.height - tbH - 4, (int) mouseY - editorDragOffY));
            return true;
        }
        if (dragging != null && button == 0) {
            float sc = VoidClientMod.CONFIG.getHudScale(dragging.id);
            int sw = Math.max(12, Math.round(dragging.w * sc));
            int sh = Math.max(12, Math.round(dragging.h * sc));
            dragging.x = Math.max(2, Math.min(this.width - sw - 2, (int) mouseX - dragOffX));
            dragging.y = Math.max(28, Math.min(this.height - sh - 2, (int) mouseY - dragOffY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingEditor && button == 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;
            cfg.setHudPos("rs_editor", tbX, tbY, this.width, this.height, Math.max(1, tbW), tbH);
            cfg.save();
            draggingEditor = false;
            return true;
        }
        if (dragging != null && button == 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;
            cfg.setHudPos(dragging.id, dragging.x, dragging.y, this.width, this.height, dragging.w, dragging.h);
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
        int top = VoidClientConfig.applyAlpha(0x6A090612, VoidClientMod.CONFIG.guiOpacity);
        int bot = VoidClientConfig.applyAlpha(0xA805030C, VoidClientMod.CONFIG.guiOpacity);
        ctx.fillGradient(0, 0, this.width, this.height, top, bot);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cx = this.width / 2;

        // Top-center pill: clean hint bar well above widgets
        String hint = "Przeciągnij HUD  ·  kliknij element, aby edytować tło i skalę";
        int hw = this.textRenderer.getWidth(hint) + 18;
        int hx = cx - hw / 2;
        int hy = 10;
        drawPillBox(ctx, hx, hy, hw, 16, VoidClientConfig.applyAlpha(0xCC0C0916, cfg.guiOpacity), VoidClientConfig.applyAlpha(0x55FFFFFF, Math.max(0.15f, cfg.guiOpacity)));
        ctx.drawTextWithShadow(this.textRenderer, hint, hx + 9, hy + 4, 0xFFEDE9FE);

        // Render all visible draggable HUD widgets
        String playerName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Gracz";
        int fps = (this.client != null) ? this.client.getCurrentFps() : 149;
        long sec = Math.max(0L, (System.currentTimeMillis() - SESSION_STARTED_AT) / 1000L);
        String playedTxt = String.format("%d:%02d", sec / 60L, sec % 60L);

        for (DraggableHud w : widgets) {
            float sc = cfg.getHudScale(w.id);
            float op = cfg.getHudOpacity(w.opacityKey);
            boolean hov = w == dragging || w.id.equals(selectedId) || w.hit(mouseX, mouseY, sc);
            int rim = hov ? 0xFFC4B5FD : VoidClientConfig.applyAlpha(0x44FFFFFF, op);
            int bg = VoidClientConfig.applyAlpha(0xCC0B0914, op);
            int drawW = Math.max(12, Math.round(w.w * sc));
            int drawH = Math.max(12, Math.round(w.h * sc));

            switch (w.id) {
                case "rs_fps" -> {
                    drawPillBox(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Ametyst", w.x + 6, w.y + 3, 0xFFC4B5FD);
                    ctx.drawText(this.textRenderer, " / 0ms / " + fps + " FPS", w.x + 48, w.y + 3, 0xFFEFEAF8, false);
                }
                case "rs_xyz" -> {
                    String xyz = "X 15 Y -60 Z -30 N";
                    if (this.client != null && this.client.player != null) {
                        xyz = "X " + this.client.player.getBlockX() + " Y " + this.client.player.getBlockY() + " Z " + this.client.player.getBlockZ() + " N";
                    }
                    int zw = Math.max(drawW, this.textRenderer.getWidth(xyz) + 12);
                    drawPillBox(ctx, w.x, w.y, zw, drawH, bg, rim);
                    ctx.drawText(this.textRenderer, xyz, w.x + 6, w.y + 3, 0xFF6EE7B7, false);
                }
                case "rs_cooldowns" -> {
                    drawPillBox(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Cooldowns", w.x + 7, w.y + 5, 0xFFE9D5FF);
                    ctx.drawText(this.textRenderer, "Ender Pearl", w.x + 7, w.y + 17, 0xDDD6FE, false);
                    ctx.drawText(this.textRenderer, "14.2s", w.x + drawW - 30, w.y + 17, 0xFFC4B5FD, false);
                    ctx.drawText(this.textRenderer, "Wind Charge", w.x + 7, w.y + 28, 0xDDD6FE, false);
                    ctx.drawText(this.textRenderer, "0.5s", w.x + drawW - 25, w.y + 28, 0xFF6EE7B7, false);
                }
                case "rs_potions" -> {
                    drawPillBox(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Potions", w.x + 7, w.y + 5, 0xFFE9D5FF);
                    ctx.drawText(this.textRenderer, "Strength II", w.x + 7, w.y + 17, 0xF8FAFC, false);
                    ctx.drawText(this.textRenderer, "∞", w.x + drawW - 13, w.y + 17, 0xFF6EE7B7, false);
                    ctx.drawText(this.textRenderer, "Fire Res I", w.x + 7, w.y + 28, 0xF8FAFC, false);
                    ctx.drawText(this.textRenderer, "1:06", w.x + drawW - 25, w.y + 28, 0xFFE2E8F0, false);
                    ctx.drawText(this.textRenderer, "Speed II", w.x + 7, w.y + 39, 0xF8FAFC, false);
                    ctx.drawText(this.textRenderer, "3:12", w.x + drawW - 25, w.y + 39, 0xFFE2E8F0, false);
                }
                case "rs_target" -> {
                    drawPillBox(ctx, w.x, w.y, drawW, drawH, bg, hov ? 0xFF6EE7B7 : 0x77C4B5FD);
                    ctx.fill(w.x + 5, w.y + 5, w.x + 21, w.y + 21, 0xFF7C5032);
                    ctx.drawTextWithShadow(this.textRenderer, playerName.substring(0, 1).toUpperCase(), w.x + 10, w.y + 9, 0xFFFFFFFF);
                    String shortName = playerName.length() > 9 ? playerName.substring(0, 9) : playerName;
                    ctx.drawTextWithShadow(this.textRenderer, shortName, w.x + 26, w.y + 6, 0xFFFFFFFF);
                    ctx.drawText(this.textRenderer, "20", w.x + drawW - 16, w.y + 6, 0xFF6EE7B7, false);
                    ctx.fill(w.x + 26, w.y + 18, w.x + drawW - 7, w.y + 21, 0x44FFFFFF);
                    ctx.fillGradient(w.x + 26, w.y + 18, Math.max(w.x + 27, w.x + drawW - 18), w.y + 21, 0xFFA78BFA, 0xFF6EE7B7);
                }
                case "rs_scoreboard" -> {
                    drawPillBox(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "AmetystClient", w.x + 12, w.y + 5, 0xFFE9D5FF);
                    String line = playerName.length() > 10 ? playerName.substring(0, 10) : playerName;
                    ctx.drawText(this.textRenderer, "Gracz: " + line, w.x + 6, w.y + 17, 0xFFE2E8F0, false);
                    ctx.drawText(this.textRenderer, "Coins: 1,250", w.x + 6, w.y + 28, 0xFF6EE7B7, false);
                    ctx.drawText(this.textRenderer, "play.ametyst.gg", w.x + 8, w.y + 40, 0xFFC4B5FD, false);
                }
                case "rs_played" -> {
                    drawPillBox(ctx, w.x, w.y, drawW, drawH, bg, rim);
                    ctx.drawTextWithShadow(this.textRenderer, "Played " + playedTxt, w.x + 7, w.y + 4, 0xFFF1F5F9);
                }
                case "rs_hotbar" -> {
                    drawPillBox(ctx, w.x + 14, w.y, Math.max(30, drawW - 28), 12, bg, rim);
                    VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "⚔ 100%  ·  Armor 100%", w.x + drawW / 2, w.y + 2, 0.85f, 0xFF86EFAC, false);
                    int slotW = Math.max(10, drawW / 9);
                    int hbX = w.x + (drawW - slotW * 9) / 2;
                    int hbY = w.y + 15;
                    ctx.fill(hbX - 1, hbY - 1, hbX + slotW * 9 + 1, hbY + 13, VoidClientConfig.applyAlpha(0xAA000000, Math.max(0.2f, op)));
                    for (int s = 0; s < 9; s++) {
                        int sx = hbX + s * slotW;
                        ctx.fill(sx, hbY, sx + slotW - 1, hbY + 12, s == 0 ? 0x66A855F7 : 0x33FFFFFF);
                        if (s == 0) {
                            ctx.fill(sx, hbY, sx + slotW - 1, hbY + 1, 0xFFFFFFFF);
                            ctx.fill(sx, hbY + 11, sx + slotW - 1, hbY + 12, 0xFFFFFFFF);
                        }
                    }
                }
                default -> {
                    if (w.sampleText != null) {
                        drawPillBox(ctx, w.x, w.y, drawW, drawH, bg, rim);
                        ctx.drawText(this.textRenderer, w.sampleText, w.x + 6, w.y + 3, 0xFFE9D5FF, false);
                    }
                }
            }
        }

        // Centerpiece: Clean faceted Ametyst shard logo (no blurry halo/glow blob behind logo)
        drawAmetystShardLogo(ctx, cx, mainBtnY - 18);

        // Main dark rounded pill button: "ametyst" (opens Lunar mods screen directly)
        boolean hovMain = hitRect(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH);
        drawPillBox(
            ctx,
            mainBtnX - (hovMain ? 2 : 0),
            mainBtnY - (hovMain ? 1 : 0),
            mainBtnW + (hovMain ? 4 : 0),
            mainBtnH + (hovMain ? 2 : 0),
            VoidClientConfig.applyAlpha(hovMain ? 0xEB221B35 : 0xE613111C, cfg.guiOpacity),
            hovMain ? 0xFFC4B5FD : VoidClientConfig.applyAlpha(0x55FFFFFF, Math.max(0.15f, cfg.guiOpacity))
        );
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "ametyst", cx, mainBtnY + 7, 1.0f, 0xFFFFFFFF, true);

        // 4 small rounded-square dark icon buttons: Folder(Reset), List(ModMenu), Shirt(Szafa), Gear(Ametyst)
        for (int i = 0; i < 4; i++) {
            boolean hov = hitRect(mouseX, mouseY, iconBtnX[i], iconBtnY, iconBtnSize, iconBtnSize);
            int bx = iconBtnX[i];
            int by = iconBtnY;
            drawPillBox(
                ctx,
                bx,
                by,
                iconBtnSize,
                iconBtnSize,
                VoidClientConfig.applyAlpha(hov ? 0xEE261E3A : 0xE213111C, cfg.guiOpacity),
                hov ? (i == 3 ? 0xFF6EE7B7 : 0xFFC4B5FD) : VoidClientConfig.applyAlpha(0x44FFFFFF, Math.max(0.15f, cfg.guiOpacity))
            );
            int ic = hov ? 0xFFFFFFFF : 0xFFE2DAF2;
            drawQuickIcon(ctx, i, bx + iconBtnSize / 2, by + iconBtnSize / 2, ic);
            if (hov) {
                String tip = switch (i) {
                    case 0 -> "Resetuj układ i tło HUD";
                    case 1 -> "Mod Menu";
                    case 2 -> "Szafa";
                    default -> "Ametyst";
                };
                int tw = this.textRenderer.getWidth(tip) + 10;
                drawPillBox(ctx, bx + iconBtnSize / 2 - tw / 2, by + iconBtnSize + 4, tw, 13, 0xDD0B0914, 0x66C4B5FD);
                ctx.drawText(this.textRenderer, tip, bx + iconBtnSize / 2 - tw / 2 + 5, by + iconBtnSize + 6, 0xFFFFFFFF, false);
            }
        }

        // Bottom inspector bar when a widget is selected
        if (selectedId != null) {
            DraggableHud sel = findWidget(selectedId);
            if (sel != null) {
                int opPct = Math.round(cfg.getHudOpacity(sel.opacityKey) * 100f);
                int guiPct = Math.round(cfg.guiOpacity * 100f);
                float sc = cfg.getHudScale(sel.id);

                String opTxt = "Tło: " + opPct + "%";
                String scTxt = String.format("Rozmiar: %.1fx", sc);
                String hideTxt = "Ukryj";
                String guiTxt = "GUI: " + guiPct + "%";

                tbOpW = this.textRenderer.getWidth(opTxt) + 10;
                int scLabelW = this.textRenderer.getWidth(scTxt) + 6;
                tbHideW = this.textRenderer.getWidth(hideTxt) + 10;
                tbGuiW = this.textRenderer.getWidth(guiTxt) + 10;
                String barTitle = "Edycja";
                int gripW = 9;
                int nameW = gripW + this.textRenderer.getWidth(barTitle) + 8;

                int totalW = nameW + tbOpW + tbScaleBtnW + scLabelW + tbScaleBtnW + tbHideW + tbGuiW + tbCloseW + 30;
                tbW = totalW;
                int defX = Math.max(4, cx - totalW / 2);
                int defY = Math.max(28, this.height - tbH - 6);
                if (!draggingEditor) {
                    int[] pos = cfg.getHudPos("rs_editor", this.width, this.height, totalW, tbH, defX, defY);
                    tbX = Math.max(4, Math.min(this.width - totalW - 4, pos[0]));
                    tbY = Math.max(28, Math.min(this.height - tbH - 4, pos[1]));
                }
                int tx = tbX;

                int barBorder = draggingEditor ? 0xFFC084FC : 0xCCA855F7;
                drawPillBox(ctx, tx - 4, tbY - 2, totalW + 8, tbH + 4, 0xEE0E0919, barBorder);
                int cur = tx + 2;
                for (int gy = 0; gy < 3; gy++) {
                    for (int gx = 0; gx < 2; gx++) {
                        ctx.fill(cur + gx * 3, tbY + 5 + gy * 3, cur + gx * 3 + 2, tbY + 7 + gy * 3, 0xAAC4B5FD);
                    }
                }
                cur += gripW;
                ctx.drawTextWithShadow(this.textRenderer, barTitle, cur, tbY + 5, 0xFFE9D5FF);
                cur += nameW - gripW;

                tbOpX = cur;
                drawPillBox(ctx, tbOpX, tbY + 1, tbOpW, tbH - 2, hitRect(mouseX, mouseY, tbOpX, tbY, tbOpW, tbH) ? 0xDD2E2148 : 0xCC1A132B, 0x88C4B5FD);
                ctx.drawText(this.textRenderer, opTxt, tbOpX + 5, tbY + 5, 0xFFE9D5FF, false);
                cur += tbOpW + 4;

                tbScaleMinusX = cur;
                drawPillBox(ctx, tbScaleMinusX, tbY + 1, tbScaleBtnW, tbH - 2, hitRect(mouseX, mouseY, tbScaleMinusX, tbY, tbScaleBtnW, tbH) ? 0xDD2E2148 : 0xCC1A132B, 0x88C4B5FD);
                ctx.drawText(this.textRenderer, "-", tbScaleMinusX + 5, tbY + 5, 0xFFFFFFFF, false);
                cur += tbScaleBtnW + 2;

                ctx.drawText(this.textRenderer, scTxt, cur + 2, tbY + 5, 0xFFD8B4FE, false);
                cur += scLabelW;

                tbScalePlusX = cur;
                drawPillBox(ctx, tbScalePlusX, tbY + 1, tbScaleBtnW, tbH - 2, hitRect(mouseX, mouseY, tbScalePlusX, tbY, tbScaleBtnW, tbH) ? 0xDD2E2148 : 0xCC1A132B, 0x88C4B5FD);
                ctx.drawText(this.textRenderer, "+", tbScalePlusX + 5, tbY + 5, 0xFFFFFFFF, false);
                cur += tbScaleBtnW + 4;

                tbHideX = cur;
                drawPillBox(ctx, tbHideX, tbY + 1, tbHideW, tbH - 2, hitRect(mouseX, mouseY, tbHideX, tbY, tbHideW, tbH) ? 0xDD5A2030 : 0xCC261420, 0x88FDA4AF);
                ctx.drawText(this.textRenderer, hideTxt, tbHideX + 5, tbY + 5, 0xFFFECDD3, false);
                cur += tbHideW + 4;

                tbGuiX = cur;
                drawPillBox(ctx, tbGuiX, tbY + 1, tbGuiW, tbH - 2, hitRect(mouseX, mouseY, tbGuiX, tbY, tbGuiW, tbH) ? 0xDD2E2148 : 0xCC1A132B, 0x886EE7B7);
                ctx.drawText(this.textRenderer, guiTxt, tbGuiX + 5, tbY + 5, 0xFF6EE7B7, false);
                cur += tbGuiW + 4;

                tbCloseX = cur;
                drawPillBox(ctx, tbCloseX, tbY + 1, tbCloseW, tbH - 2, hitRect(mouseX, mouseY, tbCloseX, tbY, tbCloseW, tbH) ? 0xDD352950 : 0xCC1A132B, 0x66FFFFFF);
                ctx.drawText(this.textRenderer, "×", tbCloseX + 5, tbY + 5, 0xFFFFFFFF, false);
            }
        } else {
            String gTxt = "GUI: " + Math.round(cfg.guiOpacity * 100f) + "%";
            tbGlobalGuiW = this.textRenderer.getWidth(gTxt) + 14;
            tbGlobalGuiX = this.width - tbGlobalGuiW - 8;
            tbGlobalGuiY = this.height - tbH - 6;
            boolean gHov = hitRect(mouseX, mouseY, tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW, tbH);
            drawPillBox(ctx, tbGlobalGuiX, tbGlobalGuiY, tbGlobalGuiW, tbH, gHov ? 0xEE2B1B48 : 0xCC0E0919, 0xAAA855F7);
            ctx.drawText(this.textRenderer, gTxt, tbGlobalGuiX + 7, tbGlobalGuiY + 5, 0xFFE9D5FF, false);
        }
    }

    private void drawPillBox(DrawContext ctx, int x, int y, int w, int h, int bg, int rim) {
        if ((bg >>> 24) > 0) {
            ctx.fill(x + 2, y, x + w - 2, y + h, bg);
            ctx.fill(x, y + 2, x + w, y + h - 2, bg);
            ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        }
        if ((rim >>> 24) > 0) {
            ctx.fill(x + 2, y, x + w - 2, y + 1, rim);
            ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, rim);
            ctx.fill(x, y + 2, x + 1, y + h - 2, rim);
            ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, rim);
        }
    }

    private void drawAmetystShardLogo(DrawContext ctx, int cx, int cy) {
        // Clean faceted amethyst crystal silhouette (no blurry background halo)
        ctx.fill(cx - 1, cy - 12, cx + 2, cy - 9, 0xFFFFFFFF);
        ctx.fill(cx - 3, cy - 9, cx + 4, cy - 5, 0xFFF3E8FF);
        ctx.fill(cx - 6, cy - 5, cx + 7, cy + 2, 0xFFC4B5FD);
        ctx.fill(cx - 4, cy - 5, cx + 2, cy + 1, 0xFFF5F3FF);
        ctx.fill(cx - 5, cy + 2, cx + 6, cy + 7, 0xFFA78BFA);
        ctx.fill(cx - 3, cy + 7, cx + 4, cy + 11, 0xFF7C3AED);
        ctx.fill(cx - 1, cy + 11, cx + 2, cy + 13, 0xFF5B21B6);
    }

    private void drawQuickIcon(DrawContext ctx, int idx, int cx, int cy, int col) {
        switch (idx) {
            case 0 -> { // Folder (reset)
                ctx.fill(cx - 5, cy - 4, cx - 1, cy - 2, col);
                ctx.fill(cx - 5, cy - 2, cx + 5, cy + 4, col);
                ctx.fill(cx - 4, cy - 1, cx + 4, cy + 3, 0xFF13111C);
            }
            case 1 -> { // List (Mod Menu)
                ctx.fill(cx - 5, cy - 4, cx + 5, cy - 2, col);
                ctx.fill(cx - 5, cy - 1, cx + 5, cy + 1, col);
                ctx.fill(cx - 5, cy + 2, cx + 3, cy + 4, col);
            }
            case 2 -> { // Shirt / Hanger (Szafa)
                ctx.fill(cx - 1, cy - 5, cx + 1, cy - 3, col);
                ctx.fill(cx - 4, cy - 3, cx + 4, cy - 1, col);
                ctx.fill(cx - 5, cy - 1, cx - 3, cy + 2, col);
                ctx.fill(cx + 3, cy - 1, cx + 5, cy + 2, col);
                ctx.fill(cx - 3, cy - 1, cx + 3, cy + 5, col);
            }
            default -> { // Gear (Ametyst hub)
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
