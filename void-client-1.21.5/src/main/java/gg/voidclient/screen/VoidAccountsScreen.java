package gg.voidclient.screen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import gg.voidclient.VoidClientMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ametyst Obsidian 2.0 Identity Vault — Two-Column Profile Redesign:
 *  - Left: Featured Active Identity Hero Card (large avatar, status badge, UUID, IAS button)
 *  - Right: Offline Account Switcher Vault + sleek add-account input bar
 */
public final class VoidAccountsScreen extends Screen {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ACCOUNTS_PATH = FabricLoader.getInstance().getConfigDir().resolve("void-accounts.json");

    private static final class AccountStore {
        String activeName = "";
        List<String> offlineAccounts = new ArrayList<>();
    }

    private final Screen parent;
    private final boolean iasLoaded;
    private final boolean modMenuLoaded;
    private final AccountStore store;
    private String inputNick = "";
    private boolean inputFocused = true;
    private String notice = "";
    private int noticeColor = 0xFF6EE7B7;

    private int winX, winY, winW, winH;
    private int leftX, leftY, leftW, leftH;
    private int rightX, rightY, rightW, rightH;
    private int inputX, inputY, inputW, inputH = 19;
    private int addX, addY, addW = 52;
    private int backX, backY, backW = 48;
    private int iasX, iasY, iasW, opX, opY, opW;

    public VoidAccountsScreen(Screen parent) {
        super(Text.literal("Konta"));
        this.parent = parent;
        this.iasLoaded = VoidIntegrations.isIasLoaded();
        this.modMenuLoaded = VoidIntegrations.isModMenuLoaded();
        this.store = loadStore();
    }

    private AccountStore loadStore() {
        AccountStore s = null;
        try { if (Files.exists(ACCOUNTS_PATH)) s = GSON.fromJson(Files.readString(ACCOUNTS_PATH, StandardCharsets.UTF_8), AccountStore.class); }
        catch (Exception ignored) {}
        if (s == null) s = new AccountStore();
        if (s.offlineAccounts == null) s.offlineAccounts = new ArrayList<>();
        if (s.activeName == null) s.activeName = "";
        return s;
    }

    private void saveStore() {
        try { Files.createDirectories(ACCOUNTS_PATH.getParent()); Files.writeString(ACCOUNTS_PATH, GSON.toJson(store), StandardCharsets.UTF_8); }
        catch (Exception ignored) {}
    }

    private boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        winW = Math.min(486, Math.max(296, this.width - 28));
        winH = Math.min(240, Math.max(186, this.height - 28));
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;

        backX = winX + winW - backW - 12;
        backY = winY + 10;

        leftX = winX + 12;
        leftY = winY + 38;
        leftW = Math.round((winW - 34) * 0.44f);
        leftH = winH - 50;

        rightX = leftX + leftW + 10;
        rightY = leftY;
        rightW = winX + winW - 12 - rightX;
        rightH = leftH;

        iasX = leftX + 10; iasW = leftW - 20; iasY = leftY + leftH - 28;
        opX = leftX + 10; opW = leftW - 20; opY = iasY - 24;

        inputX = rightX + 10;
        inputW = rightW - 20 - addW - 5;
        inputY = rightY + rightH - 29;
        addX = inputX + inputW + 5;
        addY = inputY;
    }

    private void addOffline() {
        String nick = inputNick.trim();
        if (!nick.matches("^[a-zA-Z0-9_]{3,16}$")) { notice = "Nick: 3-16 znaków (a-z, 0-9, _)"; noticeColor = 0xFFFB7185; return; }
        boolean exists = false;
        for (String e : store.offlineAccounts) if (e.equalsIgnoreCase(nick)) { exists = true; break; }
        if (!exists) store.offlineAccounts.add(nick);
        store.activeName = nick; saveStore(); inputNick = "";
        notice = "Aktywne: " + nick; noticeColor = 0xFF6EE7B7;
    }

    private void removeOffline(String nick) {
        store.offlineAccounts.removeIf(n -> n.equalsIgnoreCase(nick));
        if (store.activeName.equalsIgnoreCase(nick)) store.activeName = store.offlineAccounts.isEmpty() ? "" : store.offlineAccounts.get(0);
        saveStore(); notice = "Usunięto: " + nick; noticeColor = 0xFFC4B5FD;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        if (hit(mouseX, mouseY, backX, backY, backW, 18)) { this.close(); return true; }
        if (hit(mouseX, mouseY, opX, opY, opW, 19)) { VoidClientMod.CONFIG.cycleGuiOpacity(); return true; }
        if (hit(mouseX, mouseY, iasX, iasY, iasW, 20)) {
            if (iasLoaded) { if (!VoidIntegrations.openNativeIas(this.client, this)) { notice = "Błąd IAS"; noticeColor = 0xFFFB7185; } }
            else if (!VoidIntegrations.openNativeModMenu(this.client, this) && this.client != null) this.client.setScreen(new VoidModsScreen(this));
            return true;
        }
        inputFocused = hit(mouseX, mouseY, inputX, inputY, inputW, inputH);
        if (hit(mouseX, mouseY, addX, addY, addW, inputH)) { addOffline(); return true; }
        int show = Math.min(5, store.offlineAccounts.size());
        for (int i = 0; i < show; i++) {
            String nick = store.offlineAccounts.get(i);
            int rx = rightX + 10, ry = rightY + 26 + i * 23, rw = rightW - 20;
            if (hit(mouseX, mouseY, rx + rw - 18, ry, 18, 20)) { removeOffline(nick); return true; }
            if (hit(mouseX, mouseY, rx, ry, rw - 18, 20)) { store.activeName = nick; saveStore(); notice = "Wybrano: " + nick; noticeColor = 0xFF6EE7B7; return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (inputFocused && inputNick.length() < 16 && ((chr >= 'a' && chr <= 'z') || (chr >= 'A' && chr <= 'Z') || (chr >= '0' && chr <= '9') || chr == '_')) {
            inputNick += chr; return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) { this.close(); return true; }
        if (inputFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !inputNick.isEmpty()) { inputNick = inputNick.substring(0, inputNick.length() - 1); return true; }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) { addOffline(); return true; }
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
        ctx.fillGradient(0, 0, this.width, this.height, 0x7806070C, 0xC005050A);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.22f);
        VoidWidgets.drawObsidianWindow(ctx, winX, winY, winW, winH, 10, Math.max(0.2f, VoidWidgets.genieProgress(0.0f)));

        VoidWidgets.drawAmetystCrystal(ctx, winX + 18, winY + 18, 1);
        ctx.drawTextWithShadow(this.textRenderer, "Konta i profil", winX + 29, winY + 14, VoidWidgets.TEXT_MAIN);
        boolean hvB = hit(mouseX, mouseY, backX, backY, backW, 18);
        VoidWidgets.drawCapsule(ctx, backX, backY, backW, 18, hvB ? 0xE0212334 : 0xB8141620, hvB ? 0xEE141622 : 0xCC0B0C13, 0x28FFFFFF, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Wróć", backX + backW / 2, backY + 5, VoidWidgets.TEXT_MUTED);
        VoidWidgets.drawAuroraAccentBar(ctx, winX + 14, winY + 32, winW - 28, 1);

        // Left Identity Hero Card
        VoidWidgets.drawRoundedRect(ctx, leftX, leftY, leftW, leftH, 8, 0xD0131420, 0xE00A0B12, 0x2AFFFFFF, 1.0f);
        Session session = this.client != null ? this.client.getSession() : null;
        String baseName = session != null ? session.getUsername() : "Gracz";
        String activeName = !store.activeName.isEmpty() ? store.activeName : baseName;
        String uuidStr = !store.activeName.isEmpty()
            ? UUID.nameUUIDFromBytes(("OfflinePlayer:" + store.activeName).getBytes(StandardCharsets.UTF_8)).toString()
            : ((session != null && session.getUuidOrNull() != null) ? session.getUuidOrNull().toString() : "brak");
        if (uuidStr.length() > 18) uuidStr = uuidStr.substring(0, 18) + "..";

        VoidWidgets.drawGlowCircle(ctx, leftX + leftW / 2, leftY + 32, 24, 0x28A78BFA);
        VoidWidgets.drawAvatarWithDot(ctx, leftX + leftW / 2 - 16, leftY + 16, 32, true);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, activeName, leftX + leftW / 2, leftY + 56, 1.15f, VoidWidgets.TEXT_MAIN, true);
        String badge = !store.activeName.isEmpty() ? "OFFLINE" : (iasLoaded ? "IAS ON" : "SESJA");
        int bw = this.textRenderer.getWidth(badge) + 10;
        VoidWidgets.drawBadgePill(ctx, this.textRenderer, leftX + (leftW - bw) / 2, leftY + 71, badge, 0xFF6EE7B7, 0xAA0E1E1B, 0x5534D399);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "UUID: " + uuidStr, leftX + leftW / 2, leftY + 89, VoidWidgets.TEXT_DIM);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "MC " + VoidIntegrations.getMinecraftVersion(), leftX + leftW / 2, leftY + 101, VoidWidgets.TEXT_DIM);

        boolean hvOp = hit(mouseX, mouseY, opX, opY, opW, 19);
        VoidWidgets.drawRoundedRect(ctx, opX, opY, opW, 19, 5, hvOp ? 0xE0212334 : 0xB8141620, hvOp ? 0xEE141622 : 0xCC0B0C13, 0x28FFFFFF, 1.0f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Krycie GUI: " + Math.round(VoidClientMod.CONFIG.guiOpacity * 100f) + "%", opX + opW / 2, opY + 6, VoidWidgets.TEXT_MUTED);

        boolean hvIas = hit(mouseX, mouseY, iasX, iasY, iasW, 20);
        VoidWidgets.drawRoundedRect(ctx, iasX, iasY, iasW, 20, 5, hvIas ? 0xFFFFFFFF : 0xFFF3F1FF, hvIas ? 0xFFEDE9FE : 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
        ctx.drawText(this.textRenderer, iasLoaded ? "Otwórz IAS" : (modMenuLoaded ? "Mod Menu" : "Mody"), (iasX + iasW / 2) - this.textRenderer.getWidth(iasLoaded ? "Otwórz IAS" : (modMenuLoaded ? "Mod Menu" : "Mody")) / 2, iasY + 6, VoidWidgets.INK_DARK, false);

        // Right Offline Vault
        VoidWidgets.drawRoundedRect(ctx, rightX, rightY, rightW, rightH, 8, 0xC410111A, 0xD4090A10, 0x22FFFFFF, 1.0f);
        ctx.drawTextWithShadow(this.textRenderer, "Konta offline", rightX + 10, rightY + 10, VoidWidgets.TEXT_MAIN);
        if (store.offlineAccounts.isEmpty()) {
            ctx.drawText(this.textRenderer, "Brak kont — wpisz nick poniżej.", rightX + 10, rightY + 32, VoidWidgets.TEXT_DIM, false);
        } else {
            int show = Math.min(5, store.offlineAccounts.size());
            for (int i = 0; i < show; i++) {
                String nick = store.offlineAccounts.get(i);
                int rx = rightX + 10, ry = rightY + 26 + i * 23, rw = rightW - 20;
                boolean sel = nick.equalsIgnoreCase(store.activeName);
                boolean hv = hit(mouseX, mouseY, rx, ry, rw, 20);
                VoidWidgets.drawRoundedRect(ctx, rx, ry, rw, 20, 5,
                    sel ? 0xDC221B3A : (hv ? 0xD81D2030 : 0xB813141F),
                    sel ? 0xE6141024 : (hv ? 0xE4121420 : 0xC80B0C13),
                    sel ? 0x88C4B5FD : (hv ? 0x44FFFFFF : 0x1AFFFFFF), 1.0f);
                if (sel) VoidWidgets.drawActiveRail(ctx, rx + 1, ry + 4, 12);
                VoidWidgets.drawAvatarWithDot(ctx, rx + 7, ry + 6, 8, sel);
                ctx.drawTextWithShadow(this.textRenderer, nick, rx + 20, ry + 6, sel ? VoidWidgets.TEXT_MAIN : VoidWidgets.TEXT_MUTED);
                ctx.drawText(this.textRenderer, "×", rx + rw - 12, ry + 6, 0xFFFB7185, false);
            }
        }
        if (!notice.isEmpty()) ctx.drawText(this.textRenderer, notice, rightX + 10, inputY - 12, noticeColor, false);

        if (inputFocused) VoidWidgets.drawSoftGlowBorder(ctx, inputX, inputY, inputW, inputH, 5, 0x30A78BFA, 2);
        VoidWidgets.drawRoundedRect(ctx, inputX, inputY, inputW, inputH, 5, 0xE00C0D14, 0xE808090E, inputFocused ? 0x99C4B5FD : 0x26FFFFFF, 1.0f);
        boolean blink = inputFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
        String shown = inputNick.isEmpty() ? (blink ? "|" : "Nick non-premium...") : (inputNick + (blink ? "|" : ""));
        ctx.drawText(this.textRenderer, shown, inputX + 7, inputY + 6, inputNick.isEmpty() ? VoidWidgets.TEXT_DIM : VoidWidgets.TEXT_MAIN, false);

        boolean hvAdd = hit(mouseX, mouseY, addX, addY, addW, inputH);
        VoidWidgets.drawRoundedRect(ctx, addX, addY, addW, inputH, 5, hvAdd ? 0xFFFFFFFF : 0xFFEFEAFF, hvAdd ? 0xFFEDE9FE : 0xFFD5CEF8, 0xFFFFFFFF, 1.0f);
        ctx.drawText(this.textRenderer, "+ Dodaj", (addX + addW / 2) - this.textRenderer.getWidth("+ Dodaj") / 2, addY + 6, VoidWidgets.INK_DARK, false);
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
