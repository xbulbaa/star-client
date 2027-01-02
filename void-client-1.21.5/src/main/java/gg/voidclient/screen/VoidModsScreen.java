package gg.voidclient.screen;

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
 * Ametyst Obsidian 2.0 Mod Library — App-Store Split-View Redesign:
 *  - Floating obsidian window with integrated search toolbar & API toggle pill
 *  - Left scrollable mod cards with deterministic colored monogram tiles & active prism rail
 *  - Right rich detail panel with hero monogram, metadata chips, and Mod Menu / Folder CTAs
 */
public final class VoidModsScreen extends Screen {
    private static final int ROW_H = 34;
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

    private int winX, winY, winW, winH;
    private int searchX, searchY, searchW, searchH = 19;
    private int apiBtnX, apiBtnY, apiBtnW = 68;
    private int backBtnX, backBtnY, backBtnW = 46;
    private int listX, listY, listW, listH;
    private int detailX, detailY, detailW, detailH;
    private int folderBtnX, folderBtnY, folderBtnW, mmBtnX, mmBtnY, mmBtnW;

    private record ModEntry(String id, String name, String version, String description, String authors, String license, boolean isInternal) {}

    public VoidModsScreen(Screen parent) {
        super(Text.literal("Biblioteka Modów"));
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
        return id.equals("minecraft") || id.equals("java") || id.equals("fabricloader")
            || id.equals("fabric") || id.equals("mixinextras") || id.startsWith("fabric-") || id.startsWith("org_");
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
            if (q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q) || m.id.toLowerCase(Locale.ROOT).contains(q)
                || m.description.toLowerCase(Locale.ROOT).contains(q) || m.authors.toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(m);
            }
        }
        if (selectedIdx >= filtered.size()) selectedIdx = Math.max(0, filtered.size() - 1);
        clampScroll();
    }

    private void clampScroll() {
        int maxScroll = Math.max(0, filtered.size() * (ROW_H + ROW_GAP) - listH);
        scrollPx = Math.max(0, Math.min(maxScroll, scrollPx));
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        loadMods();
        applyFilter();

        winW = Math.min(560, Math.max(306, this.width - 22));
        winH = Math.min(318, Math.max(200, this.height - 22));
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;

        backBtnX = winX + winW - backBtnW - 10;
        backBtnY = winY + 10;
        apiBtnX = backBtnX - apiBtnW - 5;
        apiBtnY = winY + 10;

        searchX = winX + 12;
        searchY = winY + 34;
        searchW = winW - 24;

        listX = winX + 12;
        listY = searchY + searchH + 8;
        boolean wide = winW >= 380;
        listW = wide ? Math.round((winW - 34) * 0.52f) : (winW - 24);
        listH = winY + winH - listY - 12;

        detailX = wide ? (listX + listW + 10) : -9999;
        detailY = listY;
        detailW = wide ? (winX + winW - 12 - detailX) : 0;
        detailH = listH;

        int btnRowY = detailY + detailH - 22;
        if (wide) {
            mmBtnW = modMenuLoaded ? (detailW - 16 - 5) / 2 : 0;
            folderBtnW = modMenuLoaded ? mmBtnW : (detailW - 16);
            folderBtnX = detailX + 8;
            folderBtnY = btnRowY;
            mmBtnX = folderBtnX + folderBtnW + 5;
            mmBtnY = btnRowY;
        }
        clampScroll();
    }

    private void openModsFolder() {
        try {
            Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods");
            Util.getOperatingSystem().open(modsDir.toFile());
        } catch (Throwable ignored) {}
    }

    private void openNativeModMenu() {
        if (this.client == null) return;
        try {
            Class<?> cls = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            this.client.setScreen((Screen) cls.getConstructor(Screen.class).newInstance(this));
        } catch (Throwable ignored) {}
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        if (hit(mouseX, mouseY, backBtnX, backBtnY, backBtnW, 18)) { this.close(); return true; }
        if (hit(mouseX, mouseY, apiBtnX, apiBtnY, apiBtnW, 18)) { showApiMods = !showApiMods; applyFilter(); return true; }
        if (hit(mouseX, mouseY, searchX, searchY, searchW, searchH)) {
            if (!query.isEmpty() && mouseX >= searchX + searchW - 18) { query = ""; scrollPx = 0; applyFilter(); }
            searchFocused = true;
            return true;
        }
        searchFocused = false;
        if (detailW > 0 && hit(mouseX, mouseY, folderBtnX, folderBtnY, folderBtnW, 19)) { openModsFolder(); return true; }
        if (detailW > 0 && modMenuLoaded && hit(mouseX, mouseY, mmBtnX, mmBtnY, mmBtnW, 19)) { openNativeModMenu(); return true; }
        if (hit(mouseX, mouseY, listX, listY, listW, listH)) {
            int idx = ((int) mouseY - listY + scrollPx) / (ROW_H + ROW_GAP);
            if (idx >= 0 && idx < filtered.size()) { selectedIdx = idx; return true; }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (hit(mouseX, mouseY, listX, listY, listW, listH)) {
            scrollPx -= (int) Math.round(verticalAmount * 28.0);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && chr >= 32 && chr != 127 && query.length() < 48) {
            query += chr; scrollPx = 0; applyFilter(); return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (!query.isEmpty() && searchFocused) { query = ""; scrollPx = 0; applyFilter(); return true; }
            this.close(); return true;
        }
        if (searchFocused && keyCode == GLFW.GLFW_KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1); scrollPx = 0; applyFilter(); return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN && selectedIdx < filtered.size() - 1) { selectedIdx++; ensureVisible(); return true; }
        if (keyCode == GLFW.GLFW_KEY_UP && selectedIdx > 0) { selectedIdx--; ensureVisible(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void ensureVisible() {
        int top = selectedIdx * (ROW_H + ROW_GAP);
        if (top < scrollPx) scrollPx = top;
        else if (top + ROW_H > scrollPx + listH) scrollPx = top + ROW_H - listH;
        clampScroll();
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x7806070C, 0xC005050A);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.2f);
        VoidWidgets.drawObsidianWindow(ctx, winX, winY, winW, winH, 10, Math.max(0.2f, VoidWidgets.genieProgress(0.0f)));

        // Top toolbar
        VoidWidgets.drawAmetystCrystal(ctx, winX + 18, winY + 18, 1);
        ctx.drawTextWithShadow(this.textRenderer, "Biblioteka modów", winX + 29, winY + 14, VoidWidgets.TEXT_MAIN);
        int bx = winX + 36 + this.textRenderer.getWidth("Biblioteka modów");
        VoidWidgets.drawBadgePill(ctx, this.textRenderer, bx, winY + 12, String.valueOf(filtered.size()), 0xFFD8B4FE, 0xCC1E1832, 0x66A78BFA);

        boolean hvApi = hit(mouseX, mouseY, apiBtnX, apiBtnY, apiBtnW, 18);
        VoidWidgets.drawCapsule(ctx, apiBtnX, apiBtnY, apiBtnW, 18,
            showApiMods ? 0xDC2A2046 : (hvApi ? 0xE0212334 : 0xB8141620),
            showApiMods ? 0xE617122B : (hvApi ? 0xEE141622 : 0xCC0B0C13),
            showApiMods ? 0x88C4B5FD : (hvApi ? 0x55FFFFFF : 0x26FFFFFF), 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, showApiMods ? "Wszystkie" : "Tylko mody", apiBtnX + apiBtnW / 2, apiBtnY + 5, showApiMods ? 0xFFE9D5FF : VoidWidgets.TEXT_MUTED);

        boolean hvBack = hit(mouseX, mouseY, backBtnX, backBtnY, backBtnW, 18);
        VoidWidgets.drawCapsule(ctx, backBtnX, backBtnY, backBtnW, 18, hvBack ? 0xE0212334 : 0xB8141620, hvBack ? 0xEE141622 : 0xCC0B0C13, hvBack ? 0x77C4B5FD : 0x26FFFFFF, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Wróć", backBtnX + backBtnW / 2, backBtnY + 5, hvBack ? VoidWidgets.TEXT_MAIN : VoidWidgets.TEXT_MUTED);

        // Sleek search bar
        if (searchFocused) VoidWidgets.drawSoftGlowBorder(ctx, searchX, searchY, searchW, searchH, 5, 0x30A78BFA, 2);
        VoidWidgets.drawRoundedRect(ctx, searchX, searchY, searchW, searchH, 5, 0xE00C0D14, 0xE808090E, searchFocused ? 0x99C4B5FD : 0x22FFFFFF, 1.0f);
        VoidWidgets.drawSearchIcon(ctx, searchX + 10, searchY + 9, searchFocused ? 0xFFC4B5FD : VoidWidgets.TEXT_DIM);
        boolean blink = searchFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
        String shownQ = query.isEmpty() ? (blink ? "|" : "Szukaj zainstalowanego moda...") : (query + (blink ? "|" : ""));
        ctx.drawText(this.textRenderer, shownQ, searchX + 20, searchY + 6, query.isEmpty() ? VoidWidgets.TEXT_DIM : VoidWidgets.TEXT_MAIN, false);
        if (!query.isEmpty()) ctx.drawText(this.textRenderer, "×", searchX + searchW - 12, searchY + 6, VoidWidgets.TEXT_MUTED, false);

        // Scissored mod cards list
        ctx.enableScissor(listX - 2, listY - 2, listX + listW + 2, listY + listH + 2);
        for (int i = 0; i < filtered.size(); i++) {
            int ry = listY + i * (ROW_H + ROW_GAP) - scrollPx;
            if (ry + ROW_H < listY - 2 || ry > listY + listH + 2) continue;
            ModEntry m = filtered.get(i);
            boolean sel = i == selectedIdx;
            boolean hv = hit(mouseX, mouseY, listX, Math.max(listY, ry), listW - 5, Math.min(ROW_H, listY + listH - ry));
            VoidWidgets.drawRoundedRect(ctx, listX, ry, listW - 6, ROW_H, 6,
                sel ? 0xE0211B38 : (hv ? 0xDC1C1F2F : 0xBA12131C),
                sel ? 0xEA130F23 : (hv ? 0xE611131E : 0xCC0A0B11),
                sel ? 0x88C4B5FD : (hv ? 0x44FFFFFF : 0x1AFFFFFF), 1.0f);
            if (sel) VoidWidgets.drawActiveRail(ctx, listX + 1, ry + 5, ROW_H - 10);
            VoidWidgets.drawMonogramTile(ctx, this.textRenderer, listX + 7, ry + 6, 22, m.id, m.name);
            ctx.drawTextWithShadow(this.textRenderer, clip(m.name, listW - 92), listX + 34, ry + 7, m.id.equals("void_client") ? 0xFFE9D5FF : VoidWidgets.TEXT_MAIN);
            ctx.drawText(this.textRenderer, clip(m.version, 44), listX + listW - 14 - this.textRenderer.getWidth(clip(m.version, 44)), ry + 7, VoidWidgets.TEXT_DIM, false);
            ctx.drawText(this.textRenderer, clip(m.description.isEmpty() ? m.id : m.description, listW - 48), listX + 34, ry + 19, VoidWidgets.TEXT_DIM, false);
        }
        ctx.disableScissor();

        // Scrollbar
        int totalH = filtered.size() * (ROW_H + ROW_GAP);
        if (totalH > listH) {
            int tx = listX + listW - 3;
            ctx.fill(tx, listY, tx + 2, listY + listH, 0x1AFFFFFF);
            int th = Math.max(18, Math.round(listH * (listH / (float) totalH)));
            int ty = listY + Math.round((listH - th) * (scrollPx / (float) Math.max(1, totalH - listH)));
            ctx.fill(tx, ty, tx + 2, ty + th, 0x99C4B5FD);
        }

        // Right detail view
        if (detailW > 0) {
            VoidWidgets.drawRoundedRect(ctx, detailX, detailY, detailW, detailH, 7, 0xC810111A, 0xD8090A10, 0x22FFFFFF, 1.0f);
            if (!filtered.isEmpty() && selectedIdx < filtered.size()) {
                ModEntry s = filtered.get(selectedIdx);
                int tx = detailX + 10, tw = detailW - 20, ty = detailY + 10;
                VoidWidgets.drawMonogramTile(ctx, this.textRenderer, tx, ty, 32, s.id, s.name);
                ctx.drawTextWithShadow(this.textRenderer, clip(s.name, tw - 40), tx + 40, ty + 4, VoidWidgets.TEXT_MAIN);
                VoidWidgets.drawBadgePill(ctx, this.textRenderer, tx + 40, ty + 16, "v" + clip(s.version, 18), 0xFFD8B4FE, 0xCC1E1832, 0x55A78BFA);
                ty += 42;
                VoidWidgets.drawAuroraAccentBar(ctx, tx, ty, tw, 1);
                ty += 8;
                ctx.drawText(this.textRenderer, "ID: " + clip(s.id, tw - 18), tx, ty, VoidWidgets.TEXT_DIM, false);
                ty += 11;
                if (!s.authors.isEmpty()) { ctx.drawText(this.textRenderer, "Autor: " + clip(s.authors, tw - 34), tx, ty, VoidWidgets.TEXT_MUTED, false); ty += 11; }
                if (!s.license.isEmpty()) { ctx.drawText(this.textRenderer, "Licencja: " + clip(s.license, tw - 44), tx, ty, VoidWidgets.TEXT_DIM, false); ty += 12; }
                String desc = s.description.isEmpty() ? "Brak opisu w pliku moda." : s.description;
                for (String ln : wrap(desc, tw)) {
                    if (ty + 10 > folderBtnY - 6) break;
                    ctx.drawText(this.textRenderer, ln, tx, ty, VoidWidgets.TEXT_MUTED, false);
                    ty += 10;
                }
            }
            boolean hvF = hit(mouseX, mouseY, folderBtnX, folderBtnY, folderBtnW, 19);
            VoidWidgets.drawRoundedRect(ctx, folderBtnX, folderBtnY, folderBtnW, 19, 5, hvF ? 0xE0212334 : 0xB8141620, hvF ? 0xEE141622 : 0xCC0B0C13, 0x28FFFFFF, 1.0f);
            ctx.drawCenteredTextWithShadow(this.textRenderer, "Folder modów", folderBtnX + folderBtnW / 2, folderBtnY + 6, VoidWidgets.TEXT_MAIN);
            if (modMenuLoaded) {
                boolean hvM = hit(mouseX, mouseY, mmBtnX, mmBtnY, mmBtnW, 19);
                VoidWidgets.drawRoundedRect(ctx, mmBtnX, mmBtnY, mmBtnW, 19, 5, hvM ? 0xFFFFFFFF : 0xFFF3F1FF, hvM ? 0xFFEDE9FE : 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
                ctx.drawText(this.textRenderer, "Mod Menu", (mmBtnX + mmBtnW / 2) - this.textRenderer.getWidth("Mod Menu") / 2, mmBtnY + 6, VoidWidgets.INK_DARK, false);
            }
        }
    }

    private String clip(String s, int maxW) {
        if (this.textRenderer.getWidth(s) <= maxW) return s;
        String out = s;
        while (out.length() > 1 && this.textRenderer.getWidth(out + "..") > maxW) out = out.substring(0, out.length() - 1);
        return out + "..";
    }

    private List<String> wrap(String text, int maxW) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : text.split("\\s+")) {
            String next = cur.length() == 0 ? w : cur + " " + w;
            if (this.textRenderer.getWidth(next) <= maxW) { cur.setLength(0); cur.append(next); }
            else { if (cur.length() > 0) lines.add(cur.toString()); cur.setLength(0); cur.append(clip(w, maxW)); }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
