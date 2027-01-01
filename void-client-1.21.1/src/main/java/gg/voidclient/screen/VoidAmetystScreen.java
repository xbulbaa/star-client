package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import gg.voidclient.screen.VoidWidgets.VoidCapsuleButton;
import gg.voidclient.screen.VoidWidgets.VoidHudCard;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.Locale;

/**
 * Ametyst Hub & Moduły HUD matching the attached 12-card 4x3 screenshot 1:1:
 * - page 5 (Moduły HUD): 4x3 grid of rounded frosted glass cards with vector icon + iOS purple toggle switch
 *   (FPS, XYZ, Keys, Ping, Clock, Armor, CPS, Sprint, Zoom, FX, Biome, Aim) + < Ametyst · Moduły HUD header
 * - page 6: All 40 extra modules grid
 * - page 2: Target Glow + editable Aurora sky controls (style, intensity, height, speed)
 */
public final class VoidAmetystScreen extends Screen {
    private static final String[] KILL_ANIMS = {
        "none", "amethyst_burst", "lightning", "particles", "shockwave", "dissolve"
    };
    private static final String[] KILL_LABELS = {
        "Brak", "Rozbłysk ametystu", "Piorun", "Zorza pyłu", "Fala uderzeniowa", "Rozpuszczenie"
    };
    private static final String[] JUMP_PATTERNS = {
        "amethyst", "mandala", "hex_cyber", "compass", "ripple", "spiral", "aurora", "rune", "hearts", "stars"
    };
    private static final String[] JUMP_PATTERN_LABELS = {
        "Ametystowy", "Mandala", "Cyber Hex", "Kompas", "Fala", "Spirala", "Zorza", "Runy", "Serca", "Gwiazdy"
    };
    private static final String[] JUMP_STYLES = {
        "amethyst_ring", "aurora", "neon_violet", "crystal_white", "emerald", "sakura", "solar_gold", "crimson"
    };
    private static final String[] JUMP_LABELS = {
        "Ametyst", "Zorza", "Neon fiolet", "Kryształ", "Szmaragd", "Sakura", "Złoto", "Szkarłat"
    };
    private static final int[] JUMP_COLORS = {
        0xFFC4B5FD, 0xFF34EAB8, 0xFFD946EF, 0xFFE2E8F0, 0xFF34D399, 0xFFF472B6, 0xFFFBBF24, 0xFFFB7185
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
    private static final String[] SKY_BGS = {
        "stars", "milky_way", "nebula_purple", "crystal_night", "crimson_eclipse", "pure_black"
    };
    private static final String[] SKY_BG_LABELS = {
        "Białe gwiazdy", "Droga Mleczna", "Mgławica fiolet", "Kryształowa noc", "Zaćmienie", "Czysta czerń"
    };
    private static final String[] AURORA_STYLES = {
        "blue_green", "violet_mint", "emerald", "cosmic", "rose", "gold", "ice_cyan", "crimson", "white"
    };
    private static final String[] AURORA_LABELS = {
        "Niebiesko-zielona", "Fioletowa", "Szmaragdowa", "Kosmiczna", "Różowa", "Złota", "Lodowy błękit", "Szkarłatna", "Biała"
    };
    private static final String[] BH_STYLES = { "cyan", "gold", "violet" };
    private static final String[] BH_LABELS = { "Błękitna", "Złota", "Ametyst" };

    private final Screen parent;
    private int page = 0; // 0=home, 1=pvp, 2=visuals, 3=wardrobe, 4=misc, 5=12-card Moduły HUD, 6=all 40

    private int backBtnX, backBtnY, backBtnS = 16;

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
        int cx = this.width / 2;

        if (page == 5) {
            // Exact 4x3 rounded glass card grid with vector icons + iOS purple toggle switches
            String header = "Ametyst · Moduły HUD";
            int totalHeaderW = 20 + this.textRenderer.getWidth(header);
            backBtnX = cx - totalHeaderW / 2 - 2;
            backBtnY = 12;

            int cols = 4;
            int rows = 3;
            int gap = 7;
            int cardW = Math.min(76, Math.max(54, (this.width - 56 - gap * (cols - 1)) / cols));
            int cardH = Math.min(46, Math.max(38, (this.height - 82 - gap * (rows - 1)) / rows));
            int gridW = cols * cardW + (cols - 1) * gap;
            int gridH = rows * cardH + (rows - 1) * gap;
            int gx0 = cx - gridW / 2;
            int gy0 = Math.max(36, (this.height - gridH) / 2 + 2);

            String[] cardNames = { "FPS", "XYZ", "Keys", "Ping", "Clock", "Armor", "CPS", "Sprint", "Zoom", "FX", "Biome", "Aim" };
            int[] cardIcons = {
                VoidWidgets.ICON_FPS, VoidWidgets.ICON_XYZ, VoidWidgets.ICON_KEYS, VoidWidgets.ICON_PING,
                VoidWidgets.ICON_CLOCK, VoidWidgets.ICON_ARMOR, VoidWidgets.ICON_CPS, VoidWidgets.ICON_SPRINT,
                VoidWidgets.ICON_ZOOM, VoidWidgets.ICON_POTIONS, VoidWidgets.ICON_BIOME, VoidWidgets.ICON_CROSSHAIR
            };
            for (int i = 0; i < 12; i++) {
                final int idx = i;
                int c = i % cols;
                int r = i / cols;
                addDrawableChild(new VoidHudCard(
                    gx0 + c * (cardW + gap),
                    gy0 + r * (cardH + gap),
                    cardW, cardH,
                    cardNames[i], cardIcons[i],
                    () -> getModuleFlag(cfg, idx),
                    val -> { setModuleFlag(cfg, idx, val); cfg.save(); }
                ));
            }

            // Subtle compact pill below grid for remaining modules
            int moreW = 112;
            int moreY = Math.min(this.height - 20, gy0 + gridH + 10);
            addDrawableChild(new VoidCapsuleButton(
                cx - moreW / 2, moreY, moreW, 16,
                Text.literal("Więcej modułów (40)"),
                Style.GLASS, VoidWidgets.ICON_NONE,
                () -> { page = 6; this.init(); }
            ));
            return;
        }

        addDrawableChild(new VoidCapsuleButton(
            12, 10, 68, 17,
            Text.literal(page == 0 ? "Wróć" : (page == 6 ? "12 kart" : "Ametyst")),
            Style.GLASS, VoidWidgets.ICON_NONE,
            () -> {
                if (page == 6) {
                    page = 5;
                    this.init();
                } else if (page != 0) {
                    page = 0;
                    this.init();
                } else if (this.client != null) {
                    this.client.setScreen(parent);
                }
            }
        ));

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
            int uH = 26;
            int uGap = 6;
            int uTotal = uW * 4 + uGap * 3;
            int uX = cx - uTotal / 2;
            int row2Y = row1Y + tileH + 14;

            addDrawableChild(new VoidCapsuleButton(uX, row2Y, uW, uH, Text.literal("Szafa"), Style.PRIMARY, VoidWidgets.ICON_NONE, 6, () -> { page = 3; this.init(); }));
            addDrawableChild(new VoidCapsuleButton(uX + (uW + uGap), row2Y, uW, uH, Text.literal("Mody"), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }));
            addDrawableChild(new VoidCapsuleButton(uX + (uW + uGap) * 2, row2Y, uW, uH, Text.literal("Konta"), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); }));
            addDrawableChild(new VoidCapsuleButton(uX + (uW + uGap) * 3, row2Y, uW, uH, Text.literal("Edytor"), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }));
            return;
        }

        int bw = Math.min(248, this.width - 40);
        int bx = cx - bw / 2;
        int by = page == 1 ? Math.max(100, this.height / 2 - 26) : (page == 2 ? Math.max(88, this.height / 2 - 38) : Math.max(52, this.height / 2 - 64));
        int bh = page == 2 ? 17 : 19;
        int gap = page == 2 ? 4 : 5;

        if (page == 1) {
            int halfW = (bw - 6) / 2;
            addDrawableChild(new VoidCapsuleButton(bx, by, halfW, bh, Text.literal("Kółka: " + (cfg.jumpCirclesEnabled ? "ON" : "OFF")), cfg.jumpCirclesEnabled ? Style.PRIMARY : Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.jumpCirclesEnabled = !cfg.jumpCirclesEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx + halfW + 6, by, halfW, bh, Text.literal("Wzorek: " + labelOf(JUMP_PATTERNS, JUMP_PATTERN_LABELS, cfg.jumpCirclePattern)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.jumpCirclePattern = cycle(JUMP_PATTERNS, cfg.jumpCirclePattern); cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap), bw, bh, Text.literal("Kolor: " + labelOf(JUMP_STYLES, JUMP_LABELS, cfg.jumpCircleStyle)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.jumpCircleStyle = cycle(JUMP_STYLES, cfg.jumpCircleStyle); cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * 2, halfW, bh, Text.literal(String.format(Locale.ROOT, "Rozmiar: %.1fx", cfg.jumpCircleSize)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                float sz = cfg.jumpCircleSize + 0.25f;
                cfg.jumpCircleSize = sz > 2.0f ? 0.6f : sz;
                cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx + halfW + 6, by + (bh + gap) * 2, halfW, bh, Text.literal(String.format(Locale.ROOT, "Czas: %.1fs", cfg.jumpCircleDuration)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                float dr = cfg.jumpCircleDuration + 0.3f;
                cfg.jumpCircleDuration = dr > 2.4f ? 0.6f : dr;
                cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * 3, bw, bh, Text.literal("Zabójstwo: " + labelOf(KILL_ANIMS, KILL_LABELS, cfg.killAnimation)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.killAnimation = cycle(KILL_ANIMS, cfg.killAnimation); cfg.save(); this.init();
            }));
        } else if (page == 2) {
            int halfW = (bw - 6) / 2;
            int r = 0;
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * r, halfW, bh, Text.literal("Target: " + labelOf(TARGET_GLOWS, TARGET_GLOW_LABELS, cfg.targetGlowEffect)), Style.PRIMARY, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.targetGlowEffect = cycle(TARGET_GLOWS, cfg.targetGlowEffect); cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx + halfW + 6, by + (bh + gap) * r, halfW, bh, Text.literal("Niebo 3D: " + (cfg.auroraSky ? "ON" : "OFF")), cfg.auroraSky ? Style.PRIMARY : Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.auroraSky = !cfg.auroraSky; cfg.save(); this.init();
            }));
            r++;
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * r, bw, bh, Text.literal("Tło nieba: " + labelOf(SKY_BGS, SKY_BG_LABELS, cfg.skyBgStyle)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.skyBgStyle = cycle(SKY_BGS, cfg.skyBgStyle); cfg.save(); this.init();
            }));
            r++;
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * r, halfW, bh, Text.literal("Zorza: " + (cfg.auroraEnabled ? "ON" : "OFF")), cfg.auroraEnabled ? Style.PRIMARY : Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.auroraEnabled = !cfg.auroraEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx + halfW + 6, by + (bh + gap) * r, halfW, bh, Text.literal(labelOf(AURORA_STYLES, AURORA_LABELS, cfg.auroraStyle)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.auroraStyle = cycle(AURORA_STYLES, cfg.auroraStyle); cfg.save(); this.init();
            }));
            r++;
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * r, halfW, bh, Text.literal("Dziura: " + (cfg.blackHoleEnabled ? "ON" : "OFF")), cfg.blackHoleEnabled ? Style.PRIMARY : Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.blackHoleEnabled = !cfg.blackHoleEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx + halfW + 6, by + (bh + gap) * r, halfW, bh, Text.literal("Styl: " + labelOf(BH_STYLES, BH_LABELS, cfg.blackHoleStyle)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.blackHoleStyle = cycle(BH_STYLES, cfg.blackHoleStyle); cfg.save(); this.init();
            }));
            r++;
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * r, halfW, bh, Text.literal("Chmury: " + (cfg.hideClouds ? "Ukryte" : "Vanilla")), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                cfg.hideClouds = !cfg.hideClouds; cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx + halfW + 6, by + (bh + gap) * r, halfW, bh, Text.literal(String.format(Locale.ROOT, "Moc zorzy: %d%%", Math.round(cfg.auroraIntensity * 100f))), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                float nxt = cfg.auroraIntensity + 0.2f;
                cfg.auroraIntensity = nxt > 1.45f ? 0.35f : nxt;
                cfg.save(); this.init();
            }));
            r++;
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * r, halfW, bh, Text.literal(String.format(Locale.ROOT, "Wys: %.0f", cfg.auroraHeight)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                float h = cfg.auroraHeight + 16f;
                cfg.auroraHeight = h > 110f ? 42f : h;
                cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx + halfW + 6, by + (bh + gap) * r, halfW, bh, Text.literal(String.format(Locale.ROOT, "Pręd: %.1fx", cfg.auroraSpeed)), Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                float sp = cfg.auroraSpeed + 0.4f;
                cfg.auroraSpeed = sp > 2.4f ? 0.4f : sp;
                cfg.save(); this.init();
            }));
        } else if (page == 3) {
            addDrawableChild(new VoidCapsuleButton(bx, by, bw, bh, Text.literal("Kosmetyki 3D: " + (cfg.cosmeticsEnabled ? "ON" : "OFF")), cfg.cosmeticsEnabled ? Style.PRIMARY : Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> {
                cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap), bw, bh, Text.literal("Peleryna: " + cfg.capeId), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> {
                cfg.capeId = cycle(CAPES, cfg.capeId); cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal("Skrzydła: " + cfg.wings), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> {
                cfg.wings = cycle(WINGS, cfg.wings); cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * 3, bw, bh, Text.literal("Aura: " + cfg.aura), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> {
                cfg.aura = cycle(AURAS, cfg.aura); cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * 4, bw, bh, Text.literal("Nakrycie głowy: " + cfg.headAccessory), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> {
                cfg.headAccessory = cycle(HEADS, cfg.headAccessory); cfg.save(); this.init();
            }));
        } else if (page == 4) {
            addDrawableChild(new VoidCapsuleButton(bx, by, bw, bh, Text.literal("FPS Boost: " + (cfg.fpsBoostEnabled ? "ON" : "OFF")), cfg.fpsBoostEnabled ? Style.PRIMARY : Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> {
                cfg.fpsBoostEnabled = !cfg.fpsBoostEnabled; cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap), bw, bh, Text.literal("Menu ESC: " + (cfg.replaceEscMenu ? "Ametyst" : "Klasyczne")), Style.GLASS, VoidWidgets.ICON_NONE, 6, () -> {
                cfg.replaceEscMenu = !cfg.replaceEscMenu; cfg.save(); this.init();
            }));
            addDrawableChild(new VoidCapsuleButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal("Edytuj układ HUD (Prawy Shift)"), Style.PRIMARY, VoidWidgets.ICON_NONE, 6, () -> {
                if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this));
            }));
        } else if (page == 6) {
            int cols = this.width >= 440 ? 4 : 3;
            int gW = Math.min(100, (this.width - 40 - (cols - 1) * 5) / cols);
            int gH = 18;
            int gx0 = cx - (cols * gW + (cols - 1) * 5) / 2;
            int gy0 = 38;
            String[] labels = {
                "FPS", "XYZ", "Keys", "Ping", "Clock", "Armor", "CPS", "Sprint",
                "Zoom", "FX / Potions", "Biome", "Aim", "Cooldowns", "Target HUD", "Playtime", "Scoreboard",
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
                if (py + gH > this.height - 8) break;
                boolean on = getModuleFlag(cfg, idx);
                addDrawableChild(new VoidCapsuleButton(px, py, gW, gH, Text.literal(labels[i]), on ? Style.PRIMARY : Style.GLASS, VoidWidgets.ICON_NONE, 5, () -> {
                    setModuleFlag(cfg, idx, !getModuleFlag(cfg, idx));
                    cfg.save();
                    this.init();
                }));
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (page == 5 && button == 0) {
            if (mouseX >= backBtnX && mouseX <= backBtnX + backBtnS && mouseY >= backBtnY && mouseY <= backBtnY + backBtnS) {
                if (this.client != null) this.client.setScreen(parent);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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

    private void setModuleFlag(VoidClientConfig c, int i, boolean v) {
        switch (i) {
            case 0 -> c.showFps = v;
            case 1 -> c.showCoords = v;
            case 2 -> c.showKeystrokes = v;
            case 3 -> c.showPing = v;
            case 4 -> c.showClock = v;
            case 5 -> c.showArmor = v;
            case 6 -> c.showCps = v;
            case 7 -> c.showSprint = v;
            case 8 -> c.showZoom = v;
            case 9 -> c.showPotions = v;
            case 10 -> c.showBiome = v;
            case 11 -> c.showCrosshair = v;
            case 12 -> c.showCooldowns = v;
            case 13 -> c.showTargetHud = v;
            case 14 -> c.showPlaytime = v;
            case 15 -> c.showScoreboard = v;
            case 16 -> c.showArmorPercent = v;
            case 17 -> c.showSaturation = v;
            case 18 -> c.showNetherCoords = v;
            case 19 -> c.showMinFps = v;
            case 20 -> c.showDirection = v;
            case 21 -> c.showBps = v;
            case 22 -> c.showCombo = v;
            case 23 -> c.showReach = v;
            case 24 -> c.showHeldItem = v;
            case 25 -> c.showMemory = v;
            case 26 -> c.showDayCounter = v;
            case 27 -> c.showEntities = v;
            case 28 -> c.showServerIp = v;
            case 29 -> c.showTimeChanger = v;
            case 30 -> c.showHitColor = v;
            case 31 -> c.showHurtCam = v;
            case 32 -> c.showTntTimer = v;
            case 33 -> c.showPackDisplay = v;
            case 34 -> c.showStopwatch = v;
            case 35 -> c.showPingGraph = v;
            case 36 -> c.showFullbright = v;
            case 37 -> c.showLowFire = v;
            case 38 -> c.chatClean = v;
            default -> c.jumpCirclesEnabled = v;
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (page == 5) {
            // Subtle dark amethyst backdrop matching Moduły HUD 1:1
            VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);
            ctx.fillGradient(0, 0, this.width, this.height, 0x700B0714, 0xA406030D);

            int cx = this.width / 2;
            // Corner FPS & PING glass badges
            int fps = this.client != null ? this.client.getCurrentFps() : 240;
            int fpsBadgeW = Math.max(36, this.textRenderer.getWidth(String.valueOf(fps)) + 12);
            VoidWidgets.drawRoundedRect(ctx, 10, 9, fpsBadgeW, 22, 5, 0xAA161022, 0xB80B0714, 0x44FFFFFF, 1.0f);
            ctx.drawText(this.textRenderer, "FPS", 15, 12, 0xAAEDE9FE, false);
            ctx.drawTextWithShadow(this.textRenderer, String.valueOf(fps), 15, 20, 0xFFFFFFFF);

            int pingVal = 0;
            if (this.client != null && this.client.player != null && this.client.getNetworkHandler() != null) {
                var pEntry = this.client.getNetworkHandler().getPlayerListEntry(this.client.player.getUuid());
                if (pEntry != null) pingVal = Math.max(0, pEntry.getLatency());
            }
            String pingStr = pingVal + "ms";
            int pwBadge = Math.max(36, this.textRenderer.getWidth(pingStr) + 12);
            VoidWidgets.drawRoundedRect(ctx, this.width - pwBadge - 10, 9, pwBadge, 22, 5, 0xAA161022, 0xB80B0714, 0x44FFFFFF, 1.0f);
            ctx.drawText(this.textRenderer, "PING", this.width - pwBadge - 5, 12, 0xAAEDE9FE, false);
            ctx.drawTextWithShadow(this.textRenderer, pingStr, this.width - pwBadge - 5, 20, 0xFFFFFFFF);

            // Centered "<  Ametyst · Moduły HUD" header
            String header = "Ametyst · Moduły HUD";
            int tw = this.textRenderer.getWidth(header);
            int totalHeaderW = 20 + tw;
            backBtnX = cx - totalHeaderW / 2 - 2;
            backBtnY = 12;
            boolean hovBack = mouseX >= backBtnX && mouseX <= backBtnX + backBtnS && mouseY >= backBtnY && mouseY <= backBtnY + backBtnS;
            VoidWidgets.drawRoundedRect(ctx, backBtnX, backBtnY, backBtnS, backBtnS, 4, hovBack ? 0xEE2C2042 : 0xCC181224, 0xDD0F0B18, hovBack ? 0xAAC4B5FD : 0x55FFFFFF, 1.0f);
            VoidWidgets.drawBackChevron(ctx, backBtnX + backBtnS / 2, backBtnY + backBtnS / 2, 0xFFF5F3FF);
            ctx.drawTextWithShadow(this.textRenderer, header, backBtnX + backBtnS + 6, backBtnY + 4, 0xFFFFFFFF);
            VoidWidgets.drawAuroraAccentBar(ctx, cx - totalHeaderW / 2, backBtnY + backBtnS + 3, totalHeaderW, 1);

            for (Element child : this.children()) {
                if (child instanceof Drawable drawable) drawable.render(ctx, mouseX, mouseY, delta);
            }
            return;
        }

        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);
        int cx = this.width / 2;

        String title = switch (page) {
            case 1 -> "PvP · Kółka po skoku (10 wzorków)";
            case 2 -> "Niebo 3D · Zorza · Czarna dziura";
            case 3 -> "Szafa · Kosmetyki 3D";
            case 4 -> "Różne · Optymalizacja";
            case 6 -> "Wszystkie moduły HUD (40)";
            default -> "Ametyst";
        };
        float headProg = VoidWidgets.genieProgress(0.2f);
        int ty = (page == 0 ? Math.max(22, this.height / 2 - 74) : 14) + Math.round((1.0f - headProg) * 6.0f);
        float sc = page == 0 ? 1.9f : 1.05f;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, title, cx, ty, sc, VoidWidgets.scaleAlpha(0xFFF7F5FA, Math.max(0.15f, headProg)), true);
        if (page != 0) {
            int barW = Math.min(180, Math.round(this.textRenderer.getWidth(title) * sc + 18));
            VoidWidgets.drawAuroraAccentBar(ctx, cx - barW / 2, ty + 12, barW, 1);
        }

        if (page == 0) {
            String sub = VoidClientMod.CONFIG.auroraSky ? "aurora · client" : "client";
            VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, sub, cx, ty + 20, 0.85f, VoidWidgets.scaleAlpha(0xCC6EE7B7, Math.max(0.15f, headProg)), false);
            VoidWidgets.drawAuroraAccentBar(ctx, cx - 36, ty + 30, 72, 1);
        } else if (page == 1) {
            int pw = Math.min(248, this.width - 40);
            int px = cx - pw / 2;
            int py = 32;
            int ph = 64;
            VoidWidgets.drawSoftGlowBorder(ctx, px, py, pw, ph, 7, 0x2EA78BFA, 3);
            VoidWidgets.drawRoundedRect(ctx, px, py, pw, ph, 7, 0xB8110C1E, 0xD2182B22, 0x7EC4B5FD, 1.0f);
            float pSweep = (float) ((VoidWidgets.animTime() * 0.18) % 1.0);
            if (pSweep < 0.4f) VoidWidgets.drawShimmerSweep(ctx, px, py, pw, ph, 7, pSweep / 0.4f, 0.35f);
            if (VoidClientMod.CONFIG.jumpCirclesEnabled) {
                int col = JUMP_COLORS[indexOf(JUMP_STYLES, VoidClientMod.CONFIG.jumpCircleStyle)];
                double t = (System.currentTimeMillis() % 1800L) / 1800.0;
                for (int r = 0; r < 3; r++) {
                    double p = (t + r * 0.33) % 1.0;
                    int rx = (int) (10 + p * 44 * VoidClientMod.CONFIG.jumpCircleSize);
                    int ry = Math.max(4, rx / 3);
                    int ox = px + pw / 2 + (r - 1) * 44;
                    int oy = py + ph / 2 + 5;
                    int a = (int) ((1.0 - p) * 230) << 24;
                    int c = a | (col & 0x00FFFFFF);
                    for (int s = 0; s < 24; s++) {
                        double ang = (s / 24.0) * Math.PI * 2.0;
                        int dx = ox + (int) Math.round(Math.cos(ang) * rx);
                        int dy = oy + (int) Math.round(Math.sin(ang) * ry);
                        int haloA = Math.max(0, (int) Math.round((1.0 - p) * 65.0));
                        ctx.fill(dx - 2, dy - 2, dx + 3, dy + 2, (haloA << 24) | (col & 0x00FFFFFF));
                        ctx.fill(dx - 1, dy - 1, dx + 2, dy + 1, c);
                    }
                }
            }
            ctx.drawTextWithShadow(this.textRenderer, labelOf(JUMP_PATTERNS, JUMP_PATTERN_LABELS, VoidClientMod.CONFIG.jumpCirclePattern) + " · " + labelOf(JUMP_STYLES, JUMP_LABELS, VoidClientMod.CONFIG.jumpCircleStyle), px + 8, py + ph - 12, 0xFFE9D5FF);
        } else if (page == 2) {
            int pw = Math.min(248, this.width - 40);
            int px = cx - pw / 2;
            int py = 32;
            int ph = 52;
            VoidWidgets.drawSoftGlowBorder(ctx, px, py, pw, ph, 7, 0x2AA78BFA, 3);
            VoidWidgets.drawRoundedRect(ctx, px, py, pw, ph, 7, 0xB81E1528, 0xDE0C0915, 0x7EC4B5FD, 1.0f);
            ctx.fill(cx - 8, py + 13, cx + 8, py + 29, 0xFF7C5032);
            ctx.fill(cx - 8, py + 13, cx + 8, py + 18, 0xFF1C1614);
            ctx.fill(cx - 8, py + 29, cx + 8, py + 47, 0xFF3F6212);
            int gIdx = indexOf(TARGET_GLOWS, VoidClientMod.CONFIG.targetGlowEffect);
            if (gIdx > 0) {
                int gCol = TARGET_GLOW_COLORS[gIdx];
                double tt = System.currentTimeMillis() * 0.004;
                int cnt = gIdx == 4 || gIdx == 3 ? 8 : 4;
                for (int i = 0; i < cnt; i++) {
                    double ang = tt + (i * Math.PI * 2.0 / cnt);
                    int ox = cx + (int) Math.round(Math.cos(ang) * 34);
                    int oy = py + 29 + (int) Math.round(Math.sin(ang * 1.4) * 14);
                    VoidWidgets.drawGlowCircle(ctx, ox, oy, 5, (0x34 << 24) | (gCol & 0x00FFFFFF));
                    ctx.fill(ox - 2, oy - 2, ox + 2, oy + 2, gCol);
                    ctx.fill(ox - 1, oy - 1, ox + 1, oy + 1, 0xFFFFFFFF);
                }
            }
            String label = "TARGET GLOW · " + TARGET_GLOW_LABELS[gIdx];
            VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, label, cx, py + ph - 11, 0.85f, 0xFF6EE7B7, true);
        }

        for (Element child : this.children()) {
            if (child instanceof Drawable drawable) drawable.render(ctx, mouseX, mouseY, delta);
        }
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
