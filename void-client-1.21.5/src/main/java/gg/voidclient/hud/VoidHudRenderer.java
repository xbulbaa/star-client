package gg.voidclient.hud;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.screen.VoidWidgets;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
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

public final class VoidHudRenderer {
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean prevAttack = false;
    private static boolean prevUse = false;
    private static double prevX = 0, prevZ = 0;
    private static boolean hasPrevPos = false;
    private static double smoothBps = 0.0;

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
                double rawBps = dist * 20.0;
                smoothBps = smoothBps * 0.72 + rawBps * 0.28;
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

    public static int chipWidth(TextRenderer tr, String label, String value) {
        int labelW = label.isEmpty() ? 0 : tr.getWidth(label) + 4;
        return 12 + labelW + tr.getWidth(value);
    }

    public static void drawChipThemed(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int x, int y, String label, String value) {
        drawChipThemed(ctx, tr, cfg, x, y, label, value, 1.0f);
    }

    public static void drawChipThemed(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int x, int y, String label, String value, float opacity) {
        int w = chipWidth(tr, label, value);
        int h = 15;
        int accent = cfg.getAccentColor();
        int accentLight = cfg.getAccentLightColor();
        if (cfg.showHudBg && opacity > 0.01f) {
            int rim = (0x80 << 24) | (accent & 0x00FFFFFF);
            int halo = (0x1A << 24) | (accent & 0x00FFFFFF);
            VoidWidgets.drawGlassPanelAlpha(ctx, x, y, w, h, 0xC80A1628, 0xDC040914, VoidWidgets.VOID_EXTRUDE, rim, halo, 1, false, opacity);
        }
        int tx = x + 6;
        if (!label.isEmpty()) {
            ctx.drawTextWithShadow(tr, label, tx, y + 4, accentLight);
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
        if (cfg.showBps) {
            drawScaledChip(ctx, tr, cfg, "bps", w, h, "BPS", String.format(Locale.ROOT, "%.1f", smoothBps), 8, 122);
        }
        if (cfg.showCombo) {
            drawScaledChip(ctx, tr, cfg, "combo", w, h, "COMBO", String.valueOf(VoidClientMod.comboCount), 8, 141);
        }
        if (cfg.showReach) {
            boolean fresh = System.currentTimeMillis() - VoidClientMod.lastReachAt < 3500L;
            String rTxt = fresh ? String.format(Locale.ROOT, "%.2f", VoidClientMod.lastReach) : "0.00";
            drawScaledChip(ctx, tr, cfg, "reach", w, h, "REACH", rTxt, 8, 160);
        }
        if (cfg.showMemory) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
            long max = Math.max(1L, rt.maxMemory() / (1024L * 1024L));
            drawScaledChip(ctx, tr, cfg, "memory", w, h, "RAM", (used * 100 / max) + "%", w - 76, 27);
        }
        if (cfg.showDayCounter && mc.world != null) {
            long day = mc.world.getTimeOfDay() / 24000L;
            drawScaledChip(ctx, tr, cfg, "day", w, h, "DZIEŃ", String.valueOf(day), w - 76, 46);
        }
        if (cfg.showEntities && mc.world != null) {
            int count = mc.world.getRegularEntityCount();
            drawScaledChip(ctx, tr, cfg, "entities", w, h, "ENT", String.valueOf(count), w - 76, 65);
        }
        if (cfg.showServerIp) {
            ServerInfo si = mc.getCurrentServerEntry();
            String ip = si != null ? si.address : "Singleplayer";
            int sw = Math.round(chipWidth(tr, "SRV", ip) * cfg.getHudScale("serverip"));
            drawScaledChip(ctx, tr, cfg, "serverip", w, h, "SRV", ip, (w - sw) / 2, 27);
        }
        if (cfg.showDirection) {
            renderDirectionBar(ctx, tr, cfg, w, h, mc.player.getYaw());
        }
        if (cfg.showHeldItem) {
            ItemStack main = mc.player.getMainHandStack();
            if (!main.isEmpty()) {
                String name = main.getName().getString();
                if (name.length() > 18) name = name.substring(0, 18);
                if (main.isDamageable()) {
                    name += " " + (main.getMaxDamage() - main.getDamage());
                }
                int iw = Math.round(chipWidth(tr, "ITEM", name) * cfg.getHudScale("helditem"));
                drawScaledChip(ctx, tr, cfg, "helditem", w, h, "ITEM", name, (w - iw) / 2, h - 54);
            }
        }
        if (cfg.showPotions && !mc.player.getStatusEffects().isEmpty()) {
            renderPotions(ctx, tr, cfg, w, h, new ArrayList<>(mc.player.getStatusEffects()));
        }
        if (cfg.showZoom && VoidClientMod.zooming) {
            drawScaledChip(ctx, tr, cfg, "zoom", w, h, "ZOOM", cfg.zoomFactor + "x", 8, h - 42);
        }
        if (cfg.showClock) {
            String time = LocalTime.now().format(CLOCK_FMT);
            int bw = Math.round(chipWidth(tr, "", time) * cfg.getHudScale("clock"));
            drawScaledChip(ctx, tr, cfg, "clock", w, h, "", time, w - bw - 8, 8);
        }
        if (cfg.showKeystrokes) {
            renderKeystrokes(ctx, tr, cfg, mc, w, h, false);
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
                    ctx.getMatrices().push();
                    ctx.getMatrices().translate((float) pos[0], (float) ay, 0.0f);
                    ctx.getMatrices().scale(scale, scale, 1.0f);
                    drawChipThemed(ctx, tr, cfg, 0, 0, "ARM", pct + "%", cfg.getHudOpacity("armor"));
                    ctx.getMatrices().pop();
                    ay -= step;
                }
            }
        }

        // Editable Server Scoreboard (replaces vanilla sidebar cancelled in InGameHudMixin)
        if (cfg.showScoreboard && mc.world != null) {
            Scoreboard sb = mc.world.getScoreboard();
            ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
            if (obj != null) {
                renderScoreboard(ctx, tr, cfg, sb, obj, w, h);
            }
        }

        if (cfg.showCrosshair && mc.options.getPerspective().isFirstPerson()) {
            drawCustomCrosshair(ctx, w / 2, h / 2, cfg.crosshairStyle, cfg.getCrosshairColorHex());
        }

        // Target HUD: appears after hitting a player/entity and displays live HP
        renderTargetHud(ctx, tr, cfg, w, h);
    }


    private static void renderTargetHud(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int screenW, int screenH) {
        if (!cfg.showTargetHud) return;
        net.minecraft.entity.LivingEntity target = VoidClientMod.lastAttackedEntity;
        if (target == null || !target.isAlive()) return;
        long elapsed = System.currentTimeMillis() - VoidClientMod.lastAttackedEntityAt;
        if (elapsed > 6000L) return;

        float hp = Math.max(0.0f, target.getHealth());
        float maxHp = Math.max(1.0f, target.getMaxHealth());
        float absorb = Math.max(0.0f, target.getAbsorptionAmount());
        float ratio = Math.max(0.0f, Math.min(1.0f, hp / maxHp));

        float scale = cfg.getHudScale("rs_target");
        float op = cfg.getHudOpacity("rs_target");
        int w = Math.max(96, Math.round(118 * scale));
        int h = Math.max(24, Math.round(30 * scale));
        int dx = Math.max(10, screenW / 2 - w / 2);
        int dy = Math.max(36, screenH / 2 - 66);
        int[] pos = cfg.getHudPos("rs_target", screenW, screenH, w, h, dx, dy);
        int x = pos[0];
        int y = pos[1];

        // Subtle fade out during final 0.8s before disappearing
        float fade = elapsed > 5200L ? Math.max(0.0f, (6000L - elapsed) / 800.0f) : 1.0f;
        float finalOp = op * fade;

        int bg = VoidClientConfig.applyAlpha(0xD20B0914, finalOp);
        int rim = VoidClientConfig.applyAlpha(0x99C4B5FD, Math.max(0.15f, finalOp));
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
        }

        // Avatar badge
        int avSize = Math.max(16, h - 10);
        int avX = x + 5;
        int avY = y + (h - avSize) / 2;
        ctx.fill(avX, avY, avX + avSize, avY + avSize, 0xFF7C5032);
        String name = target.getName() != null ? target.getName().getString() : "Gracz";
        if (name.isEmpty()) name = "Gracz";
        String initial = name.substring(0, 1).toUpperCase();
        ctx.drawTextWithShadow(tr, initial, avX + (avSize - tr.getWidth(initial)) / 2, avY + (avSize - 8) / 2, 0xFFFFFFFF);

        // Name & live HP number
        String shortName = name.length() > 10 ? name.substring(0, 10) : name;
        String hpText = absorb > 0.1f
            ? String.format(Locale.US, "%.1f+%.0f", hp, absorb)
            : String.format(Locale.US, "%.1f", hp);
        int hpColor = ratio < 0.25f ? 0xFFFB7185 : (ratio < 0.5f ? 0xFFFBBF24 : 0xFF6EE7B7);
        int textX = avX + avSize + 6;
        ctx.drawTextWithShadow(tr, shortName, textX, y + 6, 0xFFFFFFFF);
        ctx.drawTextWithShadow(tr, hpText, x + w - tr.getWidth(hpText) - 6, y + 6, hpColor);

        // Live animated health bar
        int barX = textX;
        int barW = Math.max(20, x + w - 6 - barX);
        int barY = y + h - 9;
        int barH = 4;
        ctx.fill(barX, barY, barX + barW, barY + barH, VoidClientConfig.applyAlpha(0x44FFFFFF, Math.max(0.25f, fade)));
        int fillW = Math.round(barW * ratio);
        if (fillW > 0) {
            int cLeft = ratio < 0.25f ? 0xFFF43F5E : (ratio < 0.5f ? 0xFFF59E0B : 0xFFA78BFA);
            int cRight = hpColor;
            ctx.fillGradient(barX, barY, barX + fillW, barY + barH, cLeft, cRight);
        }
    }

    private static void renderDirectionBar(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int w, int h, float rawYaw) {
        float yaw = ((rawYaw % 360f) + 360f) % 360f;
        int idx = Math.round(yaw / 45f) % 8;
        String dir = CARDINALS[idx] + "  " + Math.round(yaw) + "°";
        int bw = Math.round(chipWidth(tr, "DIR", dir) * cfg.getHudScale("direction"));
        drawScaledChip(ctx, tr, cfg, "direction", w, h, "DIR", dir, (w - bw) / 2, 8);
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
        int maxRawW = 68;
        for (StatusEffectInstance inst : effects) {
            if (!inst.shouldShowIcon() && !inst.shouldShowParticles()) continue; // skip hidden Fullbright NV
            String name = inst.getEffectType().value().getName().getString();
            if (name.length() > 14) name = name.substring(0, 14);
            name += romanAmp(inst.getAmplifier());
            int sec = Math.max(0, inst.getDuration() / 20);
            String dur = inst.isInfinite() ? "∞" : (sec / 60) + ":" + String.format(Locale.ROOT, "%02d", sec % 60);
            rows.add(new String[] { name, dur });
            maxRawW = Math.max(maxRawW, chipWidth(tr, name, dur));
        }
        if (rows.isEmpty()) return;

        float scale = cfg.getHudScale("potions");
        int rowStepRaw = 17;
        int rawH = Math.max(15, (rows.size() - 1) * rowStepRaw + 15);
        int bw = Math.round(maxRawW * scale);
        int bh = Math.round(rawH * scale);
        int ksBottomOffset = 0;
        if (cfg.showKeystrokes) {
            float ksScale = cfg.getHudScale("keystrokes");
            int ksRawH = cfg.showKeystrokesExtra ? 75 : 39;
            ksBottomOffset = Math.round(ksRawH * ksScale) + 6;
        }
        int defX = w - bw - 8;
        int defY = Math.max(8, h - bh - 8 - ksBottomOffset);
        int[] pos = cfg.getHudPos("potions", w, h, bw, bh, defX, defY);
        boolean alignRight = (pos[0] + bw / 2) >= w / 2;
        int step = Math.round(rowStepRaw * scale);
        int ay = pos[1] + bh - Math.round(15 * scale);
        for (String[] row : rows) {
            int chipRawW = chipWidth(tr, row[0], row[1]);
            int dx = alignRight ? (pos[0] + bw - Math.round(chipRawW * scale)) : pos[0];
            ctx.getMatrices().push();
            ctx.getMatrices().translate((float) dx, (float) ay, 0.0f);
            ctx.getMatrices().scale(scale, scale, 1.0f);
            drawChipThemed(ctx, tr, cfg, 0, 0, row[0], row[1], cfg.getHudOpacity("potions"));
            ctx.getMatrices().pop();
            ay -= step;
        }
    }

    public static void renderKeystrokes(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, MinecraftClient mc, int w, int h, boolean preview) {
        float scale = cfg.getHudScale("keystrokes");
        boolean extra = cfg.showKeystrokesExtra;
        int rawW = 58;
        int rawH = extra ? 75 : 39;
        int sw = Math.round(rawW * scale);
        int sh = Math.round(rawH * scale);
        int[] pos = cfg.getHudPos("keystrokes", w, h, sw, sh, w - sw - 8, h - sh - 8);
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
            drawKey3D(ctx, tr, 0, 58, 58, 14, "───", spDown, ksOp);
        }
        ctx.getMatrices().pop();
    }

    public static void renderScoreboard(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, Scoreboard sb, ScoreboardObjective obj, int screenW, int screenH) {
        List<ScoreboardEntry> entries = new ArrayList<>(sb.getScoreboardEntries(obj));
        entries.removeIf(ScoreboardEntry::hidden);
        entries.sort(Comparator.comparingInt(ScoreboardEntry::value).reversed().thenComparing(ScoreboardEntry::owner, String.CASE_INSENSITIVE_ORDER));
        int maxLines = Math.max(3, Math.min(15, cfg.scoreboardMaxLines));
        if (entries.size() > maxLines) {
            entries = entries.subList(0, maxLines);
        }

        List<Text> leftLines = new ArrayList<>();
        List<String> rightNums = new ArrayList<>();
        for (ScoreboardEntry e : entries) {
            Team team = sb.getScoreHolderTeam(e.owner());
            Text decorated = Team.decorateName(team, e.name());
            leftLines.add(decorated);
            rightNums.add(String.valueOf(e.value()));
        }

        renderScoreboardBox(ctx, tr, cfg, obj.getDisplayName(), leftLines, rightNums, screenW, screenH, null);
    }

    public static int[] sampleScoreboardSize(TextRenderer tr, VoidClientConfig cfg) {
        int maxW = cfg.scoreboardHideTitle ? 80 : tr.getWidth("ANARCHIA.GG");
        String[] sample = {
            "Twoje rangi:",
            "» Brak | anarchia.gg/shop",
            "⚔ AnarchiaSMP: 14949",
            "⛏ BoxPVP: 289",
            "🪓 OneBlock: 459",
            "♥ Duels: 254",
            "Osób w poczekalniach: 164"
        };
        int numW = cfg.scoreboardHideNumbers ? 0 : tr.getWidth("10") + 10;
        int count = Math.min(sample.length, Math.max(3, cfg.scoreboardMaxLines));
        for (int i = 0; i < count; i++) {
            maxW = Math.max(maxW, tr.getWidth(sample[i]) + numW);
        }
        int padX = 6;
        int boxW = maxW + padX * 2;
        int headerH = cfg.scoreboardHideTitle ? 0 : 12;
        int boxH = headerH + count * 10 + 6;
        return new int[] { boxW, boxH };
    }

    public static void renderSampleScoreboard(DrawContext ctx, TextRenderer tr, VoidClientConfig cfg, int screenW, int screenH, int[] overridePos) {
        Text title = Text.literal("ANARCHIA.").formatted(Formatting.WHITE, Formatting.BOLD)
            .append(Text.literal("GG").formatted(Formatting.YELLOW, Formatting.BOLD));
        List<Text> lines = List.of(
            Text.literal("Twoje rangi:").formatted(Formatting.WHITE),
            Text.literal("» ").formatted(Formatting.GRAY).append(Text.literal("Brak").formatted(Formatting.GRAY)).append(Text.literal(" | ").formatted(Formatting.DARK_GRAY)).append(Text.literal("anarchia.gg/shop").formatted(Formatting.GREEN)),
            Text.literal("⚔ ").formatted(Formatting.YELLOW).append(Text.literal("AnarchiaSMP: ").formatted(Formatting.WHITE)).append(Text.literal("14949").formatted(Formatting.YELLOW)),
            Text.literal("⛏ ").formatted(Formatting.GOLD).append(Text.literal("BoxPVP: ").formatted(Formatting.WHITE)).append(Text.literal("289").formatted(Formatting.GOLD)),
            Text.literal("🪓 ").formatted(Formatting.AQUA).append(Text.literal("OneBlock: ").formatted(Formatting.WHITE)).append(Text.literal("459").formatted(Formatting.DARK_AQUA)),
            Text.literal("♥ ").formatted(Formatting.RED).append(Text.literal("Duels: ").formatted(Formatting.WHITE)).append(Text.literal("254").formatted(Formatting.RED)),
            Text.literal("Osób w poczekalniach: ").formatted(Formatting.WHITE).append(Text.literal("164").formatted(Formatting.YELLOW))
        );
        List<String> nums = List.of("7", "6", "5", "4", "3", "2", "1");
        int count = Math.min(lines.size(), Math.max(3, cfg.scoreboardMaxLines));
        renderScoreboardBox(ctx, tr, cfg, title, lines.subList(0, count), nums.subList(0, count), screenW, screenH, overridePos);
    }

    private static void renderScoreboardBox(
        DrawContext ctx,
        TextRenderer tr,
        VoidClientConfig cfg,
        Text title,
        List<Text> leftLines,
        List<String> rightNums,
        int screenW,
        int screenH,
        int[] overridePos
    ) {
        int maxW = cfg.scoreboardHideTitle ? 48 : tr.getWidth(title);
        int numColW = 0;
        if (!cfg.scoreboardHideNumbers) {
            for (String n : rightNums) {
                numColW = Math.max(numColW, tr.getWidth(n) + 10);
            }
        }
        for (Text line : leftLines) {
            maxW = Math.max(maxW, tr.getWidth(line) + numColW);
        }
        int padX = 6;
        int rawW = maxW + padX * 2;
        int headerH = cfg.scoreboardHideTitle ? 0 : 12;
        int rawH = headerH + leftLines.size() * 10 + 6;
        float scale = cfg.getHudScale("scoreboard");
        int scaledW = Math.round(rawW * scale);
        int scaledH = Math.round(rawH * scale);
        int[] pos = overridePos != null
            ? overridePos
            : cfg.getHudPos("scoreboard", screenW, screenH, scaledW, scaledH, screenW - scaledW - 6, Math.max(30, (screenH - scaledH) / 2));

        int accent = cfg.getScoreboardAccentHex();
        boolean shadow = cfg.scoreboardTextShadow;

        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) pos[0], (float) pos[1], 0.0f);
        ctx.getMatrices().scale(scale, scale, 1.0f);

        float sbOp = cfg.getHudOpacity("scoreboard");
        if (sbOp > 0.01f) {
            if (cfg.scoreboardStyle == 0) {
                // Void Glass style (matches launcher & ESC menus!)
                int rim = (0x88 << 24) | (accent & 0x00FFFFFF);
                int halo = (0x1E << 24) | (accent & 0x00FFFFFF);
                VoidWidgets.drawGlassPanelAlpha(ctx, 0, 0, rawW, rawH, 0xCC0A1628, 0xDC040914, VoidWidgets.VOID_EXTRUDE, rim, halo, 2, true, sbOp);
                if (!cfg.scoreboardHideTitle) {
                    ctx.fill(2, headerH + 1, rawW - 2, headerH + 2, VoidClientConfig.applyAlpha((0x55 << 24) | (accent & 0x00FFFFFF), sbOp));
                }
            } else if (cfg.scoreboardStyle == 1) {
                // Classic dark Minecraft sidebar
                ctx.fill(0, 0, rawW, rawH, VoidClientConfig.applyAlpha(0x70000000, sbOp));
                if (!cfg.scoreboardHideTitle) {
                    ctx.fill(0, 0, rawW, headerH + 2, VoidClientConfig.applyAlpha(0x55000000, sbOp));
                }
            } else if (cfg.scoreboardStyle == 3) {
                // Soft translucent glass tint without heavy border
                ctx.fill(0, 0, rawW, rawH, VoidClientConfig.applyAlpha(0x42020612, sbOp));
            }
        }
        // style == 2: Clean floating text (no background!)

        int y = 3;
        if (!cfg.scoreboardHideTitle) {
            int tx = cfg.scoreboardAlignLeft ? padX : (rawW - tr.getWidth(title)) / 2;
            ctx.drawText(tr, title, tx, y, 0xFFFFFFFF, shadow);
            y += headerH;
        }
        for (int i = 0; i < leftLines.size(); i++) {
            Text line = leftLines.get(i);
            ctx.drawText(tr, line, padX, y, 0xFFFFFFFF, shadow);
            if (!cfg.scoreboardHideNumbers && i < rightNums.size()) {
                String n = rightNums.get(i);
                ctx.drawText(tr, Text.literal(n), rawW - padX - tr.getWidth(n), y, 0xFFFF5555, shadow);
            }
            y += 10;
        }

        ctx.getMatrices().pop();
    }

    public static void drawCustomCrosshair(DrawContext ctx, int cx, int cy, int style) {
        drawCustomCrosshair(ctx, cx, cy, style, VoidClientMod.CONFIG.getCrosshairColorHex());
    }

    public static void drawCustomCrosshair(DrawContext ctx, int cx, int cy, int style, int accent) {
        int fg = 0xFFF0F9FF;
        int outline = 0xB8020612;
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
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, outline);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else if (style == 3) {
            // Classic sharp full cross without gap
            ctx.fill(cx - 5, cy - 1, cx + 6, cy + 2, outline);
            ctx.fill(cx - 1, cy - 5, cx + 2, cy + 6, outline);
            ctx.fill(cx - 4, cy, cx + 5, cy + 1, accent);
            ctx.fill(cx, cy - 4, cx + 1, cy + 5, accent);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
        } else if (style == 4) {
            // PvP chevron / arrow
            ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, outline);
            ctx.fill(cx, cy, cx + 1, cy + 1, fg);
            ctx.fill(cx - 4, cy + 2, cx - 1, cy + 4, accent);
            ctx.fill(cx + 2, cy + 2, cx + 5, cy + 4, accent);
            ctx.fill(cx - 2, cy + 1, cx, cy + 2, accent);
            ctx.fill(cx + 1, cy + 1, cx + 3, cy + 2, accent);
        } else {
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
        drawKey3D(ctx, tr, x, y, 18, 18, label, pressed);
    }

    public static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean pressed) {
        drawKey3D(ctx, tr, x, y, w, h, label, pressed, 1.0f);
    }

    public static void drawKey3D(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean pressed, float opacity) {
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        int accent = cfg.getAccentColor();
        int top = pressed ? accent : VoidWidgets.VOID_TOP;
        int bot = pressed ? VoidWidgets.darken(accent, 0.72f) : VoidWidgets.VOID_BOT;
        int extrude = pressed ? VoidWidgets.darken(accent, 0.45f) : VoidWidgets.VOID_EXTRUDE;
        int rim = pressed ? 0xFFFFFFFF : ((0x78 << 24) | (accent & 0x00FFFFFF));
        int halo = pressed ? ((0x44 << 24) | (accent & 0x00FFFFFF)) : ((0x16 << 24) | (accent & 0x00FFFFFF));
        int color = (pressed && opacity > 0.25f) ? 0xFF03101F : (pressed ? cfg.getAccentLightColor() : 0xFFF1F5F9);
        if (opacity > 0.01f) {
            VoidWidgets.drawGlassPanelAlpha(ctx, x, y + (pressed ? 1 : 0), w, h, top, bot, extrude, rim, halo, pressed ? 1 : 2, true, opacity);
        }
        ctx.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2 + (pressed ? 1 : 0), color, opacity <= 0.25f || !pressed);
    }
}
