package gg.voidclient.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Classic Muted Dusty-Violet Rounded Multiplayer Screen:
 *  - Centered "Graj w trybie wieloosobowym" title
 *  - Full-width dark recessed server list band with subtle magnifying hover
 *  - Classic 2-row bottom button layout (Row 1: 3 wide, Row 2: 4 buttons)
 *  - Rounded muted-violet Add / Edit / Direct Connect modal
 */
public final class VoidMultiplayerScreen extends Screen {
    public static boolean bypassCustomOnce = false;

    private static final int ROW_H = 38;
    private static final int ROW_GAP = 5;

    // Calm muted dusty-violet palette (matches VoidServersPreview.tsx)
    private static final int MUTED_BORDER        = 0xD97A5CA6;
    private static final int MUTED_BORDER_ACTIVE = 0xF59A7EC6;
    private static final int MUTED_CENTER        = 0x9E2E2442;
    private static final int MUTED_CENTER_ACTIVE = 0xBD42335E;
    private static final int MUTED_LIST_BG       = 0x9E140F1E;
    private static final int MUTED_BTN_BG        = 0xC734284A;
    private static final int MUTED_BTN_BG_HOVER  = 0xE0483766;
    private static final int MUTED_INPUT_BG      = 0xD1241C34;

    private final @Nullable Screen parent;
    private @Nullable ServerList serverList;
    private int selectedIdx = -1;
    private int hoveredIdx = -1;
    private int scrollOffset = 0;
    private long lastClickTime = 0L;
    private int lastClickIdx = -1;
    private String notice = "";
    private long noticeAt = 0L;

    private int modalMode = 0; // 0=none, 1=add, 2=edit, 3=direct
    private int modalFocus = 1;
    private String draftName = "";
    private String draftAddress = "";

    private int bandTop, bandBot;
    private int listX, listW;
    private final int[] r1x = new int[3];
    private int r1y, r1w, btnH = 20;
    private final int[] r2x = new int[4];
    private int r2y, r2w;
    private static final String[] R1_LABELS = { "Dołącz do serwera", "Bezpośrednie połączenie", "Dodaj serwer" };
    private static final String[] R2_LABELS = { "Edytuj", "Usuń", "Odśwież", "Anuluj" };

    private int modX, modY, modW = 240, modH = 152;
    private int nameX, nameY, nameW, inputH = 20;
    private int addrX, addrY, addrW;
    private int okX, okY, cancelX, cancelY;

    public VoidMultiplayerScreen(@Nullable Screen parent) {
        super(Text.literal("Graj w trybie wieloosobowym"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        if (this.client != null && this.serverList == null) reloadServers();
        layout();
    }

    private void reloadServers() {
        if (this.client == null) return;
        this.serverList = new ServerList(this.client);
        this.serverList.loadFile();
        this.scrollOffset = 0;
        if (this.serverList.size() > 0 && selectedIdx < 0) selectedIdx = 0;
        if (selectedIdx >= this.serverList.size()) selectedIdx = this.serverList.size() - 1;
    }

    private void layout() {
        bandTop = 32;
        bandBot = this.height - 62;
        listW = Math.min(340, Math.max(220, this.width - 36));
        listX = (this.width - listW) / 2;

        int footerW = Math.min(340, this.width - 24);
        int fx = (this.width - footerW) / 2;
        int gap = 6;
        r1y = this.height - 52;
        r1w = (footerW - gap * 2) / 3;
        for (int i = 0; i < 3; i++) r1x[i] = fx + i * (r1w + gap);

        r2y = r1y + btnH + 5;
        r2w = (footerW - gap * 3) / 4;
        for (int i = 0; i < 4; i++) r2x[i] = fx + i * (r2w + gap);

        modW = Math.min(238, this.width - 28);
        modH = (modalMode == 3) ? 124 : 158;
        modX = (this.width - modW) / 2;
        modY = (this.height - modH) / 2;
        nameX = modX + 14;
        nameW = modW - 28;
        nameY = modY + 42;
        addrX = nameX;
        addrW = nameW;
        addrY = (modalMode == 3) ? (modY + 42) : (modY + 76);
        okX = nameX;
        okY = modY + modH - 50;
        cancelX = nameX;
        cancelY = okY + 23;
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void showNotice(String msg) {
        notice = msg;
        noticeAt = System.currentTimeMillis();
    }

    private void connectSelected() {
        if (serverList == null || selectedIdx < 0 || selectedIdx >= serverList.size()) return;
        connectTo(serverList.get(selectedIdx));
    }

    private void connectTo(ServerInfo info) {
        if (this.client == null || info == null || info.address == null || info.address.trim().isEmpty()) return;
        ConnectScreen.connect(this, this.client, ServerAddress.parse(info.address), info, false, null);
    }

    private void openModal(int mode) {
        modalMode = mode;
        if (mode == 2) {
            if (serverList == null || selectedIdx < 0 || selectedIdx >= serverList.size()) { modalMode = 0; return; }
            ServerInfo info = serverList.get(selectedIdx);
            draftName = info.name;
            draftAddress = info.address;
            modalFocus = 0;
        } else {
            draftName = "";
            draftAddress = "";
            modalFocus = (mode == 1) ? 0 : 1;
        }
        layout();
    }

    private void submitModal() {
        String addr = draftAddress.trim();
        if (addr.length() < 3 || addr.contains(" ")) { showNotice("Podaj poprawny adres serwera."); return; }
        if (modalMode == 3) {
            ServerInfo info = new ServerInfo(addr, addr, ServerInfo.ServerType.OTHER);
            modalMode = 0;
            connectTo(info);
            return;
        }
        if (serverList == null) return;
        String name = draftName.trim().isEmpty() ? addr : draftName.trim();
        if (modalMode == 1) {
            serverList.add(new ServerInfo(name, addr, ServerInfo.ServerType.OTHER), false);
            serverList.saveFile();
            selectedIdx = serverList.size() - 1;
        } else if (modalMode == 2 && selectedIdx >= 0 && selectedIdx < serverList.size()) {
            ServerInfo info = serverList.get(selectedIdx);
            info.name = name;
            info.address = addr;
            serverList.saveFile();
        }
        modalMode = 0;
    }

    private void deleteSelected() {
        if (serverList == null || selectedIdx < 0 || selectedIdx >= serverList.size()) return;
        serverList.remove(serverList.get(selectedIdx));
        serverList.saveFile();
        if (selectedIdx >= serverList.size()) selectedIdx = serverList.size() - 1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        if (modalMode != 0) {
            if (modalMode != 3 && hit(mouseX, mouseY, nameX, nameY, nameW, inputH)) { modalFocus = 0; return true; }
            if (hit(mouseX, mouseY, addrX, addrY, addrW, inputH)) { modalFocus = 1; return true; }
            if (hit(mouseX, mouseY, okX, okY, nameW, 20)) { submitModal(); return true; }
            if (hit(mouseX, mouseY, cancelX, cancelY, nameW, 20)) { modalMode = 0; return true; }
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (hit(mouseX, mouseY, r1x[i], r1y, r1w, btnH)) {
                if (i == 0) connectSelected();
                else if (i == 1) openModal(3);
                else openModal(1);
                return true;
            }
        }
        for (int i = 0; i < 4; i++) {
            if (hit(mouseX, mouseY, r2x[i], r2y, r2w, btnH)) {
                if (i == 0) openModal(2);
                else if (i == 1) deleteSelected();
                else if (i == 2) { reloadServers(); showNotice("Odświeżono."); }
                else this.close();
                return true;
            }
        }
        if (serverList != null && mouseY >= bandTop && mouseY <= bandBot) {
            int listH = bandBot - bandTop - 12;
            int visible = Math.max(1, listH / (ROW_H + ROW_GAP));
            for (int r = 0; r < visible; r++) {
                int idx = scrollOffset + r;
                if (idx >= serverList.size()) break;
                int ry = bandTop + 8 + r * (ROW_H + ROW_GAP);
                if (hit(mouseX, mouseY, listX - 8, ry, listW + 16, ROW_H)) {
                    long now = System.currentTimeMillis();
                    if (lastClickIdx == idx && now - lastClickTime < 350L) {
                        selectedIdx = idx;
                        connectSelected();
                        return true;
                    }
                    selectedIdx = idx;
                    lastClickIdx = idx;
                    lastClickTime = now;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (modalMode == 0 && mouseY >= bandTop && mouseY <= bandBot) {
            int listH = bandBot - bandTop - 12;
            int visible = Math.max(1, listH / (ROW_H + ROW_GAP));
            int maxScroll = Math.max(0, serverList != null ? serverList.size() - visible : 0);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (chr < 32 || chr == 127) return super.charTyped(chr, modifiers);
        if (modalMode != 0) {
            if (modalFocus == 0 && modalMode != 3 && draftName.length() < 32) { draftName += chr; return true; }
            if (modalFocus == 1 && draftAddress.length() < 64 && chr != ' ') { draftAddress += chr; return true; }
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (modalMode != 0) modalMode = 0;
            else this.close();
            return true;
        }
        if (modalMode != 0) {
            if (keyCode == GLFW.GLFW_KEY_TAB && modalMode != 3) { modalFocus = modalFocus == 0 ? 1 : 0; return true; }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (modalFocus == 0 && modalMode != 3 && !draftName.isEmpty()) draftName = draftName.substring(0, draftName.length() - 1);
                else if (modalFocus == 1 && !draftAddress.isEmpty()) draftAddress = draftAddress.substring(0, draftAddress.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) { submitModal(); return true; }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) { connectSelected(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent != null ? this.parent : new VoidTitleScreen());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, this.width, this.height, 0xA6120D1C);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        // Centered classic title
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Graj w trybie wieloosobowym", this.width / 2, 13, 0xFFFFFFFF);

        // Full-width dark recessed server list band
        ctx.fill(0, bandTop, this.width, bandBot, MUTED_LIST_BG);
        ctx.fill(0, bandTop, this.width, bandTop + 1, 0x737A5CA6);
        ctx.fill(0, bandBot - 1, this.width, bandBot, 0x737A5CA6);

        hoveredIdx = -1;
        if (serverList == null || serverList.size() == 0) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, "Brak zapisanych serwerów", this.width / 2, (bandTop + bandBot) / 2 - 4, 0xD0FFFFFF);
        } else {
            int listH = bandBot - bandTop - 12;
            int visible = Math.max(1, listH / (ROW_H + ROW_GAP));
            for (int r = 0; r < visible; r++) {
                int idx = scrollOffset + r;
                if (idx >= serverList.size()) break;
                int ry = bandTop + 8 + r * (ROW_H + ROW_GAP);
                if (modalMode == 0 && hit(mouseX, mouseY, listX - 8, ry, listW + 16, ROW_H)) {
                    hoveredIdx = idx;
                }
            }
            for (int r = 0; r < visible; r++) {
                int idx = scrollOffset + r;
                if (idx >= serverList.size()) break;
                int ry = bandTop + 8 + r * (ROW_H + ROW_GAP);
                ServerInfo info = serverList.get(idx);
                boolean active = idx == selectedIdx;
                boolean isHover = idx == hoveredIdx;
                boolean isNeighbor = hoveredIdx >= 0 && Math.abs(idx - hoveredIdx) == 1;
                int expand = isHover ? 6 : (isNeighbor ? 2 : 0);
                int rx = listX - expand;
                int rw = listW + expand * 2;

                int fill = (active || isHover) ? MUTED_CENTER_ACTIVE : MUTED_CENTER;
                int rim = (active || isHover) ? MUTED_BORDER_ACTIVE : MUTED_BORDER;
                VoidWidgets.drawRoundedRect(ctx, rx, ry, rw, ROW_H, 8, fill, VoidWidgets.darken(fill, 0.90f), rim, 1.0f);

                // Square rounded icon box
                int icSize = isHover ? 26 : 24;
                int icY = ry + (ROW_H - icSize) / 2;
                VoidWidgets.drawRoundedRect(ctx, rx + 7, icY, icSize, icSize, 5, 0xD9221A32, 0xE6191326, rim, 1.0f);
                String sName = (info.name != null && !info.name.isEmpty()) ? info.name : "S";
                String sAddr = info.address != null ? info.address : "";
                ctx.drawCenteredTextWithShadow(this.textRenderer, sName.substring(0, 1).toUpperCase(), rx + 7 + icSize / 2, icY + (icSize - 8) / 2, 0xFFFFFFFF);

                ctx.drawTextWithShadow(this.textRenderer, sName, rx + 40, ry + 9, 0xFFFFFFFF);
                ctx.drawText(this.textRenderer, sAddr, rx + 40, ry + 21, 0xD9FFFFFF, false);

                // Classic 5-bar ping indicator
                boolean hasPing = info.ping > 0;
                int filled = !hasPing ? 0 : (info.ping < 30 ? 5 : (info.ping < 60 ? 4 : (info.ping < 120 ? 3 : 2)));
                int bx = rx + rw - 24;
                for (int b = 0; b < 5; b++) {
                    int bh = 2 + b * 2;
                    ctx.fill(bx + b * 3, ry + 20 - bh, bx + b * 3 + 2, ry + 20, b < filled ? 0xFF7EE081 : 0x40FFFFFF);
                }
                if (hasPing) {
                    String pt = info.ping + "ms";
                    ctx.drawText(this.textRenderer, pt, bx - this.textRenderer.getWidth(pt) - 5, ry + 12, 0xF0FFFFFF, false);
                }
            }
        }

        // Notice line above bottom buttons
        if (!notice.isEmpty() && System.currentTimeMillis() - noticeAt < 2400L) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, notice, this.width / 2, r1y - 12, 0xFFFFFFFF);
        }

        // Row 1: 3 wide muted dusty-violet rounded buttons
        for (int i = 0; i < 3; i++) {
            boolean hv = modalMode == 0 && hit(mouseX, mouseY, r1x[i], r1y, r1w, btnH);
            int bg = hv ? MUTED_BTN_BG_HOVER : MUTED_BTN_BG;
            VoidWidgets.drawRoundedRect(ctx, r1x[i], r1y, r1w, btnH, 7, bg, VoidWidgets.darken(bg, 0.92f), hv ? MUTED_BORDER_ACTIVE : MUTED_BORDER, 1.0f);
            ctx.drawCenteredTextWithShadow(this.textRenderer, R1_LABELS[i], r1x[i] + r1w / 2, r1y + 6, 0xFFFFFFFF);
        }

        // Row 2: 4 muted dusty-violet rounded buttons
        for (int i = 0; i < 4; i++) {
            boolean hv = modalMode == 0 && hit(mouseX, mouseY, r2x[i], r2y, r2w, btnH);
            int bg = hv ? MUTED_BTN_BG_HOVER : MUTED_BTN_BG;
            VoidWidgets.drawRoundedRect(ctx, r2x[i], r2y, r2w, btnH, 7, bg, VoidWidgets.darken(bg, 0.92f), hv ? MUTED_BORDER_ACTIVE : MUTED_BORDER, 1.0f);
            ctx.drawCenteredTextWithShadow(this.textRenderer, R2_LABELS[i], r2x[i] + r2w / 2, r2y + 6, 0xFFFFFFFF);
        }

        // Rounded muted dusty-violet modal for Add / Edit / Direct Connect
        if (modalMode != 0) {
            ctx.fill(0, 0, this.width, this.height, 0xB80D0914);
            VoidWidgets.drawRoundedRect(ctx, modX, modY, modW, modH, 10, 0xF0221A32, 0xF51A1326, MUTED_BORDER, 1.0f);
            String mTitle = modalMode == 1 ? "Dodaj serwer" : (modalMode == 2 ? "Edytuj serwer" : "Bezpośrednie połączenie");
            ctx.drawCenteredTextWithShadow(this.textRenderer, mTitle, modX + modW / 2, modY + 12, 0xFFFFFFFF);

            boolean blink = (System.currentTimeMillis() / 500L) % 2L == 0L;
            if (modalMode != 3) {
                ctx.drawText(this.textRenderer, "Nazwa serwera", nameX, nameY - 10, 0xFFFFFFFF, false);
                VoidWidgets.drawRoundedRect(ctx, nameX, nameY, nameW, inputH, 6, MUTED_INPUT_BG, VoidWidgets.darken(MUTED_INPUT_BG, 0.92f), modalFocus == 0 ? MUTED_BORDER_ACTIVE : MUTED_BORDER, 1.0f);
                ctx.drawText(this.textRenderer, draftName + (modalFocus == 0 && blink ? "|" : ""), nameX + 7, nameY + 6, 0xFFFFFFFF, false);
            }
            ctx.drawText(this.textRenderer, "Adres serwera", addrX, addrY - 10, 0xFFFFFFFF, false);
            VoidWidgets.drawRoundedRect(ctx, addrX, addrY, addrW, inputH, 6, MUTED_INPUT_BG, VoidWidgets.darken(MUTED_INPUT_BG, 0.92f), modalFocus == 1 ? MUTED_BORDER_ACTIVE : MUTED_BORDER, 1.0f);
            ctx.drawText(this.textRenderer, draftAddress + (modalFocus == 1 && blink ? "|" : ""), addrX + 7, addrY + 6, 0xFFFFFFFF, false);

            boolean hOk = hit(mouseX, mouseY, okX, okY, nameW, 20);
            VoidWidgets.drawRoundedRect(ctx, okX, okY, nameW, 20, 7, hOk ? MUTED_BTN_BG_HOVER : MUTED_BTN_BG, VoidWidgets.darken(hOk ? MUTED_BTN_BG_HOVER : MUTED_BTN_BG, 0.92f), hOk ? MUTED_BORDER_ACTIVE : MUTED_BORDER, 1.0f);
            ctx.drawCenteredTextWithShadow(this.textRenderer, modalMode == 3 ? "Dołącz do serwera" : "Gotowe", okX + nameW / 2, okY + 6, 0xFFFFFFFF);

            boolean hCan = hit(mouseX, mouseY, cancelX, cancelY, nameW, 20);
            VoidWidgets.drawRoundedRect(ctx, cancelX, cancelY, nameW, 20, 7, hCan ? MUTED_BTN_BG_HOVER : MUTED_BTN_BG, VoidWidgets.darken(hCan ? MUTED_BTN_BG_HOVER : MUTED_BTN_BG, 0.92f), hCan ? MUTED_BORDER_ACTIVE : MUTED_BORDER, 1.0f);
            ctx.drawCenteredTextWithShadow(this.textRenderer, "Anuluj", cancelX + nameW / 2, cancelY + 6, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
