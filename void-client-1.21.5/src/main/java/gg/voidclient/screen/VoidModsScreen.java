package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Custom Void Client 3D obsidian-glass Mods / Mod Menu screen opened from ESC -> Mody.
 * Shows every installed Fabric mod with live search, scrolling, details, folder shortcut,
 * and one-click bridge into native Mod Menu (via safe reflection, zero hard dependency).
 */
public final class VoidModsScreen extends Screen {
    private static final int ROW_H = 30;
    private static final int ROW_GAP = 4;

    private final Screen parent;
    private final List<ModEntry> allMods = new ArrayList<>();
    private final List<ModEntry> filtered = new ArrayList<>();
    private final boolean modMenuLoaded;

    private String query = "";
    private boolean showApiMods = false;
    private boolean searchFocused = true;
    private int scrollPx = 0;
    private int selectedIdx = 0;

    private int listX, listY, listW, listH;
    private int detailX, detailY, detailW, detailH;
    private int searchX, searchY, searchW, searchH;
    private Void3DButton apiToggleBtn;

    private record ModEntry(
        String id,
        String name,
        String version,
        String description,
        String authors,
        String license,
        boolean isInternal
    ) {}

    public VoidModsScreen(Screen parent) {
        super(Text.literal("AMETYST · Mod Menu"));
        this.parent = parent;
        this.modMenuLoaded = FabricLoader.getInstance().isModLoaded("modmenu");
        loadMods();
        applyFilter();
    }

    public static int countVisibleMods() {
        int count = 0;
        for (ModContainer mc : FabricLoader.getInstance().getAllMods()) {
            if (!isInternalMod(mc.getMetadata().getId())) count++;
        }
        return count;
    }

    private static boolean isInternalMod(String id) {
        return id.equals("minecraft")
            || id.equals("java")
            || id.equals("fabricloader")
            || id.equals("fabric")
            || id.equals("mixinextras")
            || id.startsWith("fabric-")
            || id.startsWith("org_");
    }

    private void loadMods() {
        allMods.clear();
        for (ModContainer mc : FabricLoader.getInstance().getAllMods()) {
            ModMetadata meta = mc.getMetadata();
            String id = meta.getId();
            String name = meta.getName() != null && !meta.getName().isBlank() ? meta.getName() : id;
            String ver = meta.getVersion() != null ? meta.getVersion().getFriendlyString() : "?";
            String desc = meta.getDescription() != null ? meta.getDescription().replace('\n', ' ').trim() : "";
            StringBuilder authors = new StringBuilder();
            for (Person p : meta.getAuthors()) {
                if (authors.length() > 0) authors.append(", ");
                authors.append(p.getName());
            }
            String license = meta.getLicense().isEmpty() ? "" : String.join(", ", meta.getLicense());
            allMods.add(new ModEntry(id, name, ver, desc, authors.toString(), license, isInternalMod(id)));
        }
        allMods.sort(Comparator.comparing((ModEntry m) -> !m.id.equals("void_client"))
            .thenComparing(m -> m.name.toLowerCase(Locale.ROOT)));
    }

    private void applyFilter() {
        filtered.clear();
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (ModEntry m : allMods) {
            if (!showApiMods && m.isInternal) continue;
            if (
                q.isEmpty()
                    || m.name.toLowerCase(Locale.ROOT).contains(q)
                    || m.id.toLowerCase(Locale.ROOT).contains(q)
                    || m.description.toLowerCase(Locale.ROOT).contains(q)
                    || m.authors.toLowerCase(Locale.ROOT).contains(q)
            ) {
                filtered.add(m);
            }
        }
        if (selectedIdx >= filtered.size()) {
            selectedIdx = Math.max(0, filtered.size() - 1);
        }
        clampScroll();
    }

    private void clampScroll() {
        int contentH = filtered.size() * (ROW_H + ROW_GAP);
        int maxScroll = Math.max(0, contentH - listH);
        scrollPx = Math.max(0, Math.min(maxScroll, scrollPx));
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        loadMods();
        applyFilter();
        int pad = Math.max(14, Math.min(26, this.width / 24));
        int panelW = Math.min(620, this.width - pad * 2);
        int startX = (this.width - panelW) / 2;
        int topY = 34;
        int bottomBarY = this.height - 34;

        searchX = startX;
        searchY = topY;
        searchW = Math.max(150, panelW - 98);
        searchH = 20;

        apiToggleBtn = new Void3DButton(
            searchX + searchW + 8, searchY, 90, 20,
            Text.literal(showApiMods ? "Tylko mody" : "Pokaż API"),
            Style.GLASS, 0.2f,
            () -> {
                showApiMods = !showApiMods;
                applyFilter();
                if (apiToggleBtn != null) {
                    apiToggleBtn.setMessage(Text.literal(showApiMods ? "Tylko mody" : "Pokaż API"));
                }
            }
        );
        addDrawableChild(apiToggleBtn);

        int bodyY = searchY + searchH + 10;
        int bodyH = Math.max(90, bottomBarY - bodyY - 10);
        int gap = 10;
        boolean wide = panelW >= 410;

        listX = startX;
        listY = bodyY;
        listW = wide ? (int) (panelW * 0.54f) : panelW;
        listH = bodyH;

        detailX = wide ? listX + listW + gap : -9999;
        detailY = bodyY;
        detailW = wide ? panelW - listW - gap : 0;
        detailH = bodyH;

        int btnGap = 8;
        int btnW = modMenuLoaded ? 104 : 114;
        int totalBtnsW = modMenuLoaded ? btnW * 3 + btnGap * 2 : btnW * 2 + btnGap;
        int bx = (this.width - totalBtnsW) / 2;

        addDrawableChild(new Void3DButton(
            bx, bottomBarY, btnW, 22,
            Text.literal("Wróć"),
            Style.GLASS, 0.6f,
            this::close
        ));
        addDrawableChild(new Void3DButton(
            bx + btnW + btnGap, bottomBarY, btnW, 22,
            Text.literal("Folder modów"),
            Style.GLASS, 1.0f,
            this::openModsFolder
        ));
        if (modMenuLoaded) {
            addDrawableChild(new Void3DButton(
                bx + (btnW + btnGap) * 2, bottomBarY, btnW, 22,
                Text.literal("Mod Menu"),
                Style.PRIMARY, 1.4f, VoidWidgets.ICON_GRID,
                this::openNativeModMenu
            ));
        }

        clampScroll();
    }

    private void openModsFolder() {
        try {
            Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods");
            Util.getOperatingSystem().open(modsDir.toFile());
        } catch (Throwable ignored) {
            // ignore OS open errors
        }
    }

    private void openNativeModMenu() {
        if (this.client == null) return;
        try {
            Class<?> cls = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            Screen screen = (Screen) cls.getConstructor(Screen.class).newInstance(this);
            this.client.setScreen(screen);
        } catch (Throwable ignored) {
            // fallback: stay inside VoidModsScreen if Mod Menu API changed
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            if (mouseX >= searchX && mouseX <= searchX + searchW && mouseY >= searchY && mouseY <= searchY + searchH) {
                searchFocused = true;
                return true;
            }
            searchFocused = false;
            if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + listH) {
                int relY = (int) mouseY - listY + scrollPx;
                int idx = relY / (ROW_H + ROW_GAP);
                if (idx >= 0 && idx < filtered.size()) {
                    selectedIdx = idx;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + listH) {
            scrollPx -= (int) Math.round(verticalAmount * 28.0);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && chr >= 32 && chr != 127 && query.length() < 48) {
            query += chr;
            scrollPx = 0;
            applyFilter();
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (!query.isEmpty() && searchFocused) {
                query = "";
                scrollPx = 0;
                applyFilter();
                return true;
            }
            close();
            return true;
        }
        if (searchFocused && keyCode == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            scrollPx = 0;
            applyFilter();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN && selectedIdx < filtered.size() - 1) {
            selectedIdx++;
            ensureSelectedVisible();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP && selectedIdx > 0) {
            selectedIdx--;
            ensureSelectedVisible();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void ensureSelectedVisible() {
        int top = selectedIdx * (ROW_H + ROW_GAP);
        int bot = top + ROW_H;
        if (top < scrollPx) scrollPx = top;
        else if (bot > scrollPx + listH) scrollPx = bot - listH;
        clampScroll();
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x720B0714, 0xB406030D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.22f);
        super.render(ctx, mouseX, mouseY, delta);

        // Header
        String title = "AMETYST  ·  Mod Menu";
        int titleW = Math.round(this.textRenderer.getWidth(title) * 1.25f);
        String badgeTxt = filtered.size() + (showApiMods ? " z API" : " modów");
        int badgeW = this.textRenderer.getWidth(badgeTxt) + 12;
        int totalHW = titleW + 8 + badgeW;
        int hx = (this.width - totalHW) / 2;
        int hy = 12 + VoidWidgets.floatOffset(0.2f, 0.8f);
        VoidWidgets.drawScaledText(ctx, this.textRenderer, title, hx, hy, 1.25f, 0xFFFFFFFF, true);
        VoidWidgets.drawGlassPanelAlpha(ctx, hx + titleW + 8, hy - 1, badgeW, 13, 0xCC1B122B, 0xDC0C0815, VoidWidgets.VOID_EXTRUDE, 0x99C4B5FD, 0x20C4B5FD, 1, false, VoidClientMod.CONFIG.guiOpacity);
        ctx.drawText(this.textRenderer, badgeTxt, hx + titleW + 14, hy + 2, 0xFFD8CBFF, false);
        VoidWidgets.drawAuroraAccentBar(ctx, hx, hy + 14, totalHW, 1);

        // Obsidian glass search bar with subtle pulsing focus bloom
        if (searchFocused) {
            int pulseA = Math.round(28.0f + 16.0f * (float) (0.5 + 0.5 * Math.sin(VoidWidgets.animTime() * 2.8)));
            VoidWidgets.drawSoftGlowBorder(ctx, searchX, searchY, searchW, searchH, 4, (pulseA << 24) | 0xC4B5FD, 2);
        }
        int sRim = searchFocused ? 0xE6D8B4FE : 0x66C4B5FD;
        VoidWidgets.drawGlassPanelAlpha(ctx, searchX, searchY, searchW, searchH, 0xD8140D22, 0xE60B0714, VoidWidgets.VOID_EXTRUDE, sRim, 0x1AC4B5FD, 2, true, VoidClientMod.CONFIG.guiOpacity);
        boolean blink = searchFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
        String displayQuery = query.isEmpty()
            ? (searchFocused && blink ? "|" : "Szukaj moda...")
            : (query + (blink ? "|" : ""));
        int qColor = query.isEmpty() ? 0xFF64748B : 0xFFF8FAFC;
        ctx.drawTextWithShadow(this.textRenderer, displayQuery, searchX + 8, searchY + 6, qColor);

        // Scissored scrollable mod cards list
        ctx.enableScissor(listX - 2, listY - 2, listX + listW + 2, listY + listH + 2);
        for (int i = 0; i < filtered.size(); i++) {
            int ry = listY + i * (ROW_H + ROW_GAP) - scrollPx;
            if (ry + ROW_H < listY - 4 || ry > listY + listH + 4) continue;
            ModEntry m = filtered.get(i);
            boolean sel = i == selectedIdx;
            boolean hov = mouseX >= listX && mouseX <= listX + listW && mouseY >= Math.max(listY, ry) && mouseY <= Math.min(listY + listH, ry + ROW_H);
            int top = sel ? 0xEE2A1B44 : (hov ? VoidWidgets.VOID_TOP_HOVER : VoidWidgets.VOID_TOP);
            int bot = sel ? 0xF2150E24 : (hov ? VoidWidgets.VOID_BOT_HOVER : VoidWidgets.VOID_BOT);
            int rim = sel ? 0xFFEDE9FE : (hov ? 0xBBC4B5FD : 0x58A78BFA);
            int halo = sel ? 0x38C4B5FD : 0x12C4B5FD;
            VoidWidgets.drawGlassPanelAlpha(ctx, listX, ry, listW - 6, ROW_H, top, bot, VoidWidgets.VOID_EXTRUDE, rim, halo, 1, sel || hov, VoidClientMod.CONFIG.guiOpacity);

            if (sel) {
                float sCycle = (float) ((VoidWidgets.animTime() * 0.20) % 1.0);
                if (sCycle < 0.35f) VoidWidgets.drawShimmerSweep(ctx, listX, ry, listW - 6, ROW_H, 3, sCycle / 0.35f, 0.42f);
            }
            int maxNameW = Math.max(40, listW - 76);
            String shortName = clipText(m.name, maxNameW);
            ctx.drawTextWithShadow(this.textRenderer, shortName, listX + 8, ry + 5, m.id.equals("void_client") ? 0xFFD8CBFF : 0xFFFFFFFF);

            String verTxt = clipText(m.version, 52);
            int vw = this.textRenderer.getWidth(verTxt);
            ctx.drawText(this.textRenderer, verTxt, listX + listW - 14 - vw, ry + 5, 0xFFD8CBFF, false);

            String sub = !m.description.isEmpty() ? m.description : m.id;
            ctx.drawText(this.textRenderer, clipText(sub, listW - 24), listX + 8, ry + 17, 0xFF94A3B8, false);
        }
        ctx.disableScissor();

        // Scrollbar indicator
        int contentH = filtered.size() * (ROW_H + ROW_GAP);
        if (contentH > listH) {
            int trackX = listX + listW - 3;
            ctx.fill(trackX, listY, trackX + 2, listY + listH, 0x22FFFFFF);
            int thumbH = Math.max(18, Math.round(listH * (listH / (float) contentH)));
            int maxScroll = Math.max(1, contentH - listH);
            int thumbY = listY + Math.round((listH - thumbH) * (scrollPx / (float) maxScroll));
            ctx.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xAAD8CBFF);
        }

        // Right glass detail panel
        if (detailW > 0) {
            VoidWidgets.drawGlassPanelAlpha(ctx, detailX, detailY, detailW, detailH, 0xD8140D22, 0xEC0B0714, VoidWidgets.VOID_EXTRUDE, 0x88C4B5FD, 0x1EA78BFA, 2, true, VoidClientMod.CONFIG.guiOpacity);
            if (!filtered.isEmpty() && selectedIdx >= 0 && selectedIdx < filtered.size()) {
                ModEntry sel = filtered.get(selectedIdx);
                int tx = detailX + 12;
                int tw = detailW - 24;
                int ty = detailY + 12;

                ctx.drawTextWithShadow(this.textRenderer, clipText(sel.name, tw), tx, ty, 0xFFFFFFFF);
                ty += 12;
                ctx.drawText(this.textRenderer, "v" + clipText(sel.version, tw - 8), tx, ty, 0xFFD8CBFF, false);
                ty += 11;
                ctx.drawText(this.textRenderer, "ID: " + clipText(sel.id, tw - 20), tx, ty, 0xFF64748B, false);
                ty += 13;

                if (!sel.authors.isEmpty()) {
                    ctx.drawText(this.textRenderer, "Autor: " + clipText(sel.authors, tw - 36), tx, ty, 0xFFCBD5E1, false);
                    ty += 12;
                }
                if (!sel.license.isEmpty()) {
                    ctx.drawText(this.textRenderer, "Licencja: " + clipText(sel.license, tw - 48), tx, ty, 0xFF94A3B8, false);
                    ty += 12;
                }

                VoidWidgets.drawAuroraAccentBar(ctx, tx, ty + 2, tw, 1);
                ty += 9;

                String desc = sel.description.isEmpty() ? "Brak opisu w pliku moda." : sel.description;
                for (String line : wrapText(desc, tw)) {
                    if (ty + 10 > detailY + detailH - 12) break;
                    ctx.drawText(this.textRenderer, line, tx, ty, 0xFFCBD5E1, false);
                    ty += 10;
                }
            } else {
                String empty = "Brak pasujących modów";
                ctx.drawTextWithShadow(this.textRenderer, empty, detailX + (detailW - this.textRenderer.getWidth(empty)) / 2, detailY + detailH / 2 - 4, 0xFF64748B);
            }
        }
    }

    private String clipText(String s, int maxW) {
        if (this.textRenderer.getWidth(s) <= maxW) return s;
        String dots = "...";
        int dotsW = this.textRenderer.getWidth(dots);
        String out = s;
        while (out.length() > 1 && this.textRenderer.getWidth(out) + dotsW > maxW) {
            out = out.substring(0, out.length() - 1);
        }
        return out + dots;
    }

    private List<String> wrapText(String text, int maxW) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            String next = cur.length() == 0 ? w : cur + " " + w;
            if (this.textRenderer.getWidth(next) <= maxW) {
                cur.setLength(0);
                cur.append(next);
            } else {
                if (cur.length() > 0) lines.add(cur.toString());
                cur.setLength(0);
                cur.append(clipText(w, maxW));
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
