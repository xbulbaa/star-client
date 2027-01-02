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
import java.util.Locale;

/**
 * Ametyst Studio 2.0 HUD Canvas Editor — Complete Minimalist Redesign:
 *  - Clean floating top Studio bar (Ametyst Studio · hint · Reset · Moduły · Zamknij)
 *  - Subtle Figma dot-grid & corner selection brackets on selected HUD widget
 *  - Crisp obsidian preview widgets with live drag, opacity & scale inspector
 */
public final class VoidHudModulesScreen extends Screen {
    private static final long SESSION_STARTED_AT = System.currentTimeMillis();

    private final @Nullable Screen parent;
    private final List<DraggableHud> widgets = new ArrayList<>();
    private @Nullable DraggableHud dragging = null;
    private @Nullable String selectedId = "fps";
    private int dragOffX = 0, dragOffY = 0;

    private int topResetX, topModsX, topCloseX, topBtnY = 6, topBtnH = 16;
    private int mainBtnX, mainBtnY, mainBtnW = 96, mainBtnH = 22;
    private int tbX, tbY, tbW, tbH = 44;
    private boolean draggingEditor = false, draggingOpSlider = false, draggingScaleSlider = false;
    private int editorDragOffX = 0, editorDragOffY = 0;
    private int opSlX, opSlW = 66, opSlY, scSlX, scSlW = 58, scSlY;
    private int tbAllX, tbAllY, tbAllW, tbHideX, tbHideY, tbHideW, tbResetX, tbResetY, tbCloseX, tbCloseY, tbBtnH = 15;

    private static final class DraggableHud {
        final String id, label;
        final int w, h;
        final @Nullable String sampleText;
        int x, y;
        DraggableHud(String id, String label, int w, int h, int x, int y, @Nullable String sampleText) {
            this.id = id; this.label = label; this.w = w; this.h = h; this.x = x; this.y = y; this.sampleText = sampleText;
        }
        boolean hit(double mx, double my, float sc) {
            return mx >= x && mx <= x + Math.max(12, Math.round(w * sc)) && my >= y && my <= y + Math.max(12, Math.round(h * sc));
        }
    }

    public VoidHudModulesScreen(@Nullable Screen parent) {
        super(Text.literal("Ametyst Studio"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        rebuildWidgets();
        mainBtnX = this.width / 2 - mainBtnW / 2;
        mainBtnY = this.height / 2 + 6;
        topCloseX = this.width - 52;
        topModsX = topCloseX - 50;
        topResetX = topModsX - 44;
        if (selectedId == null && !widgets.isEmpty()) selectedId = widgets.get(0).id;
    }

    private void rebuildWidgets() {
        widgets.clear();
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int sw = this.width, sh = this.height;
        if (cfg.showFps) addWidget(cfg, "fps", "FPS", 128, 15, 10, 28, sw, sh, null);
        if (cfg.showCoords) addWidget(cfg, "coords", "XYZ", 104, 15, 10, 47, sw, sh, null);
        if (cfg.showCooldowns) addWidget(cfg, "cooldowns", "Cooldowns", 118, 48, Math.max(10, sw - 128), 28, sw, sh, null);
        if (cfg.showPotions) addWidget(cfg, "potions", "Potions", 112, 58, 10, Math.max(72, (int) (sh * 0.30f)), sw, sh, null);
        if (cfg.showTargetHud) addWidget(cfg, "target", "Target HUD", 122, 30, Math.max(10, (sw - 122) / 2), Math.max(36, sh / 2 - 66), sw, sh, null);
        if (cfg.showScoreboard) addWidget(cfg, "scoreboard", "Scoreboard", 108, 56, Math.max(10, sw - 118), Math.max(72, (sh - 56) / 2), sw, sh, null);
        if (cfg.showPlaytime) addWidget(cfg, "played", "Playtime", 74, 15, 10, Math.max(28, sh - 32), sw, sh, null);
        if (cfg.showArmorPercent || cfg.showArmor) addWidget(cfg, "armor", "Armor %", 78, 14, Math.max(10, (sw - 78) / 2), Math.max(48, sh - 76), sw, sh, null);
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
        if (cfg.showServerIp) addChip(cfg, "serverip", "Server", "play.ametyst.gg", idx, sw, sh);
        if (selectedId != null && findWidget(selectedId) == null) selectedId = null;
    }

    private int addChip(VoidClientConfig cfg, String key, String label, String sample, int idx, int sw, int sh) {
        int w = Math.max(58, this.textRenderer.getWidth(sample) + 14);
        int dx = Math.min(Math.max(10, sw - w - 10), 12 + (idx % 3) * 92);
        int dy = Math.max(66, sh - 80 - ((idx / 3) % 3) * 18);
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
            case "fps" -> cfg.showFps = false; case "coords" -> cfg.showCoords = false; case "cooldowns" -> cfg.showCooldowns = false;
            case "potions" -> cfg.showPotions = false; case "target" -> cfg.showTargetHud = false; case "scoreboard" -> cfg.showScoreboard = false;
            case "played" -> cfg.showPlaytime = false; case "armor" -> { cfg.showArmorPercent = false; cfg.showArmor = false; }
            case "keystrokes" -> cfg.showKeystrokes = false; case "ping" -> cfg.showPing = false; case "clock" -> cfg.showClock = false;
            case "cps" -> cfg.showCps = false; case "sprint" -> cfg.showSprint = false; case "biome" -> cfg.showBiome = false;
            case "direction" -> cfg.showDirection = false; case "bps" -> cfg.showBps = false; case "combo" -> cfg.showCombo = false;
            case "reach" -> cfg.showReach = false; case "memory" -> cfg.showMemory = false; case "day" -> cfg.showDayCounter = false;
            case "entities" -> cfg.showEntities = false; case "serverip" -> cfg.showServerIp = false; default -> {}
        }
        cfg.save(); selectedId = null; rebuildWidgets();
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        VoidClientConfig cfg = VoidClientMod.CONFIG;

        if (hit(mouseX, mouseY, topCloseX, topBtnY, 44, topBtnH)) { this.close(); return true; }
        if (hit(mouseX, mouseY, topModsX, topBtnY, 46, topBtnH)) { if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this, 5)); return true; }
        if (hit(mouseX, mouseY, topResetX, topBtnY, 40, topBtnH)) { cfg.resetHudLayout(); draggingEditor = false; selectedId = null; rebuildWidgets(); return true; }

        if (selectedId != null) {
            DraggableHud sel = findWidget(selectedId);
            if (sel != null) {
                if (hit(mouseX, mouseY, opSlX - 4, opSlY - 5, opSlW + 8, 15)) { draggingOpSlider = true; cfg.setHudOpacity(sel.id, (float) Math.max(0.0, Math.min(1.0, (mouseX - opSlX) / Math.max(1.0, opSlW)))); return true; }
                if (hit(mouseX, mouseY, scSlX - 4, scSlY - 5, scSlW + 8, 15)) { draggingScaleSlider = true; cfg.setHudScale(sel.id, 0.5f + (float) Math.max(0.0, Math.min(1.0, (mouseX - scSlX) / Math.max(1.0, scSlW))) * 1.5f); return true; }
                if (hit(mouseX, mouseY, tbAllX, tbAllY, tbAllW, tbBtnH)) { cfg.setAllHudOpacity(cfg.getHudOpacity(sel.id)); cfg.save(); return true; }
                if (hit(mouseX, mouseY, tbHideX, tbHideY, tbHideW, tbBtnH)) { hideWidget(cfg, sel.id); return true; }
                if (hit(mouseX, mouseY, tbResetX, tbResetY, 16, tbBtnH)) { cfg.setHudOpacity(sel.id, 1.0f); cfg.setHudScale(sel.id, 1.0f); cfg.save(); return true; }
                if (hit(mouseX, mouseY, tbCloseX, tbCloseY, 16, tbBtnH)) { selectedId = null; return true; }
                if (tbW > 0 && hit(mouseX, mouseY, tbX, tbY, tbW, tbH)) { draggingEditor = true; editorDragOffX = (int) mouseX - tbX; editorDragOffY = (int) mouseY - tbY; return true; }
            }
        }
        if (hit(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH)) {
            if (this.client != null) this.client.setScreen(new VoidAmetystScreen(this, 5));
            return true;
        }
        for (int i = widgets.size() - 1; i >= 0; i--) {
            DraggableHud w = widgets.get(i);
            if (w.hit(mouseX, mouseY, cfg.getHudScale(w.id))) {
                selectedId = w.id; dragging = w; dragOffX = (int) mouseX - w.x; dragOffY = (int) mouseY - w.y; return true;
            }
        }
        selectedId = null;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && selectedId != null) {
            if (draggingOpSlider) { VoidClientMod.CONFIG.setHudOpacity(selectedId, (float) Math.max(0.0, Math.min(1.0, (mouseX - opSlX) / Math.max(1.0, opSlW)))); return true; }
            if (draggingScaleSlider) { VoidClientMod.CONFIG.setHudScale(selectedId, 0.5f + (float) Math.max(0.0, Math.min(1.0, (mouseX - scSlX) / Math.max(1.0, scSlW))) * 1.5f); return true; }
        }
        if (draggingEditor && button == 0) {
            tbX = Math.max(4, Math.min(this.width - tbW - 4, (int) mouseX - editorDragOffX));
            tbY = Math.max(26, Math.min(this.height - tbH - 4, (int) mouseY - editorDragOffY));
            return true;
        }
        if (dragging != null && button == 0) {
            float sc = VoidClientMod.CONFIG.getHudScale(dragging.id);
            int sw = Math.max(12, Math.round(dragging.w * sc)), sh = Math.max(12, Math.round(dragging.h * sc));
            dragging.x = Math.max(2, Math.min(this.width - sw - 2, (int) mouseX - dragOffX));
            dragging.y = Math.max(24, Math.min(this.height - sh - 2, (int) mouseY - dragOffY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && (draggingOpSlider || draggingScaleSlider)) { draggingOpSlider = false; draggingScaleSlider = false; VoidClientMod.CONFIG.save(); return true; }
        if (draggingEditor && button == 0) { VoidClientMod.CONFIG.setHudPos("rs_editor", tbX, tbY, this.width, this.height, Math.max(1, tbW), tbH); VoidClientMod.CONFIG.save(); draggingEditor = false; return true; }
        if (dragging != null && button == 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;
            float sc = cfg.getHudScale(dragging.id);
            cfg.setHudPos(dragging.id, dragging.x, dragging.y, this.width, this.height, Math.round(dragging.w * sc), Math.round(dragging.h * sc));
            cfg.save(); dragging = null; return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || VoidClientMod.matchesMenuKey(keyCode)) { this.close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x5E06070C, 0xA205050A);
    }

    private int getLivePing() {
        if (this.client != null && this.client.player != null && this.client.getNetworkHandler() != null) {
            var e = this.client.getNetworkHandler().getPlayerListEntry(this.client.player.getUuid());
            if (e != null) return Math.max(0, e.getLatency());
        }
        return 0;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int cx = this.width / 2;

        // Subtle Figma-style studio alignment grid while dragging
        if (dragging != null) {
            for (int gx = 20; gx < this.width; gx += 20) {
                for (int gy = 28; gy < this.height; gy += 20) {
                    ctx.fill(gx, gy, gx + 1, gy + 1, 0x24FFFFFF);
                }
            }
            ctx.fill(cx, 24, cx + 1, this.height, 0x2867E8F9);
        }

        // Top minimalist Studio bar
        ctx.fill(0, 0, this.width, 24, 0xD80A0B12);
        VoidWidgets.drawAuroraAccentBar(ctx, 0, 23, this.width, 1);
        VoidWidgets.drawAmetystCrystal(ctx, 14, 12, 1);
        ctx.drawTextWithShadow(this.textRenderer, "Ametyst Studio", 24, 8, VoidWidgets.TEXT_MAIN);
        ctx.drawText(this.textRenderer, "· Przeciągnij element", 24 + this.textRenderer.getWidth("Ametyst Studio") + 6, 8, VoidWidgets.TEXT_DIM, false);

        VoidWidgets.drawCapsule(ctx, topResetX, topBtnY, 40, topBtnH, 0xB8141620, 0xCC0B0C13, 0x26FFFFFF, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Reset", topResetX + 20, topBtnY + 4, VoidWidgets.TEXT_MUTED);
        VoidWidgets.drawCapsule(ctx, topModsX, topBtnY, 46, topBtnH, 0xE6221B3A, 0xEE141024, 0x66C4B5FD, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Moduły", topModsX + 23, topBtnY + 4, 0xFFE9D5FF);
        VoidWidgets.drawCapsule(ctx, topCloseX, topBtnY, 44, topBtnH, 0xFFF3F1FF, 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
        ctx.drawText(this.textRenderer, "Gotowe", (topCloseX + 22) - this.textRenderer.getWidth("Gotowe") / 2, topBtnY + 4, VoidWidgets.INK_DARK, false);

        // Live draggable HUD elements
        String pName = (this.client != null && this.client.getSession() != null) ? this.client.getSession().getUsername() : "Gracz";
        int fps = (this.client != null) ? this.client.getCurrentFps() : 149;
        long sec = Math.max(0L, (System.currentTimeMillis() - SESSION_STARTED_AT) / 1000L);
        String played = String.format(Locale.ROOT, "%d:%02d", sec / 60L, sec % 60L);

        for (DraggableHud w : widgets) {
            float sc = cfg.getHudScale(w.id);
            float op = cfg.getHudOpacity(w.id);
            boolean sel = w.id.equals(selectedId) || w == dragging;
            int drawW = Math.max(12, Math.round(w.w * sc)), drawH = Math.max(12, Math.round(w.h * sc));
            int bg = VoidClientConfig.applyAlpha(0xDE0B0C14, op);
            int rim = sel ? 0xFF67E8F9 : VoidClientConfig.applyAlpha(0x2EFFFFFF, Math.max(0.2f, op));

            switch (w.id) {
                case "fps" -> {
                    String rhs = " / " + getLivePing() + " ms / " + fps + " FPS";
                    drawW = Math.max(drawW, 16 + this.textRenderer.getWidth("Ametyst" + rhs));
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 5, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Ametyst", w.x + 8, w.y + 4, 0xFFC4B5FD);
                    ctx.drawTextWithShadow(this.textRenderer, rhs, w.x + 8 + this.textRenderer.getWidth("Ametyst"), w.y + 4, VoidWidgets.TEXT_MAIN);
                }
                case "coords" -> {
                    String xyz = "X 0 Y 64 Z 0 ";
                    if (this.client != null && this.client.player != null)
                        xyz = "X " + this.client.player.getBlockX() + " Y " + this.client.player.getBlockY() + " Z " + this.client.player.getBlockZ() + " ";
                    drawW = Math.max(drawW, this.textRenderer.getWidth(xyz) + 20);
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 5, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, xyz, w.x + 8, w.y + 4, VoidWidgets.TEXT_MAIN);
                    ctx.drawTextWithShadow(this.textRenderer, "N", w.x + 8 + this.textRenderer.getWidth(xyz), w.y + 4, 0xFF6EE7B7);
                }
                case "cooldowns" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 6, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Cooldowns", w.x + 8, w.y + 5, 0xFFE9D5FF);
                    ctx.drawTextWithShadow(this.textRenderer, "Ender Pearl", w.x + 8, w.y + 19, VoidWidgets.TEXT_MUTED);
                    VoidWidgets.drawBadgePill(ctx, this.textRenderer, w.x + drawW - 35, w.y + 17, "14s", 0xFFFFFFFF, 0xFF7C3AED, 0x66FFFFFF);
                    ctx.drawTextWithShadow(this.textRenderer, "Wind Charge", w.x + 8, w.y + 33, VoidWidgets.TEXT_MUTED);
                    VoidWidgets.drawBadgePill(ctx, this.textRenderer, w.x + drawW - 35, w.y + 31, "0.5s", 0xFFFFFFFF, 0xFF0E7490, 0x66FFFFFF);
                }
                case "potions" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 6, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Potions", w.x + 8, w.y + 5, 0xFF6EE7B7);
                    ctx.drawTextWithShadow(this.textRenderer, "Strength II   ∞", w.x + 8, w.y + 19, VoidWidgets.TEXT_MAIN);
                    ctx.drawTextWithShadow(this.textRenderer, "Fire Res I  1:06", w.x + 8, w.y + 32, VoidWidgets.TEXT_MAIN);
                    ctx.drawTextWithShadow(this.textRenderer, "Speed II    3:12", w.x + 8, w.y + 45, VoidWidgets.TEXT_MAIN);
                }
                case "target" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 6, bg, bg, rim, 1.0f);
                    VoidWidgets.drawMonogramTile(ctx, this.textRenderer, w.x + 6, w.y + 5, 20, pName, pName);
                    ctx.drawTextWithShadow(this.textRenderer, pName.length() > 10 ? pName.substring(0, 10) : pName, w.x + 31, w.y + 6, VoidWidgets.TEXT_MAIN);
                    ctx.drawTextWithShadow(this.textRenderer, "20.0", w.x + drawW - 27, w.y + 6, 0xFF6EE7B7);
                    VoidWidgets.drawCleanSlider(ctx, w.x + 31, w.y + 19, Math.max(24, drawW - 38), 0.85f, false);
                }
                case "scoreboard" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 6, bg, bg, rim, 1.0f);
                    ctx.drawCenteredTextWithShadow(this.textRenderer, "AMETYST", w.x + drawW / 2, w.y + 5, 0xFFE9D5FF);
                    ctx.drawTextWithShadow(this.textRenderer, "Gracz: " + (pName.length() > 8 ? pName.substring(0, 8) : pName), w.x + 7, w.y + 19, VoidWidgets.TEXT_MAIN);
                    ctx.drawTextWithShadow(this.textRenderer, "Coins: 1,250", w.x + 7, w.y + 30, 0xFF6EE7B7);
                    ctx.drawTextWithShadow(this.textRenderer, "ametyst.gg", w.x + 7, w.y + 42, 0xFFC4B5FD);
                }
                case "played" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 5, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Played " + played, w.x + 8, w.y + 4, VoidWidgets.TEXT_MAIN);
                }
                case "armor" -> {
                    VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 5, bg, bg, rim, 1.0f);
                    ctx.drawTextWithShadow(this.textRenderer, "Armor 100%", w.x + 8, w.y + 3, 0xFF6EE7B7);
                }
                default -> {
                    if (w.sampleText != null) {
                        VoidWidgets.drawRoundedRect(ctx, w.x, w.y, drawW, drawH, 5, bg, bg, rim, 1.0f);
                        ctx.drawTextWithShadow(this.textRenderer, w.sampleText, w.x + 8, w.y + 4, VoidWidgets.TEXT_MAIN);
                    }
                }
            }
            if (sel) VoidWidgets.drawCornerBrackets(ctx, w.x, w.y, drawW, drawH, 6, 0xFF67E8F9);
        }

        // Minimalist center crystal + "Moduły HUD" pill
        int bob = Math.round((float) Math.sin(VoidWidgets.animTime() * 1.6) * 1.5f);
        VoidWidgets.drawGlowCircle(ctx, cx, mainBtnY - 22 + bob, 18, 0x24A78BFA);
        VoidWidgets.drawAmetystCrystal(ctx, cx, mainBtnY - 22 + bob, 2);
        boolean hMain = hit(mouseX, mouseY, mainBtnX, mainBtnY, mainBtnW, mainBtnH);
        if (hMain) VoidWidgets.drawSoftGlowBorder(ctx, mainBtnX, mainBtnY, mainBtnW, mainBtnH, 6, 0x3EC4B5FD, 2);
        VoidWidgets.drawRoundedRect(ctx, mainBtnX, mainBtnY, mainBtnW, mainBtnH, 6, hMain ? 0xFFFFFFFF : 0xFFF3F1FF, hMain ? 0xFFEDE9FE : 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
        ctx.drawText(this.textRenderer, "Moduły HUD", (cx) - this.textRenderer.getWidth("Moduły HUD") / 2, mainBtnY + 7, VoidWidgets.INK_DARK, false);

        // Floating bottom Inspector Dock
        if (selectedId != null) {
            DraggableHud sel = findWidget(selectedId);
            if (sel != null) {
                float op = cfg.getHudOpacity(sel.id), sc = cfg.getHudScale(sel.id);
                tbW = Math.min(this.width - 14, 344);
                int defX = Math.max(6, cx - tbW / 2), defY = Math.max(28, this.height - tbH - 8);
                if (!draggingEditor) {
                    int[] p = cfg.getHudPos("rs_editor", this.width, this.height, tbW, tbH, defX, defY);
                    tbX = Math.max(4, Math.min(this.width - tbW - 4, p[0]));
                    tbY = Math.max(26, Math.min(this.height - tbH - 4, p[1]));
                }
                VoidWidgets.drawObsidianWindow(ctx, tbX, tbY, tbW, tbH, 8, 0.96f);
                VoidWidgets.drawAuroraAccentBar(ctx, tbX + 12, tbY + 21, tbW - 24, 1);

                VoidWidgets.drawBadgePill(ctx, this.textRenderer, tbX + 8, tbY + 5, sel.label, 0xFF67E8F9, 0xCC0D1B22, 0x5567E8F9);
                tbCloseX = tbX + tbW - 22; tbCloseY = tbY + 4;
                VoidWidgets.drawRoundedRect(ctx, tbCloseX, tbCloseY, 16, tbBtnH, 4, 0xCC1B1D2B, 0xDD11121B, 0x33FFFFFF, 1.0f);
                ctx.drawText(this.textRenderer, "×", tbCloseX + 5, tbCloseY + 3, VoidWidgets.TEXT_MAIN, false);
                tbResetX = tbCloseX - 20; tbResetY = tbY + 4;
                VoidWidgets.drawRoundedRect(ctx, tbResetX, tbResetY, 16, tbBtnH, 4, 0xCC1B1D2B, 0xDD11121B, 0x44C4B5FD, 1.0f);
                ctx.drawText(this.textRenderer, "↺", tbResetX + 4, tbResetY + 3, 0xFFD8B4FE, false);
                tbHideW = this.textRenderer.getWidth("Ukryj") + 14;
                tbHideX = tbResetX - tbHideW - 4; tbHideY = tbY + 4;
                VoidWidgets.drawRoundedRect(ctx, tbHideX, tbHideY, tbHideW, tbBtnH, 4, 0xCC2A1520, 0xDD170B12, 0x55FB7185, 1.0f);
                ctx.drawText(this.textRenderer, "Ukryj", tbHideX + 7, tbHideY + 3, 0xFFFCA5A5, false);
                tbAllW = this.textRenderer.getWidth("Na wszystkie") + 14;
                tbAllX = tbHideX - tbAllW - 4; tbAllY = tbY + 4;
                VoidWidgets.drawRoundedRect(ctx, tbAllX, tbAllY, tbAllW, tbBtnH, 4, 0xFFF3F1FF, 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
                ctx.drawText(this.textRenderer, "Na wszystkie", tbAllX + 7, tbAllY + 3, VoidWidgets.INK_DARK, false);

                int r2y = tbY + 28;
                String opTxt = Math.round(op * 100f) + "%", scTxt = String.format(Locale.ROOT, "%.1f×", sc);
                ctx.drawText(this.textRenderer, "Krycie", tbX + 10, r2y, VoidWidgets.TEXT_MUTED, false);
                int scValX = tbX + tbW - 10 - this.textRenderer.getWidth(scTxt);
                scSlW = Math.max(36, Math.min(72, (tbW - 190) / 2 + 12));
                scSlX = scValX - 6 - scSlW; scSlY = r2y + 2;
                int scLblX = scSlX - 6 - this.textRenderer.getWidth("Rozmiar");
                int opPctX = scLblX - 10 - this.textRenderer.getWidth(opTxt);
                opSlX = tbX + 46; opSlY = r2y + 2; opSlW = Math.max(32, opPctX - 6 - opSlX);
                VoidWidgets.drawCleanSlider(ctx, opSlX, opSlY, opSlW, op, draggingOpSlider);
                ctx.drawText(this.textRenderer, opTxt, opPctX, r2y, VoidWidgets.TEXT_MAIN, false);
                ctx.drawText(this.textRenderer, "Rozmiar", scLblX, r2y, VoidWidgets.TEXT_MUTED, false);
                VoidWidgets.drawCleanSlider(ctx, scSlX, scSlY, scSlW, (sc - 0.5f) / 1.5f, draggingScaleSlider);
                ctx.drawText(this.textRenderer, scTxt, scValX, r2y, VoidWidgets.TEXT_MAIN, false);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
