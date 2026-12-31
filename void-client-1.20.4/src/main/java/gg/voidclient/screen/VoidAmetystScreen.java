package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.Locale;

/**
 * Aurora-inspired Ametyst Hub matching the launcher preview 1:1:
 * - Home: 5 large glass category tiles (PvP, HUD, Wizualne, Gracz, Różne) + 4 utility tiles (Szafa, Mody, Konta, Edytor)
 * - PvP: Animacja zabójstwa + Jump Circles (live animated ring preview!)
 * - Wizualne: Target Glow (all 10 effects with live animated orbit preview!) + Niebo zorzy + Genie
 * - HUD: Full Lunar-style modules toggle grid (page 5)
 * - Szafa: 3D Kosmetyki picker (peleryny, skrzydła, aury, nakrycia głowy)
 */
public final class VoidAmetystScreen extends Screen {
    private static final String[] KILL_ANIMS = {
        "none", "amethyst_burst", "lightning", "particles", "shockwave", "dissolve"
    };
    private static final String[] KILL_LABELS = {
        "Brak", "Rozbłysk ametystu", "Piorun", "Zorza pyłu", "Fala uderzeniowa", "Rozpuszczenie"
    };
    private static final String[] JUMP_STYLES = {
        "amethyst_ring", "aurora", "neon_violet", "crystal_white", "emerald"
    };
    private static final String[] JUMP_LABELS = {
        "Ametystowy", "Zorza", "Neon fiolet", "Kryształ", "Szmaragd"
    };
    private static final int[] JUMP_COLORS = {
        0xFFC4B5FD, 0xFF6EE7B7, 0xFFD946EF, 0xFFE2E8F0, 0xFF34D399
    };
    private static final String[] TARGET_GLOWS = {
        "none", "birds", "cards", "wind", "dust", "flames", "amethyst_shards", "aurora_ring", "stars", "butterflies"
    };
    private static final String[] TARGET_GLOW_LABELS = {
        "Brak", "Ptaki", "Karty", "Wiatr", "Piasek / Pył", "Płomienie", "Kryształy", "Zorza", "Gwiazdy", "Motyle"
    };
    private static final int[] TARGET_GLOW_COLORS = {
        0xFF6B627D, 0xFFF8FAFC, 0xFFF472B6, 0xFFBAE6FD, 0xFFD6B48C, 0xFFFB923C, 0xFFC4B5FD, 0xFF6EE7B7, 0xFFFDE047, 0xFFA78BFA
    };
    private static final String[] CAPES = {
        "none", "amethyst", "aurora", "horizon", "quasar", "obsidian", "galaxy", "emerald", "sakura"
    };
    private static final String[] WINGS = {
        "none", "void_wings", "ice_wings", "bp_energy", "bp_galaxy", "bp_emerald", "bp_sakura", "bp_dragon"
    };
    private static final String[] AURAS = { "none", "ice_ring", "stardust" };
    private static final String[] HEADS = { "none", "halo", "crown", "visor" };
    private static final String[] AURORA_STYLES = { "violet_mint", "emerald", "cosmic", "rose", "gold" };
    private static final String[] AURORA_LABELS = { "Fiolet i mięta", "Szmaragd", "Kosmos", "Róż", "Złoto" };

    private final Screen parent;
    private int page = 0; // 0=home, 1=pvp, 2=visuals, 3=wardrobe, 4=misc, 5=hud modules

    public VoidAmetystScreen(Screen parent) {
        this(parent, 0);
    }

    public VoidAmetystScreen(Screen parent, int initialPage) {
        super(Text.literal("Ametyst"));
        this.parent = parent;
        this.page = initialPage;
    }

    private String cycle(String[] list, String current) {
        for (int i = 0; i < list.length; i++) {
            if (list[i].equals(current)) return list[(i + 1) % list.length];
        }
        return list[0];
    }

    private int indexOf(String[] list, String val) {
        for (int i = 0; i < list.length; i++) if (list[i].equals(val)) return i;
        return 0;
    }

    private String labelOf(String[] ids, String[] labels, String id) {
        return labels[indexOf(ids, id)];
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        VoidClientConfig cfg = VoidClientMod.CONFIG;

        addDrawableChild(new Void3DButton(
            12, 10, 74, 18,
            Text.literal(page == 0 ? "Wróć" : "Ametyst"),
            Style.GLASS, 0.0f,
            () -> {
                if (page != 0) {
                    page = 0;
                    this.init();
                } else if (this.client != null) {
                    this.client.setScreen(parent);
                }
            }
        ));

        int cx = this.width / 2;
        if (page == 0) {
            int tileW = Math.min(72, Math.max(54, (this.width - 60) / 5 - 8));
            int tileH = 54;
            int gap = 8;
            int totalW = tileW * 5 + gap * 4;
            int startX = cx - totalW / 2;
            int row1Y = Math.max(66, this.height / 2 - 42);

            addDrawableChild(new Void3DButton(startX, row1Y, tileW, tileH, Text.literal("PvP"), Style.GLASS, 0.1f, VoidWidgets.ICON_CROSSHAIR, () -> { page = 1; this.init(); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap), row1Y, tileW, tileH, Text.literal("HUD"), Style.GLASS, 0.3f, VoidWidgets.ICON_GRID, () -> { page = 5; this.init(); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap) * 2, row1Y, tileW, tileH, Text.literal("Wizualne"), Style.GLASS, 0.5f, VoidWidgets.ICON_POTIONS, () -> { page = 2; this.init(); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap) * 3, row1Y, tileW, tileH, Text.literal("Gracz"), Style.GLASS, 0.7f, VoidWidgets.ICON_USER, () -> { page = 3; this.init(); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap) * 4, row1Y, tileW, tileH, Text.literal("Różne"), Style.GLASS, 0.9f, VoidWidgets.ICON_GEAR, () -> { page = 4; this.init(); }));

            int uW = Math.min(62, Math.max(48, tileW - 10));
            int uH = 28;
            int uGap = 6;
            int uTotal = uW * 4 + uGap * 3;
            int uX = cx - uTotal / 2;
            int row2Y = row1Y + tileH + 14;

            addDrawableChild(new Void3DButton(uX, row2Y, uW, uH, Text.literal("Szafa"), Style.PRIMARY, 0.2f, () -> { page = 3; this.init(); }));
            addDrawableChild(new Void3DButton(uX + (uW + uGap), row2Y, uW, uH, Text.literal("Mody"), Style.GLASS, 0.4f, () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }));
            addDrawableChild(new Void3DButton(uX + (uW + uGap) * 2, row2Y, uW, uH, Text.literal("Konta"), Style.GLASS, 0.6f, () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); }));
            addDrawableChild(new Void3DButton(uX + (uW + uGap) * 3, row2Y, uW, uH, Text.literal("Edytor"), Style.GLASS, 0.8f, () -> { if (this.client != null) this.client.setScreen(new VoidHudEditorScreen(this)); }));
            return;
        }

        int bw = Math.min(240, this.width - 40);
        int bx = cx - bw / 2;
        int by = page == 1 || page == 2 ? Math.max(114, this.height / 2 - 20) : Math.max(54, this.height / 2 - 64);
        int bh = 20;
        int gap = 5;

        if (page == 1) { // PvP: Jump Circles + Kill Animation
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("Kółka po skoku: " + (cfg.jumpCirclesEnabled ? "ON" : "OFF")), cfg.jumpCirclesEnabled ? Style.PRIMARY : Style.GLASS, 0.0f, () -> {
                cfg.jumpCirclesEnabled = !cfg.jumpCirclesEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap), bw, bh, Text.literal("Styl kółek: " + labelOf(JUMP_STYLES, JUMP_LABELS, cfg.jumpCircleStyle)), Style.GLASS, 0.2f, () -> {
                cfg.jumpCircleStyle = cycle(JUMP_STYLES, cfg.jumpCircleStyle); cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal(String.format(Locale.ROOT, "Rozmiar: %.1fx  ·  Czas: %.1fs", cfg.jumpCircleSize, cfg.jumpCircleDuration)), Style.GLASS, 0.4f, () -> {
                float s = cfg.jumpCircleSize + 0.3f;
                cfg.jumpCircleSize = s > 2.0f ? 0.7f : s;
                cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 3, bw, bh, Text.literal("Animacja zabójstwa: " + labelOf(KILL_ANIMS, KILL_LABELS, cfg.killAnimation)), Style.GLASS, 0.6f, () -> {
                cfg.killAnimation = cycle(KILL_ANIMS, cfg.killAnimation); cfg.save(); this.init();
            }));
        } else if (page == 2) { // Wizualne: Target Glow + Aurora + Genie
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("Target Glow: " + labelOf(TARGET_GLOWS, TARGET_GLOW_LABELS, cfg.targetGlowEffect)), Style.PRIMARY, 0.0f, () -> {
                cfg.targetGlowEffect = cycle(TARGET_GLOWS, cfg.targetGlowEffect); cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap), bw, bh, Text.literal("Niebo zorzy: " + (cfg.auroraSky ? "ON" : "OFF")), cfg.auroraSky ? Style.PRIMARY : Style.GLASS, 0.2f, () -> {
                cfg.auroraSky = !cfg.auroraSky; cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal("Animacje GUI (Genie): " + (cfg.genieAnimations ? "ON" : "OFF")), cfg.genieAnimations ? Style.PRIMARY : Style.GLASS, 0.4f, () -> {
                cfg.genieAnimations = !cfg.genieAnimations; cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 3, bw, bh, Text.literal("Motyw akcentu: #" + (cfg.accentTheme + 1)), Style.GLASS, 0.6f, () -> {
                cfg.accentTheme = (cfg.accentTheme + 1) % 5; cfg.save(); this.init();
            }));
        } else if (page == 3) { // Szafa
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("Kosmetyki 3D: " + (cfg.cosmeticsEnabled ? "ON" : "OFF")), cfg.cosmeticsEnabled ? Style.PRIMARY : Style.GLASS, 0.0f, () -> {
                cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap), bw, bh, Text.literal("Peleryna: " + cfg.capeId), Style.GLASS, 0.2f, () -> {
                cfg.capeId = cycle(CAPES, cfg.capeId); cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal("Skrzydła: " + cfg.wings), Style.GLASS, 0.4f, () -> {
                cfg.wings = cycle(WINGS, cfg.wings); cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 3, bw, bh, Text.literal("Aura: " + cfg.aura), Style.GLASS, 0.6f, () -> {
                cfg.aura = cycle(AURAS, cfg.aura); cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 4, bw, bh, Text.literal("Nakrycie głowy: " + cfg.headAccessory), Style.GLASS, 0.8f, () -> {
                cfg.headAccessory = cycle(HEADS, cfg.headAccessory); cfg.save(); this.init();
            }));
        } else if (page == 4) { // Różne
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("FPS Boost: " + (cfg.fpsBoostEnabled ? "ON" : "OFF")), cfg.fpsBoostEnabled ? Style.PRIMARY : Style.GLASS, 0.0f, () -> {
                cfg.fpsBoostEnabled = !cfg.fpsBoostEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap), bw, bh, Text.literal("Menu ESC: " + (cfg.replaceEscMenu ? "Ametyst" : "Klasyczne")), Style.GLASS, 0.2f, () -> {
                cfg.replaceEscMenu = !cfg.replaceEscMenu; cfg.save(); this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal("Edytuj układ HUD"), Style.PRIMARY, 0.4f, () -> {
                if (this.client != null) this.client.setScreen(new VoidHudEditorScreen(this));
            }));
        } else if (page == 5) { // Full Lunar-style modules grid
            int cols = this.width >= 440 ? 4 : 3;
            int gW = Math.min(100, (this.width - 40 - (cols - 1) * 5) / cols);
            int gH = 18;
            int gx0 = cx - (cols * gW + (cols - 1) * 5) / 2;
            int gy0 = 42;
            String[] labels = {
                "FPS", "XYZ", "Keys", "Ping", "Clock", "Armor", "CPS", "Sprint",
                "Zoom", "Potions", "Biome", "Crosshair", "Cooldowns", "Target HUD", "Playtime", "Scoreboard",
                "Armor %", "Saturation", "Nether XYZ", "Min FPS", "Compass", "BPS", "Combo", "Reach",
                "Item Info", "RAM", "Day", "Entities", "Server IP", "Time", "Hit Color", "Hurt Cam",
                "TNT Timer", "Pack", "Stopwatch", "Ping Graph", "Fullbright", "Low Fire", "Clean Chat", "Jump Circles"
            };
            for (int i = 0; i < labels.length; i++) {
                final int idx = i;
                int c = i % cols;
                int r = i / cols;
                int px = gx0 + c * (gW + 5);
                int py = gy0 + r * (gH + 4);
                if (py + gH > this.height - 10) break;
                boolean on = getModuleFlag(cfg, idx);
                addDrawableChild(new Void3DButton(px, py, gW, gH, Text.literal(labels[i]), on ? Style.PRIMARY : Style.GLASS, i * 0.02f, () -> {
                    toggleModuleFlag(cfg, idx);
                    cfg.save();
                    this.init();
                }));
            }
        }
    }

    private boolean getModuleFlag(VoidClientConfig c, int i) {
        return switch (i) {
            case 0 -> c.showFps;
            case 1 -> c.showCoords;
            case 2 -> c.showKeystrokes;
            case 3 -> c.showPing;
            case 4 -> c.showClock;
            case 5 -> c.showArmor;
            case 6 -> c.showCps;
            case 7 -> c.showSprint;
            case 8 -> c.showZoom;
            case 9 -> c.showPotions;
            case 10 -> c.showBiome;
            case 11 -> c.showCrosshair;
            case 12 -> c.showCooldowns;
            case 13 -> c.showTargetHud;
            case 14 -> c.showPlaytime;
            case 15 -> c.showScoreboard;
            case 16 -> c.showArmorPercent;
            case 17 -> c.showSaturation;
            case 18 -> c.showNetherCoords;
            case 19 -> c.showMinFps;
            case 20 -> c.showDirection;
            case 21 -> c.showBps;
            case 22 -> c.showCombo;
            case 23 -> c.showReach;
            case 24 -> c.showHeldItem;
            case 25 -> c.showMemory;
            case 26 -> c.showDayCounter;
            case 27 -> c.showEntities;
            case 28 -> c.showServerIp;
            case 29 -> c.showTimeChanger;
            case 30 -> c.showHitColor;
            case 31 -> c.showHurtCam;
            case 32 -> c.showTntTimer;
            case 33 -> c.showPackDisplay;
            case 34 -> c.showStopwatch;
            case 35 -> c.showPingGraph;
            case 36 -> c.showFullbright;
            case 37 -> c.showLowFire;
            case 38 -> c.chatClean;
            default -> c.jumpCirclesEnabled;
        };
    }

    private void toggleModuleFlag(VoidClientConfig c, int i) {
        switch (i) {
            case 0 -> c.showFps = !c.showFps;
            case 1 -> c.showCoords = !c.showCoords;
            case 2 -> c.showKeystrokes = !c.showKeystrokes;
            case 3 -> c.showPing = !c.showPing;
            case 4 -> c.showClock = !c.showClock;
            case 5 -> c.showArmor = !c.showArmor;
            case 6 -> c.showCps = !c.showCps;
            case 7 -> c.showSprint = !c.showSprint;
            case 8 -> c.showZoom = !c.showZoom;
            case 9 -> c.showPotions = !c.showPotions;
            case 10 -> c.showBiome = !c.showBiome;
            case 11 -> c.showCrosshair = !c.showCrosshair;
            case 12 -> c.showCooldowns = !c.showCooldowns;
            case 13 -> c.showTargetHud = !c.showTargetHud;
            case 14 -> c.showPlaytime = !c.showPlaytime;
            case 15 -> c.showScoreboard = !c.showScoreboard;
            case 16 -> c.showArmorPercent = !c.showArmorPercent;
            case 17 -> c.showSaturation = !c.showSaturation;
            case 18 -> c.showNetherCoords = !c.showNetherCoords;
            case 19 -> c.showMinFps = !c.showMinFps;
            case 20 -> c.showDirection = !c.showDirection;
            case 21 -> c.showBps = !c.showBps;
            case 22 -> c.showCombo = !c.showCombo;
            case 23 -> c.showReach = !c.showReach;
            case 24 -> c.showHeldItem = !c.showHeldItem;
            case 25 -> c.showMemory = !c.showMemory;
            case 26 -> c.showDayCounter = !c.showDayCounter;
            case 27 -> c.showEntities = !c.showEntities;
            case 28 -> c.showServerIp = !c.showServerIp;
            case 29 -> c.showTimeChanger = !c.showTimeChanger;
            case 30 -> c.showHitColor = !c.showHitColor;
            case 31 -> c.showHurtCam = !c.showHurtCam;
            case 32 -> c.showTntTimer = !c.showTntTimer;
            case 33 -> c.showPackDisplay = !c.showPackDisplay;
            case 34 -> c.showStopwatch = !c.showStopwatch;
            case 35 -> c.showPingGraph = !c.showPingGraph;
            case 36 -> c.showFullbright = !c.showFullbright;
            case 37 -> c.showLowFire = !c.showLowFire;
            case 38 -> c.chatClean = !c.chatClean;
            default -> c.jumpCirclesEnabled = !c.jumpCirclesEnabled;
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);
        int cx = this.width / 2;

        String title = switch (page) {
            case 1 -> "PvP · Kółka po skoku & Kill";
            case 2 -> "Wizualne · Target Glow & Zorza";
            case 3 -> "Szafa · Kosmetyki 3D";
            case 4 -> "Różne · Optymalizacja";
            case 5 -> "Moduły HUD · Styl Lunar (40)";
            default -> "Ametyst";
        };
        int ty = page == 0 ? Math.max(22, this.height / 2 - 74) : 14;
        float sc = page == 0 ? 1.9f : 1.05f;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, title, cx, ty, sc, 0xFFF7F5FA, true);

        if (page == 0) {
            String sub = VoidClientMod.CONFIG.auroraSky ? "aurora · client" : "client";
            VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, sub, cx, ty + 20, 0.85f, 0xBB6EE7B7, false);
        } else if (page == 1) {
            // Live Jump Circle expanding rings preview
            int pw = Math.min(240, this.width - 40);
            int px = cx - pw / 2;
            int py = 34;
            int ph = 66;
            ctx.fillGradient(px, py, px + pw, py + ph, 0xAA100C1C, 0xCC1E3A1E);
            if (VoidClientMod.CONFIG.jumpCirclesEnabled) {
                int col = JUMP_COLORS[indexOf(JUMP_STYLES, VoidClientMod.CONFIG.jumpCircleStyle)];
                double t = (System.currentTimeMillis() % 1800L) / 1800.0;
                for (int r = 0; r < 3; r++) {
                    double p = (t + r * 0.33) % 1.0;
                    int rx = (int) (10 + p * 46 * VoidClientMod.CONFIG.jumpCircleSize);
                    int ry = Math.max(4, rx / 3);
                    int ox = px + pw / 2 + (r - 1) * 44;
                    int oy = py + ph / 2 + 6;
                    int segs = 24;
                    int a = (int) ((1.0 - p) * 230) << 24;
                    int c = a | (col & 0x00FFFFFF);
                    for (int s = 0; s < segs; s++) {
                        double ang = (s / (double) segs) * Math.PI * 2.0;
                        int dx = ox + (int) Math.round(Math.cos(ang) * rx);
                        int dy = oy + (int) Math.round(Math.sin(ang) * ry);
                        ctx.fill(dx - 1, dy - 1, dx + 2, dy + 1, c);
                    }
                }
            }
            ctx.drawTextWithShadow(this.textRenderer, labelOf(JUMP_STYLES, JUMP_LABELS, VoidClientMod.CONFIG.jumpCircleStyle), px + 8, py + ph - 12, 0xFFE9D5FF);
        } else if (page == 2) {
            // Live Target Glow orbiting preview
            int pw = Math.min(240, this.width - 40);
            int px = cx - pw / 2;
            int py = 34;
            int ph = 66;
            ctx.fillGradient(px, py, px + pw, py + ph, 0xAA241820, 0xDD0D0A14);
            // Mini target character
            ctx.fill(cx - 8, py + 14, cx + 8, py + 30, 0xFF7C5032);
            ctx.fill(cx - 8, py + 14, cx + 8, py + 19, 0xFF1C1614);
            ctx.fill(cx - 8, py + 30, cx + 8, py + 48, 0xFF3F6212);
            // Orbiting particles matching selected Target Glow
            int gIdx = indexOf(TARGET_GLOWS, VoidClientMod.CONFIG.targetGlowEffect);
            if (gIdx > 0) {
                int gCol = TARGET_GLOW_COLORS[gIdx];
                double tt = System.currentTimeMillis() * 0.004;
                int cnt = gIdx == 4 || gIdx == 3 ? 8 : 4;
                for (int i = 0; i < cnt; i++) {
                    double ang = tt + (i * Math.PI * 2.0 / cnt);
                    int ox = cx + (int) Math.round(Math.cos(ang) * 34);
                    int oy = py + 30 + (int) Math.round(Math.sin(ang * 1.4) * 14);
                    ctx.fill(ox - 2, oy - 2, ox + 2, oy + 2, gCol);
                }
            }
            String label = "TARGET GLOW · " + TARGET_GLOW_LABELS[gIdx];
            VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, label, cx, py + ph - 11, 0.85f, 0xFF6EE7B7, true);
        }

        for (Element child : this.children()) {
            if (child instanceof Drawable drawable) {
                drawable.render(ctx, mouseX, mouseY, delta);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
