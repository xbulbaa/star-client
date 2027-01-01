package gg.voidclient.screen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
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
 * Custom Ametyst Account Switcher (IAS) screen with built-in non-premium (offline) account management:
 * - Add/switch/remove offline accounts (3-16 chars [a-zA-Z0-9_])
 * - Persisted in config/void-accounts.json
 * - Adjustable GUI background transparency
 * - One-click access to native In-Game Account Switcher & Mod Menu
 */
public final class VoidAccountsScreen extends Screen {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ACCOUNTS_PATH = FabricLoader.getInstance()
        .getConfigDir()
        .resolve("void-accounts.json");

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

    private int cardX, cardY, cardW, cardH;
    private int inputX, inputY, inputW, inputH;
    private int addBtnX, addBtnY, addBtnW, addBtnH;
    private int listStartY, rowH = 18;

    public VoidAccountsScreen(Screen parent) {
        super(Text.literal("AMETYST · Konta (IAS)"));
        this.parent = parent;
        this.iasLoaded = VoidIntegrations.isIasLoaded();
        this.modMenuLoaded = VoidIntegrations.isModMenuLoaded();
        this.store = loadStore();
    }

    private AccountStore loadStore() {
        AccountStore s = null;
        try {
            if (Files.exists(ACCOUNTS_PATH)) {
                s = GSON.fromJson(Files.readString(ACCOUNTS_PATH, StandardCharsets.UTF_8), AccountStore.class);
            }
        } catch (Exception ignored) {
        }
        if (s == null) s = new AccountStore();
        if (s.offlineAccounts == null) s.offlineAccounts = new ArrayList<>();
        if (s.activeName == null) s.activeName = "";
        return s;
    }

    private void saveStore() {
        try {
            Files.createDirectories(ACCOUNTS_PATH.getParent());
            Files.writeString(ACCOUNTS_PATH, GSON.toJson(store), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        cardW = Math.min(360, Math.max(264, this.width - 36));
        int maxRows = Math.min(4, Math.max(1, store.offlineAccounts.size()));
        cardH = 122 + maxRows * (rowH + 3);
        cardX = (this.width - cardW) / 2;
        cardY = Math.max(36, (this.height - cardH) / 2 - 24);

        listStartY = cardY + 54;
        inputY = listStartY + maxRows * (rowH + 3) + 12;
        addBtnW = 58;
        addBtnH = 18;
        inputX = cardX + 12;
        inputW = cardW - 24 - addBtnW - 6;
        inputH = 18;
        addBtnX = inputX + inputW + 6;
        addBtnY = inputY;

        int btnY = cardY + cardH + 10;
        int gap = 6;
        int thirdW = (cardW - gap * 2) / 3;

        addDrawableChild(new Void3DButton(
            cardX, btnY, thirdW, 20,
            Text.literal("Tło: " + Math.round(VoidClientMod.CONFIG.guiOpacity * 100f) + "%"),
            Style.GLASS, 0.4f,
            () -> {
                VoidClientMod.CONFIG.cycleGuiOpacity();
                init();
            }
        ));
        addDrawableChild(new Void3DButton(
            cardX + thirdW + gap, btnY, thirdW, 20,
            Text.literal(iasLoaded ? "Otwórz IAS" : (modMenuLoaded ? "Mod Menu" : "Mody")),
            Style.PRIMARY, 0.6f,
            () -> {
                if (iasLoaded) {
                    if (!VoidIntegrations.openNativeIas(this.client, this)) {
                        notice = "Nie udało się otworzyć ekranu IAS.";
                        noticeColor = 0xFFFDA4AF;
                    }
                } else if (!VoidIntegrations.openNativeModMenu(this.client, this) && this.client != null) {
                    this.client.setScreen(new VoidModsScreen(this));
                }
            }
        ));
        addDrawableChild(new Void3DButton(
            cardX + (thirdW + gap) * 2, btnY, thirdW, 20,
            Text.literal("Wróć"),
            Style.GLASS, 0.9f,
            this::close
        ));
    }

    private void addOfflineAccount() {
        String nick = inputNick.trim();
        if (!nick.matches("^[a-zA-Z0-9_]{3,16}$")) {
            notice = "Nick musi mieć 3-16 znaków (litery, cyfry lub _).";
            noticeColor = 0xFFFDA4AF;
            return;
        }
        boolean exists = false;
        for (String existing : store.offlineAccounts) {
            if (existing.equalsIgnoreCase(nick)) {
                exists = true;
                break;
            }
        }
        if (!exists) {
            store.offlineAccounts.add(nick);
        }
        store.activeName = nick;
        saveStore();
        inputNick = "";
        notice = "Dodano i wybrano konto non-premium: " + nick;
        noticeColor = 0xFF6EE7B7;
        init();
    }

    private void removeOfflineAccount(String nick) {
        store.offlineAccounts.removeIf(n -> n.equalsIgnoreCase(nick));
        if (store.activeName.equalsIgnoreCase(nick)) {
            store.activeName = store.offlineAccounts.isEmpty() ? "" : store.offlineAccounts.get(0);
        }
        saveStore();
        notice = "Usunięto konto non-premium: " + nick;
        noticeColor = 0xFFE9D5FF;
        init();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            inputFocused = mouseX >= inputX && mouseX <= inputX + inputW && mouseY >= inputY && mouseY <= inputY + inputH;
            if (mouseX >= addBtnX && mouseX <= addBtnX + addBtnW && mouseY >= addBtnY && mouseY <= addBtnY + addBtnH) {
                addOfflineAccount();
                return true;
            }
            int showCount = Math.min(4, store.offlineAccounts.size());
            for (int i = 0; i < showCount; i++) {
                String nick = store.offlineAccounts.get(i);
                int ry = listStartY + i * (rowH + 3);
                int rx = cardX + 12;
                int rw = cardW - 24;
                int delX = rx + rw - 18;
                if (mouseX >= delX && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rowH) {
                    removeOfflineAccount(nick);
                    return true;
                }
                if (mouseX >= rx && mouseX < delX && mouseY >= ry && mouseY <= ry + rowH) {
                    store.activeName = nick;
                    saveStore();
                    notice = "Aktywne konto non-premium: " + nick;
                    noticeColor = 0xFF6EE7B7;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (inputFocused && inputNick.length() < 16) {
            if ((chr >= 'a' && chr <= 'z') || (chr >= 'A' && chr <= 'Z') || (chr >= '0' && chr <= '9') || chr == '_') {
                inputNick += chr;
                return true;
            }
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.close();
            return true;
        }
        if (inputFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !inputNick.isEmpty()) {
                inputNick = inputNick.substring(0, inputNick.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                addOfflineAccount();
                return true;
            }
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
        int top = VoidClientConfig.applyAlpha(0x720B0714, VoidClientMod.CONFIG.guiOpacity);
        int bot = VoidClientConfig.applyAlpha(0xB606030D, VoidClientMod.CONFIG.guiOpacity);
        ctx.fillGradient(0, 0, this.width, this.height, top, bot);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidWidgets.drawAmbientMotes(ctx, this.width, this.height, 0.24f);
        super.render(ctx, mouseX, mouseY, delta);

        float guiOp = VoidClientMod.CONFIG.guiOpacity;
        int hy = Math.max(12, cardY - 22) + VoidWidgets.floatOffset(0.2f, 0.8f);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "AMETYST  ·  Konta (IAS)", this.width / 2, hy, 1.25f, 0xFFFFFFFF, true);
        VoidWidgets.drawAuroraAccentBar(ctx, this.width / 2 - 78, hy + 13, 156, 1);

        VoidWidgets.drawSoftGlowBorder(ctx, cardX, cardY, cardW, cardH, 6, 0x2AA78BFA, 3);
        VoidWidgets.drawGlassPanelAlpha(ctx, cardX, cardY, cardW, cardH, 0xDE140D22, 0xEE0B0714, VoidWidgets.VOID_EXTRUDE, 0x99C4B5FD, 0x2438BDF8, 3, true, guiOp);

        Session session = this.client != null ? this.client.getSession() : null;
        String baseName = session != null ? session.getUsername() : "Gracz";
        String activeDisplay = !store.activeName.isEmpty() ? store.activeName : baseName;
        String uuidStr = !store.activeName.isEmpty()
            ? UUID.nameUUIDFromBytes(("OfflinePlayer:" + store.activeName).getBytes(StandardCharsets.UTF_8)).toString()
            : ((session != null && session.getUuidOrNull() != null) ? session.getUuidOrNull().toString() : "brak");
        if (uuidStr.length() > 22) uuidStr = uuidStr.substring(0, 22) + "...";

        int padX = cardX + 12;
        VoidWidgets.drawMiniFace(ctx, padX, cardY + 12, 24);
        ctx.drawTextWithShadow(this.textRenderer, activeDisplay, padX + 32, cardY + 13, 0xFFFFFFFF);
        ctx.drawText(this.textRenderer, "UUID: " + uuidStr, padX + 32, cardY + 26, 0xFF94A3B8, false);

        String badge = !store.activeName.isEmpty() ? "OFFLINE" : (iasLoaded ? "IAS ON" : "SESJA");
        int bw = this.textRenderer.getWidth(badge) + 12;
        VoidWidgets.drawGlassPanelAlpha(ctx, cardX + cardW - bw - 12, cardY + 14, bw, 14, 0xCC1B122B, 0xDC0C0815, VoidWidgets.VOID_EXTRUDE, 0xAAC4B5FD, 0x1AC4B5FD, 1, false, guiOp);
        ctx.drawText(this.textRenderer, badge, cardX + cardW - bw - 6, cardY + 17, 0xFFD8CBFF, false);

        VoidWidgets.drawAuroraAccentBar(ctx, padX, cardY + 42, cardW - 24, 1);
        ctx.drawText(this.textRenderer, "Konta non-premium (offline):", padX, cardY + 45, 0xFFC4B5FD, false);

        if (store.offlineAccounts.isEmpty()) {
            ctx.drawText(this.textRenderer, "Brak zapisanych kont — wpisz nick poniżej.", padX, listStartY + 5, 0xFF94A3B8, false);
        } else {
            int showCount = Math.min(4, store.offlineAccounts.size());
            for (int i = 0; i < showCount; i++) {
                String nick = store.offlineAccounts.get(i);
                int ry = listStartY + i * (rowH + 3);
                int rx = padX;
                int rw = cardW - 24;
                boolean isSel = nick.equalsIgnoreCase(store.activeName);
                boolean hovRow = mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rowH;
                int rowTop = isSel ? 0xDC34205C : (hovRow ? 0xCC261B3D : 0xAA171024);
                int rowBot = isSel ? 0xE61F1338 : (hovRow ? 0xD8150E24 : 0xB80E0A17);
                int rowRim = isSel ? 0xDDC4B5FD : (hovRow ? 0x88E9D5FF : 0x33FFFFFF);
                VoidWidgets.drawRoundedRect(ctx, rx, ry, rw, rowH, 4, rowTop, rowBot, rowRim, Math.max(0.45f, guiOp));
                ctx.drawTextWithShadow(this.textRenderer, nick + (isSel ? "  ✓" : ""), rx + 6, ry + 5, isSel ? 0xFFFFFFFF : 0xFFE2E8F0);
                ctx.drawText(this.textRenderer, "×", rx + rw - 11, ry + 5, 0xFFFDA4AF, false);
            }
        }

        // Offline nick rounded glass input box with pulsing focus bloom
        if (inputFocused) {
            int pA = Math.round(26.0f + 14.0f * (float) (0.5 + 0.5 * Math.sin(VoidWidgets.animTime() * 2.8)));
            VoidWidgets.drawSoftGlowBorder(ctx, inputX, inputY, inputW, inputH, 4, (pA << 24) | 0xC4B5FD, 2);
        }
        VoidWidgets.drawRoundedRect(ctx, inputX, inputY, inputW, inputH, 4, 0xD4140D22, 0xE20B0714, inputFocused ? 0xDDD8B4FE : 0x55FFFFFF, Math.max(0.55f, guiOp));
        boolean cursorOn = inputFocused && ((System.currentTimeMillis() / 500L) % 2L == 0L);
        String shown = inputNick.isEmpty() ? (cursorOn ? "|" : "Wpisz nick non-premium...") : (inputNick + (cursorOn ? "|" : ""));
        ctx.drawText(this.textRenderer, shown, inputX + 6, inputY + 5, inputNick.isEmpty() ? 0xFF7D7196 : 0xFFFFFFFF, false);

        // Rounded glowing "+ Dodaj" button with shimmer on hover
        boolean hovAdd = mouseX >= addBtnX && mouseX <= addBtnX + addBtnW && mouseY >= addBtnY && mouseY <= addBtnY + addBtnH;
        if (hovAdd) VoidWidgets.drawSoftGlowBorder(ctx, addBtnX, addBtnY, addBtnW, addBtnH, 4, 0x48C4B5FD, 2);
        VoidWidgets.drawRoundedRect(ctx, addBtnX, addBtnY, addBtnW, addBtnH, 4, hovAdd ? 0xFFF0E6FF : 0xFFD8B4FE, hovAdd ? 0xFF9F7AEA : 0xFF7C3AED, hovAdd ? 0xFFFFFFFF : 0xCCE9D5FF, 1.0f);
        if (hovAdd) {
            float hs = (float) ((VoidWidgets.animTime() * 0.75) % 1.25) - 0.12f;
            VoidWidgets.drawShimmerSweep(ctx, addBtnX, addBtnY, addBtnW, addBtnH, 4, hs, 0.7f);
        }
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "+ Dodaj", addBtnX + addBtnW / 2, addBtnY + 5, 0.92f, 0xFF130D22, false);

        if (!notice.isEmpty()) {
            ctx.drawTextWithShadow(this.textRenderer, notice, padX, inputY + 23, noticeColor);
        } else {
            ctx.drawText(this.textRenderer, "MC " + VoidIntegrations.getMinecraftVersion() + "  ·  Zapis w void-accounts.json", padX, inputY + 23, 0xFF94A3B8, false);
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
