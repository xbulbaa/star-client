package gg.voidclient.hud;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Ametyst HUD Renderer — rounded dark obsidian pills with lavender accents matching screenshots 1:1.
 * Shares exact widget IDs ("fps", "coords", "cooldowns", "potions", "target", "scoreboard", "played", "armor", etc.)
 * with VoidHudModulesScreen so Right-Shift dragging/scaling/opacity updates the live HUD immediately.
 */
public final class VoidHudRenderer {
    private static final long SESSION_STARTED_AT = System.currentTimeMillis();
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean prevAttack = false;
    private static boolean prevUse = false;
    private static double prevX = 0, prevZ = 0;
    private static boolean hasPrevPos = false;
    private static double smoothBps = 0.0;
    private static float ghostTargetHp = 1.0f;
    private static int lastTargetId = -1;

    private static final String[] CARDINALS = { "S", "SW", "W", "NW", "N", "NE", "E", "SE" };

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

        if (mc.player != null) {
            double x = mc.player.getX();
            double z = mc.player.getZ();
            if (hasPrevPos) {
                double dist = Math.hypot(x - prevX, z - prevZ);
                smoothBps = smoothBps * 0.72 + (dist * 20.0) * 0.28;
            }
            prevX = x;
            prevZ = z;
            hasPrevPos = true;
        } else {
            hasPrevPos = false;
            smoothBps = 0.0;
        }
    }

    public static int leftCps() { return LEFT_CLICKS.size(); }
    public static int rightCps() { return RIGHT_CLICKS.size(); }

    public static void drawPill(DrawContext ctx, int x, int y, int w, int h, int bg, int rim) {
        if ((bg >>> 24) > 0) {
            ctx.fill(x + 2, y, x + w - 2, y + h, bg);
            ctx.fill(x, y + 2, x + w, y + h - 2, bg);
            ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        }
        if ((rim >>> 24) > 0) {
            ctx.fill(x + 2, y, x + w - 2, y + 1, rim);
            ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, rim);
            ctx.fill(x, y + 2, x + 1, y + h - 2, rim);
            ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, rim);
            ctx.fill(x + 1, y + 1, x + 2, y + 2, rim);
            ctx.fill(x + w - 2, y + 1, x + w - 1, y + 2, rim);
            ctx.fill(x + 1, y + h - 2, x + 2, y + h - 1, rim);
            ctx.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, rim);
        }
    }

    public static int chipWidth(TextRenderer tr, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        return 14 + labelW + tr.getWidth(value);
    }

    public static void drawChipThemed(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int x, int y, String label, String value) {
        drawChipThemed(ctx, tr, cfg, x, y, label, value, 1.0f);
    }

    public static void drawChipThemed(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int x, int y, String label, String value, float opacity) {
        int w = chipWidth(tr, label, value);
        int h = 15;
        if (cfg.showHudBg && opacity > 0.01f) {
            int bg = VoidClientConfig.applyAlpha(0xD80D0916, opacity);
            int rim = VoidClientConfig.applyAlpha(0x66C4B5FD, Math.max(0.2f, opacity));
            drawPill(ctx, x, y, w, h, bg, rim);
        }
        int tx = x + 7;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, 0xFFC4B5FD);
            tx += tr.getWidth(label) + 4;
        }
        ctx.drawTextWithShadow(tr, value, tx, y + 4, 0xFFF8FAFC);
    }

    private static void drawScaledChip(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, String id, int screenW, int screenH, String label, String value, int defaultX, int defaultY) {
        float scale = cfg.getHudScale(id);
        int rawW = chipWidth(tr, label, value);
        int rawH = 15;
        int scaledW = Math.round(rawW * scale);
        int scaledH = Math.round(rawH * scale);
        int[] pos = cfg.getHudPos(id, screenW, screenH, scaledW, scaledH, defaultX, defaultY);
        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        drawChipThemed(ctx, tr, cfg, 0, 0, label, value, cfg.getHudOpacity(id));
        ctx.getMatrices().pop();
    }

    private static int getPing(MinecraftClient mc) {
        if (mc.getNetworkHandler() == null || mc.player == null) return 0;
        PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return entry != null ? Math.max(0, entry.getLatency()) : 0;
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen != null) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        TextRenderer tr = mc.textRenderer;
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        // 1. Top watermark pill: "Ametyst / 0 ms / 149 FPS"
        if (cfg.showFps) {
            int ping = getPing(mc);
            String val = " / " + ping + " ms / " + mc.getCurrentFps() + " FPS";
            drawScaledChip(ctx, tr, cfg, "fps", w, h, "Ametyst", val, 10, 10);
        }
        // 2. Separate coordinates pill with emerald cardinal letter
        if (cfg.showCoords) {
            BlockPos p = mc.player.getBlockPos();
            float yaw = ((mc.player.getYaw() % 360f) + 360f) % 360f;
            String dir = CARDINALS[Math.round(yaw / 45f) % 8];
            String xyz = "X " + p.getX() + " Y " + p.getY() + " Z " + p.getZ() + " ";
            float scale = cfg.getHudScale("coords");
            int rawW = 14 + tr.getWidth(xyz) + tr.getWidth(dir);
            int rawH = 15;
            int[] pos = cfg.getHudPos("coords", w, h, Math.round(rawW * scale), Math.round(rawH * scale), 10, 29);
            ctx.getMatrices().push();
            ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
            ctx.getMatrices().scale(scale, scale, 1.0f);
            float op = cfg.getHudOpacity("coords");
            if (cfg.showHudBg && op > 0.01f) {
                drawPill(ctx, 0, 0, rawW, rawH, VoidClientConfig.applyAlpha(0xD80D0916, op), VoidClientConfig.applyAlpha(0x55C4B5FD, Math.max(0.18f, op)));
            }
            ctx.drawTextWithShadow(tr, xyz, 7, 4, 0xFFF1F5F9);
            ctx.drawTextWithShadow(tr, dir, 7 + tr.getWidth(xyz), 4, 0xFF6EE7B7);
            ctx.getMatrices().pop();
        }
        // 3. Cooldowns rounded card (real active item cooldowns!)
        if (cfg.showCooldowns) {
            renderCooldowns(ctx, tr, cfg, mc, w, h);
        }
        // 4. Potions rounded card (real active effects!)
        if (cfg.showPotions && !mc.player.getStatusEffects().isEmpty()) {
            renderPotions(ctx, tr, cfg, w, h, new ArrayList<>(mc.player.getStatusEffects()));
        }
        // 5. Playtime pill: "Played 8:45"
        if (cfg.showPlaytime) {
            long sec = Math.max(0L, (System.currentTimeMillis() - SESSION_STARTED_AT) / 1000L);
            String val = String.format(Locale.ROOT, "%d:%02d", sec / 60L, sec % 60L);
            drawScaledChip(ctx, tr, cfg, "played", w, h, "Played", val, 10, h - 26);
        }
        // 6. Optional extra chips
        if (cfg.showCps) drawScaledChip(ctx, tr, cfg, "cps", w, h, "CPS", LEFT_CLICKS.size() + " | " + RIGHT_CLICKS.size(), 10, 48);
        if (cfg.showPing) drawScaledChip(ctx, tr, cfg, "ping", w, h, "Ping", getPing(mc) + " ms", 10, 66);
        if (cfg.showBiome && mc.world != null) {
            Identifier biomeId = mc.world.getBiome(mc.player.getBlockPos()).getKey().map(k -> k.getValue()).orElse(null);
            if (biomeId != null) drawScaledChip(ctx, tr, cfg, "biome", w, h, "Biome", biomeId.getPath().replace('_', ' '), 10, 84);
        }
        if (cfg.showSprint) drawScaledChip(ctx, tr, cfg, "sprint", w, h, "Sprint", VoidClientMod.toggleSprintEnabled ? "ON" : "OFF", 10, 102);
        if (cfg.showBps) drawScaledChip(ctx, tr, cfg, "bps", w, h, "BPS", String.format(Locale.ROOT, "%.1f", smoothBps), 10, 120);
        if (cfg.showCombo) drawScaledChip(ctx, tr, cfg, "combo", w, h, "Combo", String.valueOf(VoidClientMod.comboCount), 10, 138);
        if (cfg.showReach) {
            boolean fresh = System.currentTimeMillis() - VoidClientMod.lastReachAt < 3500L;
            drawScaledChip(ctx, tr, cfg, "reach", w, h, "Reach", fresh ? String.format(Locale.ROOT, "%.2f", VoidClientMod.lastReach) : "0.00", 10, 156);
        }
        if (cfg.showMemory) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
            long max = Math.max(1L, rt.maxMemory() / (1024L * 1024L));
            drawScaledChip(ctx, tr, cfg, "memory", w, h, "RAM", (used * 100 / max) + "%", w - 76, 48);
        }
        if (cfg.showDayCounter && mc.world != null) {
            drawScaledChip(ctx, tr, cfg, "day", w, h, "Day", String.valueOf(mc.world.getTimeOfDay() / 24000L), w - 76, 66);
        }
        if (cfg.showEntities && mc.world != null) {
            drawScaledChip(ctx, tr, cfg, "entities", w, h, "Ent", String.valueOf(mc.world.getRegularEntityCount()), w - 76, 84);
        }
        if (cfg.showServerIp) {
            ServerInfo si = mc.getCurrentServerEntry();
            String ip = si != null ? si.address : "Singleplayer";
            int sw = Math.round(chipWidth(tr, "SRV", ip) * cfg.getHudScale("serverip"));
            drawScaledChip(ctx, tr, cfg, "serverip", w, h, "SRV", ip, (w - sw) / 2, 10);
        }
        if (cfg.showDirection) renderDirectionBar(ctx, tr, cfg, w, h, mc.player.getYaw());
        if (cfg.showHeldItem) {
            ItemStack main = mc.player.getMainHandStack();
            if (!main.isEmpty()) {
                String name = main.getName().getString();
                if (name.length() > 18) name = name.substring(0, 18);
                if (main.isDamageable()) name += " " + (main.getMaxDamage() - main.getDamage());
                int iw = Math.round(chipWidth(tr, "Item", name) * cfg.getHudScale("helditem"));
                drawScaledChip(ctx, tr, cfg, "helditem", w, h, "Item", name, (w - iw) / 2, h - 54);
            }
        }
        if (cfg.showZoom && VoidClientMod.zooming) {
            drawScaledChip(ctx, tr, cfg, "zoom", w, h, "Zoom", cfg.zoomFactor + "x", 10, h - 46);
        }
        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            int bw = Math.round(chipWidth(tr, "", time) * cfg.getHudScale("clock"));
            drawScaledChip(ctx, tr, cfg, "clock", w, h, "", time, w - bw - 10, 10);
        }
        if (cfg.showKeystrokes) renderKeystrokes(ctx, tr, cfg, mc, w, h, false);

        // 7. Live Armor durability % pill (unified with "armor" key)
        if (cfg.showArmorPercent || cfg.showArmor) {
            int cur = 0, max = 0;
            EquipmentSlot[] armorSlots = { EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD };
            for (EquipmentSlot slot : armorSlots) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (!stack.isEmpty() && stack.isDamageable()) {
                    max += stack.getMaxDamage();
                    cur += (stack.getMaxDamage() - stack.getDamage());
                }
            }
            if (max > 0) {
                int pct = Math.round(100f * cur / max);
                String txt = "Armor " + pct + "%";
                float scale = cfg.getHudScale("armor");
                int rawW = tr.getWidth(txt) + 14;
                int rawH = 14;
                int[] pos = cfg.getHudPos("armor", w, h, Math.round(rawW * scale), Math.round(rawH * scale), (w - Math.round(rawW * scale)) / 2, h - 68);
                ctx.getMatrices().push();
                ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
                ctx.getMatrices().scale(scale, scale, 1.0f);
                float op = cfg.getHudOpacity("armor");
                if (cfg.showHudBg && op > 0.01f) {
                    drawPill(ctx, 0, 0, rawW, rawH, VoidClientConfig.applyAlpha(0xD80D0916, op), VoidClientConfig.applyAlpha(0x55C4B5FD, Math.max(0.18f, op)));
                }
                int col = pct < 25 ? 0xFFFB7185 : (pct < 55 ? 0xFFFBBF24 : 0xFF86EFAC);
                ctx.drawTextWithShadow(tr, txt, 7, 3, col);
                ctx.getMatrices().pop();
            }
        }

        // 8. Editable Server Scoreboard
        if (cfg.showScoreboard && mc.world != null) {
            Scoreboard sb = mc.world.getScoreboard();
            ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
            if (obj != null) renderScoreboard(ctx, tr, cfg, sb, obj, w, h);
        }

        if (cfg.showCrosshair && mc.options.getPerspective().isFirstPerson()) {
            drawCustomCrosshair(ctx, w / 2, h / 2, cfg.crosshairStyle, cfg.getCrosshairColorHex());
        }

        // 9. Target HUD (shows on hit, matches screenshot 2!)
        renderTargetHud(ctx, tr, cfg, w, h);
    }

    private static float getItemCooldownFrac(MinecraftClient mc, net.minecraft.item.Item item) {
        return mc.player.getItemCooldownManager().getCooldownProgress(new ItemStack(item), 0f);
    }

    private static void addCdRow(MinecraftClient mc, List<String[]> rows, net.minecraft.item.Item item, String name, float maxSec, int badgeColor) {
        float frac = getItemCooldownFrac(mc, item);
        if (frac > 0.01f) {
            String time = String.format(Locale.ROOT, "%.1fs", frac * maxSec);
            rows.add(new String[] { name, time, String.valueOf(badgeColor) });
        }
    }

    private static void renderCooldowns(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, MinecraftClient mc, int w, int h) {
        List<String[]> cdRows = new ArrayList<>();
        addCdRow(mc, cdRows, Items.ENDER_PEARL, "Ender Pearl", 1.0f, 0xFF7C3AED);
        addCdRow(mc, cdRows, net.minecraft.item.Items.WIND_CHARGE, "Wind Charge", 0.5f, 0xFF4F46E5);
        addCdRow(mc, cdRows, Items.CHORUS_FRUIT, "Chorus", 1.0f, 0xFF6D28D9);
        addCdRow(mc, cdRows, Items.SHIELD, "Shield", 5.0f, 0xFF4F46E5);
        if (cdRows.isEmpty()) return;

        float scale = cfg.getHudScale("cooldowns");
        int rawW = 112;
        int rawH = 18 + cdRows.size() * 14 + 4;
        int[] pos = cfg.getHudPos("cooldowns", w, h, Math.round(rawW * scale), Math.round(rawH * scale), w - Math.round(rawW * scale) - 10, 10);
        float op = cfg.getHudOpacity("cooldowns");

        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        if (cfg.showHudBg && op > 0.01f) {
            drawPill(ctx, 0, 0, rawW, rawH, VoidClientConfig.applyAlpha(0xDD0D0916, op), VoidClientConfig.applyAlpha(0x77A78BFA, Math.max(0.2f, op)));
        }
        gg.voidclient.screen.VoidWidgets.drawIcon(ctx, gg.voidclient.screen.VoidWidgets.ICON_CLOCK, 11, 9, 0xFFC4B5FD);
        ctx.drawTextWithShadow(tr, "Cooldowns", 19, 5, 0xFFE9D5FF);
        int ry = 18;
        for (String[] row : cdRows) {
            ctx.drawTextWithShadow(tr, row[0], 7, ry + 2, 0xFFE2DAF2);
            int tw = tr.getWidth(row[1]) + 8;
            int pillCol = Integer.parseInt(row[2]);
            drawPill(ctx, rawW - tw - 6, ry, tw, 11, VoidClientConfig.applyAlpha(pillCol, Math.max(0.65f, op)), 0x44FFFFFF);
            ctx.drawText(tr, row[1], rawW - tw - 2, ry + 2, 0xFFFFFFFF, false);
            ry += 14;
        }
        ctx.getMatrices().pop();
    }

    private static void renderTargetHud(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int screenW, int screenH) {
        if (!cfg.showTargetHud) return;
        net.minecraft.entity.LivingEntity target = VoidClientMod.lastAttackedEntity;
        MinecraftClient mcRef = MinecraftClient.getInstance();
        if (target == null || !target.isAlive() || mcRef.world == null || target.getWorld() != mcRef.world) return;
        long elapsed = System.currentTimeMillis() - VoidClientMod.lastAttackedEntityAt;
        if (elapsed > 6000L) return;

        float hp = Math.max(0.0f, target.getHealth());
        float maxHp = Math.max(1.0f, target.getMaxHealth());
        float absorb = Math.max(0.0f, target.getAbsorptionAmount());
        float ratio = Math.max(0.0f, Math.min(1.0f, hp / maxHp));
        if (target.getId() != lastTargetId) {
            lastTargetId = target.getId();
            ghostTargetHp = ratio;
        }
        ghostTargetHp = ratio > ghostTargetHp ? ratio : (ghostTargetHp + (ratio - ghostTargetHp) * 0.11f);
        float hitFlash = elapsed < 180L ? (1.0f - elapsed / 180.0f) : 0.0f;

        float scale = cfg.getHudScale("target");
        float op = cfg.getHudOpacity("target");
        int rawW = 124;
        int rawH = 30;
        int sw = Math.round(rawW * scale);
        int sh = Math.round(rawH * scale);
        int[] pos = cfg.getHudPos("target", screenW, screenH, sw, sh, (screenW - sw) / 2, screenH / 2 - 68);

        float fade = elapsed > 5200L ? Math.max(0.0f, (6000L - elapsed) / 800.0f) : 1.0f;
        float finalOp = op * fade;

        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        drawPill(ctx, 0, 0, rawW, rawH, VoidClientConfig.applyAlpha(0xE60E0A18, finalOp), VoidClientConfig.applyAlpha(0xB8C4B5FD, Math.max(0.2f, fade)));

        // Rounded avatar initial badge matching screenshot 2
        int avBg = hitFlash > 0.05f ? gg.voidclient.screen.VoidWidgets.lerpArgb(0xFF7C5032, 0xFFF43F5E, hitFlash * 0.72f) : 0xFF7C5032;
        drawPill(ctx, 6, 5, 20, 20, VoidClientConfig.applyAlpha(avBg, fade), VoidClientConfig.applyAlpha(hitFlash > 0.1f ? 0xFFFDA4AF : 0x55FFFFFF, fade));
        String name = target.getName() != null ? target.getName().getString() : "Gracz";
        if (name.isEmpty()) name = "Gracz";
        String initial = name.substring(0, 1).toUpperCase(Locale.ROOT);
        ctx.drawTextWithShadow(tr, initial, 6 + (20 - tr.getWidth(initial)) / 2, 11, VoidClientConfig.applyAlpha(0xFFFFFFFF, fade));

        String shortName = name.length() > 10 ? name.substring(0, 10) : name;
        String hpText = absorb > 0.1f
            ? String.format(Locale.US, "%.1f+%.0f", hp, absorb)
            : String.format(Locale.US, "%.1f", hp);
        int hpColor = ratio < 0.25f ? 0xFFFB7185 : (ratio < 0.5f ? 0xFFFBBF24 : 0xFF6EE7B7);
        ctx.drawTextWithShadow(tr, shortName, 32, 6, VoidClientConfig.applyAlpha(0xFFFFFFFF, fade));
        ctx.drawTextWithShadow(tr, hpText, rawW - tr.getWidth(hpText) - 7, 6, VoidClientConfig.applyAlpha(hpColor, fade));

        int barX = 32;
        int barW = rawW - barX - 7;
        int barY = 19;
        int barH = 5;
        drawPill(ctx, barX, barY, barW, barH, VoidClientConfig.applyAlpha(0x38FFFFFF, fade), 0);
        int ghostW = Math.round(barW * Math.max(ratio, ghostTargetHp));
        if (ghostW > Math.round(barW * ratio) + 1) {
            ctx.fill(barX, barY, barX + ghostW, barY + barH, VoidClientConfig.applyAlpha(0xAAFDA4AF, fade));
        }
        int fillW = Math.round(barW * ratio);
        if (fillW >= 3) {
            int cLeft = ratio < 0.25f ? 0xFFF43F5E : (ratio < 0.5f ? 0xFFF59E0B : 0xFFA78BFA);
            int cRight = hpColor;
            ctx.fillGradient(barX + 1, barY, barX + fillW - 1, barY + barH, VoidClientConfig.applyAlpha(cLeft, fade), VoidClientConfig.applyAlpha(cRight, fade));
            ctx.fill(barX, barY + 1, barX + fillW, barY + barH - 1, VoidClientConfig.applyAlpha(cLeft, fade));
        }
        ctx.getMatrices().pop();
    }

    private static void renderDirectionBar(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int w, int h, float rawYaw) {
        float yaw = ((rawYaw % 360f) + 360f) % 360f;
        int idx = Math.round(yaw / 45f) % 8;
        String dir = CARDINALS[idx] + "  " + Math.round(yaw) + "°";
        int bw = Math.round(chipWidth(tr, "DIR", dir) * cfg.getHudScale("direction"));
        drawScaledChip(ctx, tr, cfg, "direction", w, h, "DIR", dir, (w - bw) / 2, 10);
    }

    private static String romanAmp(int amp) {
        return switch (amp) {
            case 0 -> "";
            case 1 -> " II";
            case 2 -> " III";
            case 3 -> " IV";
            case 4 -> " V";
            default -> " " + (amp + 1);
        };
    }

    private static void renderPotions(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int w, int h, List<StatusEffectInstance> effects) {
        List<String[]> rows = new ArrayList<>();
        for (StatusEffectInstance inst : effects) {
            if (!inst.shouldShowIcon() && !inst.shouldShowParticles()) continue;
            String name = inst.getEffectType().value().getName().getString();
            if (name.length() > 13) name = name.substring(0, 13);
            name += romanAmp(inst.getAmplifier());
            int sec = Math.max(0, inst.getDuration() / 20);
            String dur = inst.isInfinite() ? "∞" : (sec / 60) + ":" + String.format(Locale.ROOT, "%02d", sec % 60);
            rows.add(new String[] { name, dur });
        }
        if (rows.isEmpty()) return;

        float scale = cfg.getHudScale("potions");
        int rawW = 112;
        int rawH = 18 + rows.size() * 14 + 4;
        int[] pos = cfg.getHudPos("potions", w, h, Math.round(rawW * scale), Math.round(rawH * scale), 10, Math.max(70, (int) (h * 0.30f)));
        float op = cfg.getHudOpacity("potions");

        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        if (cfg.showHudBg && op > 0.01f) {
            drawPill(ctx, 0, 0, rawW, rawH, VoidClientConfig.applyAlpha(0xDD0D0916, op), VoidClientConfig.applyAlpha(0x66C4B5FD, Math.max(0.18f, op)));
        }
        gg.voidclient.screen.VoidWidgets.drawIcon(ctx, gg.voidclient.screen.VoidWidgets.ICON_POTIONS, 11, 9, 0xFF6EE7B7);
        ctx.drawTextWithShadow(tr, "Potions", 19, 5, 0xFFE9D5FF);
        int ry = 18;
        for (String[] row : rows) {
            ctx.drawTextWithShadow(tr, row[0], 7, ry + 2, 0xFFF8FAFC);
            int tw = tr.getWidth(row[1]) + 8;
            int pillBg = 0xCC1E182A;
            drawPill(ctx, rawW - tw - 6, ry, tw, 11, VoidClientConfig.applyAlpha(pillBg, Math.max(0.6f, op)), 0x44FFFFFF);
            ctx.drawText(tr, row[1], rawW - tw - 2, ry + 2, 0xFFFFFFFF, false);
            ry += 14;
        }
        ctx.getMatrices().pop();
    }

    public static void renderKeystrokes(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, MinecraftClient mc, int w, int h, boolean preview) {
        float scale = cfg.getHudScale("keystrokes");
        boolean extra = cfg.showKeystrokesExtra;
        int rawW = 58;
        int rawH = extra ? 75 : 39;
        int[] pos = cfg.getHudPos("keystrokes", w, h, Math.round(rawW * scale), Math.round(rawH * scale), w - Math.round(rawW * scale) - 10, h - Math.round(rawH * scale) - 10);
        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        float ksOp = cfg.getHudOpacity("keystrokes");
        drawKey3D(ctx, tr, 20, 0, 18, 18, "W", preview || (mc != null && mc.options.forwardKey.isPressed()), ksOp);
        drawKey3D(ctx, tr, 0, 20, 18, 18, "A", !preview && mc != null && mc.options.leftKey.isPressed(), ksOp);
        drawKey3D(ctx, tr, 20, 20, 18, 18, "S", !preview && mc != null && mc.options.backKey.isPressed(), ksOp);
        drawKey3D(ctx, tr, 40, 20, 18, 18, "D", !preview && mc != null && mc.options.rightKey.isPressed(), ksOp);
        if (extra) {
            boolean lDown = !preview && mc != null && mc.options.attackKey.isPressed();
            boolean rDown = !preview && mc != null && mc.options.useKey.isPressed();
            boolean spDown = !preview && mc != null && mc.options.jumpKey.isPressed();
            drawKey3D(ctx, tr, 0, 40, 28, 16, preview ? "LPM" : String.valueOf(leftCps()), lDown, ksOp);
            drawKey3D(ctx, tr, 30, 40, 28, 16, preview ? "PPM" : String.valueOf(rightCps()), rDown, ksOp);
            drawKey3D(ctx, tr, 0, 58, 58, 14, "", spDown, ksOp);
            ctx.fill(14, 64, 44, 66, spDown ? 0xFFFFFFFF : VoidClientConfig.applyAlpha(0xFFE9D5FF, Math.max(0.45f, ksOp)));
        }
        ctx.getMatrices().pop();
    }

    public static void renderScoreboard(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, Scoreboard sb, ScoreboardObjective obj, int screenW, int screenH) {
        List<ScoreboardEntry> entries = new ArrayList<>(sb.getScoreboardEntries(obj));
        entries.removeIf(ScoreboardEntry::hidden);
        entries.sort(Comparator.comparingInt(ScoreboardEntry::value).reversed().thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER));
        int maxLines = Math.max(3, Math.min(15, cfg.scoreboardMaxLines));
        if (entries.size() > maxLines) entries = entries.subList(0, maxLines);
        List<Text> leftLines = new ArrayList<>();
        List<String> rightNums = new ArrayList<>();
        for (ScoreboardEntry e : entries) {
            Team team = sb.getScoreHolderTeam(e.owner());
            leftLines.add(Team.decorateName(team, e.name()));
            rightNums.add(String.valueOf(e.value()));
        }
        renderScoreboardBox(ctx, tr, cfg, obj.getDisplayName(), leftLines, rightNums, screenW, screenH, null);
    }

    public static int[] sampleScoreboardSize(TextRenderer tr, VoidClientConfig cfg) {
        int maxW = cfg.scoreboardHideTitle ? 80 : tr.getWidth("AMETYST.GG");
        String[] sample = {
            "Twoje rangi:",
            "» Brak | ametyst.gg",
            "AmetystSMP: 14949",
            "BoxPVP: 289",
            "OneBlock: 459",
            "Duels: 254",
            "W poczekalniach: 164"
        };
        int numW = cfg.scoreboardHideNumbers ? 0 : tr.getWidth("10") + 10;
        int count = Math.min(sample.length, Math.max(3, cfg.scoreboardMaxLines));
        for (int i = 0; i < count; i++) maxW = Math.max(maxW, tr.getWidth(sample[i]) + numW);
        int boxW = maxW + 14;
        int headerH = cfg.scoreboardHideTitle ? 0 : 12;
        int boxH = headerH + count * 10 + 7;
        return new int[] { boxW, boxH };
    }

    public static void renderSampleScoreboard(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int screenW, int screenH, int[] overridePos) {
        Text title = Text.literal("AMETYST").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD);
        List<Text> lines = List.of(
            Text.literal("Twoje rangi:").formatted(Formatting.WHITE),
            Text.literal("» Brak | ametyst.gg").formatted(Formatting.GRAY),
            Text.literal("BoxPVP: 289").formatted(Formatting.GOLD),
            Text.literal("Duels: 254").formatted(Formatting.GREEN)
        );
        List<String> nums = List.of("4", "3", "2", "1");
        int count = Math.min(lines.size(), Math.max(3, cfg.scoreboardMaxLines));
        renderScoreboardBox(ctx, tr, cfg, title, lines.subList(0, count), nums.subList(0, count), screenW, screenH, overridePos);
    }

    private static void renderScoreboardBox(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, Text title, List<Text> leftLines, List<String> rightNums, int screenW, int screenH, int[] overridePos) {
        int maxW = cfg.scoreboardHideTitle ? 48 : tr.getWidth(title);
        int numColW = 0;
        if (!cfg.scoreboardHideNumbers) {
            for (String n : rightNums) numColW = Math.max(numColW, tr.getWidth(n) + 10);
        }
        for (Text line : leftLines) maxW = Math.max(maxW, tr.getWidth(line) + numColW);
        int padX = 7;
        int rawW = maxW + padX * 2;
        int headerH = cfg.scoreboardHideTitle ? 0 : 13;
        int rawH = headerH + leftLines.size() * 10 + 6;
        float scale = cfg.getHudScale("scoreboard");
        int sw = Math.round(rawW * scale);
        int sh = Math.round(rawH * scale);
        int[] pos = overridePos != null ? overridePos : cfg.getHudPos("scoreboard", screenW, screenH, sw, sh, screenW - sw - 10, Math.max(54, (screenH - sh) / 2));

        float sbOp = cfg.getHudOpacity("scoreboard");
        boolean shadow = cfg.scoreboardTextShadow;

        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);
        if (sbOp > 0.01f && cfg.scoreboardStyle != 2) {
            int bg = cfg.scoreboardStyle == 1 ? VoidClientConfig.applyAlpha(0x88000000, sbOp) : VoidClientConfig.applyAlpha(0xD80D0916, sbOp);
            int rim = cfg.scoreboardStyle == 0 ? VoidClientConfig.applyAlpha(0x66C4B5FD, Math.max(0.18f, sbOp)) : 0;
            drawPill(ctx, 0, 0, rawW, rawH, bg, rim);
        }
        int y = 4;
        if (!cfg.scoreboardHideTitle) {
            int tx = cfg.scoreboardAlignLeft ? padX : (rawW - tr.getWidth(title)) / 2;
            ctx.drawText(tr, title, tx, y, 0xFFE9D5FF, shadow);
            y += headerH;
        }
        for (int i = 0; i < leftLines.size(); i++) {
            ctx.drawText(tr, leftLines.get(i), padX, y, 0xFFFFFFFF, shadow);
            if (!cfg.scoreboardHideNumbers && i < rightNums.size()) {
                String n = rightNums.get(i);
                ctx.drawText(tr, Text.literal(n), rawW - padX - tr.getWidth(n), y, 0xFFC4B5FD, shadow);
            }
            y += 10;
        }
        ctx.getMatrices().pop();
    }

    public static void drawCustomCrosshair(DrawContext ctx, int cx, int cy, int style) {
        drawCustomCrosshair(ctx, cx, cy, style, VoidClientMod.CONFIG.getCrosshairColorHex());
    }

    public static void drawCustomCrosshair(DrawContext ctx, int cx, int cy, int style, int accent) {
        int fg = 0xFFF5F3FF;
        int outline = 0xB8090612;
        if (style == 1) {
            ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, outline);
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, accent);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else if (style == 2) {
            ctx.fill(cx - 3, cy - 4, cx + 4, cy - 3, outline);
            ctx.fill(cx - 3, cy + 4, cx + 4, cy + 5, outline);
            ctx.fill(cx - 4, cy - 3, cx - 3, cy + 4, outline);
            ctx.fill(cx + 4, cy - 3, cx + 5, cy + 4, outline);
            ctx.fill(cx - 2, cy - 3, cx + 3, cy - 2, accent);
            ctx.fill(cx - 2, cy + 3, cx + 3, cy + 4, accent);
            ctx.fill(cx - 3, cy - 2, cx - 2, cy + 3, accent);
            ctx.fill(cx + 3, cy - 2, cx + 4, cy + 3, accent);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else if (style == 3) {
            ctx.fill(cx - 5, cy - 1, cx + 6, cy + 2, outline);
            ctx.fill(cx - 1, cy - 5, cx + 2, cy + 6, outline);
            ctx.fill(cx - 4, cy, cx + 5, cy + 1, accent);
            ctx.fill(cx, cy - 4, cx + 1, cy + 5, accent);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else if (style == 4) {
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, outline);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
            ctx.fill(cx - 4, cy + 2, cx - 1, cy + 4, accent);
            ctx.fill(cx + 2, cy + 2, cx + 5, cy + 4, accent);
        } else {
            ctx.fill(cx - 6, cy - 1, cx - 1, cy + 2, outline);
            ctx.fill(cx + 2, cy - 1, cx + 7, cy + 2, outline);
            ctx.fill(cx - 1, cy - 6, cx + 2, cy - 1, outline);
            ctx.fill(cx - 1, cy + 2, cx + 2, cy + 7, outline);
            ctx.fill(cx - 5, cy, cx - 2, cy + 1, accent);
            ctx.fill(cx + 3, cy, cx + 6, cy + 1, accent);
            ctx.fill(cx, cy - 5, cx + 1, cy - 2, accent);
            ctx.fill(cx, cy + 3, cx + 1, cy + 6, accent);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        }
    }

    public static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, String label, boolean pressed) {
        drawKey3D(ctx, tr, x, y, 18, 18, label, pressed, 1.0f);
    }

    public static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean pressed) {
        drawKey3D(ctx, tr, x, y, w, h, label, pressed, 1.0f);
    }

    public static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean pressed, float opacity) {
        int bg = pressed ? VoidClientConfig.applyAlpha(0xEE8B5CF6, opacity) : VoidClientConfig.applyAlpha(0xD80D0916, opacity);
        int rim = pressed ? 0xFFE9D5FF : VoidClientConfig.applyAlpha(0x66C4B5FD, Math.max(0.2f, opacity));
        if (opacity > 0.01f) drawPill(ctx, x, y, w, h, bg, rim);
        ctx.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, pressed ? 0xFFFFFFFF : 0xFFE9D5FF, true);
    }
}
