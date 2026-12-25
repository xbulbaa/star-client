package gg.voidclient.hud;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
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

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        int y = 8;
        if (cfg.showFps) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "FPS", String.valueOf(mc.getCurrentFps()));
            y += 22;
        }
        if (cfg.showCoords) {
            BlockPos p = mc.player.getBlockPos();
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "XYZ", p.getX() + " " + p.getY() + " " + p.getZ());
            y += 22;
        }
        if (cfg.showCps) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "CPS", LEFT_CLICKS.size() + " | " + RIGHT_CLICKS.size());
            y += 22;
        }
        if (cfg.showPing && mc.getNetworkHandler() != null) {
            PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            int ping = entry != null ? entry.getLatency() : 0;
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "PING", ping + "ms");
            y += 22;
        }
        if (cfg.showBiome && mc.world != null) {
            Identifier biomeId = mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue()).orElse(null);
            if (biomeId != null) {
                String path = biomeId.getPath().replace('_', ' ');
                VoidWidgets.drawChip3D(ctx, tr, 8, y, "BIOM", path);
                y += 22;
            }
        }
        if (cfg.showSprint) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "SPRINT", VoidClientMod.toggleSprintEnabled ? "ON" : "OFF");
            y += 22;
        }
        if (cfg.showPotions && !mc.player.getStatusEffects().isEmpty()) {
            VoidWidgets.drawChip3D(ctx, tr, 8, y, "EFEKTY", String.valueOf(mc.player.getStatusEffects().size()));
        }

        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            VoidWidgets.drawChip3D(ctx, tr, w - (12 + tr.getWidth(time)) - 8, 8, "", time);
        }

        if (cfg.showKeystrokes) {
            int kx = w - 68;
            int ky = h - 52;
            drawKey3D(ctx, tr, kx + 20, ky, "W", mc.options.forwardKey.isPressed());
            drawKey3D(ctx, tr, kx, ky + 21, "A", mc.options.leftKey.isPressed());
            drawKey3D(ctx, tr, kx + 20, ky + 21, "S", mc.options.backKey.isPressed());
            drawKey3D(ctx, tr, kx + 40, ky + 21, "D", mc.options.rightKey.isPressed());
        }

        if (cfg.showArmor) {
            int ay = h - 26;
            for (ItemStack stack : mc.player.getArmorItems()) {
                if (!stack.isEmpty() && stack.isDamageable()) {
                    int pct = Math.round(100f * (stack.getMaxDamage() - stack.getDamage()) / stack.getMaxDamage());
                    VoidWidgets.drawChip3D(ctx, tr, 8, ay, "ARM", pct + "%");
                    ay -= 21;
                }
            }
        }

        if (cfg.showCrosshair && mc.currentScreen == null) {
            int cx = w / 2;
            int cy = h / 2;
            ctx.fill(cx - 5, cy, cx + 6, cy + 1, 0xCCBAE6FD);
            ctx.fill(cx, cy - 5, cx + 1, cy + 6, 0xCCBAE6FD);
            ctx.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
        }
    }

    private static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, boolean pressed) {
        int bg = pressed ? 0xE638BDF8 : 0xCC050B18;
        int extrude = pressed ? 0xEE0C4A6E : 0xEE020612;
        int border = pressed ? 0xFFFFFFFF : 0x6638BDF8;
        int color = pressed ? 0xFF030712 : 0xFFE2E8F0;
        VoidWidgets.draw3DPanel(ctx, x, y + (pressed ? 1 : 0), 18, 18, bg, extrude, border, pressed ? 1 : 3);
        ctx.drawText(tr, label, x + (18 - tr.getWidth(label)) / 2, y + 5 + (pressed ? 1 : 0), color, false);
    }
}
