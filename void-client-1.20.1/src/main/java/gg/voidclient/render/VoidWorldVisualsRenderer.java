package gg.voidclient.render;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.cosmetics.VoidCosmeticsManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Pure 3D textured world-space visual effects (safe on Fabric 1.20.1 - 1.21.8 & Sodium):
 * Every effect uses its own crisp 128x128 anti-aliased RGBA PNG texture instead of flat pixels/boxes:
 *  - Playing cards (Spade, Heart, Diamond, Club + ornate Tarot card back)
 *  - Flapping white doves & dark obsidian-violet ravens with feathered wing textures
 *  - Translucent lavender & icy-mint butterflies with sculpted swallowtail wings
 *  - Faceted glowing amethyst crystal shards, flames, 4-point stars, glow orbs, wind streaks,
 *    arcane magic rune rings, and striated Aurora Borealis sky curtains.
 */
public final class VoidWorldVisualsRenderer {
    private static final int GLOW = 0x00F000F0;

    private static final Identifier TEX_CARD_SPADE = new Identifier("void_client", "textures/effects/card_spade.png");
    private static final Identifier TEX_CARD_HEART = new Identifier("void_client", "textures/effects/card_heart.png");
    private static final Identifier TEX_CARD_DIAMOND = new Identifier("void_client", "textures/effects/card_diamond.png");
    private static final Identifier TEX_CARD_CLUB = new Identifier("void_client", "textures/effects/card_club.png");
    private static final Identifier TEX_CARD_TAROT = new Identifier("void_client", "textures/effects/card_tarot.png");
    private static final Identifier[] CARD_FRONTS = { TEX_CARD_SPADE, TEX_CARD_HEART, TEX_CARD_DIAMOND, TEX_CARD_CLUB };

    private static final Identifier TEX_WING_WHITE = new Identifier("void_client", "textures/effects/bird_wing_white.png");
    private static final Identifier TEX_WING_DARK = new Identifier("void_client", "textures/effects/bird_wing_dark.png");
    private static final Identifier TEX_BUTTERFLY_VIOLET = new Identifier("void_client", "textures/effects/butterfly_violet.png");
    private static final Identifier TEX_BUTTERFLY_MINT = new Identifier("void_client", "textures/effects/butterfly_mint.png");
    private static final Identifier TEX_FLAME = new Identifier("void_client", "textures/effects/flame.png");
    private static final Identifier TEX_SHARD = new Identifier("void_client", "textures/effects/amethyst_shard.png");
    private static final Identifier TEX_STAR = new Identifier("void_client", "textures/effects/star.png");
    private static final Identifier TEX_ORB = new Identifier("void_client", "textures/effects/glow_orb.png");
    private static final Identifier TEX_WIND = new Identifier("void_client", "textures/effects/wind_streak.png");
    private static final Identifier TEX_AURORA = new Identifier("void_client", "textures/effects/aurora_curtain.png");
    private static final Identifier TEX_RING = new Identifier("void_client", "textures/effects/magic_ring.png");

    private VoidWorldVisualsRenderer() {}

    public static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        if (cfg == null) return;

        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        Camera camera = context.camera();
        if (matrices == null || consumers == null || camera == null) return;

        Vec3d camPos = camera.getPos();
        double t = (System.currentTimeMillis() % 1_000_000L) * 0.001;

        if (cfg.auroraSky) {
            VertexConsumer auroraVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_AURORA));
            renderAuroraSky(matrices, auroraVc, cfg, t);
        }

        if (cfg.jumpCirclesEnabled) {
            List<double[]> circles = VoidClientMod.getActiveJumpCircles();
            if (!circles.isEmpty()) {
                VertexConsumer ringVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_RING));
                renderJumpCircles(matrices, ringVc, cfg, camPos, circles);
            }
        }

        LivingEntity target = VoidClientMod.lastAttackedEntity;
        if (target != null && target.isAlive() && target.getWorld() == mc.world && cfg.targetGlowEffect != null && !cfg.targetGlowEffect.equals("none")) {
            long elapsed = System.currentTimeMillis() - VoidClientMod.lastAttackedEntityAt;
            if (elapsed >= 0L && elapsed < 6000L) {
                float fadeIn = Math.min(1.0f, elapsed / 180.0f);
                float fadeOut = elapsed > 5200L ? Math.max(0.0f, (6000L - elapsed) / 800.0f) : 1.0f;
                float fade = fadeIn * fadeOut;
                float pop = elapsed < 300L ? (0.86f + 0.14f * (float) Math.sin((elapsed / 300.0) * Math.PI * 0.5)) : 1.0f;
                matrices.push();
                float txp = (float) (target.getX() - camPos.x);
                float typ = (float) (target.getY() - camPos.y + target.getHeight() * 0.5f);
                float tzp = (float) (target.getZ() - camPos.z);
                matrices.translate(txp, typ, tzp);
                matrices.scale(pop, pop, pop);
                matrices.translate(-txp, -typ, -tzp);
                renderTargetGlow(matrices, consumers, camera, cfg.targetGlowEffect, camPos, target, t, fade);
                matrices.pop();
            }
        }
    }

    private static int[][] auroraPalette(String style) {
        if (style == null) style = "violet_mint";
        return switch (style) {
            case "emerald" -> new int[][] { { 52, 211, 153 }, { 110, 231, 183 }, { 56, 189, 248 } };
            case "cosmic" -> new int[][] { { 99, 102, 241 }, { 196, 181, 253 }, { 244, 114, 182 } };
            case "rose" -> new int[][] { { 244, 114, 182 }, { 196, 181, 253 }, { 251, 113, 133 } };
            case "gold" -> new int[][] { { 251, 191, 36 }, { 253, 224, 71 }, { 196, 181, 253 } };
            default -> new int[][] { { 110, 231, 183 }, { 167, 139, 250 }, { 216, 180, 254 } };
        };
    }

    private static void renderAuroraSky(MatrixStack matrices, VertexConsumer vc, VoidClientConfig cfg, double t) {
        int[][] pal = auroraPalette(cfg.auroraStyle);
        float intensity = Math.max(0.2f, Math.min(1.5f, cfg.auroraIntensity));
        float baseH = Math.max(35f, Math.min(115f, cfg.auroraHeight));
        double animT = t * Math.max(0.2f, Math.min(2.5f, cfg.auroraSpeed)) * 0.55;

        matrices.push();
        MatrixStack.Entry entry = matrices.peek();

        int bands = 4;
        int segs = 32;
        float span = 230f;
        float ribbonHeight = 40f;

        for (int b = 0; b < bands; b++) {
            float zBase = -115f + b * 70f;
            float yOffset = baseH + (b % 2 == 0 ? 0f : 12f);
            float phase = b * 1.65f;
            int[] cBot = pal[b % pal.length];
            int[] cTop = pal[(b + 1) % pal.length];

            for (int i = 0; i < segs; i++) {
                float u0 = i / (float) segs;
                float u1 = (i + 1) / (float) segs;
                float x0 = (u0 - 0.5f) * span;
                float x1 = (u1 - 0.5f) * span;

                float wave0 = (float) (Math.sin(u0 * 7.2 + animT + phase) * 18.0 + Math.cos(u0 * 12.5 - animT * 0.7) * 6.5);
                float wave1 = (float) (Math.sin(u1 * 7.2 + animT + phase) * 18.0 + Math.cos(u1 * 12.5 - animT * 0.7) * 6.5);
                float z0 = zBase + wave0;
                float z1 = zBase + wave1;

                float lift0 = (float) Math.sin(u0 * 5.0 + animT * 0.9 + phase) * 4.5f;
                float lift1 = (float) Math.sin(u1 * 5.0 + animT * 0.9 + phase) * 4.5f;

                float edgeFade0 = (float) Math.sin(u0 * Math.PI);
                float edgeFade1 = (float) Math.sin(u1 * Math.PI);
                int aBot0 = clampByte(edgeFade0 * 180f * intensity);
                int aBot1 = clampByte(edgeFade1 * 180f * intensity);
                int aTop0 = clampByte(edgeFade0 * 95f * intensity);
                int aTop1 = clampByte(edgeFade1 * 95f * intensity);

                float yb0 = yOffset + lift0;
                float yb1 = yOffset + lift1;
                float yt0 = yb0 + ribbonHeight;
                float yt1 = yb1 + ribbonHeight;

                // Continuous UV along ribbon for striated vertical northern-lights rays
                float tu0 = u0;
                float tu1 = u1;

                vtx(vc, entry, x0, yb0, z0, tu0, 1f, cBot[0], cBot[1], cBot[2], aBot0, 0f, 0f, 1f);
                vtx(vc, entry, x1, yb1, z1, tu1, 1f, cBot[0], cBot[1], cBot[2], aBot1, 0f, 0f, 1f);
                vtx(vc, entry, x1, yt1, z1, tu1, 0f, cTop[0], cTop[1], cTop[2], aTop1, 0f, 0f, 1f);
                vtx(vc, entry, x0, yt0, z0, tu0, 0f, cTop[0], cTop[1], cTop[2], aTop0, 0f, 0f, 1f);

                vtx(vc, entry, x0, yt0, z0, tu0, 0f, cTop[0], cTop[1], cTop[2], aTop0, 0f, 0f, -1f);
                vtx(vc, entry, x1, yt1, z1, tu1, 0f, cTop[0], cTop[1], cTop[2], aTop1, 0f, 0f, -1f);
                vtx(vc, entry, x1, yb1, z1, tu1, 1f, cBot[0], cBot[1], cBot[2], aBot1, 0f, 0f, -1f);
                vtx(vc, entry, x0, yb0, z0, tu0, 1f, cBot[0], cBot[1], cBot[2], aBot0, 0f, 0f, -1f);
            }
        }
        matrices.pop();
    }

    private static int[] jumpCircleColor(String style, boolean inner) {
        if (style == null) style = "amethyst_ring";
        return switch (style) {
            case "aurora" -> inner ? new int[] { 110, 231, 183 } : new int[] { 167, 139, 250 };
            case "neon_violet" -> inner ? new int[] { 232, 121, 249 } : new int[] { 147, 51, 234 };
            case "crystal_white" -> inner ? new int[] { 248, 250, 252 } : new int[] { 147, 197, 253 };
            case "emerald" -> inner ? new int[] { 110, 231, 183 } : new int[] { 16, 185, 129 };
            default -> inner ? new int[] { 233, 213, 255 } : new int[] { 168, 85, 247 };
        };
    }

    private static void renderJumpCircles(MatrixStack matrices, VertexConsumer vc, VoidClientConfig cfg, Vec3d camPos, List<double[]> circles) {
        long now = System.currentTimeMillis();
        long lifeMs = Math.max(500L, Math.round(cfg.jumpCircleDuration * 1000.0));
        float sizeScale = Math.max(0.5f, Math.min(2.0f, cfg.jumpCircleSize));
        int[] cInner = jumpCircleColor(cfg.jumpCircleStyle, true);
        int[] cOuter = jumpCircleColor(cfg.jumpCircleStyle, false);

        for (double[] c : circles) {
            if (c == null || c.length < 4) continue;
            double p = (now - c[3]) / (double) lifeMs;
            if (p < 0.0 || p >= 1.0) continue;
            double ease = 1.0 - Math.pow(1.0 - p, 2.3);
            float radius = (float) ((0.30 + ease * 1.65) * sizeScale);
            float alphaFactor = (float) Math.pow(1.0 - p, 1.3);

            float dx = (float) (c[0] - camPos.x);
            float dy = (float) (c[1] - camPos.y + 0.035);
            float dz = (float) (c[2] - camPos.z);

            matrices.push();
            matrices.translate(dx, dy, dz);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (p * 110.0)));
            texturedFlatQuad(vc, matrices.peek(), radius, cOuter[0], cOuter[1], cOuter[2], clampByte(215f * alphaFactor));
            matrices.translate(0f, 0.008f, 0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (-p * 180.0)));
            texturedFlatQuad(vc, matrices.peek(), radius * 0.72f, cInner[0], cInner[1], cInner[2], clampByte(235f * alphaFactor));
            matrices.pop();
        }
    }

    private static void renderTargetGlow(
        MatrixStack matrices,
        VertexConsumerProvider consumers,
        Camera camera,
        String eff,
        Vec3d camPos,
        LivingEntity target,
        double t,
        float fade
    ) {
        float tx = (float) (target.getX() - camPos.x);
        float ty = (float) (target.getY() - camPos.y);
        float tz = (float) (target.getZ() - camPos.z);
        float h = Math.max(1.2f, target.getHeight());
        int a255 = clampByte(245f * fade);
        int aSoft = clampByte(185f * fade);

        matrices.push();
        matrices.translate(tx, ty, tz);

        switch (eff) {
            case "cards" -> {
                // 6 crisp high-res playing cards with ornate Tarot card backs + glowing orb trail
                for (int i = 0; i < 6; i++) {
                    double ang = t * 1.9 + i * (Math.PI * 2.0 / 6.0);
                    float r = 1.02f;
                    float y = h * (0.42f + 0.28f * (float) Math.sin(t * 1.8 + i * 1.15));

                    // Faint glowing violet motion orb behind each card
                    VertexConsumer orbVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_ORB));
                    for (int tr = 1; tr <= 2; tr++) {
                        double tAng = ang - tr * 0.14;
                        float tyOff = h * (0.42f + 0.28f * (float) Math.sin(t * 1.8 + i * 1.15 - tr * 0.12));
                        matrices.push();
                        matrices.translate((float) Math.cos(tAng) * r, tyOff, (float) Math.sin(tAng) * r);
                        matrices.multiply(camera.getRotation());
                        texturedVerticalQuad(orbVc, matrices.peek(), 0.10f - tr * 0.02f, 0.10f - tr * 0.02f, 196, 181, 253, clampByte((110 - tr * 34) * fade));
                        matrices.pop();
                    }

                    // Card itself: front suit PNG on +Z, ornate Tarot back PNG on -Z
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) (-ang + Math.PI * 0.5) + (float) (t * 0.9)));
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(t * 2.6 + i) * 12f));
                    MatrixStack.Entry e = matrices.peek();

                    VertexConsumer frontVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(CARD_FRONTS[i % CARD_FRONTS.length]));
                    singleSidedQuad(frontVc, e, -0.22f, -0.22f, 0.002f, 0.22f, -0.22f, 0.002f, 0.22f, 0.22f, 0.002f, -0.22f, 0.22f, 0.002f, 255, 255, 255, a255, 0f, 0f, 1f);

                    VertexConsumer backVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_CARD_TAROT));
                    singleSidedQuad(backVc, e, 0.22f, -0.22f, -0.002f, -0.22f, -0.22f, -0.002f, -0.22f, 0.22f, -0.002f, 0.22f, 0.22f, -0.002f, 255, 255, 255, a255, 0f, 0f, -1f);
                    matrices.pop();
                }
            }
            case "birds" -> {
                // Alternating white doves & obsidian-violet ravens with feathered wing textures
                VertexConsumer bodyVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(VoidCosmeticsManager.getWhiteTexture()));
                for (int i = 0; i < 4; i++) {
                    boolean isWhite = (i % 2 == 0);
                    double ang = t * 2.2 + i * (Math.PI * 0.5);
                    float r = 0.98f + (i % 2) * 0.14f;
                    float y = h * (0.58f + 0.32f * (float) Math.sin(t * 2.0 + i * 1.6));
                    float flap = (float) Math.sin(t * 13.5 + i * 1.5) * 34f;

                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -ang));

                    int br = isWhite ? 245 : 30, bg = isWhite ? 242 : 24, bb = isWhite ? 255 : 46;
                    drawSolidBox(bodyVc, matrices.peek(), -0.025f, -0.022f, -0.095f, 0.025f, 0.022f, 0.095f, br, bg, bb, a255);

                    VertexConsumer wingVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(isWhite ? TEX_WING_WHITE : TEX_WING_DARK));
                    // Right wing (u: 0=root -> 1=tip)
                    matrices.push();
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(flap));
                    wingQuad(wingVc, matrices.peek(), 0.015f, 0.34f, -0.14f, 0.16f, false, a255);
                    matrices.pop();
                    // Left wing (mirrored)
                    matrices.push();
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-flap));
                    wingQuad(wingVc, matrices.peek(), -0.015f, -0.34f, -0.14f, 0.16f, true, a255);
                    matrices.pop();

                    matrices.pop();
                }
            }
            case "butterflies" -> {
                // Sculpted translucent violet & icy-mint butterflies with flapping textured wings + spark orbs
                for (int i = 0; i < 5; i++) {
                    boolean violet = (i % 2 == 0);
                    double ang = t * 1.9 + i * (Math.PI * 2.0 / 5.0);
                    float r = 0.88f + 0.12f * (float) Math.sin(t * 2.3 + i);
                    float y = h * (0.45f + 0.36f * (float) Math.sin(t * 2.5 + i * 1.4));
                    float flap = (float) Math.sin(t * 17.5 + i * 1.3) * 44f;

                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -ang));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-14f));

                    VertexConsumer bfVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(violet ? TEX_BUTTERFLY_VIOLET : TEX_BUTTERFLY_MINT));
                    // Right wing
                    matrices.push();
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(flap));
                    wingQuad(bfVc, matrices.peek(), 0.008f, 0.24f, -0.12f, 0.12f, false, a255);
                    matrices.pop();
                    // Left wing
                    matrices.push();
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-flap));
                    wingQuad(bfVc, matrices.peek(), -0.008f, -0.24f, -0.12f, 0.12f, true, a255);
                    matrices.pop();
                    matrices.pop();
                }
            }
            case "flames" -> {
                VertexConsumer flameVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_FLAME));
                for (int i = 0; i < 6; i++) {
                    double ang = t * 2.6 + i * (Math.PI * 2.0 / 6.0);
                    float r = 0.80f;
                    float y = h * (0.24f + 0.50f * (float) (0.5 + 0.5 * Math.sin(t * 3.0 + i * 1.3)));
                    float sz = 0.22f + 0.05f * (float) Math.sin(t * 7.0 + i);
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(camera.getRotation());
                    texturedVerticalQuad(flameVc, matrices.peek(), sz, sz * 1.15f, 255, 255, 255, a255);
                    matrices.pop();
                }
            }
            case "amethyst_shards" -> {
                VertexConsumer shardVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_SHARD));
                for (int i = 0; i < 5; i++) {
                    double ang = t * 2.0 + i * (Math.PI * 2.0 / 5.0);
                    float r = 0.88f;
                    float y = h * (0.36f + 0.34f * (float) Math.sin(t * 2.1 + i * 1.5));
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(camera.getRotation());
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(t * 2.4 + i) * 26f));
                    texturedVerticalQuad(shardVc, matrices.peek(), 0.24f, 0.24f, 255, 255, 255, a255);
                    matrices.pop();
                }
            }
            case "stars" -> {
                VertexConsumer starVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_STAR));
                for (int i = 0; i < 6; i++) {
                    double ang = t * 2.4 + i * (Math.PI * 2.0 / 6.0);
                    float r = 0.90f;
                    float y = h * (0.30f + 0.46f * (float) (0.5 + 0.5 * Math.sin(t * 2.3 + i * 1.1)));
                    float sz = 0.20f + 0.06f * (float) Math.sin(t * 6.0 + i * 1.7);
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(camera.getRotation());
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) (t * 45 + i * 60)));
                    texturedVerticalQuad(starVc, matrices.peek(), sz, sz, 255, 250, 220, a255);
                    matrices.pop();
                }
            }
            case "dust" -> {
                VertexConsumer orbVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_ORB));
                for (int i = 0; i < 12; i++) {
                    double ang = t * 1.8 + i * (Math.PI * 2.0 / 12.0);
                    float r = 0.72f + (float) Math.sin(t * 2.2 + i) * 0.26f;
                    float y = h * (0.14f + (i % 6) * 0.14f) + (float) Math.sin(t * 2.9 + i) * 0.08f;
                    float sz = 0.09f + 0.04f * (float) (0.5 + 0.5 * Math.sin(t * 4.5 + i));
                    int rr = i % 2 == 0 ? 236 : 216;
                    int gg = i % 2 == 0 ? 202 : 180;
                    int bb = i % 2 == 0 ? 148 : 254;
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(camera.getRotation());
                    texturedVerticalQuad(orbVc, matrices.peek(), sz, sz, rr, gg, bb, aSoft);
                    matrices.pop();
                }
            }
            case "wind" -> {
                VertexConsumer windVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_WIND));
                for (int i = 0; i < 3; i++) {
                    matrices.push();
                    matrices.translate(0f, h * (0.28f + i * 0.26f), 0f);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * (145 + i * 35) + i * 120)));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((i - 1) * 14f));
                    drawTexturedArcRibbon(windVc, matrices.peek(), 0.88f + i * 0.12f, 0.14f, 16, 200, 238, 255, aSoft);
                    matrices.pop();
                }
            }
            case "aurora_ring" -> {
                VertexConsumer ringVc = consumers.getBuffer(RenderLayer.getEntityTranslucent(TEX_RING));
                for (int i = 0; i < 2; i++) {
                    matrices.push();
                    matrices.translate(0f, h * (0.48f + i * 0.16f), 0f);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * (i == 0 ? 85 : -65))));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(i == 0 ? 18f : -22f));
                    int[] col = i == 0 ? new int[] { 110, 231, 183 } : new int[] { 216, 180, 254 };
                    texturedFlatQuad(ringVc, matrices.peek(), 1.05f, col[0], col[1], col[2], a255);
                    matrices.pop();
                }
            }
            default -> {}
        }
        matrices.pop();
    }

    private static void drawTexturedArcRibbon(VertexConsumer vc, MatrixStack.Entry e, float r, float halfH, int segs, int cr, int cg, int cb, int a) {
        double maxAng = Math.PI * 1.25;
        for (int i = 0; i < segs; i++) {
            float u0 = i / (float) segs;
            float u1 = (i + 1) / (float) segs;
            double a0 = u0 * maxAng;
            double a1 = u1 * maxAng;
            float x0 = (float) Math.cos(a0) * r, z0 = (float) Math.sin(a0) * r;
            float x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
            vtx(vc, e, x0, -halfH, z0, u0, 1f, cr, cg, cb, a, 0f, 0f, 1f);
            vtx(vc, e, x1, -halfH, z1, u1, 1f, cr, cg, cb, a, 0f, 0f, 1f);
            vtx(vc, e, x1, halfH, z1, u1, 0f, cr, cg, cb, a, 0f, 0f, 1f);
            vtx(vc, e, x0, halfH, z0, u0, 0f, cr, cg, cb, a, 0f, 0f, 1f);

            vtx(vc, e, x0, halfH, z0, u0, 0f, cr, cg, cb, a, 0f, 0f, -1f);
            vtx(vc, e, x1, halfH, z1, u1, 0f, cr, cg, cb, a, 0f, 0f, -1f);
            vtx(vc, e, x1, -halfH, z1, u1, 1f, cr, cg, cb, a, 0f, 0f, -1f);
            vtx(vc, e, x0, -halfH, z0, u0, 1f, cr, cg, cb, a, 0f, 0f, -1f);
        }
    }

    private static void wingQuad(VertexConsumer vc, MatrixStack.Entry e, float xRoot, float xTip, float zBack, float zFront, boolean mirror, int a) {
        float uRoot = 0f, uTip = 1f;
        // Upper face (+Y)
        vtx(vc, e, xRoot, 0f, zBack, uRoot, 0f, 255, 255, 255, a, 0f, 1f, 0f);
        vtx(vc, e, xTip,  0f, zBack, uTip,  0f, 255, 255, 255, a, 0f, 1f, 0f);
        vtx(vc, e, xTip,  0f, zFront, uTip, 1f, 255, 255, 255, a, 0f, 1f, 0f);
        vtx(vc, e, xRoot, 0f, zFront, uRoot, 1f, 255, 255, 255, a, 0f, 1f, 0f);
        // Lower face (-Y)
        vtx(vc, e, xRoot, 0f, zFront, uRoot, 1f, 255, 255, 255, a, 0f, -1f, 0f);
        vtx(vc, e, xTip,  0f, zFront, uTip,  1f, 255, 255, 255, a, 0f, -1f, 0f);
        vtx(vc, e, xTip,  0f, zBack,  uTip,  0f, 255, 255, 255, a, 0f, -1f, 0f);
        vtx(vc, e, xRoot, 0f, zBack,  uRoot, 0f, 255, 255, 255, a, 0f, -1f, 0f);
    }

    private static void texturedVerticalQuad(VertexConsumer vc, MatrixStack.Entry e, float hw, float hh, int r, int g, int b, int a) {
        singleSidedQuad(vc, e, -hw, -hh, 0f, hw, -hh, 0f, hw, hh, 0f, -hw, hh, 0f, r, g, b, a, 0f, 0f, 1f);
        singleSidedQuad(vc, e, hw, -hh, 0f, -hw, -hh, 0f, -hw, hh, 0f, hw, hh, 0f, r, g, b, a, 0f, 0f, -1f);
    }

    private static void texturedFlatQuad(VertexConsumer vc, MatrixStack.Entry e, float half, int r, int g, int b, int a) {
        // Upper
        vtx(vc, e, -half, 0f, -half, 0f, 0f, r, g, b, a, 0f, 1f, 0f);
        vtx(vc, e, -half, 0f,  half, 0f, 1f, r, g, b, a, 0f, 1f, 0f);
        vtx(vc, e,  half, 0f,  half, 1f, 1f, r, g, b, a, 0f, 1f, 0f);
        vtx(vc, e,  half, 0f, -half, 1f, 0f, r, g, b, a, 0f, 1f, 0f);
        // Lower
        vtx(vc, e,  half, 0f, -half, 1f, 0f, r, g, b, a, 0f, -1f, 0f);
        vtx(vc, e,  half, 0f,  half, 1f, 1f, r, g, b, a, 0f, -1f, 0f);
        vtx(vc, e, -half, 0f,  half, 0f, 1f, r, g, b, a, 0f, -1f, 0f);
        vtx(vc, e, -half, 0f, -half, 0f, 0f, r, g, b, a, 0f, -1f, 0f);
    }

    private static void drawSolidBox(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float z0, float x1, float y1, float z1, int r, int g, int b, int a) {
        singleSidedQuad(vc, e, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0f, 0f, 1f);
        singleSidedQuad(vc, e, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0f, 0f, -1f);
        singleSidedQuad(vc, e, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1f, 0f, 0f);
        singleSidedQuad(vc, e, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1f, 0f, 0f);
        singleSidedQuad(vc, e, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a, 0f, 1f, 0f);
        singleSidedQuad(vc, e, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, 0f, -1f, 0f);
    }

    private static void singleSidedQuad(VertexConsumer vc, MatrixStack.Entry e,
        float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3,
        int r, int g, int b, int a, float nx, float ny, float nz) {
        vtx(vc, e, x0, y0, z0, 0f, 1f, r, g, b, a, nx, ny, nz);
        vtx(vc, e, x1, y1, z1, 1f, 1f, r, g, b, a, nx, ny, nz);
        vtx(vc, e, x2, y2, z2, 1f, 0f, r, g, b, a, nx, ny, nz);
        vtx(vc, e, x3, y3, z3, 0f, 0f, r, g, b, a, nx, ny, nz);
    }

    private static void vtx(VertexConsumer vc, MatrixStack.Entry entry,
        float x, float y, float z, float u, float vt,
        int r, int g, int b, int a, float nx, float ny, float nz) {
        vc.vertex(entry.getPositionMatrix(), x, y, z).color(r, g, b, a).texture(u, vt).overlay(OverlayTexture.DEFAULT_UV).light(GLOW).normal(entry.getNormalMatrix(), nx, ny, nz).next();
    }

    private static int clampByte(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }
}
