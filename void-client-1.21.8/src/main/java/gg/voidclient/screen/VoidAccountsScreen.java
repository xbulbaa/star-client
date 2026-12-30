package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;

/**
 * Custom Void Client 3D obsidian-glass Account Switcher screen:
 * Displays active account status and provides one-click access to the native
 * In-Game Account Switcher (IAS) GUI plus Mod Menu shortcut.
 */
public final class VoidAccountsScreen extends Screen {
    private final Screen parent;
    private final boolean iasLoaded;
    private final boolean modMenuLoaded;
    private String notice = "";

    private int cardX, cardY, cardW, cardH;

    public VoidAccountsScreen(Screen parent) {
        super(Text.literal("AMETYST · Konta (IAS)"));
        this.parent = parent;
        this.iasLoaded = VoidIntegrations.isIasLoaded();
        this.modMenuLoaded = VoidIntegrations.isModMenuLoaded();
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();
        cardW = Math.min(340, Math.max(250, this.width - 40));
        cardH = 112;
        cardX = (this.width - cardW) / 2;
        cardY = Math.max(46, (this.height - cardH) / 2 - 16);

        int btnY = cardY + cardH + 14;
        int fullW = cardW;

        if (iasLoaded) {
            addDrawableChild(new Void3DButton(
                cardX, btnY, fullW, 24,
                Text.literal("Otwórz In-Game Account Switcher"),
                Style.PRIMARY, 0.2f, VoidWidgets.ICON_USER,
                () -> {
                    if (!VoidIntegrations.openNativeIas(this.client, this)) {
                        notice = "Nie udało się otworzyć ekranu IAS — sprawdź wersję modu.";
                    }
                }
            ));
            btnY += 32;
        }

        int gap = 8;
        int halfW = (fullW - gap) / 2;
        addDrawableChild(new Void3DButton(
            cardX, btnY, halfW, 22,
            Text.literal(modMenuLoaded ? "Mod Menu" : "Lista modów"),
            Style.GLASS, 0.6f, VoidWidgets.ICON_GRID,
            () -> {
                if (!VoidIntegrations.openNativeModMenu(this.client, this) && this.client != null) {
                    this.client.setScreen(new VoidModsScreen(this));
                }
            }
        ));
        addDrawableChild(new Void3DButton(
            cardX + halfW + gap, btnY, halfW, 22,
            Text.literal("Wróć"),
            Style.GLASS, 1.0f,
            this::close
        ));
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fillGradient(0, 0, this.width, this.height, 0x720B0714, 0xB606030D);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int hy = Math.max(14, cardY - 28) + VoidWidgets.floatOffset(0.2f, 0.8f);
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, "AMETYST  ·  Konta (IAS)", this.width / 2, hy, 1.3f, 0xFFFFFFFF, true);

        float guiOp = VoidClientMod.CONFIG.guiOpacity;
        VoidWidgets.drawGlassPanelAlpha(ctx, cardX, cardY, cardW, cardH, 0xDE140D22, 0xEE0B0714, VoidWidgets.VOID_EXTRUDE, 0x99C4B5FD, 0x2438BDF8, 3, true, guiOp);

        Session session = this.client != null ? this.client.getSession() : null;
        String username = session != null ? session.getUsername() : "Gracz";
        String uuidStr = (session != null && session.getUuidOrNull() != null)
            ? session.getUuidOrNull().toString()
            : "brak";
        if (uuidStr.length() > 23) uuidStr = uuidStr.substring(0, 23) + "...";

        int padX = cardX + 14;
        VoidWidgets.drawMiniFace(ctx, padX, cardY + 16, 24);

        ctx.drawTextWithShadow(this.textRenderer, username, padX + 34, cardY + 17, 0xFFFFFFFF);
        ctx.drawText(this.textRenderer, "UUID: " + uuidStr, padX + 34, cardY + 30, 0xFF94A3B8, false);

        String iasVer = VoidIntegrations.getModVersion("ias");
        String iasBadge = iasLoaded ? ("IAS " + (iasVer.isEmpty() ? "AKTYWNY" : iasVer)) : "BRAK IAS";
        int badgeColor = iasLoaded ? 0xFFD8CBFF : 0xFFFDA4AF;
        int rimColor = iasLoaded ? 0xAAC4B5FD : 0xAAFB7185;
        int bw = this.textRenderer.getWidth(iasBadge) + 12;
        VoidWidgets.drawGlassPanelAlpha(ctx, cardX + cardW - bw - 12, cardY + 14, bw, 15, 0xCC1B122B, 0xDC0C0815, VoidWidgets.VOID_EXTRUDE, rimColor, 0x1AC4B5FD, 1, false, guiOp);
        ctx.drawText(this.textRenderer, iasBadge, cardX + cardW - bw - 6, cardY + 18, badgeColor, false);

        ctx.fill(padX, cardY + 50, cardX + cardW - 14, cardY + 51, 0x33C4B5FD);

        String line1 = iasLoaded
            ? "In-Game Account Switcher jest gotowy do użycia."
            : "Mod In-Game Account Switcher zostanie pobrany przy starcie profilu.";
        String line2 = iasLoaded
            ? "Kliknij przycisk poniżej, aby otworzyć pełne GUI przełączania kont."
            : "Możesz też dodać mod „in-game-account-switcher” w zakładce Mody.";
        ctx.drawText(this.textRenderer, line1, padX, cardY + 61, 0xFFE2E8F0, false);
        ctx.drawText(this.textRenderer, line2, padX, cardY + 74, 0xFF94A3B8, false);

        if (!notice.isEmpty()) {
            ctx.drawTextWithShadow(this.textRenderer, notice, padX, cardY + 92, 0xFFFDA4AF);
        } else {
            String hint = "Wersja MC: " + VoidIntegrations.getMinecraftVersion() + "  ·  Mod Menu: " + (modMenuLoaded ? "ON" : "OFF");
            ctx.drawText(this.textRenderer, hint, padX, cardY + 92, 0xFF64748B, false);
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
