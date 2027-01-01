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
 * Classic vanilla Minecraft Multiplayer layout, restyled ONLY in shape and color:
 * - Rounded corners on server rows, buttons, inputs, and dialogs
 * - Calm, muted dusty-purple interior with a stronger muted purple border (no neon glow)
 * - Clean white text everywhere
 */
public final class VoidMultiplayerScreen extends Screen {
    public static boolean bypassCustomOnce = false;

    // Calm muted purple palette (no neon)
    private static final int LIST_BAND_BG = 0x99140F1E;
    private static final int LIST_BAND_LINE = 0x737A5CA6;
    private static final int ROW_FILL = 0x9E2E2442;
    private static final int ROW_FILL_ACTIVE = 0xBA42335E;
    private static final int BTN_FILL = 0xC734284A;
    private static final int BTN_FILL_HOVER = 0xE0483766;
    private static final int INPUT_FILL = 0xD1241C34;
    private static final int BORDER_MUTED = 0xD97A5CA6;
    private static final int BORDER_ACTIVE = 0xF29A7EC6;
    private static final int MODAL_BG = 0xED221A32;
    private static final int TEXT_WHITE = 0xFFFFFFFF;

    private final @Nullable Screen parent;
    private @Nullable ServerList serverList;
    private int selectedIdx = -1;
    private int scrollOffset = 0;
    private long lastClickTime = 0L;
    private int lastClickIdx = -1;

    private String statusNotice = "";
    private long statusNoticeAt = 0L;

    // Classic modal: 0 = none, 1 = add, 2 = edit, 3 = direct connect
    private int modalMode = 0;
    private int modalFocus = 1; // 0 = name, 1 = address
    private String draftName = "";
    private String draftAddress = "";

    // Classic Minecraft layout bounds
    private int listTop, listBottom, rowW, rowX;
    private final int rowH = 36;
    private final int rowGap = 4;
    // Smooth macOS Dock-style hover magnification state (pushes neighbors apart)
    private float[] hoverAnim = new float[0];
    private int[] drawRowX = new int[0];
    private int[] drawRowY = new int[0];
    private int[] drawRowW = new int[0];
    private int[] drawRowH = new int[0];

    // Classic 2-row bottom button layout:
    // Row 1 (3 buttons): Dołącz do serwera | Bezpośrednie połączenie | Dodaj serwer
    // Row 2 (4 buttons): Edytuj | Usuń | Odśwież | Anuluj
    private final int[] btnX = new int[7];
    private final int[] btnY = new int[7];
    private final int[] btnW = new int[7];
    private final int btnH = 20;
    private static final String[] BTN_LABELS = {
        "Dołącz do serwera",
        "Bezpośrednie połączenie",
        "Dodaj serwer",
        "Edytuj",
        "Usuń",
        "Odśwież",
        "Anuluj"
    };

    // Modal bounds
    private int modX, modY, modW = 220, modH = 148;
    private int nameX, nameY, nameW, inputH = 20;
    private int addrX, addrY, addrW;
    private int okX, okY, cancelX, cancelY, modBtnW;

    public VoidMultiplayerScreen(@Nullable Screen parent) {
        super(Text.literal("Graj w trybie wieloosobowym"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        if (this.client != null && this.serverList == null) {
            reloadServers();
        }
        computeLayout();
    }

    private void reloadServers() {
        if (this.client == null) return;
        this.serverList = new ServerList(this.client);
        this.serverList.loadFile();
        this.scrollOffset = 0;
        if (this.serverList.size() > 0 && selectedIdx < 0) {
            selectedIdx = 0;
        }
        if (selectedIdx >= this.serverList.size()) {
            selectedIdx = this.serverList.size() - 1;
        }
    }

    private void computeLayout() {
        listTop = 32;
        listBottom = this.height - 64;
        rowW = Math.min(305, Math.max(220, this.width - 40));
        rowX = (this.width - rowW) / 2;

        // Classic vanilla 3-button row 1 + 4-button row 2
        int totalW = Math.min(308, Math.max(256, this.width - 24));
        int startX = (this.width - totalW) / 2;
        int gap = 4;
        int r1Y = this.height - 52;
        int r2Y = this.height - 28;

        int w1 = (totalW - gap * 2) / 3;
        for (int i = 0; i < 3; i++) {
            btnX[i] = startX + i * (w1 + gap);
            btnY[i] = r1Y;
            btnW[i] = (i == 2) ? (startX + totalW - btnX[i]) : w1;
        }
        int w2 = (totalW - gap * 3) / 4;
        for (int i = 0; i < 4; i++) {
            int idx = 3 + i;
            btnX[idx] = startX + i * (w2 + gap);
            btnY[idx] = r2Y;
            btnW[idx] = (i == 3) ? (startX + totalW - btnX[idx]) : w2;
        }

        // Classic centered Add / Edit / Direct Connect modal
        modW = Math.min(228, this.width - 28);
        modH = (modalMode == 3) ? 116 : 154;
        modX = (this.width - modW) / 2;
        modY = (this.height - modH) / 2;
        nameX = modX + 14;
        nameW = modW - 28;
        nameY = modY + 38;
        addrX = nameX;
        addrW = nameW;
        addrY = (modalMode == 3) ? (modY + 38) : (modY + 74);
        modBtnW = nameW;
        okX = nameX;
        cancelX = nameX;
        okY = modY + modH - 48;
        cancelY = modY + modH - 24;
    }

    private void showNotice(String msg) {
        statusNotice = msg;
        statusNoticeAt = System.currentTimeMillis();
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
            if (serverList == null || selectedIdx < 0 || selectedIdx >= serverList.size()) {
                modalMode = 0;
                return;
            }
            ServerInfo info = serverList.get(selectedIdx);
            draftName = info.name;
            draftAddress = info.address;
            modalFocus = 0;
        } else if (mode == 1) {
            draftName = "";
            draftAddress = "";
            modalFocus = 0;
        } else {
            draftName = "";
            draftAddress = "";
            modalFocus = 1;
        }
        computeLayout();
    }

    private void submitModal() {
        String addr = draftAddress.trim();
        if (addr.length() < 3 || addr.contains(" ")) {
            showNotice("Podaj poprawny adres serwera.");
            return;
        }
        if (modalMode == 3) {
            String name = addr;
            ServerInfo info = new ServerInfo(name, addr, ServerInfo.ServerType.OTHER);
            modalMode = 0;
            connectTo(info);
            return;
        }
        if (serverList == null) return;
        String name = draftName.trim().isEmpty() ? addr : draftName.trim();
        if (modalMode == 1) {
            ServerInfo info = new ServerInfo(name, addr, ServerInfo.ServerType.OTHER);
            serverList.add(info, false);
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

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    /** Sleek frosted muted-purple rounded glass box with subtle inner top specular highlight. */
    private static void drawRoundedBox(DrawContext ctx, int x, int y, int w, int h, int fill, int border) {
        int bot = VoidWidgets.darken(fill, 0.78f);
        VoidWidgets.drawRoundedRect(ctx, x, y, w, h, 4, fill, bot, border, 1.0f);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        if (modalMode != 0) {
            if (modalMode != 3 && hit(mouseX, mouseY, nameX, nameY, nameW, inputH)) {
                modalFocus = 0;
                return true;
            }
            if (hit(mouseX, mouseY, addrX, addrY, addrW, inputH)) {
                modalFocus = 1;
                return true;
            }
            if (hit(mouseX, mouseY, okX, okY, modBtnW, btnH)) {
                submitModal();
                return true;
            }
            if (hit(mouseX, mouseY, cancelX, cancelY, modBtnW, btnH)) {
                modalMode = 0;
                return true;
            }
            return true;
        }

        for (int i = 0; i < BTN_LABELS.length; i++) {
            if (hit(mouseX, mouseY, btnX[i], btnY[i], btnW[i], btnH)) {
                switch (i) {
                    case 0 -> connectSelected();
                    case 1 -> openModal(3);
                    case 2 -> openModal(1);
                    case 3 -> openModal(2);
                    case 4 -> deleteSelected();
                    case 5 -> {
                        reloadServers();
                        showNotice("Odświeżono.");
                    }
                    case 6 -> this.close();
                    default -> {
                    }
                }
                return true;
            }
        }

        if (serverList != null && mouseY >= listTop && mouseY <= listBottom) {
            int limit = Math.min(serverList.size(), drawRowY.length);
            for (int i = scrollOffset; i < limit; i++) {
                if (drawRowH[i] <= 0) continue;
                if (hit(mouseX, mouseY, drawRowX[i], drawRowY[i], drawRowW[i], drawRowH[i])) {
                    long now = System.currentTimeMillis();
                    if (lastClickIdx == i && now - lastClickTime < 350L) {
                        selectedIdx = i;
                        connectSelected();
                        return true;
                    }
                    selectedIdx = i;
                    lastClickIdx = i;
                    lastClickTime = now;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (modalMode == 0 && mouseY >= listTop && mouseY <= listBottom) {
            int visible = Math.max(1, (listBottom - listTop - 8) / (rowH + rowGap));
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
            if (modalFocus == 0 && modalMode != 3 && draftName.length() < 32) {
                draftName += chr;
                return true;
            }
            if (modalFocus == 1 && draftAddress.length() < 64 && chr != ' ') {
                draftAddress += chr;
                return true;
            }
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (modalMode != 0) {
                modalMode = 0;
            } else {
                this.close();
            }
            return true;
        }
        if (modalMode != 0) {
            if (keyCode == GLFW.GLFW_KEY_TAB && modalMode != 3) {
                modalFocus = modalFocus == 0 ? 1 : 0;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (modalFocus == 0 && modalMode != 3 && !draftName.isEmpty()) {
                    draftName = draftName.substring(0, draftName.length() - 1);
                } else if (modalFocus == 1 && !draftAddress.isEmpty()) {
                    draftAddress = draftAddress.substring(0, draftAddress.length() - 1);
                }
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                submitModal();
                return true;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            connectSelected();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent != null ? this.parent : new VoidTitleScreen());
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, this.width, this.height, 0x88120D1C);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.18f);
        // Classic centered Minecraft title
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Graj w trybie wieloosobowym", this.width / 2, 16, TEXT_WHITE);

        // Classic full-width recessed server list band with delicate animated aurora hairlines
        ctx.fill(0, listTop, this.width, listBottom, LIST_BAND_BG);
        ctx.fill(0, listTop, this.width, listTop + 1, LIST_BAND_LINE);
        ctx.fill(0, listBottom - 1, this.width, listBottom, LIST_BAND_LINE);
        VoidWidgets.drawAuroraAccentBar(ctx, 0, listTop, this.width, 1);
        VoidWidgets.drawAuroraAccentBar(ctx, 0, listBottom - 1, this.width, 1);

        if (serverList == null || serverList.size() == 0) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, "Brak zapisanych serwerów", this.width / 2, (listTop + listBottom) / 2 - 4, TEXT_WHITE);
        } else {
            int count = serverList.size();
            if (hoverAnim.length != count) {
                hoverAnim = new float[count];
                drawRowX = new int[count];
                drawRowY = new int[count];
                drawRowW = new int[count];
                drawRowH = new int[count];
            }
            int visible = Math.max(1, (listBottom - listTop - 8) / (rowH + rowGap));
            int endIdx = Math.min(count, scrollOffset + visible);

            // Detect hovered row against last frame bounds (keeps neighboring push rock-solid)
            int hoveredIdx = -1;
            if (modalMode == 0 && mouseY >= listTop && mouseY <= listBottom) {
                for (int i = scrollOffset; i < endIdx; i++) {
                    int hx = drawRowH[i] > 0 ? drawRowX[i] : rowX;
                    int hy = drawRowH[i] > 0 ? drawRowY[i] : (listTop + 4 + (i - scrollOffset) * (rowH + rowGap));
                    int hw = drawRowH[i] > 0 ? drawRowW[i] : rowW;
                    int hh = drawRowH[i] > 0 ? drawRowH[i] : rowH;
                    if (hit(mouseX, mouseY, hx, hy, hw, hh)) {
                        hoveredIdx = i;
                        break;
                    }
                }
            }

            // Smooth macOS Dock bell-curve magnification
            for (int i = 0; i < count; i++) {
                float target = 0.0f;
                if (hoveredIdx >= 0) {
                    int dist = Math.abs(i - hoveredIdx);
                    if (dist == 0) target = 1.0f;
                    else if (dist == 1) target = 0.36f;
                }
                hoverAnim[i] += (target - hoverAnim[i]) * 0.22f;
                if (Math.abs(hoverAnim[i]) < 0.005f && target == 0.0f) hoverAnim[i] = 0.0f;
            }

            // Clear previous frame rects now that hover detection is done
            for (int i = 0; i < count; i++) drawRowH[i] = 0;

            // Stack rows dynamically so neighbors slide smoothly apart to make room
            int ry = listTop + 4;
            for (int i = scrollOffset; i < endIdx; i++) {
                float a = hoverAnim[i];
                int curH = rowH + Math.round(a * 9.0f);
                int padX = Math.round(a * 7.0f);
                int curX = rowX - padX;
                int curW = rowW + padX * 2;
                if (ry + curH > listBottom - 2) break;

                drawRowX[i] = curX;
                drawRowY[i] = ry;
                drawRowW[i] = curW;
                drawRowH[i] = curH;

                ServerInfo info = serverList.get(i);
                boolean active = i == selectedIdx;
                boolean hov = i == hoveredIdx;
                if (hov) VoidWidgets.drawSoftGlowBorder(ctx, curX, ry, curW, curH, 4, 0x2CB89EFF, 2);
                drawRoundedBox(ctx, curX, ry, curW, curH, (active || hov) ? ROW_FILL_ACTIVE : ROW_FILL, (active || hov) ? BORDER_ACTIVE : BORDER_MUTED);
                if (hov) {
                    float hs = (float) ((VoidWidgets.animTime() * 0.55 + i * 0.18) % 1.35) - 0.18f;
                    VoidWidgets.drawShimmerSweep(ctx, curX, ry, curW, curH, 4, hs, 0.34f);
                }

                // Classic square icon slot (rounded, gently grows on hover)
                int iconSize = 28 + Math.round(a * 4.0f);
                int iconX = curX + 4;
                int iconY = ry + (curH - iconSize) / 2;
                drawRoundedBox(ctx, iconX, iconY, iconSize, iconSize, INPUT_FILL, (active || hov) ? BORDER_ACTIVE : BORDER_MUTED);
                String initial = (info.name != null && !info.name.isEmpty()) ? info.name.substring(0, 1).toUpperCase() : "S";
                ctx.drawCenteredTextWithShadow(this.textRenderer, initial, iconX + iconSize / 2, iconY + (iconSize - 8) / 2, TEXT_WHITE);

                // Classic 2-line server name & address/MOTD
                int textX = iconX + iconSize + 6;
                int textMid = ry + curH / 2;
                String sName = info.name != null ? info.name : "Serwer";
                String sAddr = info.address != null ? info.address : "";
                ctx.drawTextWithShadow(this.textRenderer, sName, textX, textMid - 10, TEXT_WHITE);
                ctx.drawText(this.textRenderer, sAddr, textX, textMid + 2, 0xEEFFFFFF, false);

                // Right ping + clean signal bars
                boolean hasPing = info.ping > 0;
                String pingTxt = hasPing ? (info.ping + " ms") : "—";
                int pCol = !hasPing ? 0xAAFFFFFF : (info.ping < 80 ? 0xFF6EE7B7 : (info.ping < 180 ? 0xFFFBBF24 : 0xFFFB7185));
                int barsX = curX + curW - 22;
                int barsY = textMid - 2;
                int activeBars = !hasPing ? 0 : (info.ping < 60 ? 4 : (info.ping < 120 ? 3 : (info.ping < 220 ? 2 : 1)));
                for (int b = 0; b < 4; b++) {
                    int bh = 3 + b * 2;
                    ctx.fill(barsX + b * 4, barsY - bh, barsX + b * 4 + 2, barsY, b < activeBars ? pCol : 0x44FFFFFF);
                }
                int pw = this.textRenderer.getWidth(pingTxt);
                ctx.drawText(this.textRenderer, pingTxt, barsX - pw - 6, textMid - 9, pCol, false);

                ry += curH + rowGap;
            }
        }

        // Classic 2-row bottom buttons (rounded, calm muted purple, white text)
        for (int i = 0; i < BTN_LABELS.length; i++) {
            boolean hov = modalMode == 0 && hit(mouseX, mouseY, btnX[i], btnY[i], btnW[i], btnH);
            drawRoundedBox(ctx, btnX[i], btnY[i], btnW[i], btnH, hov ? BTN_FILL_HOVER : BTN_FILL, hov ? BORDER_ACTIVE : BORDER_MUTED);
            VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, BTN_LABELS[i], btnX[i] + btnW[i] / 2, btnY[i] + 6, 0.85f, TEXT_WHITE, true);
        }

        if (!statusNotice.isEmpty() && System.currentTimeMillis() - statusNoticeAt < 2600L) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, statusNotice, this.width / 2, listBottom - 12, TEXT_WHITE);
        }

        // Classic centered Add / Edit / Direct Connect dialog
        if (modalMode != 0) {
            ctx.fill(0, 0, this.width, this.height, 0x990D0914);
            VoidWidgets.drawSoftGlowBorder(ctx, modX, modY, modW, modH, 5, 0x36B89EFF, 4);
            VoidWidgets.drawRoundedRect(ctx, modX, modY, modW, modH, 5, 0xF0281E3B, 0xF4161022, BORDER_ACTIVE, 1.0f);
            VoidWidgets.drawAuroraAccentBar(ctx, modX + 16, modY + 26, modW - 32, 1);
            String mTitle = modalMode == 1 ? "Dodaj serwer" : (modalMode == 2 ? "Edytuj serwer" : "Bezpośrednie połączenie");
            ctx.drawCenteredTextWithShadow(this.textRenderer, mTitle, modX + modW / 2, modY + 12, TEXT_WHITE);

            if (modalMode != 3) {
                ctx.drawTextWithShadow(this.textRenderer, "Nazwa serwera", nameX, nameY - 11, TEXT_WHITE);
                drawRoundedBox(ctx, nameX, nameY, nameW, inputH, INPUT_FILL, modalFocus == 0 ? BORDER_ACTIVE : BORDER_MUTED);
                ctx.drawText(this.textRenderer, draftName + (modalFocus == 0 ? "_" : ""), nameX + 6, nameY + 6, TEXT_WHITE, false);
            }

            ctx.drawTextWithShadow(this.textRenderer, "Adres serwera", addrX, addrY - 11, TEXT_WHITE);
            drawRoundedBox(ctx, addrX, addrY, addrW, inputH, INPUT_FILL, modalFocus == 1 ? BORDER_ACTIVE : BORDER_MUTED);
            ctx.drawText(this.textRenderer, draftAddress + (modalFocus == 1 ? "_" : ""), addrX + 6, addrY + 6, TEXT_WHITE, false);

            boolean hovOk = hit(mouseX, mouseY, okX, okY, modBtnW, btnH);
            drawRoundedBox(ctx, okX, okY, modBtnW, btnH, hovOk ? BTN_FILL_HOVER : BTN_FILL, hovOk ? BORDER_ACTIVE : BORDER_MUTED);
            ctx.drawCenteredTextWithShadow(this.textRenderer, modalMode == 3 ? "Dołącz do serwera" : "Gotowe", okX + modBtnW / 2, okY + 6, TEXT_WHITE);

            boolean hovCancel = hit(mouseX, mouseY, cancelX, cancelY, modBtnW, btnH);
            drawRoundedBox(ctx, cancelX, cancelY, modBtnW, btnH, hovCancel ? BTN_FILL_HOVER : BTN_FILL, hovCancel ? BORDER_ACTIVE : BORDER_MUTED);
            ctx.drawCenteredTextWithShadow(this.textRenderer, "Anuluj", cancelX + modBtnW / 2, cancelY + 6, TEXT_WHITE);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
