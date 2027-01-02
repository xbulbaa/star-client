package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.Locale;

/**
 * Ametyst Obsidian 2.0 Client Dashboard — Complete Sidebar Redesign:
 *  - Floating dark frosted-obsidian window with left navigation rail
 *  - Categories: Moduły HUD (12 Bento cards), Wszystkie (40), PvP, Niebo & FX, Szafa 3D, System
 *  - Bottom quick links: Mody, Konta, Edytor HUD, Wróć
 *  - Live animated previews for Jump Circles & Target Glow
 */
public final class VoidAmetystScreen extends Screen {
    private static final String[] TABS = { "Moduły HUD", "Wszystkie", "PvP", "Niebo & FX", "Szafa 3D", "System" };
    private static final int[] TAB_PAGES = { 5, 6, 1, 2, 3, 4 };
    private static final int[] TAB_ICONS = {
        VoidWidgets.ICON_GRID, VoidWidgets.ICON_FPS, VoidWidgets.ICON_CROSSHAIR,
        VoidWidgets.ICON_POTIONS, VoidWidgets.ICON_USER, VoidWidgets.ICON_GEAR
    };
    private static final String[] CARD_NAMES = { "FPS", "XYZ", "Keys", "Ping", "Clock", "Armor", "CPS", "Sprint", "Zoom", "FX", "Biome", "Aim" };
    private static final int[] CARD_ICONS = {
        VoidWidgets.ICON_FPS, VoidWidgets.ICON_XYZ, VoidWidgets.ICON_KEYS, VoidWidgets.ICON_PING,
        VoidWidgets.ICON_CLOCK, VoidWidgets.ICON_ARMOR, VoidWidgets.ICON_CPS, VoidWidgets.ICON_SPRINT,
        VoidWidgets.ICON_ZOOM, VoidWidgets.ICON_POTIONS, VoidWidgets.ICON_BIOME, VoidWidgets.ICON_CROSSHAIR
    };
    private static final String[] ALL40 = {
        "FPS", "XYZ", "Keys", "Ping", "Clock", "Armor", "CPS", "Sprint",
        "Zoom", "Potions", "Biome", "Aim", "Cooldowns", "Target HUD", "Playtime", "Scoreboard",
        "Armor %", "Saturation", "Nether XYZ", "Min FPS", "Compass", "BPS", "Combo", "Reach",
        "Item Info", "RAM", "Day", "Entities", "Server IP", "Time", "Hit Color", "Hurt Cam",
        "TNT Timer", "Pack", "Stopwatch", "Ping Graph", "Fullbright", "Low Fire", "Clean Chat", "Jump Ring"
    };

    private static final String[] KILL_ANIMS = { "none", "amethyst_burst", "lightning", "particles", "shockwave", "dissolve" };
    private static final String[] KILL_LABELS = { "Brak", "Ametyst", "Piorun", "Zorza", "Fala", "Rozpł." };
    private static final String[] JUMP_PATTERNS = { "amethyst", "mandala", "hex_cyber", "compass", "ripple", "spiral", "aurora", "rune", "hearts", "stars" };
    private static final String[] JUMP_PATTERN_LABELS = { "Ametyst", "Mandala", "Cyber Hex", "Kompas", "Fala", "Spirala", "Zorza", "Runy", "Serca", "Gwiazdy" };
    private static final String[] JUMP_STYLES = { "amethyst_ring", "aurora", "neon_violet", "crystal_white", "emerald", "sakura", "solar_gold", "crimson" };
    private static final String[] JUMP_LABELS = { "Ametyst", "Zorza", "Neon", "Kryształ", "Szmaragd", "Sakura", "Złoto", "Szkarłat" };
    private static final int[] JUMP_COLORS = { 0xFFC4B5FD, 0xFF34EAB8, 0xFFD946EF, 0xFFE2E8F0, 0xFF34D399, 0xFFF472B6, 0xFFFBBF24, 0xFFFB7185 };
    private static final String[] TARGET_GLOWS = { "none", "birds", "cards", "wind", "dust", "flames", "amethyst_shards", "aurora_ring", "stars", "butterflies" };
    private static final String[] TARGET_GLOW_LABELS = { "Brak", "Ptaki", "Karty", "Wiatr", "Pył", "Ogień", "Kryształy", "Zorza", "Gwiazdy", "Motyle" };
    private static final int[] TARGET_GLOW_COLORS = { 0xFF6B627D, 0xFFF8FAFC, 0xFFF472B6, 0xFFBAE6FD, 0xFFD6B48C, 0xFFFB923C, 0xFFC4B5FD, 0xFF6EE7B7, 0xFFFDE047, 0xFFA78BFA };
    private static final String[] CAPES = { "none", "amethyst", "aurora", "horizon", "quasar", "obsidian", "galaxy", "emerald", "sakura" };
    private static final String[] WINGS = { "none", "void_wings", "ice_wings", "bp_energy", "bp_galaxy", "bp_emerald", "bp_sakura", "bp_dragon" };
    private static final String[] AURAS = { "none", "ice_ring", "stardust" };
    private static final String[] HEADS = { "none", "halo", "crown", "visor" };
    private static final String[] SKY_BGS = { "stars", "milky_way", "nebula_purple", "crystal_night", "crimson_eclipse", "pure_black" };
    private static final String[] SKY_BG_LABELS = { "Gwiazdy", "Droga Mleczna", "Mgławica", "Kryształ noc", "Zaćmienie", "Czerń" };
    private static final String[] AURORA_STYLES = { "blue_green", "violet_mint", "emerald", "cosmic", "rose", "gold", "ice_cyan", "crimson", "white" };
    private static final String[] AURORA_LABELS = { "Nieb-Ziel", "Fiolet", "Szmaragd", "Kosmos", "Róż", "Złoto", "Lód", "Szkarłat", "Biała" };
    private static final String[] BH_STYLES = { "cyan", "gold", "violet" };
    private static final String[] BH_LABELS = { "Błękitna", "Złota", "Ametyst" };

    private final Screen parent;
    private int page; // 0/5=HUD 12, 1=PvP, 2=Sky/FX, 3=Wardrobe, 4=System, 6=All 40
    private int winX, winY, winW, winH, sideW, bodyX, bodyY, bodyW, bodyH;
    private final int[][] actionRects = new int[20][];
    private final Runnable[] actionFns = new Runnable[20];
    private int actionCount = 0;
    private final float[] hudToggleAnim = new float[12];
    private final float[] tabHover = new float[TABS.length];

    public VoidAmetystScreen(Screen parent) {
        this(parent, 5);
    }

    public VoidAmetystScreen(Screen parent, int initialPage) {
        super(Text.literal("Ametyst"));
        this.parent = parent;
        this.page = (initialPage == 0) ? 5 : initialPage;
    }

    private String cycle(String[] list, String cur) {
        for (int i = 0; i < list.length; i++) if (list[i].equals(cur)) return list[(i + 1) % list.length];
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
        winW = Math.min(548, Math.max(310, this.width - 22));
        winH = Math.min(312, Math.max(204, this.height - 20));
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;
        sideW = Math.min(106, Math.max(82, winW / 4));
        bodyX = winX + sideW + 10;
        bodyY = winY + 34;
        bodyW = winW - sideW - 20;
        bodyH = winH - 44;

        VoidClientConfig cfg = VoidClientMod.CONFIG;
        for (int i = 0; i < 12; i++) hudToggleAnim[i] = getModuleFlag(cfg, i) ? 1.0f : 0.0f;
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void regAction(int x, int y, int w, int h, Runnable fn) {
        if (actionCount >= actionRects.length) return;
        actionRects[actionCount] = new int[] { x, y, w, h };
        actionFns[actionCount] = fn;
        actionCount++;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        // Sidebar tabs
        int tx = winX + 8;
        int tw = sideW - 16;
        for (int i = 0; i < TABS.length; i++) {
            int ty = winY + 36 + i * 22;
            if (hit(mouseX, mouseY, tx, ty, tw, 19)) {
                page = TAB_PAGES[i];
                VoidWidgets.markScreenOpen();
                return true;
            }
        }
        // Bottom sidebar quick links
        int botY = winY + winH - 48;
        if (hit(mouseX, mouseY, tx, botY, tw, 18)) {
            if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this));
            return true;
        }
        if (hit(mouseX, mouseY, tx, botY + 21, tw, 18)) {
            this.close();
            return true;
        }
        // Registered option cards
        for (int i = 0; i < actionCount; i++) {
            int[] r = actionRects[i];
            if (r != null && hit(mouseX, mouseY, r[0], r[1], r[2], r[3])) {
                if (actionFns[i] != null) actionFns[i].run();
                return true;
            }
        }
        // Page 5 (12 HUD cards)
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        if (page == 5) {
            int cols = 4, rows = 3, gap = 6;
            int cw = (bodyW - gap * (cols - 1)) / cols;
            int ch = Math.min(48, Math.max(38, (bodyH - gap * (rows - 1) - 18) / rows));
            for (int i = 0; i < 12; i++) {
                int cx = bodyX + (i % cols) * (cw + gap);
                int cy = bodyY + (i / cols) * (ch + gap);
                if (hit(mouseX, mouseY, cx, cy, cw, ch)) {
                    setModuleFlag(cfg, i, !getModuleFlag(cfg, i));
                    cfg.save();
                    return true;
                }
            }
        }
        // Page 6 (All 40 compact toggles)
        if (page == 6) {
            int cols = bodyW >= 320 ? 4 : 3;
            int gap = 4;
            int cw = (bodyW - gap * (cols - 1)) / cols;
            int ch = 15;
            for (int i = 0; i < ALL40.length; i++) {
                int cx = bodyX + (i % cols) * (cw + gap);
                int cy = bodyY + (i / cols) * (ch + 3);
                if (cy + ch > winY + winH - 6) break;
                if (hit(mouseX, mouseY, cx, cy, cw, ch)) {
                    setModuleFlag(cfg, i, !getModuleFlag(cfg, i));
                    cfg.save();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    private void drawOptionCard(DrawContext ctx, int x, int y, int w, int h, String label, String value, boolean active, int mx, int my, Runnable onClick) {
        boolean hv = hit(mx, my, x, y, w, h);
        int top = active ? (hv ? 0xE6282046 : 0xDA1D1734) : (hv ? 0xE01F2233 : 0xC212131C);
        int bot = active ? (hv ? 0xEE17122B : 0xE6120E22) : (hv ? 0xEA121420 : 0xCC0A0B11);
        int rim = active ? (hv ? 0xEEEDE9FE : 0x80C4B5FD) : (hv ? 0x66E9D5FF : 0x20FFFFFF);
        VoidWidgets.drawRoundedRect(ctx, x, y, w, h, 6, top, bot, rim, 1.0f);
        if (active) VoidWidgets.drawActiveRail(ctx, x + 1, y + 4, h - 8);
        if (hv) {
            float hs = (float) ((VoidWidgets.animTime() * 0.7) % 1.25) - 0.12f;
            VoidWidgets.drawShimmerSweep(ctx, x, y, w, h, 6, hs, 0.35f);
        }
        ctx.drawTextWithShadow(this.textRenderer, label, x + 8, y + (h - 8) / 2, VoidWidgets.TEXT_MAIN);
        int vw = this.textRenderer.getWidth(value);
        int pillW = vw + 10;
        VoidWidgets.drawCapsule(ctx, x + w - pillW - 5, y + (h - 12) / 2, pillW, 12,
            active ? 0xFF7C3AED : 0xAA1C1E2B, active ? 0xFF5B21B6 : 0xCC11121B,
            active ? 0x99EDE9FE : 0x28FFFFFF, 1.0f);
        ctx.drawText(this.textRenderer, value, x + w - pillW, y + (h - 8) / 2, active ? 0xFFFFFFFF : VoidWidgets.TEXT_MUTED, false);
        regAction(x, y, w, h, onClick);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);
        actionCount = 0;
        VoidClientConfig cfg = VoidClientMod.CONFIG;

        float openP = VoidWidgets.genieProgress(0.0f);
        VoidWidgets.drawObsidianWindow(ctx, winX, winY, winW, winH, 10, Math.max(0.18f, openP));

        // Left sidebar surface
        ctx.fill(winX + sideW, winY + 8, winX + sideW + 1, winY + winH - 8, 0x1EFFFFFF);
        VoidWidgets.drawAmetystCrystal(ctx, winX + 18, winY + 18, 1);
        VoidWidgets.drawScaledText(ctx, this.textRenderer, "AMETYST", winX + 29, winY + 14, 1.05f, VoidWidgets.TEXT_MAIN, true);
        VoidWidgets.drawPrismDivider(ctx, winX + 8, winY + 29, sideW - 16);

        int tx = winX + 8, tw = sideW - 16;
        for (int i = 0; i < TABS.length; i++) {
            int ty = winY + 36 + i * 22;
            boolean act = (page == TAB_PAGES[i]);
            boolean hv = hit(mouseX, mouseY, tx, ty, tw, 19);
            tabHover[i] += (((hv || act) ? 1.0f : 0.0f) - tabHover[i]) * 0.24f;
            float ha = tabHover[i];
            VoidWidgets.drawRoundedRect(ctx, tx, ty, tw, 19, 5,
                act ? 0xDC221C3A : VoidWidgets.lerpArgb(0x0012131C, 0xC81C1E2E, ha),
                act ? 0xE6141024 : VoidWidgets.lerpArgb(0x000A0B11, 0xD4121320, ha),
                act ? 0x77C4B5FD : VoidWidgets.lerpArgb(0x00FFFFFF, 0x33FFFFFF, ha), 1.0f);
            if (act) VoidWidgets.drawActiveRail(ctx, tx + 1, ty + 4, 11);
            VoidWidgets.drawIcon(ctx, TAB_ICONS[i], tx + 11, ty + 9, act ? 0xFFE9D5FF : VoidWidgets.lerpArgb(VoidWidgets.TEXT_DIM, VoidWidgets.TEXT_MAIN, ha));
            VoidWidgets.drawScaledText(ctx, this.textRenderer, TABS[i], tx + 21, ty + 6, 0.85f, act ? VoidWidgets.TEXT_MAIN : VoidWidgets.TEXT_MUTED, act);
        }

        // Bottom sidebar actions: Edytor HUD + Wróć
        int botY = winY + winH - 48;
        boolean hvEd = hit(mouseX, mouseY, tx, botY, tw, 18);
        VoidWidgets.drawRoundedRect(ctx, tx, botY, tw, 18, 5, hvEd ? 0xFFFFFFFF : 0xFFEFEAFF, hvEd ? 0xFFEDE9FE : 0xFFD4CCF8, 0xFFFFFFFF, 1.0f);
        ctx.drawText(this.textRenderer, "Edytor HUD", (tx + tw / 2) - this.textRenderer.getWidth("Edytor HUD") / 2, botY + 5, VoidWidgets.INK_DARK, false);

        boolean hvBk = hit(mouseX, mouseY, tx, botY + 21, tw, 18);
        VoidWidgets.drawRoundedRect(ctx, tx, botY + 21, tw, 18, 5, hvBk ? 0xE0212334 : 0xAA131520, hvBk ? 0xEE141622 : 0xBB0A0B11, hvBk ? 0x66C4B5FD : 0x22FFFFFF, 1.0f);
        VoidWidgets.drawBackChevron(ctx, tx + 10, botY + 30, hvBk ? 0xFFFFFFFF : VoidWidgets.TEXT_MUTED);
        ctx.drawText(this.textRenderer, "Wróć", tx + 19, botY + 26, hvBk ? 0xFFFFFFFF : VoidWidgets.TEXT_MUTED, false);

        // Header for right content stage
        String title = switch (page) {
            case 1 -> "PvP · Kółka po skoku & Efekty";
            case 2 -> "Niebo 3D · Zorza · Target Glow";
            case 3 -> "Szafa 3D · Kosmetyki";
            case 4 -> "System & Optymalizacja";
            case 6 -> "Wszystkie moduły HUD (40)";
            default -> "Moduły HUD";
        };
        ctx.drawTextWithShadow(this.textRenderer, title, bodyX, winY + 13, VoidWidgets.TEXT_MAIN);
        int fps = this.client != null ? this.client.getCurrentFps() : 0;
        VoidWidgets.drawBadgePill(ctx, this.textRenderer, winX + winW - this.textRenderer.getWidth(fps + " FPS") - 22, winY + 11, fps + " FPS", 0xFF6EE7B7, 0xAA0F1C1A, 0x5534D399);
        VoidWidgets.drawAuroraAccentBar(ctx, bodyX, winY + 26, bodyW, 1);

        // Content stage
        if (page == 5) {
            int cols = 4, rows = 3, gap = 6;
            int cw = (bodyW - gap * (cols - 1)) / cols;
            int ch = Math.min(48, Math.max(38, (bodyH - gap * (rows - 1) - 18) / rows));
            for (int i = 0; i < 12; i++) {
                boolean on = getModuleFlag(cfg, i);
                hudToggleAnim[i] += ((on ? 1.0f : 0.0f) - hudToggleAnim[i]) * 0.25f;
                float tA = hudToggleAnim[i];
                int cx = bodyX + (i % cols) * (cw + gap);
                int cy = bodyY + (i / cols) * (ch + gap);
                boolean hv = hit(mouseX, mouseY, cx, cy, cw, ch);
                int top = VoidWidgets.lerpArgb(VoidWidgets.lerpArgb(0xC212131C, 0xDC1E1932, tA), 0xE626223E, hv ? 0.8f : 0.0f);
                int bot = VoidWidgets.lerpArgb(VoidWidgets.lerpArgb(0xCC0A0B11, 0xE6110F1E, tA), 0xEE161427, hv ? 0.8f : 0.0f);
                int rim = VoidWidgets.lerpArgb(VoidWidgets.lerpArgb(0x20FFFFFF, 0x6EC4B5FD, tA), 0xCCF5F3FF, hv ? 1.0f : 0.0f);
                VoidWidgets.drawRoundedRect(ctx, cx, cy, cw, ch, 6, top, bot, rim, 1.0f);
                if (tA > 0.15f) VoidWidgets.drawActiveRail(ctx, cx + 1, cy + 6, ch - 12);
                VoidWidgets.drawIcon(ctx, CARD_ICONS[i], cx + 12, cy + 12, VoidWidgets.lerpArgb(VoidWidgets.TEXT_DIM, 0xFFF3EEFF, tA));
                int sw = Math.min(20, Math.max(15, cw / 3));
                VoidWidgets.drawAnimatedToggle(ctx, cx + cw - sw - 6, cy + 8, sw, 9, tA);
                ctx.drawTextWithShadow(this.textRenderer, CARD_NAMES[i], cx + 8, cy + ch - 14, VoidWidgets.lerpArgb(VoidWidgets.TEXT_MUTED, VoidWidgets.TEXT_MAIN, tA));
                int dot = VoidWidgets.lerpArgb(0xFF475569, 0xFF34D399, tA);
                ctx.fill(cx + cw - 9, cy + ch - 11, cx + cw - 6, cy + ch - 8, dot);
            }
            ctx.drawText(this.textRenderer, "Kliknij kartę, aby włączyć/wyłączyć moduł na ekranie gry.", bodyX, bodyY + rows * (ch + gap) + 4, VoidWidgets.TEXT_DIM, false);
        } else if (page == 6) {
            int cols = bodyW >= 320 ? 4 : 3;
            int gap = 4;
            int cw = (bodyW - gap * (cols - 1)) / cols;
            int ch = 15;
            for (int i = 0; i < ALL40.length; i++) {
                int cx = bodyX + (i % cols) * (cw + gap);
                int cy = bodyY + (i / cols) * (ch + 3);
                if (cy + ch > winY + winH - 6) break;
                boolean on = getModuleFlag(cfg, i);
                boolean hv = hit(mouseX, mouseY, cx, cy, cw, ch);
                VoidWidgets.drawRoundedRect(ctx, cx, cy, cw, ch, 4,
                    on ? 0xDC221B3B : (hv ? 0xDC1F2233 : 0xB811121B),
                    on ? 0xE6141024 : (hv ? 0xE6121420 : 0xC8090A10),
                    on ? 0x77C4B5FD : (hv ? 0x44FFFFFF : 0x1AFFFFFF), 1.0f);
                ctx.fill(cx + 5, cy + 6, cx + 8, cy + 9, on ? 0xFF34D399 : 0xFF475569);
                VoidWidgets.drawScaledText(ctx, this.textRenderer, ALL40[i], cx + 11, cy + 4, 0.78f, on ? VoidWidgets.TEXT_MAIN : VoidWidgets.TEXT_MUTED, on);
            }
        } else if (page == 1) {
            // Live Jump Circle preview card
            int ph = 56;
            VoidWidgets.drawRoundedRect(ctx, bodyX, bodyY, bodyW, ph, 7, 0xCC0D0E18, 0xDC111F1B, 0x44C4B5FD, 1.0f);
            if (cfg.jumpCirclesEnabled) {
                int col = JUMP_COLORS[indexOf(JUMP_STYLES, cfg.jumpCircleStyle)];
                double t = (System.currentTimeMillis() % 1800L) / 1800.0;
                for (int r = 0; r < 3; r++) {
                    double p = (t + r * 0.33) % 1.0;
                    int rx = (int) (10 + p * 42 * cfg.jumpCircleSize);
                    int ry = Math.max(4, rx / 3);
                    int ox = bodyX + bodyW / 2 + (r - 1) * 52;
                    int oy = bodyY + ph / 2 + 4;
                    int a = (int) ((1.0 - p) * 230) << 24;
                    int ha = Math.max(0, (int) Math.round((1.0 - p) * 65.0)) << 24;
                    for (int s = 0; s < 24; s++) {
                        double ang = (s / 24.0) * Math.PI * 2.0;
                        int dx = ox + (int) Math.round(Math.cos(ang) * rx);
                        int dy = oy + (int) Math.round(Math.sin(ang) * ry);
                        ctx.fill(dx - 2, dy - 2, dx + 3, dy + 2, ha | (col & 0x00FFFFFF));
                        ctx.fill(dx - 1, dy - 1, dx + 2, dy + 1, a | (col & 0x00FFFFFF));
                    }
                }
            }
            ctx.drawText(this.textRenderer, "PODGLĄD: " + labelOf(JUMP_PATTERNS, JUMP_PATTERN_LABELS, cfg.jumpCirclePattern) + " · " + labelOf(JUMP_STYLES, JUMP_LABELS, cfg.jumpCircleStyle), bodyX + 8, bodyY + ph - 12, 0xFFC4B5FD, false);

            int oy = bodyY + ph + 8;
            int hw = (bodyW - 6) / 2;
            int oh = 22;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Kółka", cfg.jumpCirclesEnabled ? "ON" : "OFF", cfg.jumpCirclesEnabled, mouseX, mouseY, () -> { cfg.jumpCirclesEnabled = !cfg.jumpCirclesEnabled; cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Wzorek", labelOf(JUMP_PATTERNS, JUMP_PATTERN_LABELS, cfg.jumpCirclePattern), true, mouseX, mouseY, () -> { cfg.jumpCirclePattern = cycle(JUMP_PATTERNS, cfg.jumpCirclePattern); cfg.save(); });
            oy += oh + 5;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Kolor", labelOf(JUMP_STYLES, JUMP_LABELS, cfg.jumpCircleStyle), false, mouseX, mouseY, () -> { cfg.jumpCircleStyle = cycle(JUMP_STYLES, cfg.jumpCircleStyle); cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Rozmiar", String.format(Locale.ROOT, "%.1fx", cfg.jumpCircleSize), false, mouseX, mouseY, () -> { float sz = cfg.jumpCircleSize + 0.25f; cfg.jumpCircleSize = sz > 2.0f ? 0.6f : sz; cfg.save(); });
            oy += oh + 5;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Czas", String.format(Locale.ROOT, "%.1fs", cfg.jumpCircleDuration), false, mouseX, mouseY, () -> { float dr = cfg.jumpCircleDuration + 0.3f; cfg.jumpCircleDuration = dr > 2.4f ? 0.6f : dr; cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Zabójstwo", labelOf(KILL_ANIMS, KILL_LABELS, cfg.killAnimation), !cfg.killAnimation.equals("none"), mouseX, mouseY, () -> { cfg.killAnimation = cycle(KILL_ANIMS, cfg.killAnimation); cfg.save(); });
        } else if (page == 2) {
            int ph = 46;
            VoidWidgets.drawRoundedRect(ctx, bodyX, bodyY, bodyW, ph, 7, 0xCC13111E, 0xDC08090F, 0x44C4B5FD, 1.0f);
            int mcx = bodyX + bodyW / 2;
            ctx.fill(mcx - 7, bodyY + 10, mcx + 7, bodyY + 24, 0xFF7C5032);
            ctx.fill(mcx - 7, bodyY + 10, mcx + 7, bodyY + 15, 0xFF1C1614);
            ctx.fill(mcx - 7, bodyY + 24, mcx + 7, bodyY + 38, 0xFF3F6212);
            int gIdx = indexOf(TARGET_GLOWS, cfg.targetGlowEffect);
            if (gIdx > 0) {
                int gc = TARGET_GLOW_COLORS[gIdx];
                double tt = VoidWidgets.animTime() * 3.2;
                int cnt = (gIdx == 3 || gIdx == 4) ? 8 : 5;
                for (int i = 0; i < cnt; i++) {
                    double ang = tt + (i * Math.PI * 2.0 / cnt);
                    int ox = mcx + (int) Math.round(Math.cos(ang) * 34);
                    int oy = bodyY + 24 + (int) Math.round(Math.sin(ang * 1.4) * 12);
                    VoidWidgets.drawGlowCircle(ctx, ox, oy, 4, (0x36 << 24) | (gc & 0x00FFFFFF));
                    ctx.fill(ox - 1, oy - 1, ox + 2, oy + 2, gc);
                }
            }
            ctx.drawText(this.textRenderer, "TARGET GLOW · " + TARGET_GLOW_LABELS[gIdx], bodyX + 8, bodyY + ph - 11, 0xFF6EE7B7, false);

            int oy = bodyY + ph + 7;
            int hw = (bodyW - 6) / 2;
            int oh = 20;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Target", TARGET_GLOW_LABELS[gIdx], gIdx > 0, mouseX, mouseY, () -> { cfg.targetGlowEffect = cycle(TARGET_GLOWS, cfg.targetGlowEffect); cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Niebo 3D", cfg.auroraSky ? "ON" : "OFF", cfg.auroraSky, mouseX, mouseY, () -> { cfg.auroraSky = !cfg.auroraSky; cfg.save(); });
            oy += oh + 4;
            drawOptionCard(ctx, bodyX, oy, bodyW, oh, "Tło nieba", labelOf(SKY_BGS, SKY_BG_LABELS, cfg.skyBgStyle), true, mouseX, mouseY, () -> { cfg.skyBgStyle = cycle(SKY_BGS, cfg.skyBgStyle); cfg.save(); });
            oy += oh + 4;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Zorza", cfg.auroraEnabled ? "ON" : "OFF", cfg.auroraEnabled, mouseX, mouseY, () -> { cfg.auroraEnabled = !cfg.auroraEnabled; cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Kolor", labelOf(AURORA_STYLES, AURORA_LABELS, cfg.auroraStyle), false, mouseX, mouseY, () -> { cfg.auroraStyle = cycle(AURORA_STYLES, cfg.auroraStyle); cfg.save(); });
            oy += oh + 4;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Dziura", cfg.blackHoleEnabled ? "ON" : "OFF", cfg.blackHoleEnabled, mouseX, mouseY, () -> { cfg.blackHoleEnabled = !cfg.blackHoleEnabled; cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Styl", labelOf(BH_STYLES, BH_LABELS, cfg.blackHoleStyle), false, mouseX, mouseY, () -> { cfg.blackHoleStyle = cycle(BH_STYLES, cfg.blackHoleStyle); cfg.save(); });
            oy += oh + 4;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Chmury", cfg.hideClouds ? "Ukryte" : "Vanilla", cfg.hideClouds, mouseX, mouseY, () -> { cfg.hideClouds = !cfg.hideClouds; cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Moc", Math.round(cfg.auroraIntensity * 100f) + "%", false, mouseX, mouseY, () -> { float n = cfg.auroraIntensity + 0.2f; cfg.auroraIntensity = n > 1.45f ? 0.35f : n; cfg.save(); });
            oy += oh + 4;
            drawOptionCard(ctx, bodyX, oy, hw, oh, "Wysokość", String.format(Locale.ROOT, "%.0f", cfg.auroraHeight), false, mouseX, mouseY, () -> { float h = cfg.auroraHeight + 16f; cfg.auroraHeight = h > 110f ? 42f : h; cfg.save(); });
            drawOptionCard(ctx, bodyX + hw + 6, oy, hw, oh, "Prędkość", String.format(Locale.ROOT, "%.1fx", cfg.auroraSpeed), false, mouseX, mouseY, () -> { float sp = cfg.auroraSpeed + 0.4f; cfg.auroraSpeed = sp > 2.4f ? 0.4f : sp; cfg.save(); });
        } else if (page == 3) {
            int oh = 24;
            drawOptionCard(ctx, bodyX, bodyY, bodyW, oh, "Kosmetyki 3D", cfg.cosmeticsEnabled ? "ON" : "OFF", cfg.cosmeticsEnabled, mouseX, mouseY, () -> { cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled; cfg.save(); });
            drawOptionCard(ctx, bodyX, bodyY + 29, bodyW, oh, "Peleryna", cfg.capeId, !cfg.capeId.equals("none"), mouseX, mouseY, () -> { cfg.capeId = cycle(CAPES, cfg.capeId); cfg.save(); });
            drawOptionCard(ctx, bodyX, bodyY + 58, bodyW, oh, "Skrzydła", cfg.wings, !cfg.wings.equals("none"), mouseX, mouseY, () -> { cfg.wings = cycle(WINGS, cfg.wings); cfg.save(); });
            drawOptionCard(ctx, bodyX, bodyY + 87, bodyW, oh, "Aura", cfg.aura, !cfg.aura.equals("none"), mouseX, mouseY, () -> { cfg.aura = cycle(AURAS, cfg.aura); cfg.save(); });
            drawOptionCard(ctx, bodyX, bodyY + 116, bodyW, oh, "Nakrycie głowy", cfg.headAccessory, !cfg.headAccessory.equals("none"), mouseX, mouseY, () -> { cfg.headAccessory = cycle(HEADS, cfg.headAccessory); cfg.save(); });
        } else if (page == 4) {
            int oh = 24;
            drawOptionCard(ctx, bodyX, bodyY, bodyW, oh, "FPS Boost", cfg.fpsBoostEnabled ? "ON" : "OFF", cfg.fpsBoostEnabled, mouseX, mouseY, () -> { cfg.fpsBoostEnabled = !cfg.fpsBoostEnabled; cfg.save(); });
            drawOptionCard(ctx, bodyX, bodyY + 29, bodyW, oh, "Menu ESC", cfg.replaceEscMenu ? "Ametyst" : "Klasyczne", cfg.replaceEscMenu, mouseX, mouseY, () -> { cfg.replaceEscMenu = !cfg.replaceEscMenu; cfg.save(); });
            drawOptionCard(ctx, bodyX, bodyY + 58, bodyW, oh, "Animacje GUI", cfg.genieAnimations ? "ON" : "OFF", cfg.genieAnimations, mouseX, mouseY, () -> { cfg.genieAnimations = !cfg.genieAnimations; cfg.save(); });
            drawOptionCard(ctx, bodyX, bodyY + 87, bodyW, oh, "Przezroczystość", Math.round(cfg.guiOpacity * 100f) + "%", false, mouseX, mouseY, () -> cfg.cycleGuiOpacity());
            int hw = (bodyW - 6) / 2;
            drawOptionCard(ctx, bodyX, bodyY + 120, hw, 24, "Biblioteka modów", "Otwórz", false, mouseX, mouseY, () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); });
            drawOptionCard(ctx, bodyX + hw + 6, bodyY + 120, hw, 24, "Konta & Profil", "Otwórz", false, mouseX, mouseY, () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); });
        }
    }

    private boolean getModuleFlag(VoidClientConfig c, int i) {
        return switch (i) {
            case 0 -> c.showFps; case 1 -> c.showCoords; case 2 -> c.showKeystrokes; case 3 -> c.showPing;
            case 4 -> c.showClock; case 5 -> c.showArmor; case 6 -> c.showCps; case 7 -> c.showSprint;
            case 8 -> c.showZoom; case 9 -> c.showPotions; case 10 -> c.showBiome; case 11 -> c.showCrosshair;
            case 12 -> c.showCooldowns; case 13 -> c.showTargetHud; case 14 -> c.showPlaytime; case 15 -> c.showScoreboard;
            case 16 -> c.showArmorPercent; case 17 -> c.showSaturation; case 18 -> c.showNetherCoords; case 19 -> c.showMinFps;
            case 20 -> c.showDirection; case 21 -> c.showBps; case 22 -> c.showCombo; case 23 -> c.showReach;
            case 24 -> c.showHeldItem; case 25 -> c.showMemory; case 26 -> c.showDayCounter; case 27 -> c.showEntities;
            case 28 -> c.showServerIp; case 29 -> c.showTimeChanger; case 30 -> c.showHitColor; case 31 -> c.showHurtCam;
            case 32 -> c.showTntTimer; case 33 -> c.showPackDisplay; case 34 -> c.showStopwatch; case 35 -> c.showPingGraph;
            case 36 -> c.showFullbright; case 37 -> c.showLowFire; case 38 -> c.chatClean; default -> c.jumpCirclesEnabled;
        };
    }

    private void setModuleFlag(VoidClientConfig c, int i, boolean v) {
        switch (i) {
            case 0 -> c.showFps = v; case 1 -> c.showCoords = v; case 2 -> c.showKeystrokes = v; case 3 -> c.showPing = v;
            case 4 -> c.showClock = v; case 5 -> c.showArmor = v; case 6 -> c.showCps = v; case 7 -> c.showSprint = v;
            case 8 -> c.showZoom = v; case 9 -> c.showPotions = v; case 10 -> c.showBiome = v; case 11 -> c.showCrosshair = v;
            case 12 -> c.showCooldowns = v; case 13 -> c.showTargetHud = v; case 14 -> c.showPlaytime = v; case 15 -> c.showScoreboard = v;
            case 16 -> c.showArmorPercent = v; case 17 -> c.showSaturation = v; case 18 -> c.showNetherCoords = v; case 19 -> c.showMinFps = v;
            case 20 -> c.showDirection = v; case 21 -> c.showBps = v; case 22 -> c.showCombo = v; case 23 -> c.showReach = v;
            case 24 -> c.showHeldItem = v; case 25 -> c.showMemory = v; case 26 -> c.showDayCounter = v; case 27 -> c.showEntities = v;
            case 28 -> c.showServerIp = v; case 29 -> c.showTimeChanger = v; case 30 -> c.showHitColor = v; case 31 -> c.showHurtCam = v;
            case 32 -> c.showTntTimer = v; case 33 -> c.showPackDisplay = v; case 34 -> c.showStopwatch = v; case 35 -> c.showPingGraph = v;
            case 36 -> c.showFullbright = v; case 37 -> c.showLowFire = v; case 38 -> c.chatClean = v; default -> c.jumpCirclesEnabled = v;
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
