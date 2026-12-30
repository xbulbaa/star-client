package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.cosmetics.VoidCosmeticsManager;
import gg.voidclient.hud.VoidHudRenderer;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import gg.voidclient.screen.VoidWidgets.Void3DToggleCard;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Full Lunar-style VOID CLIENT Right Shift Dashboard with 5 tabs:
 *  0. Moduły     - 26 toggleable modules with live search, categories & smooth scrolling
 *  1. Scoreboard - Editable server sidebar (ANARCHIA.GG live preview, hide red numbers 1..10, style, lines)
 *  2. Kosmetyki  - Live in-game picker for Capes, Head accessories, Wings & Auras
 *  3. Celownik   - Live crosshair preview, style/color, Zoom factor, Fullbright, Low Fire, Clean Chat
 *  4. Wygląd     - Accent themes, HUD glass bg, Snap, Keystrokes LPM/PPM, FPS Boost & shortcuts
 */
public final class VoidHudModulesScreen extends Screen {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] TAB_NAMES = { "Moduły", "Scoreboard", "Kosmetyki", "Celownik", "Wygląd" };
    private static final String[] CAT_NAMES = { "Wszystkie", "HUD", "PvP", "Narzędzia" };
    private static final String[] SB_STYLES = { "Void Glass", "Klasyczny", "Bez tła", "Lekki" };
    private static final String[] SB_ACCENTS = { "Cyan", "Fiolet", "Złoty", "Zielony", "Różowy", "Biały" };
    private static final String[] CH_STYLES = { "Krzyż+", "Kropka", "Kółko", "Pełny+", "Strzałka" };
    private static final String[] CH_COLORS = { "Cyan", "Biały", "Zielony", "Czerwony", "Złoty", "Różowy" };
    private static final String[] THEMES = { "Ice Cyan", "Nebula", "Solar Gold", "Emerald", "Crimson" };

    private static final int CAT_ALL = 0;
    private static final int CAT_HUD = 1;
    private static final int CAT_PVP = 2;
    private static final int CAT_TOOLS = 3;

    private final @Nullable Screen parent;

    private int activeTab = 0;
    private int activeCat = CAT_ALL;
    private String query = "";
    private boolean searchFocused = false;
    private int scrollPx = 0;
    // 0 = none, 1 = zoom, 2 = sprint, 3 = menu
    private int listeningBind = 0;

    // Layout bounds
    private int panelX, panelY, panelW, panelH;
    private int contentX, contentY, contentW, contentH;
    private int searchX, searchY, searchW, searchH;
    private int gridCols = 4;
    private int gridCardW = 100;
    private int gridCardH = 30;
    private int gridGapX = 7;
    private int gridGapY = 7;

    private final List<ModuleDef> allModules = new ArrayList<>();
    private final List<ModuleDef> filteredModules = new ArrayList<>();

    private record ModuleDef(
        String label,
        String hudId,
        String keywords,
        int iconId,
        int category,
        BooleanSupplier getter,
        Consumer<Boolean> setter
    ) {}

    public VoidHudModulesScreen(@Nullable Screen parent) {
        super(Text.literal("VOID · Panel Modułów"));
        this.parent = parent;
    }

    private void buildModuleDefs() {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        allModules.clear();
        // HUD
        allModules.add(new ModuleDef("FPS", "fps", "fps klatki licznik", VoidWidgets.ICON_FPS, CAT_HUD, () -> cfg.showFps, v -> { cfg.showFps = v; cfg.save(); }));
        allModules.add(new ModuleDef("XYZ", "coords", "coords koordynaty pozycja xyz", VoidWidgets.ICON_XYZ, CAT_HUD, () -> cfg.showCoords, v -> { cfg.showCoords = v; cfg.save(); }));
        allModules.add(new ModuleDef("Keystrokes", "keystrokes", "wasd klawisze keystrokes", VoidWidgets.ICON_KEYS, CAT_HUD, () -> cfg.showKeystrokes, v -> { cfg.showKeystrokes = v; cfg.save(); }));
        allModules.add(new ModuleDef("LPM/PPM+", "keystrokes", "keystrokes spacja cps mysz", VoidWidgets.ICON_KEYS, CAT_HUD, () -> cfg.showKeystrokesExtra, v -> { cfg.showKeystrokesExtra = v; cfg.save(); }));
        allModules.add(new ModuleDef("Ping", "ping", "ping ms opoznienie latency", VoidWidgets.ICON_PING, CAT_HUD, () -> cfg.showPing, v -> { cfg.showPing = v; cfg.save(); }));
        allModules.add(new ModuleDef("Zegar", "clock", "clock czas godzina zegar", VoidWidgets.ICON_CLOCK, CAT_HUD, () -> cfg.showClock, v -> { cfg.showClock = v; cfg.save(); }));
        allModules.add(new ModuleDef("Pancerz", "armor", "armor zbroja wytrzymalosc", VoidWidgets.ICON_ARMOR, CAT_HUD, () -> cfg.showArmor, v -> { cfg.showArmor = v; cfg.save(); }));
        allModules.add(new ModuleDef("Biom", "biome", "biome biom teren", VoidWidgets.ICON_BIOME, CAT_HUD, () -> cfg.showBiome, v -> { cfg.showBiome = v; cfg.save(); }));
        allModules.add(new ModuleDef("Kompas", "direction", "direction kierunek yaw kompas", VoidWidgets.ICON_XYZ, CAT_HUD, () -> cfg.showDirection, v -> { cfg.showDirection = v; cfg.save(); }));
        allModules.add(new ModuleDef("BPS", "bps", "speed predkosc bps bloki", VoidWidgets.ICON_SPRINT, CAT_HUD, () -> cfg.showBps, v -> { cfg.showBps = v; cfg.save(); }));
        allModules.add(new ModuleDef("Przedmiot", "helditem", "held item reka narzedzie", VoidWidgets.ICON_ARMOR, CAT_HUD, () -> cfg.showHeldItem, v -> { cfg.showHeldItem = v; cfg.save(); }));
        allModules.add(new ModuleDef("RAM", "memory", "memory pamiec ram zuzycie", VoidWidgets.ICON_FPS, CAT_HUD, () -> cfg.showMemory, v -> { cfg.showMemory = v; cfg.save(); }));
        allModules.add(new ModuleDef("Dzień", "day", "day dzien swiat", VoidWidgets.ICON_CLOCK, CAT_HUD, () -> cfg.showDayCounter, v -> { cfg.showDayCounter = v; cfg.save(); }));
        allModules.add(new ModuleDef("Enty", "entities", "entities byty moby gracze", VoidWidgets.ICON_GRID, CAT_HUD, () -> cfg.showEntities, v -> { cfg.showEntities = v; cfg.save(); }));
        allModules.add(new ModuleDef("IP serwera", "serverip", "server ip adres serwer", VoidWidgets.ICON_GLOBE, CAT_HUD, () -> cfg.showServerIp, v -> { cfg.showServerIp = v; cfg.save(); }));
        allModules.add(new ModuleDef("Scoreboard", "scoreboard", "sidebar tablica anarchia serwer", VoidWidgets.ICON_GRID, CAT_HUD, () -> cfg.showScoreboard, v -> { cfg.showScoreboard = v; cfg.save(); }));

        // PvP
        allModules.add(new ModuleDef("CPS", "cps", "cps klikniecia pvp", VoidWidgets.ICON_CPS, CAT_PVP, () -> cfg.showCps, v -> { cfg.showCps = v; cfg.save(); }));
        allModules.add(new ModuleDef("Combo", "combo", "combo hit seria pvp", VoidWidgets.ICON_CPS, CAT_PVP, () -> cfg.showCombo, v -> { cfg.showCombo = v; cfg.save(); }));
        allModules.add(new ModuleDef("Reach", "reach", "reach zasieg hit dystans pvp", VoidWidgets.ICON_CROSSHAIR, CAT_PVP, () -> cfg.showReach, v -> { cfg.showReach = v; cfg.save(); }));
        allModules.add(new ModuleDef("Celownik+", "", "crosshair celownik pvp", VoidWidgets.ICON_CROSSHAIR, CAT_PVP, () -> cfg.showCrosshair, v -> { cfg.showCrosshair = v; cfg.save(); }));
        allModules.add(new ModuleDef("Sprint", "sprint", "autosprint toggle sprint g", VoidWidgets.ICON_SPRINT, CAT_PVP, () -> cfg.showSprint, v -> { cfg.showSprint = v; cfg.save(); }));
        allModules.add(new ModuleDef("Potki", "potions", "potki potion efekty mikstury prawy dolny", VoidWidgets.ICON_POTIONS, CAT_PVP, () -> cfg.showPotions, v -> { cfg.showPotions = v; cfg.save(); }));
        allModules.add(new ModuleDef("Niski ogień", "", "low fire ogien pvp", VoidWidgets.ICON_POWER, CAT_PVP, () -> cfg.showLowFire, v -> { cfg.showLowFire = v; cfg.save(); }));

        // Tools / Narzędzia
        allModules.add(new ModuleDef("Zoom (" + VoidClientMod.formatKeyLabel(cfg.zoomKeyCode, cfg.zoomKeyMouse) + ")", "zoom", "zoom optifine przyblizenie c bind", VoidWidgets.ICON_ZOOM, CAT_TOOLS, () -> cfg.showZoom, v -> { cfg.showZoom = v; cfg.save(); }));
        allModules.add(new ModuleDef("Jasność+", "", "fullbright noc gamma swiatlo", VoidWidgets.ICON_CLOCK, CAT_TOOLS, () -> cfg.showFullbright, v -> { cfg.showFullbright = v; cfg.save(); }));
        allModules.add(new ModuleDef("Kosmetyki", "", "cape pelerynka czapka skrzydla aura", VoidWidgets.ICON_USER, CAT_TOOLS, () -> cfg.cosmeticsEnabled, v -> { cfg.cosmeticsEnabled = v; cfg.save(); }));
        allModules.add(new ModuleDef("Czysty czat", "", "chat czat clean", VoidWidgets.ICON_KEYS, CAT_TOOLS, () -> cfg.chatClean, v -> { cfg.chatClean = v; cfg.save(); }));
        allModules.add(new ModuleDef("Tło HUD", "", "hud glass tlo panel", VoidWidgets.ICON_GRID, CAT_TOOLS, () -> cfg.showHudBg, v -> { cfg.showHudBg = v; cfg.save(); }));
        allModules.add(new ModuleDef("FPS Boost", "", "fps boost optymalizacja wydajnosc", VoidWidgets.ICON_FPS, CAT_TOOLS, () -> cfg.fpsBoostEnabled, v -> { cfg.fpsBoostEnabled = v; cfg.save(); }));
    }

    private void filterModules() {
        filteredModules.clear();
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (ModuleDef m : allModules) {
            if (activeCat != CAT_ALL && m.category != activeCat) continue;
            if (q.isEmpty()
                || m.label.toLowerCase(Locale.ROOT).contains(q)
                || m.keywords.contains(q)) {
                filteredModules.add(m);
            }
        }
        clampScroll();
    }

    private void clampScroll() {
        int rows = (filteredModules.size() + gridCols - 1) / gridCols;
        int totalH = rows * (gridCardH + gridGapY);
        int maxScroll = Math.max(0, totalH - contentH);
        scrollPx = Math.max(0, Math.min(maxScroll, scrollPx));
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        buildModuleDefs();
        VoidClientConfig cfg = VoidClientMod.CONFIG;

        int padX = this.width < 480 ? 8 : 18;
        int padY = this.height < 260 ? 8 : 14;
        panelW = Math.min(620, Math.max(300, this.width - padX * 2));
        panelH = Math.min(340, Math.max(200, this.height - padY * 2 - 18));
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(18, (this.height - panelH) / 2 + 4);

        // Top 5 tab buttons
        int tabGap = this.width < 480 ? 4 : 6;
        int tabAreaW = panelW - 16;
        int tabW = (tabAreaW - tabGap * (TAB_NAMES.length - 1)) / TAB_NAMES.length;
        int tabY = panelY + 24;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int idx = i;
            addDrawableChild(new Void3DButton(
                panelX + 8 + i * (tabW + tabGap),
                tabY,
                tabW,
                19,
                Text.literal(TAB_NAMES[i]),
                activeTab == i ? Style.PRIMARY : Style.GLASS,
                i * 0.25f,
                () -> {
                    activeTab = idx;
                    searchFocused = false;
                    listeningBind = 0;
                    scrollPx = 0;
                    init();
                }
            ));
        }

        // Bottom dock (4 quick actions)
        int footY = panelY + panelH - 28;
        int dGap = this.width < 480 ? 4 : 6;
        int dAreaW = panelW - 16;
        int dW = (dAreaW - dGap * 3) / 4;
        addDrawableChild(new Void3DButton(
            panelX + 8, footY, dW, 20,
            Text.literal(this.width < 460 ? "HUD" : "Edytuj HUD"),
            Style.GLASS, 0.2f, VoidWidgets.ICON_XYZ,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudEditorScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            panelX + 8 + (dW + dGap), footY, dW, 20,
            Text.literal("Mod Menu"),
            Style.GLASS, 0.5f, VoidWidgets.ICON_GRID,
            () -> {
                if (!VoidIntegrations.openNativeModMenu(this.client, this) && this.client != null) {
                    this.client.setScreen(new VoidModsScreen(this));
                }
            }
        ));
        addDrawableChild(new Void3DButton(
            panelX + 8 + (dW + dGap) * 2, footY, dW, 20,
            Text.literal(this.width < 460 ? "Konta" : "Konta (IAS)"),
            Style.GLASS, 0.8f, VoidWidgets.ICON_USER,
            () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); }
        ));
        addDrawableChild(new Void3DButton(
            panelX + 8 + (dW + dGap) * 3, footY, dW, 20,
            Text.literal("Gotowe"),
            Style.PRIMARY, 1.1f,
            this::close
        ));

        // Inner content area
        contentX = panelX + 10;
        contentY = tabY + 26;
        contentW = panelW - 20;
        contentH = Math.max(70, footY - contentY - 6);

        if (activeTab == 0) {
            initModulesTab();
        } else if (activeTab == 1) {
            initScoreboardTab(cfg);
        } else if (activeTab == 2) {
            initCosmeticsTab(cfg);
        } else if (activeTab == 3) {
            initCrosshairTab(cfg);
        } else {
            initAppearanceTab(cfg);
        }
    }

    private void initModulesTab() {
        boolean narrow = contentW < 360;
        int rowY = contentY;
        searchX = contentX;
        searchY = rowY;
        searchH = 19;
        int catsW = narrow ? 168 : 210;
        searchW = Math.max(90, contentW - catsW - 8);

        int catGap = 4;
        int catW = (catsW - catGap * (CAT_NAMES.length - 1)) / CAT_NAMES.length;
        int cx = searchX + searchW + 8;
        for (int i = 0; i < CAT_NAMES.length; i++) {
            final int ci = i;
            String label = narrow && i == 0 ? "All" : (narrow && i == 3 ? "Inne" : CAT_NAMES[i]);
            addDrawableChild(new Void3DButton(
                cx + i * (catW + catGap),
                rowY,
                catW,
                19,
                Text.literal(label),
                activeCat == i ? Style.PRIMARY : Style.GLASS,
                i * 0.2f,
                () -> {
                    activeCat = ci;
                    scrollPx = 0;
                    filterModules();
                    init();
                }
            ));
        }

        contentY = rowY + 25;
        contentH = Math.max(50, (panelY + panelH - 46) - contentY);

        gridCols = contentW >= 460 ? 4 : (contentW >= 320 ? 3 : 2);
        gridGapX = 7;
        gridGapY = 7;
        gridCardW = Math.max(70, (contentW - 8 - (gridCols - 1) * gridGapX) / gridCols);
        gridCardH = contentH < 110 ? 25 : 28;
        filterModules();
    }

    private void initScoreboardTab(VoidClientConfig cfg) {
        boolean wide = contentW >= 390;
        int gap = 8;
        int leftW = wide ? (int) (contentW * 0.56f) : contentW;
        int cols = 2;
        int cGap = 6;
        int btnW = (leftW - cGap) / cols;
        int btnH = 22;
        int y = contentY + 2;
        int step = Math.min(28, Math.max(24, contentH / 5));

        addDrawableChild(new Void3DToggleCard(contentX, y, btnW, btnH, "Scoreboard", VoidWidgets.ICON_GRID, 0.1f, () -> cfg.showScoreboard, v -> { cfg.showScoreboard = v; cfg.save(); }));
        addDrawableChild(new Void3DToggleCard(contentX + btnW + cGap, y, btnW, btnH, "Ukryj liczby", VoidWidgets.ICON_FPS, 0.3f, () -> cfg.scoreboardHideNumbers, v -> { cfg.scoreboardHideNumbers = v; cfg.save(); }));
        y += step;

        addDrawableChild(new Void3DToggleCard(contentX, y, btnW, btnH, "Ukryj tytuł", VoidWidgets.ICON_KEYS, 0.5f, () -> cfg.scoreboardHideTitle, v -> { cfg.scoreboardHideTitle = v; cfg.save(); }));
        addDrawableChild(new Void3DToggleCard(contentX + btnW + cGap, y, btnW, btnH, "Cień tekstu", VoidWidgets.ICON_CLOCK, 0.7f, () -> cfg.scoreboardTextShadow, v -> { cfg.scoreboardTextShadow = v; cfg.save(); }));
        y += step;

        addDrawableChild(new Void3DToggleCard(contentX, y, btnW, btnH, "Do lewej", VoidWidgets.ICON_XYZ, 0.9f, () -> cfg.scoreboardAlignLeft, v -> { cfg.scoreboardAlignLeft = v; cfg.save(); }));
        addDrawableChild(new Void3DButton(
            contentX + btnW + cGap, y, btnW, btnH,
            Text.literal("Max linii: " + cfg.scoreboardMaxLines),
            Style.GLASS, 1.1f,
            () -> {
                cfg.scoreboardMaxLines = cfg.scoreboardMaxLines >= 15 ? 3 : cfg.scoreboardMaxLines + 1;
                cfg.save();
                init();
            }
        ));
        y += step;

        addDrawableChild(new Void3DButton(
            contentX, y, btnW, btnH,
            Text.literal("Styl: " + SB_STYLES[cfg.scoreboardStyle % SB_STYLES.length]),
            Style.GLASS, 1.3f,
            () -> {
                cfg.scoreboardStyle = (cfg.scoreboardStyle + 1) % SB_STYLES.length;
                cfg.save();
                init();
            }
        ));
        addDrawableChild(new Void3DButton(
            contentX + btnW + cGap, y, btnW, btnH,
            Text.literal("Ramka: " + SB_ACCENTS[cfg.scoreboardAccent % SB_ACCENTS.length]),
            Style.GLASS, 1.5f,
            () -> {
                cfg.scoreboardAccent = (cfg.scoreboardAccent + 1) % SB_ACCENTS.length;
                cfg.save();
                init();
            }
        ));
        y += step + 2;

        int sbOpW = Math.min(82, Math.max(60, leftW / 3));
        int moveW = leftW - sbOpW - cGap;
        addDrawableChild(new Void3DButton(
            contentX, y, moveW, 22,
            Text.literal(moveW < 150 ? "Przenieś / Skaluj" : "Przenieś Scoreboard"),
            Style.PRIMARY, 1.7f, VoidWidgets.ICON_XYZ,
            () -> { if (this.client != null) this.client.setScreen(new VoidHudEditorScreen(this)); }
        ));
        int sbOpPct = Math.round(cfg.getHudOpacity("scoreboard") * 100f);
        addDrawableChild(new Void3DButton(
            contentX + moveW + cGap, y, sbOpW, 22,
            Text.literal("Tło: " + sbOpPct + "%"),
            Style.GLASS, 1.85f,
            () -> {
                cfg.cycleHudOpacity("scoreboard");
                init();
            }
        ));
        // Keep preview area computed dynamically in render()
        if (!wide) {
            // nothing extra needed; preview renders neatly if height allows
            voidNoop(gap);
        }
    }

    private void initCosmeticsTab(VoidClientConfig cfg) {
        int colGap = 8;
        int cardW = Math.min(260, (contentW - colGap) / 2);
        int rx = contentX + (contentW - (cardW * 2 + colGap)) / 2;
        int rowH = 26;
        int step = Math.min(34, Math.max(28, (contentH - 22) / 3));
        int y = contentY + 4;

        addDrawableChild(new Void3DToggleCard(
            rx, y, cardW * 2 + colGap, 24,
            "Kosmetyki w grze (pelerynka, czapka, skrzydła, aura)",
            VoidWidgets.ICON_USER, 0.1f,
            () -> cfg.cosmeticsEnabled,
            v -> { cfg.cosmeticsEnabled = v; cfg.save(); }
        ));
        y += step;

        addDrawableChild(new Void3DButton(
            rx, y, cardW, rowH,
            Text.literal("Pelerynka: " + VoidCosmeticsManager.capeDisplayName(cfg.capeId)),
            Style.GLASS, 0.3f, VoidWidgets.ICON_ARMOR,
            () -> {
                cfg.capeId = nextInArray(VoidCosmeticsManager.CAPE_IDS, cfg.capeId);
                cfg.save();
                init();
            }
        ));
        addDrawableChild(new Void3DButton(
            rx + cardW + colGap, y, cardW, rowH,
            Text.literal("Czapka: " + VoidCosmeticsManager.headDisplayName(cfg.headAccessory)),
            Style.GLASS, 0.5f, VoidWidgets.ICON_USER,
            () -> {
                cfg.headAccessory = nextInArray(VoidCosmeticsManager.HEAD_IDS, cfg.headAccessory);
                cfg.save();
                init();
            }
        ));
        y += step;

        addDrawableChild(new Void3DButton(
            rx, y, cardW, rowH,
            Text.literal("Skrzydła: " + VoidCosmeticsManager.wingsDisplayName(cfg.wings)),
            Style.GLASS, 0.7f, VoidWidgets.ICON_SPRINT,
            () -> {
                cfg.wings = nextInArray(VoidCosmeticsManager.WINGS_IDS, cfg.wings);
                cfg.save();
                init();
            }
        ));
        addDrawableChild(new Void3DButton(
            rx + cardW + colGap, y, cardW, rowH,
            Text.literal("Aura: " + VoidCosmeticsManager.auraDisplayName(cfg.aura)),
            Style.GLASS, 0.9f, VoidWidgets.ICON_POTIONS,
            () -> {
                cfg.aura = nextInArray(VoidCosmeticsManager.AURA_IDS, cfg.aura);
                cfg.save();
                init();
            }
        ));
    }

    private void initCrosshairTab(VoidClientConfig cfg) {
        boolean wide = contentW >= 360;
        int prevW = wide ? Math.min(130, contentW / 3) : 0;
        int ctrlW = wide ? contentW - prevW - 10 : contentW;
        int cols = 2;
        int cGap = 6;
        int bw = (ctrlW - cGap) / cols;
        int bh = 23;
        int y = contentY + 4;
        int step = Math.min(31, Math.max(26, contentH / 4));

        addDrawableChild(new Void3DToggleCard(contentX, y, bw, bh, "Celownik+", VoidWidgets.ICON_CROSSHAIR, 0.1f, () -> cfg.showCrosshair, v -> { cfg.showCrosshair = v; cfg.save(); }));
        addDrawableChild(new Void3DButton(
            contentX + bw + cGap, y, bw, bh,
            Text.literal("Zoom: " + cfg.zoomFactor + "x"),
            Style.GLASS, 0.3f, VoidWidgets.ICON_ZOOM,
            () -> {
                cfg.zoomFactor = cfg.zoomFactor >= 6 ? 2 : cfg.zoomFactor + 1;
                cfg.save();
                init();
            }
        ));
        y += step;

        addDrawableChild(new Void3DButton(
            contentX, y, bw, bh,
            Text.literal("Styl: " + CH_STYLES[cfg.crosshairStyle % CH_STYLES.length]),
            Style.GLASS, 0.5f,
            () -> {
                cfg.crosshairStyle = (cfg.crosshairStyle + 1) % CH_STYLES.length;
                cfg.save();
                init();
            }
        ));
        addDrawableChild(new Void3DButton(
            contentX + bw + cGap, y, bw, bh,
            Text.literal("Kolor: " + CH_COLORS[cfg.crosshairColor % CH_COLORS.length]),
            Style.GLASS, 0.7f,
            () -> {
                cfg.crosshairColor = (cfg.crosshairColor + 1) % CH_COLORS.length;
                cfg.save();
                init();
            }
        ));
        y += step;

        addDrawableChild(new Void3DToggleCard(contentX, y, bw, bh, "Jasność+", VoidWidgets.ICON_CLOCK, 0.9f, () -> cfg.showFullbright, v -> { cfg.showFullbright = v; cfg.save(); }));
        addDrawableChild(new Void3DToggleCard(contentX + bw + cGap, y, bw, bh, "Niski ogień", VoidWidgets.ICON_POWER, 1.1f, () -> cfg.showLowFire, v -> { cfg.showLowFire = v; cfg.save(); }));
        y += step;

        addDrawableChild(new Void3DToggleCard(contentX, y, bw, bh, "Czysty czat", VoidWidgets.ICON_KEYS, 1.3f, () -> cfg.chatClean, v -> { cfg.chatClean = v; cfg.save(); }));
        String zBindTxt = listeningBind == 1 ? "Naciśnij klawisz..." : ("Bind Zoom: " + VoidClientMod.formatKeyLabel(cfg.zoomKeyCode, cfg.zoomKeyMouse));
        addDrawableChild(new Void3DButton(
            contentX + bw + cGap, y, bw, bh,
            Text.literal(zBindTxt),
            listeningBind == 1 ? Style.PRIMARY : Style.GLASS, 1.5f, VoidWidgets.ICON_ZOOM,
            () -> {
                listeningBind = (listeningBind == 1) ? 0 : 1;
                init();
            }
        ));
    }

    private void initAppearanceTab(VoidClientConfig cfg) {
        int colGap = 8;
        int bw = (contentW - colGap) / 2;
        int bh = 20;
        int y = contentY + 1;
        int step = Math.min(25, Math.max(22, (contentH - 22) / 5));

        addDrawableChild(new Void3DButton(
            contentX, y, bw, bh,
            Text.literal("Motyw: " + THEMES[cfg.accentTheme % THEMES.length]),
            Style.PRIMARY, 0.1f,
            () -> {
                cfg.accentTheme = (cfg.accentTheme + 1) % THEMES.length;
                cfg.save();
                init();
            }
        ));
        addDrawableChild(new Void3DToggleCard(contentX + bw + colGap, y, bw, bh, "Tło HUD (Glass)", VoidWidgets.ICON_GRID, 0.3f, () -> cfg.showHudBg, v -> { cfg.showHudBg = v; cfg.save(); }));
        y += step;

        addDrawableChild(new Void3DToggleCard(contentX, y, bw, bh, "Magnes (Snap)", VoidWidgets.ICON_XYZ, 0.5f, () -> cfg.snapEnabled, v -> { cfg.snapEnabled = v; cfg.save(); }));
        addDrawableChild(new Void3DToggleCard(contentX + bw + colGap, y, bw, bh, "LPM/PPM Keys", VoidWidgets.ICON_KEYS, 0.7f, () -> cfg.showKeystrokesExtra, v -> { cfg.showKeystrokesExtra = v; cfg.save(); }));
        y += step;

        addDrawableChild(new Void3DToggleCard(contentX, y, bw, bh, "FPS Boost", VoidWidgets.ICON_FPS, 0.9f, () -> cfg.fpsBoostEnabled, v -> { cfg.fpsBoostEnabled = v; cfg.save(); }));
        addDrawableChild(new Void3DButton(
            contentX + bw + colGap, y, bw, bh,
            Text.literal("Reset układu HUD"),
            Style.DANGER, 1.1f,
            () -> { cfg.resetHudLayout(); }
        ));
        y += step;

        // Rebindable keybinds row
        int bGap = 6;
        int bindW = (contentW - bGap * 2) / 3;
        addDrawableChild(new Void3DButton(
            contentX, y, bindW, bh,
            Text.literal(listeningBind == 1 ? "Zoom: [...]" : ("Zoom: " + VoidClientMod.formatKeyLabel(cfg.zoomKeyCode, cfg.zoomKeyMouse))),
            listeningBind == 1 ? Style.PRIMARY : Style.GLASS, 1.2f, VoidWidgets.ICON_ZOOM,
            () -> { listeningBind = (listeningBind == 1) ? 0 : 1; init(); }
        ));
        addDrawableChild(new Void3DButton(
            contentX + bindW + bGap, y, bindW, bh,
            Text.literal(listeningBind == 2 ? "Sprint: [...]" : ("Sprint: " + VoidClientMod.formatKeyLabel(cfg.sprintKeyCode, cfg.sprintKeyMouse))),
            listeningBind == 2 ? Style.PRIMARY : Style.GLASS, 1.35f, VoidWidgets.ICON_SPRINT,
            () -> { listeningBind = (listeningBind == 2) ? 0 : 2; init(); }
        ));
        addDrawableChild(new Void3DButton(
            contentX + (bindW + bGap) * 2, y, bindW, bh,
            Text.literal(listeningBind == 3 ? "Menu: [...]" : ("Menu: " + VoidClientMod.formatKeyLabel(cfg.menuKeyCode, false))),
            listeningBind == 3 ? Style.PRIMARY : Style.GLASS, 1.5f, VoidWidgets.ICON_KEYS,
            () -> { listeningBind = (listeningBind == 3) ? 0 : 3; init(); }
        ));
        y += step;

        // Global transparency controls for GUI panels & all HUD modules
        int guiPct = Math.round(cfg.guiOpacity * 100f);
        addDrawableChild(new Void3DButton(
            contentX, y, bw, bh,
            Text.literal("GUI przezrocz.: " + guiPct + "%"),
            Style.GLASS, 1.65f,
            () -> { cfg.cycleGuiOpacity(); init(); }
        ));
        int hudPct = Math.round(cfg.getHudOpacity("fps") * 100f);
        addDrawableChild(new Void3DButton(
            contentX + bw + colGap, y, bw, bh,
            Text.literal("Wszystkie HUD: " + hudPct + "%"),
            Style.GLASS, 1.8f,
            () -> {
                float cur = cfg.getHudOpacity("fps");
                float next = cur > 0.85f ? 0.7f : (cur > 0.55f ? 0.4f : (cur > 0.25f ? 0.2f : (cur > 0.05f ? 0.0f : 1.0f)));
                cfg.setAllHudOpacity(next);
                init();
            }
        ));
    }

    private static String nextInArray(String[] arr, String current) {
        for (int i = 0; i < arr.length; i++) {
            if (arr[i].equals(current)) {
                return arr[(i + 1) % arr.length];
            }
        }
        return arr[0];
    }

    private static void voidNoop(int ignored) {}

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (listeningBind != 0 && button >= 2) {
            // Allow binding side mouse buttons (M3/M4/M5) for Zoom / Sprint
            if (listeningBind == 1) {
                VoidClientMod.CONFIG.zoomKeyCode = button;
                VoidClientMod.CONFIG.zoomKeyMouse = true;
            } else if (listeningBind == 2) {
                VoidClientMod.CONFIG.sprintKeyCode = button;
                VoidClientMod.CONFIG.sprintKeyMouse = true;
            }
            listeningBind = 0;
            VoidClientMod.applyKeybinds();
            init();
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if ((button == 0 || button == 1) && activeTab == 0) {
            if (button == 0 && mouseX >= searchX && mouseX <= searchX + searchW && mouseY >= searchY && mouseY <= searchY + searchH) {
                searchFocused = true;
                return true;
            }
            if (button == 0) searchFocused = false;
            if (mouseX >= contentX && mouseX <= contentX + contentW && mouseY >= contentY && mouseY <= contentY + contentH) {
                int relX = (int) mouseX - contentX;
                int relY = (int) mouseY - contentY + scrollPx;
                int col = relX / (gridCardW + gridGapX);
                int row = relY / (gridCardH + gridGapY);
                if (col >= 0 && col < gridCols && row >= 0) {
                    int localX = relX - col * (gridCardW + gridGapX);
                    int localY = relY - row * (gridCardH + gridGapY);
                    if (localX <= gridCardW && localY <= gridCardH) {
                        int idx = row * gridCols + col;
                        if (idx >= 0 && idx < filteredModules.size()) {
                            ModuleDef m = filteredModules.get(idx);
                            if (button == 0) {
                                m.setter.accept(!m.getter.getAsBoolean());
                            } else if (!m.hudId.isEmpty()) {
                                VoidClientMod.CONFIG.cycleHudOpacity(m.hudId);
                            } else {
                                VoidClientMod.CONFIG.cycleGuiOpacity();
                            }
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (activeTab == 0 && mouseX >= contentX && mouseX <= contentX + contentW && mouseY >= contentY && mouseY <= contentY + contentH) {
            scrollPx -= (int) Math.round(verticalAmount * 24.0);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (activeTab == 0 && searchFocused && chr >= 32 && chr != 127 && query.length() < 32) {
            query += chr;
            scrollPx = 0;
            filterModules();
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningBind != 0) {
            VoidClientConfig cfg = VoidClientMod.CONFIG;
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                listeningBind = 0;
                init();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE) {
                if (listeningBind == 1) { cfg.zoomKeyCode = GLFW.GLFW_KEY_C; cfg.zoomKeyMouse = false; }
                else if (listeningBind == 2) { cfg.sprintKeyCode = GLFW.GLFW_KEY_G; cfg.sprintKeyMouse = false; }
                else if (listeningBind == 3) { cfg.menuKeyCode = GLFW.GLFW_KEY_RIGHT_SHIFT; }
            } else {
                if (listeningBind == 1) { cfg.zoomKeyCode = keyCode; cfg.zoomKeyMouse = false; }
                else if (listeningBind == 2) { cfg.sprintKeyCode = keyCode; cfg.sprintKeyMouse = false; }
                else if (listeningBind == 3) { cfg.menuKeyCode = keyCode; }
            }
            listeningBind = 0;
            VoidClientMod.applyKeybinds();
            init();
            return true;
        }
        if (VoidClientMod.matchesMenuKey(keyCode)) {
            this.close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && activeTab == 0 && searchFocused && !query.isEmpty()) {
            query = "";
            scrollPx = 0;
            filterModules();
            return true;
        }
        if (activeTab == 0 && searchFocused && keyCode == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            scrollPx = 0;
            filterModules();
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
        ctx.fillGradient(0, 0, this.width, this.height, 0x72020612, 0xAE02050D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int accent = cfg.getAccentColor();
        int rim = (0x99 << 24) | (accent & 0x00FFFFFF);
        int halo = (0x24 << 24) | (accent & 0x00FFFFFF);

        // Main obsidian glass shell
        VoidWidgets.drawGlassPanelAlpha(ctx, panelX, panelY, panelW, panelH, 0xD8081426, 0xEC030711, VoidWidgets.VOID_EXTRUDE, rim, halo, 3, true, cfg.guiOpacity);

        // Header line inside panel
        String heading = "VOID  ·  Panel Modułów";
        VoidWidgets.drawScaledText(ctx, this.textRenderer, heading, panelX + 10, panelY + 8, 1.05f, 0xFFFFFFFF, true);
        String badge = VoidClientMod.formatKeyLabel(cfg.menuKeyCode, false);
        int bw = this.textRenderer.getWidth(badge) + 12;
        VoidWidgets.drawKeycapBadge(ctx, this.textRenderer, panelX + panelW - bw - 8, panelY + 5, badge);
        if (this.client != null) {
            String stats = this.client.getCurrentFps() + " FPS  ·  " + LocalTime.now().format(CLOCK_FMT);
            int sw = this.textRenderer.getWidth(stats);
            if (panelX + 165 < panelX + panelW - bw - sw - 20) {
                ctx.drawText(this.textRenderer, stats, panelX + panelW - bw - sw - 16, panelY + 9, cfg.getAccentLightColor(), false);
            }
        }

        // Render tab widgets
        super.render(ctx, mouseX, mouseY, delta);

        // Tab-specific custom visuals
        if (activeTab == 0) {
            renderModulesTabContent(ctx, cfg, mouseX, mouseY);
        } else if (activeTab == 1) {
            renderScoreboardTabPreview(ctx, cfg);
        } else if (activeTab == 2) {
            renderCosmeticsTabInfo(ctx, cfg);
        } else if (activeTab == 3) {
            renderCrosshairTabPreview(ctx, cfg);
        } else if (activeTab == 4) {
            renderAppearanceTabLegend(ctx, cfg);
        }
    }

    private void renderModulesTabContent(DrawContext ctx, VoidClientConfig cfg, int mouseX, int mouseY) {
        int accent = cfg.getAccentColor();
        int sRim = searchFocused ? 0xDD7DD3FC : ((0x77 << 24) | (accent & 0x00FFFFFF));
        VoidWidgets.drawGlassPanelAlpha(ctx, searchX, searchY, searchW, searchH, 0xD80A1729, 0xE6040914, VoidWidgets.VOID_EXTRUDE, sRim, 0x1638BDF8, 1, true, cfg.guiOpacity);
        boolean blink = searchFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
        String disp = query.isEmpty()
            ? (searchFocused && blink ? "|" : "Szukaj modułu...")
            : (query + (blink ? "|" : ""));
        ctx.drawTextWithShadow(this.textRenderer, disp, searchX + 7, searchY + 6, query.isEmpty() ? 0xFF64748B : 0xFFF8FAFC);

        // Scissored grid of floating glass toggle cards
        ctx.enableScissor(contentX - 2, contentY - 2, contentX + contentW + 2, contentY + contentH + 2);
        for (int i = 0; i < filteredModules.size(); i++) {
            int col = i % gridCols;
            int row = i / gridCols;
            int cx = contentX + col * (gridCardW + gridGapX);
            int cy = contentY + row * (gridCardH + gridGapY) - scrollPx;
            if (cy + gridCardH < contentY - 2 || cy > contentY + contentH + 2) continue;

            ModuleDef m = filteredModules.get(i);
            boolean on = m.getter.getAsBoolean();
            boolean hov = mouseX >= cx && mouseX <= cx + gridCardW
                && mouseY >= Math.max(contentY, cy) && mouseY <= Math.min(contentY + contentH, cy + gridCardH);

            int top = hov ? VoidWidgets.VOID_TOP_HOVER : (on ? 0xDE221638 : 0xC8110C1B);
            int bot = hov ? VoidWidgets.VOID_BOT_HOVER : (on ? 0xEB0E091A : 0xD809060F);
            int cRim = on ? (hov ? 0xFFEDE9FE : ((0xCC << 24) | (accent & 0x00FFFFFF))) : (hov ? 0x9994A3B8 : 0x44FFFFFF);
            int halo = on ? ((0x2E << 24) | (accent & 0x00FFFFFF)) : 0x10000000;
            VoidWidgets.drawGlassPanelAlpha(ctx, cx, cy, gridCardW, gridCardH, top, bot, VoidWidgets.VOID_EXTRUDE, cRim, halo, 2, true, cfg.guiOpacity);

            VoidWidgets.drawIcon(ctx, m.iconId, cx + 10, cy + gridCardH / 2, on ? cfg.getAccentLightColor() : 0xFF64748B);

            // Mini toggle pill
            int sw = 18;
            int sh = 10;
            int sx = cx + gridCardW - sw - 6;
            int sy = cy + (gridCardH - sh) / 2;
            int pFill = on ? accent : 0xFF281F3A;
            int pRim = on ? cfg.getAccentLightColor() : 0x5564748B;
            ctx.fill(sx + 2, sy, sx + sw - 2, sy + sh, pRim);
            ctx.fill(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1, pFill);
            int kx = on ? sx + sw - 8 : sx + 2;
            ctx.fill(kx, sy + 2, kx + 6, sy + sh - 2, on ? 0xFFFFFFFF : 0xFF94A3B8);

            int opPct = m.hudId.isEmpty() ? 100 : Math.round(cfg.getHudOpacity(m.hudId) * 100f);
            int badgeReserve = opPct < 100 ? 18 : 0;
            if (opPct < 100) {
                String opTxt = opPct + "%";
                VoidWidgets.drawScaledText(ctx, this.textRenderer, opTxt, sx - 17, cy + (gridCardH - 6) / 2, 0.72f, cfg.getAccentLightColor(), false);
            }
            int textX = cx + 19;
            int maxW = Math.max(18, sx - textX - 3 - badgeReserve);
            int rawW = this.textRenderer.getWidth(m.label);
            float tScale = rawW > maxW ? Math.max(0.68f, maxW / (float) rawW) : 1.0f;
            int ty = cy + Math.round((gridCardH - this.textRenderer.fontHeight * tScale) / 2f) + 1;
            VoidWidgets.drawScaledText(ctx, this.textRenderer, m.label, textX, ty, tScale, on ? 0xFFFFFFFF : 0xFF94A3B8, true);
        }
        ctx.disableScissor();

        // Scrollbar
        int rows = (filteredModules.size() + gridCols - 1) / gridCols;
        int totalH = rows * (gridCardH + gridGapY);
        if (totalH > contentH) {
            int trackX = contentX + contentW - 3;
            ctx.fill(trackX, contentY, trackX + 2, contentY + contentH, 0x22FFFFFF);
            int thumbH = Math.max(16, Math.round(contentH * (contentH / (float) totalH)));
            int maxScroll = Math.max(1, totalH - contentH);
            int thumbY = contentY + Math.round((contentH - thumbH) * (scrollPx / (float) maxScroll));
            ctx.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, (0xBB << 24) | (accent & 0x00FFFFFF));
        }

        if (filteredModules.isEmpty()) {
            VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Brak pasujących modułów", contentX + contentW / 2, contentY + contentH / 2 - 4, 1.0f, 0xFF64748B, false);
        }
        String mHint = "LPM: włącz / wyłącz  ·  PPM na karcie: przezroczystość tła (GUI: " + Math.round(cfg.guiOpacity * 100f) + "%)";
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, mHint, contentX + contentW / 2, contentY + contentH + 3, 0.78f, 0xAA94A3B8, false);
    }

    private void renderScoreboardTabPreview(DrawContext ctx, VoidClientConfig cfg) {
        if (contentW < 390) return;
        int leftW = (int) (contentW * 0.56f);
        int px = contentX + leftW + 8;
        int py = contentY + 2;
        int pw = contentW - leftW - 8;
        int ph = Math.min(contentH - 4, 146);

        VoidWidgets.drawGlassPanelAlpha(ctx, px, py, pw, ph, 0xB8060E1B, 0xD002050D, VoidWidgets.VOID_EXTRUDE, 0x4438BDF8, 0x10000000, 1, false, cfg.guiOpacity);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Podgląd na żywo", px + pw / 2, py + 5, 0.85f, 0xFFD8CBFF, false);

        // Render sample ANARCHIA.GG scoreboard at clean 1.0x (or scaled to fit) inside preview card
        Float prevScale = cfg.hudScales.get("scoreboard");
        try {
            int[] rawSize = VoidHudRenderer.sampleScoreboardSize(this.textRenderer, cfg);
            float fit = Math.min(1.0f, Math.min((pw - 12f) / Math.max(1f, rawSize[0]), (ph - 24f) / Math.max(1f, rawSize[1])));
            float useScale = Math.max(0.55f, Math.round(fit * 10f) / 10f);
            cfg.hudScales.put("scoreboard", useScale);
            int sw = Math.round(rawSize[0] * useScale);
            int sh = Math.round(rawSize[1] * useScale);
            int sx = px + (pw - sw) / 2;
            int sy = py + 17 + Math.max(0, (ph - 22 - sh) / 2);
            VoidHudRenderer.renderSampleScoreboard(ctx, this.textRenderer, cfg, this.width, this.height, new int[] { sx, sy });
        } finally {
            if (prevScale == null) cfg.hudScales.remove("scoreboard");
            else cfg.hudScales.put("scoreboard", prevScale);
        }
    }

    private void renderCosmeticsTabInfo(DrawContext ctx, VoidClientConfig cfg) {
        int bx = contentX + 8;
        int bw = contentW - 16;
        int bh = 28;
        int by = contentY + contentH - bh - 4;
        if (by < contentY + 86) return;
        VoidWidgets.drawGlassPanelAlpha(ctx, bx, by, bw, bh, 0xB8081628, 0xD0030812, VoidWidgets.VOID_EXTRUDE, 0x58A78BFA, 0x10000000, 1, false, cfg.guiOpacity);
        String line = "Pelerynka, czapka, skrzydła i aura synchronizują się z launcherem i działają od razu w grze (sprawdź F5)!";
        int rawW = this.textRenderer.getWidth(line);
        float sc = rawW > bw - 16 ? Math.max(0.68f, (bw - 16f) / rawW) : 0.9f;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, line, bx + bw / 2, by + Math.round((bh - this.textRenderer.fontHeight * sc) / 2f) + 1, sc, cfg.getAccentLightColor(), false);
    }

    private void renderCrosshairTabPreview(DrawContext ctx, VoidClientConfig cfg) {
        if (contentW < 360) return;
        int prevW = Math.min(130, contentW / 3);
        int px = contentX + contentW - prevW;
        int py = contentY + 4;
        int ph = Math.min(118, contentH - 8);
        VoidWidgets.drawGlassPanelAlpha(ctx, px, py, prevW, ph, 0xC8071526, 0xDF030711, VoidWidgets.VOID_EXTRUDE, 0x6638BDF8, 0x1AA78BFA, 2, true, cfg.guiOpacity);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "Celownik", px + prevW / 2, py + 7, 0.85f, cfg.getAccentLightColor(), false);
        VoidHudRenderer.drawCustomCrosshair(ctx, px + prevW / 2, py + ph / 2 + 4, cfg.crosshairStyle, cfg.getCrosshairColorHex());
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, CH_STYLES[cfg.crosshairStyle % CH_STYLES.length], px + prevW / 2, py + ph - 14, 0.8f, 0xFFCBD5E1, false);
    }

    private void renderAppearanceTabLegend(DrawContext ctx, VoidClientConfig cfg) {
        int step = Math.min(25, Math.max(22, (contentH - 22) / 5));
        int by = contentY + 1 + step * 5 + 2;
        int bh = Math.max(22, contentY + contentH - by - 2);
        if (by + 16 > contentY + contentH) return;
        VoidWidgets.drawGlassPanelAlpha(ctx, contentX, by, contentW, bh, 0xB8071526, 0xD0030711, VoidWidgets.VOID_EXTRUDE, 0x58A78BFA, 0x12000000, 1, false, cfg.guiOpacity);
        String line = listeningBind != 0
            ? "Naciśnij dowolny klawisz (lub M4/M5)  ·  ESC: anuluj  ·  Backspace: domyślny"
            : "Kliknij Zoom / Sprint / Menu powyżej, aby zmienić klawisz  ·  ESC: anuluj  ·  Backspace: reset";
        int rawW = this.textRenderer.getWidth(line);
        float sc = rawW > contentW - 16 ? Math.max(0.66f, (contentW - 16f) / rawW) : 0.88f;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, line, contentX + contentW / 2, by + Math.round((bh - this.textRenderer.fontHeight * sc) / 2f) + 1, sc, cfg.getAccentLightColor(), false);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
