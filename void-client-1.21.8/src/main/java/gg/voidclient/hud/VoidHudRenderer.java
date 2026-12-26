package gg.voidclient.hud;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;

public final class VoidHudRenderer {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean prevAttack = false;
    private static boolean prevUse = false;

    private VoidHudRenderer() {}

    public static void tickClickCounters(MinecraftClient mc) {
        long now = System.currentTimeMillis();
        boolean atk = mc.options.attackKey.isPressed();
        boolean use = mc.options.useKey.isPressed();
        if (atk && !prevAttack) LEFT_CLICKS.addLast(now);
        if (use && !prevUse) RIGHT_CLICKS.addLast(now);
        prevAttack = atk;
        prevUse = use;
        while (!LEFT_CLICKS.isEmpty() && now - LEFT_CLICKS.peekFirst() > 1000L) LEFT_CLICKS.removeFirst();
        while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000L) RIGHT_CLICKS.removeFirst();
    }

    public static int chipWidth(TextRenderer tr, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        return 12 + labelW + tr.getWidth(value);
    }

    private static void drawScaledChip(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, String id, int screenW, int screenH, String label, String value, int defaultX, int defaultY) {
        float scale = cfg.getHudScale(id);
        int rawW = chipWidth(tr, label, value);
        int rawH = 15;
        int scaledW = Math.round(rawW * scale);
        int scaledH = Math.round(rawH * scale);
        int[] pos = cfg.getHudPos(id, screenW, screenH, scaledW, scaledH, defaultX, defaultY);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1]);
        ctx.getMatrices().scale(scale, scale);
        VoidWidgets.drawChip3D(ctx, tr, 0, 0, label, value);
        ctx.getMatrices().popMatrix();
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        if (cfg.showFps) {
            drawScaledChip(ctx, tr, cfg, "fps", w, h, "FPS", String.valueOf(mc.getCurrentFps()), 8, 8);
        }
        if (cfg.showCoords) {
            BlockPos p = mc.player.getBlockPos();
            drawScaledChip(ctx, tr, cfg, "coords", w, h, "XYZ", p.getX() + " " + p.getY() + " " + p.getZ(), 8, 27);
        }
        if (cfg.showCps) {
            drawScaledChip(ctx, tr, cfg, "cps", w, h, "CPS", LEFT_CLICKS.size() + " | " + RIGHT_CLICKS.size(), 8, 46);
        }
        if (cfg.showPing && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            String val = (entry != null ? entry.getLatency() : 0) + "ms";
            drawScaledChip(ctx, tr, cfg, "ping", w, h, "PING", val, 8, 65);
        }
        if (cfg.showBiome && mc.world != null) {
            Identifier biomeId = mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue()).orElse(null);
            if (biomeId != null) {
                drawScaledChip(ctx, tr, cfg, "biome", w, h, "BIOM", biomeId.getPath().replace('_', ' '), 8, 84);
            }
        }
        if (cfg.showSprint) {
            drawScaledChip(ctx, tr, cfg, "sprint", w, h, "SPRINT", VoidClientMod.toggleSprintEnabled ? "ON" : "OFF", 8, 103);
        }
        if (cfg.showPotions && !mc.player.getStatusEffects().isEmpty()) {
            drawScaledChip(ctx, tr, cfg, "potions", w, h, "EFEKTY", String.valueOf(mc.player.getStatusEffects().size()), 8, 122);
        }
        if (cfg.showZoom && VoidClientMod.zooming) {
            drawScaledChip(ctx, tr, cfg, "zoom", w, h, "ZOOM", "ON", 8, h - 42);
        }
        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            int bw = Math.round(chipWidth(tr, "", time) * cfg.getHudScale("clock"));
            drawScaledChip(ctx, tr, cfg, "clock", w, h, "", time, w - bw - 8, 8);
        }
        if (cfg.showKeystrokes) {
            float scale = cfg.getHudScale("keystrokes");
            int sw = Math.round(58 * scale);
            int sh = Math.round(39 * scale);
            int[] pos = cfg.getHudPos("keystrokes", w, h, sw, sh, w - sw - 8, h - sh - 8);
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate((float) pos[0], (float) pos[1]);
            ctx.getMatrices().scale(scale, scale);
            drawKey3D(ctx, tr, 20, 0, "W", mc.options.forwardKey.isPressed());
            drawKey3D(ctx, tr, 0, 21, "A", mc.options.leftKey.isPressed());
            drawKey3D(ctx, tr, 20, 21, "S", mc.options.backKey.isPressed());
            drawKey3D(ctx, tr, 40, 21, "D", mc.options.rightKey.isPressed());
            ctx.getMatrices().popMatrix();
        }
        if (cfg.showArmor) {
            float scale = cfg.getHudScale("armor");
            int bw = Math.round(chipWidth(tr, "ARM", "100%") * scale);
            int bh = Math.round(15 * scale);
            int[] pos = cfg.getHudPos("armor", w, h, bw, bh, 8, h - bh - 8);
            int step = Math.round(19 * scale);
            int ay = pos[1];
            EquipmentSlot[] armorSlots = { EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD };
            for (EquipmentSlot slot : armorSlots) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (!stack.isEmpty() && stack.isDamageable()) {
                    int pct = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    ctx.getMatrices().pushMatrix();
                    ctx.getMatrices().translate((float) pos[0], (float) ay);
                    ctx.getMatrices().scale(scale, scale);
                    VoidWidgets.drawChip3D(ctx, tr, 0, 0, "ARM", pct + "%");
                    ctx.getMatrices().popMatrix();
                    ay -= step;
                }
            }
        }

        // Single crisp custom crosshair with subtle dark outline (vanilla crosshair cancelled by InGameHudMixin)
        if (cfg.showCrosshair && mc.options.getPerspective().isFirstPerson()) {
            drawCustomCrosshair(ctx, w / 2, h / 2, cfg.crosshairStyle);
        }
    }

    public static void drawCustomCrosshair(DrawContext ctx, int cx, int cy, int style) {
        int fg = 0xFFF0F9FF;
        int accent = 0xFF7DD3FC;
        int outline = 0xB8020612;
        if (style == 1) {
            // Crisp cyan dot with dark halo
            ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, outline);
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, accent);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else if (style == 2) {
            // Minimal PvP ring + dot
            ctx.fill(cx - 3, cy - 4, cx + 4, cy - 3, outline);
            ctx.fill(cx - 3, cy + 4, cx + 4, cy + 5, outline);
            ctx.fill(cx - 4, cy - 3, cx - 3, cy + 4, outline);
            ctx.fill(cx + 4, cy - 3, cx + 5, cy + 4, outline);
            ctx.fill(cx - 2, cy - 3, cx + 3, cy - 2, accent);
            ctx.fill(cx - 2, cy + 3, cx + 3, cy + 4, accent);
            ctx.fill(cx - 3, cy - 2, cx - 2, cy + 3, accent);
            ctx.fill(cx + 3, cy - 2, cx + 4, cy + 3, accent);
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, outline);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else {
            // Sharp gap crosshair+ with dark contrast outline
            ctx.fill(cx - 6, cy - 1, cx - 1, cy + 2, outline);
            ctx.fill(cx + 2, cy - 1, cx + 7, cy + 2, outline);
            ctx.fill(cx - 1, cy - 6, cx + 2, cy - 1, outline);
            ctx.fill(cx - 1, cy + 2, cx + 2, cy + 7, outline);
            ctx.fill(cx - 5, cy, cx - 2, cy + 1, accent);
            ctx.fill(cx + 3, cy, cx + 6, cy + 1, accent);
            ctx.fill(cx, cy - 5, cx + 1, cy - 2, accent);
            ctx.fill(cx, cy + 3, cx + 1, cy + 6, accent);
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, outline);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        }
    }

    public static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, boolean pressed) {
        int top = pressed ? VoidWidgets.CYAN_TOP : VoidWidgets.VOID_TOP;
        int bot = pressed ? VoidWidgets.CYAN_BOT : VoidWidgets.VOID_BOT;
        int extrude = pressed ? VoidWidgets.CYAN_EXTRUDE : VoidWidgets.VOID_EXTRUDE;
        int rim = pressed ? 0xFFFFFFFF : 0x7838BDF8;
        int halo = pressed ? 0x4438BDF8 : 0x1638BDF8;
        int color = pressed ? VoidWidgets.CYAN_DARK_TEXT : 0xFFF1F5F9;
        VoidWidgets.drawGlassPanel(ctx, x, y + (pressed ? 1 : 0), 18, 18, top, bot, extrude, rim, halo, pressed ? 1 : 2, true);
        ctx.drawText(tr, label, x + (18 - tr.getWidth(label)) / 2, y + 5 + (pressed ? 1 : 0), color, false);
    }
}
