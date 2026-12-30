package gg.voidclient.screen;

import gg.voidclient.VoidClientMod;
import gg.voidclient.screen.VoidWidgets.Style;
import gg.voidclient.screen.VoidWidgets.Void3DButton;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Aurora-inspired Ametyst Hub screen accessible from Main Menu and ESC:
 * 5 main category tiles (PvP, HUD, Wizualne, Gracz, Różne) + 4 utility tiles
 * (Szafa, Szukaj, Znajomi, Profile) over violet-emerald aurora sky.
 */
public final class VoidAmetystScreen extends Screen {
    private static final String[] KILL_ANIMS = {
        "none", "amethyst_burst", "lightning", "particles", "shockwave", "dissolve"
    };
    private static final String[] KILL_LABELS = {
        "Brak", "Rozbłysk ametystu", "Piorun", "Zorza pyłu", "Fala uderzeniowa", "Rozpuszczenie"
    };
    private static final String[] CAPES = {
        "none", "amethyst", "aurora", "horizon", "quasar", "obsidian", "galaxy", "emerald", "sakura"
    };
    private static final String[] WINGS = {
        "none", "void_wings", "ice_wings", "bp_energy", "bp_galaxy", "bp_emerald", "bp_sakura", "bp_dragon"
    };
    private static final String[] AURAS = { "none", "ice_ring", "stardust" };
    private static final String[] HEADS = { "none", "halo", "crown", "visor" };

    private final Screen parent;
    private int page = 0; // 0=home, 1=pvp, 2=visuals, 3=wardrobe, 4=misc

    public VoidAmetystScreen(Screen parent) {
        super(Text.literal("Ametyst"));
        this.parent = parent;
    }

    private String cycle(String[] list, String current) {
        for (int i = 0; i < list.length; i++) {
            if (list[i].equals(current)) return list[(i + 1) % list.length];
        }
        return list[0];
    }

    private String killLabel(String id) {
        for (int i = 0; i < KILL_ANIMS.length; i++) {
            if (KILL_ANIMS[i].equals(id)) return KILL_LABELS[i];
        }
        return id;
    }

    @Override
    protected void init() {
        this.clearChildren();
        VoidWidgets.markScreenOpen();

        addDrawableChild(new Void3DButton(
            12, 10, 74, 18,
            Text.literal(page == 0 ? "Wróć" : "Ametyst"),
            Style.GLASS, 0.0f,
            () -> {
                if (page != 0) {
                    page = 0;
                    this.init();
                } else if (this.client != null) {
                    this.client.setScreen(parent);
                }
            }
        ));

        int cx = this.width / 2;
        if (page == 0) {
            int tileW = Math.min(72, Math.max(54, (this.width - 60) / 5 - 8));
            int tileH = 54;
            int gap = 8;
            int totalW = tileW * 5 + gap * 4;
            int startX = cx - totalW / 2;
            int row1Y = Math.max(58, this.height / 2 - 42);

            addDrawableChild(new Void3DButton(startX, row1Y, tileW, tileH, Text.literal("PvP"), Style.GLASS, 0.1f, VoidWidgets.ICON_CROSSHAIR, () -> { page = 1; this.init(); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap), row1Y, tileW, tileH, Text.literal("HUD"), Style.GLASS, 0.3f, VoidWidgets.ICON_GRID, () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap) * 2, row1Y, tileW, tileH, Text.literal("Wizualne"), Style.GLASS, 0.5f, VoidWidgets.ICON_POTIONS, () -> { page = 2; this.init(); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap) * 3, row1Y, tileW, tileH, Text.literal("Gracz"), Style.GLASS, 0.7f, VoidWidgets.ICON_USER, () -> { page = 3; this.init(); }));
            addDrawableChild(new Void3DButton(startX + (tileW + gap) * 4, row1Y, tileW, tileH, Text.literal("Różne"), Style.GLASS, 0.9f, VoidWidgets.ICON_GEAR, () -> { page = 4; this.init(); }));

            int uW = Math.min(62, Math.max(48, tileW - 10));
            int uH = 30;
            int uGap = 6;
            int uTotal = uW * 4 + uGap * 3;
            int uX = cx - uTotal / 2;
            int row2Y = row1Y + tileH + 14;

            addDrawableChild(new Void3DButton(uX, row2Y, uW, uH, Text.literal("Szafa"), Style.PRIMARY, 0.2f, () -> { page = 3; this.init(); }));
            addDrawableChild(new Void3DButton(uX + (uW + uGap), row2Y, uW, uH, Text.literal("Mody"), Style.GLASS, 0.4f, () -> { if (this.client != null) this.client.setScreen(new VoidModsScreen(this)); }));
            addDrawableChild(new Void3DButton(uX + (uW + uGap) * 2, row2Y, uW, uH, Text.literal("Konta"), Style.GLASS, 0.6f, () -> { if (this.client != null) this.client.setScreen(new VoidAccountsScreen(this)); }));
            addDrawableChild(new Void3DButton(uX + (uW + uGap) * 3, row2Y, uW, uH, Text.literal("HUD"), Style.GLASS, 0.8f, () -> { if (this.client != null) this.client.setScreen(new VoidHudModulesScreen(this)); }));
            return;
        }

        int bw = Math.min(230, this.width - 40);
        int bx = cx - bw / 2;
        int by = Math.max(58, this.height / 2 - 64);
        int bh = 22;
        int gap = 6;

        if (page == 1) {
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("Animacja zabójstwa: " + killLabel(VoidClientMod.CONFIG.killAnimation)), Style.PRIMARY, 0.0f, () -> {
                VoidClientMod.CONFIG.killAnimation = cycle(KILL_ANIMS, VoidClientMod.CONFIG.killAnimation);
                VoidClientMod.CONFIG.save();
                this.init();
            }));
        } else if (page == 2) {
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("Niebo zorzy: " + (VoidClientMod.CONFIG.auroraSky ? "ON" : "OFF")), VoidClientMod.CONFIG.auroraSky ? Style.PRIMARY : Style.GLASS, 0.0f, () -> {
                VoidClientMod.CONFIG.auroraSky = !VoidClientMod.CONFIG.auroraSky;
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + bh + gap, bw, bh, Text.literal("Animacja zabójstwa: " + killLabel(VoidClientMod.CONFIG.killAnimation)), Style.GLASS, 0.3f, () -> {
                VoidClientMod.CONFIG.killAnimation = cycle(KILL_ANIMS, VoidClientMod.CONFIG.killAnimation);
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal("Animacje GUI (Genie): " + (VoidClientMod.CONFIG.genieAnimations ? "ON" : "OFF")), VoidClientMod.CONFIG.genieAnimations ? Style.PRIMARY : Style.GLASS, 0.5f, () -> {
                VoidClientMod.CONFIG.genieAnimations = !VoidClientMod.CONFIG.genieAnimations;
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 3, bw, bh, Text.literal("Motyw akcentu: #" + (VoidClientMod.CONFIG.accentTheme + 1)), Style.GLASS, 0.7f, () -> {
                VoidClientMod.CONFIG.accentTheme = (VoidClientMod.CONFIG.accentTheme + 1) % 5;
                VoidClientMod.CONFIG.save();
                this.init();
            }));
        } else if (page == 3) {
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("Kosmetyki 3D: " + (VoidClientMod.CONFIG.cosmeticsEnabled ? "ON" : "OFF")), VoidClientMod.CONFIG.cosmeticsEnabled ? Style.PRIMARY : Style.GLASS, 0.0f, () -> {
                VoidClientMod.CONFIG.cosmeticsEnabled = !VoidClientMod.CONFIG.cosmeticsEnabled;
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + bh + gap, bw, bh, Text.literal("Peleryna: " + VoidClientMod.CONFIG.capeId), Style.GLASS, 0.2f, () -> {
                VoidClientMod.CONFIG.capeId = cycle(CAPES, VoidClientMod.CONFIG.capeId);
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 2, bw, bh, Text.literal("Skrzydła: " + VoidClientMod.CONFIG.wings), Style.GLASS, 0.4f, () -> {
                VoidClientMod.CONFIG.wings = cycle(WINGS, VoidClientMod.CONFIG.wings);
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 3, bw, bh, Text.literal("Aura: " + VoidClientMod.CONFIG.aura), Style.GLASS, 0.6f, () -> {
                VoidClientMod.CONFIG.aura = cycle(AURAS, VoidClientMod.CONFIG.aura);
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + (bh + gap) * 4, bw, bh, Text.literal("Nakrycie głowy: " + VoidClientMod.CONFIG.headAccessory), Style.GLASS, 0.8f, () -> {
                VoidClientMod.CONFIG.headAccessory = cycle(HEADS, VoidClientMod.CONFIG.headAccessory);
                VoidClientMod.CONFIG.save();
                this.init();
            }));
        } else if (page == 4) {
            addDrawableChild(new Void3DButton(bx, by, bw, bh, Text.literal("FPS Boost: " + (VoidClientMod.CONFIG.fpsBoostEnabled ? "ON" : "OFF")), VoidClientMod.CONFIG.fpsBoostEnabled ? Style.PRIMARY : Style.GLASS, 0.0f, () -> {
                VoidClientMod.CONFIG.fpsBoostEnabled = !VoidClientMod.CONFIG.fpsBoostEnabled;
                VoidClientMod.CONFIG.save();
                this.init();
            }));
            addDrawableChild(new Void3DButton(bx, by + bh + gap, bw, bh, Text.literal("Menu ESC: " + (VoidClientMod.CONFIG.replaceEscMenu ? "Ametyst" : "Klasyczne")), Style.GLASS, 0.3f, () -> {
                VoidClientMod.CONFIG.replaceEscMenu = !VoidClientMod.CONFIG.replaceEscMenu;
                VoidClientMod.CONFIG.save();
                this.init();
            }));
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        VoidCosmicRenderer.renderSpace(ctx, this.width, this.height, mouseX, mouseY);

        String title = switch (page) {
            case 1 -> "PvP · Animacja zabójstwa";
            case 2 -> "Wizualne · Niebo zorzy";
            case 3 -> "Szafa · Skin, Peleryny, Skrzydła, Aura";
            case 4 -> "Różne · Optymalizacja";
            default -> "Ametyst";
        };
        int ty = page == 0 ? Math.max(22, this.height / 2 - 74) : 28;
        float sc = page == 0 ? 1.9f : 1.15f;
        VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, title, this.width / 2, ty, sc, 0xFFF7F5FA, true);

        if (page == 0) {
            String sub = VoidClientMod.CONFIG.auroraSky ? "aurora · client" : "client";
            VoidWidgets.drawScaledCenteredText(ctx, this.textRenderer, sub, this.width / 2, ty + 20, 0.85f, 0xBB6EE7B7, false);
        }

        for (Element child : this.children()) {
            if (child instanceof Drawable drawable) {
                drawable.render(ctx, mouseX, mouseY, delta);
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }
}
