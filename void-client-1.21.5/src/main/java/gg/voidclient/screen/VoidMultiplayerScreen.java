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
 * Ametyst Obsidian 2.0 Multiplayer Dashboard — Complete Ground-Up Redesign:
 *  - Centered floating frosted obsidian window (replaces old full-width vanilla band!)
 *  - Top bar with count badge & quick pills (Odśwież, Bezpośrednie, + Dodaj, Wróć)
 *  - Clean server cards with colored monogram tile, ping pill + signal bars, active prism rail
 *  - Floating bottom dock with Pearl "Dołącz do serwera" CTA + Edytuj + Usuń
 */
public final class VoidMultiplayerScreen extends Screen {
    public static boolean bypassCustomOnce = false;
    private static final int ROW_H = 38;
    private static final int ROW_GAP = 5;

    private final @Nullable Screen parent;
    private @Nullable ServerList serverList;
    private int selectedIdx = -1;
    private int scrollOffset = 0;
    private long lastClickTime = 0L;
    private int lastClickIdx = -1;
    private String notice = "";
    private long noticeAt = 0L;

    private int modalMode = 0; // 0=none, 1=add, 2=edit, 3=direct
    private int modalFocus = 1;
    private String draftName = "";
    private String draftAddress = "";

    private int winX, winY, winW, winH;
    private int listX, listY, listW, listH;
    private final int[] topX = new int[4];
    private final int[] topW = new int[4];
    private int topY, topH = 18;
    private static final String[] TOP_LABELS = { "Odśwież", "Bezpośrednie", "+ Dodaj", "Wróć" };

    private int joinX, joinY, joinW, joinH = 22;
    private int editX, editY, editW = 58, delX, delY, delW = 54;

    private int modX, modY, modW = 240, modH = 152;
    private int nameX, nameY, nameW, inputH = 20;
    private int addrX, addrY, addrW;
    private int okX, okY, cancelX, cancelY, modBtnW;
    private float[] rowHover = new float[0];

    public VoidMultiplayerScreen(@Nullable Screen parent) {
        super(Text.literal("Serwery"));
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
        winW = Math.min(520, Math.max(296, this.width - 28));
        winH = Math.min(316, Math.max(198, this.height - 24));
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;

        topY = winY + 11;
        int curRight = winX + winW - 12;
        for (int i = 3; i >= 0; i--) {
            topW[i] = this.textRenderer.getWidth(TOP_LABELS[i]) + 14;
            topX[i] = curRight - topW[i];
            curRight = topX[i] - 5;
        }

        listX = winX + 12;
        listY = winY + 38;
        listW = winW - 24;
        listH = winH - 38 - 40;

        int dockY = winY + winH - 30;
        joinW = Math.min(148, Math.max(106, winW - 156));
        joinX = winX + 12;
        joinY = dockY;
        editX = winX + winW - 12 - delW - 5 - editW;
        editY = dockY;
        delX = winX + winW - 12 - delW;
        delY = dockY;

        modW = Math.min(252, this.width - 28);
        modH = (modalMode == 3) ? 118 : 154;
        modX = (this.width - modW) / 2;
        modY = (this.height - modH) / 2;
        nameX = modX + 14;
        nameW = modW - 28;
        nameY = modY + 42;
        addrX = nameX;
        addrW = nameW;
        addrY = (modalMode == 3) ? (modY + 42) : (modY + 76);
        modBtnW = (nameW - 6) / 2;
        okX = nameX;
        okY = modY + modH - 30;
        cancelX = nameX + modBtnW + 6;
        cancelY = okY;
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
            if (hit(mouseX, mouseY, okX, okY, modBtnW, 20)) { submitModal(); return true; }
            if (hit(mouseX, mouseY, cancelX, cancelY, modBtnW, 20)) { modalMode = 0; return true; }
            return true;
        }
        for (int i = 0; i < 4; i++) {
            if (hit(mouseX, mouseY, topX[i], topY, topW[i], topH)) {
                if (i == 0) { reloadServers(); showNotice("Odświeżono listę"); }
                else if (i == 1) openModal(3);
                else if (i == 2) openModal(1);
                else this.close();
                return true;
            }
        }
        if (hit(mouseX, mouseY, joinX, joinY, joinW, joinH)) { connectSelected(); return true; }
        if (hit(mouseX, mouseY, editX, editY, editW, joinH)) { openModal(2); return true; }
        if (hit(mouseX, mouseY, delX, delY, delW, joinH)) { deleteSelected(); return true; }

        if (serverList != null && hit(mouseX, mouseY, listX, listY, listW, listH)) {
            int visible = Math.max(1, listH / (ROW_H + ROW_GAP));
            for (int r = 0; r < visible; r++) {
                int idx = scrollOffset + r;
                if (idx >= serverList.size()) break;
                int ry = listY + r * (ROW_H + ROW_GAP);
                if (hit(mouseX, mouseY, listX, ry, listW, ROW_H)) {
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
        if (modalMode == 0 && mouseY >= listY && mouseY <= listY + listH) {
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
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x7A06070C, 0xC405050A);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.22f);

        float openP = VoidWidgets.genieProgress(0.0f);
        VoidWidgets.drawObsidianWindow(ctx, winX, winY, winW, winH, 10, Math.max(0.18f, openP));
        VoidWidgets.drawAuroraAccentBar(ctx, winX + 20, winY + 34, winW - 40, 1);

        // Top bar title + count badge
        VoidWidgets.drawScaledText(ctx, this.textRenderer, "Serwery", winX + 14, winY + 14, 1.2f, VoidWidgets.TEXT_MAIN, true);
        int cnt = serverList == null ? 0 : serverList.size();
        int cntX = winX + 14 + Math.round(this.textRenderer.getWidth("Serwery") * 1.2f) + 8;
        VoidWidgets.drawBadgePill(ctx, this.textRenderer, cntX, winY + 14, String.valueOf(cnt), 0xFFD8B4FE, 0xCC1E1832, 0x66A78BFA);

        for (int i = 0; i < 4; i++) {
            boolean hv = modalMode == 0 && hit(mouseX, mouseY, topX[i], topY, topW[i], topH);
            boolean primary = (i == 2);
            VoidWidgets.drawCapsule(ctx, topX[i], topY, topW[i], topH,
                primary ? (hv ? 0xFFFFFFFF : 0xFFEFEAFF) : (hv ? 0xE0212334 : 0xB8141620),
                primary ? (hv ? 0xFFE9E2FF : 0xFFD4CCF8) : (hv ? 0xEE141622 : 0xCC0B0C13),
                primary ? 0xFFFFFFFF : (hv ? 0x77C4B5FD : 0x26FFFFFF), 1.0f);
            ctx.drawText(this.textRenderer, TOP_LABELS[i], topX[i] + 7, topY + 5, primary ? VoidWidgets.INK_DARK : (hv ? VoidWidgets.TEXT_MAIN : VoidWidgets.TEXT_MUTED), !primary);
        }

        // Server cards deck
        if (serverList == null || serverList.size() == 0) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, "Brak zapisanych serwerów", listX + listW / 2, listY + listH / 2 - 4, VoidWidgets.TEXT_MUTED);
        } else {
            if (rowHover.length != serverList.size()) rowHover = new float[serverList.size()];
            int visible = Math.max(1, listH / (ROW_H + ROW_GAP));
            for (int r = 0; r < visible; r++) {
                int idx = scrollOffset + r;
                if (idx >= serverList.size()) break;
                int ry = listY + r * (ROW_H + ROW_GAP);
                ServerInfo info = serverList.get(idx);
                boolean active = idx == selectedIdx;
                boolean hv = modalMode == 0 && hit(mouseX, mouseY, listX, ry, listW, ROW_H);
                rowHover[idx] += ((hv ? 1.0f : 0.0f) - rowHover[idx]) * 0.24f;
                float ha = rowHover[idx];

                int top = active ? 0xE01F1A36 : VoidWidgets.lerpArgb(0xC212131C, 0xE01D2030, ha);
                int bot = active ? 0xEA120F22 : VoidWidgets.lerpArgb(0xCC0A0B11, 0xEA121420, ha);
                int rim = active ? 0x88C4B5FD : VoidWidgets.lerpArgb(0x20FFFFFF, 0x55E9D5FF, ha);
                if (ha > 0.1f) VoidWidgets.drawSoftGlowBorder(ctx, listX, ry, listW, ROW_H, 6, (Math.round(28.0f * ha) << 24) | 0xA78BFA, 2);
                VoidWidgets.drawRoundedRect(ctx, listX, ry, listW, ROW_H, 6, top, bot, rim, 1.0f);
                if (active) VoidWidgets.drawActiveRail(ctx, listX + 1, ry + 6, ROW_H - 12);
                if (ha > 0.08f) {
                    float hs = (float) ((VoidWidgets.animTime() * 0.65 + idx * 0.16) % 1.3) - 0.15f;
                    VoidWidgets.drawShimmerSweep(ctx, listX, ry, listW, ROW_H, 6, hs, ha * 0.35f);
                }

                String sName = info.name != null ? info.name : "Serwer";
                String sAddr = info.address != null ? info.address : "";
                VoidWidgets.drawMonogramTile(ctx, this.textRenderer, listX + 8, ry + 7, 24, sAddr + sName, sName);
                ctx.drawTextWithShadow(this.textRenderer, sName, listX + 40, ry + 9, VoidWidgets.TEXT_MAIN);
                ctx.drawText(this.textRenderer, sAddr, listX + 40, ry + 21, VoidWidgets.TEXT_DIM, false);

                boolean hasPing = info.ping > 0;
                String pingTxt = hasPing ? (info.ping + " ms") : "offline";
                int pCol = !hasPing ? VoidWidgets.TEXT_DIM : (info.ping < 80 ? 0xFF34D399 : (info.ping < 180 ? 0xFFFBBF24 : 0xFFFB7185));
                int pw = this.textRenderer.getWidth(pingTxt) + 22;
                int pbx = listX + listW - pw - 8;
                VoidWidgets.drawCapsule(ctx, pbx, ry + 11, pw, 15, 0xAA0C0D14, 0xCC08090E, 0x26FFFFFF, 1.0f);
                int barsX = pbx + 6;
                int activeBars = !hasPing ? 0 : (info.ping < 60 ? 4 : (info.ping < 120 ? 3 : (info.ping < 220 ? 2 : 1)));
                for (int b = 0; b < 4; b++) {
                    int bh = 2 + b * 2;
                    ctx.fill(barsX + b * 3, ry + 22 - bh, barsX + b * 3 + 2, ry + 22, b < activeBars ? pCol : 0x33FFFFFF);
                }
                ctx.drawText(this.textRenderer, pingTxt, barsX + 14, ry + 15, pCol, false);
            }
        }

        // Bottom floating action bar
        VoidWidgets.drawPrismDivider(ctx, winX + 12, winY + winH - 36, winW - 24);
        boolean hJoin = modalMode == 0 && hit(mouseX, mouseY, joinX, joinY, joinW, joinH);
        if (hJoin) VoidWidgets.drawSoftGlowBorder(ctx, joinX, joinY, joinW, joinH, 6, 0x44C4B5FD, 3);
        VoidWidgets.drawRoundedRect(ctx, joinX, joinY, joinW, joinH, 6,
            hJoin ? 0xFFFFFFFF : 0xFFF3F1FF, hJoin ? 0xFFEDE9FE : 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
        VoidWidgets.drawIcon(ctx, VoidWidgets.ICON_PLAY, joinX + 14, joinY + joinH / 2, VoidWidgets.INK_DARK);
        ctx.drawText(this.textRenderer, "Dołącz do serwera", joinX + 26, joinY + 7, VoidWidgets.INK_DARK, false);

        boolean hEdit = modalMode == 0 && hit(mouseX, mouseY, editX, editY, editW, joinH);
        VoidWidgets.drawRoundedRect(ctx, editX, editY, editW, joinH, 6, hEdit ? 0xE0212334 : 0xB8141620, hEdit ? 0xEE141622 : 0xCC0B0C13, hEdit ? 0x77C4B5FD : 0x26FFFFFF, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Edytuj", editX + editW / 2, editY + 7, hEdit ? VoidWidgets.TEXT_MAIN : VoidWidgets.TEXT_MUTED);

        boolean hDel = modalMode == 0 && hit(mouseX, mouseY, delX, delY, delW, joinH);
        VoidWidgets.drawRoundedRect(ctx, delX, delY, delW, joinH, 6, hDel ? 0xE64B1C28 : 0xB8211016, hDel ? 0xEE2B0E17 : 0xCC12080C, hDel ? 0xD8FB7185 : 0x44FB7185, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Usuń", delX + delW / 2, delY + 7, hDel ? 0xFFFFFFFF : 0xFFFB7185);

        if (!notice.isEmpty() && System.currentTimeMillis() - noticeAt < 2400L) {
            ctx.drawText(this.textRenderer, notice, joinX + joinW + 10, joinY + 7, 0xFF6EE7B7, false);
        }

        // Sleek frosted modal for Add / Edit / Direct Connect
        if (modalMode != 0) {
            ctx.fill(0, 0, this.width, this.height, 0xAA05050A);
            VoidWidgets.drawObsidianWindow(ctx, modX, modY, modW, modH, 9, 0.98f);
            String mTitle = modalMode == 1 ? "Dodaj serwer" : (modalMode == 2 ? "Edytuj serwer" : "Bezpośrednie połączenie");
            ctx.drawCenteredTextWithShadow(this.textRenderer, mTitle, modX + modW / 2, modY + 12, VoidWidgets.TEXT_MAIN);
            VoidWidgets.drawAuroraAccentBar(ctx, modX + 22, modY + 25, modW - 44, 1);

            boolean blink = (System.currentTimeMillis() / 500L) % 2L == 0L;
            if (modalMode != 3) {
                ctx.drawText(this.textRenderer, "Nazwa serwera", nameX, nameY - 10, VoidWidgets.TEXT_MUTED, false);
                if (modalFocus == 0) VoidWidgets.drawSoftGlowBorder(ctx, nameX, nameY, nameW, inputH, 5, 0x33A78BFA, 2);
                VoidWidgets.drawRoundedRect(ctx, nameX, nameY, nameW, inputH, 5, 0xE00C0D14, 0xE808090E, modalFocus == 0 ? 0xCCC4B5FD : 0x26FFFFFF, 1.0f);
                ctx.drawText(this.textRenderer, draftName + (modalFocus == 0 && blink ? "|" : ""), nameX + 7, nameY + 6, VoidWidgets.TEXT_MAIN, false);
            }
            ctx.drawText(this.textRenderer, "Adres serwera", addrX, addrY - 10, VoidWidgets.TEXT_MUTED, false);
            if (modalFocus == 1) VoidWidgets.drawSoftGlowBorder(ctx, addrX, addrY, addrW, inputH, 5, 0x33A78BFA, 2);
            VoidWidgets.drawRoundedRect(ctx, addrX, addrY, addrW, inputH, 5, 0xE00C0D14, 0xE808090E, modalFocus == 1 ? 0xCCC4B5FD : 0x26FFFFFF, 1.0f);
            ctx.drawText(this.textRenderer, draftAddress + (modalFocus == 1 && blink ? "|" : ""), addrX + 7, addrY + 6, VoidWidgets.TEXT_MAIN, false);

            boolean hovOk = hit(mouseX, mouseY, okX, okY, modBtnW, 20);
            VoidWidgets.drawRoundedRect(ctx, okX, okY, modBtnW, 20, 5, hovOk ? 0xFFFFFFFF : 0xFFF3F1FF, hovOk ? 0xFFEDE9FE : 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
            ctx.drawCenteredTextWithShadow(this.textRenderer, modalMode == 3 ? "Połącz" : "Zapisz", okX + modBtnW / 2, okY + 6, VoidWidgets.INK_DARK);

            boolean hovCancel = hit(mouseX, mouseY, cancelX, cancelY, modBtnW, 20);
            VoidWidgets.drawRoundedRect(ctx, cancelX, cancelY, modBtnW, 20, 5, hovCancel ? 0xE0212334 : 0xB8141620, hovCancel ? 0xEE141622 : 0xCC0B0C13, 0x26FFFFFF, 1.0f);
            ctx.drawCenteredTextWithShadow(this.textRenderer, "Anuluj", cancelX + modBtnW / 2, cancelY + 6, VoidWidgets.TEXT_MUTED);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
