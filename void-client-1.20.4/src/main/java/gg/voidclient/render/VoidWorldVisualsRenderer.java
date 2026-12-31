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
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Pure 3D world-space visual effects (safe on Fabric 1.20.1 - 1.21.8 & Sodium):
 * - Sweeping Aurora Borealis sky curtains overhead (editable style/height/intensity/speed)
 * - Smooth glowing double-ring Jump Circles on the ground
 * - Articulated 3D orbiting Target Glow effects around recently hit players/mobs
 */
public final class VoidWorldVisualsRenderer {
    private static final int GLOW = 0x00F000F0;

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

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityTranslucent(VoidCosmeticsManager.getWhiteTexture()));

        if (cfg.auroraSky) {
            renderAuroraSky(matrices, vc, cfg, t);
        }

        if (cfg.jumpCirclesEnabled) {
            List<double[]> circles = VoidClientMod.getActiveJumpCircles();
            if (!circles.isEmpty()) {
                renderJumpCircles(matrices, vc, cfg, camPos, circles);
            }
        }

        LivingEntity target = VoidClientMod.lastAttackedEntity;
        if (target != null && target.isAlive() && cfg.targetGlowEffect != null && !cfg.targetGlowEffect.equals("none")) {
            long elapsed = System.currentTimeMillis() - VoidClientMod.lastAttackedEntityAt;
            if (elapsed >= 0L && elapsed < 6000L) {
                float fade = elapsed > 5200L ? Math.max(0.0f, (6000L - elapsed) / 800.0f) : 1.0f;
                renderTargetGlow(matrices, vc, cfg.targetGlowEffect, camPos, target, t, fade);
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
            default -> new int[][] { { 110, 231, 183 }, { 167, 139, 250 }, { 216, 180, 254 } }; // violet_mint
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
        int segs = 28;
        float span = 220f;
        float ribbonHeight = 36f;

        for (int b = 0; b < bands; b++) {
            float zBase = -110f + b * 68f;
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
                float shimmer0 = (float) (0.72 + 0.28 * Math.sin(u0 * 18.0 - animT * 2.2 + phase));
                float shimmer1 = (float) (0.72 + 0.28 * Math.sin(u1 * 18.0 - animT * 2.2 + phase));

                int aBot0 = clampByte(edgeFade0 * shimmer0 * 155f * intensity);
                int aBot1 = clampByte(edgeFade1 * shimmer1 * 155f * intensity);
                int aMid0 = clampByte(edgeFade0 * shimmer0 * 88f * intensity);
                int aMid1 = clampByte(edgeFade1 * shimmer1 * 88f * intensity);

                float yb0 = yOffset + lift0;
                float yb1 = yOffset + lift1;
                float ym0 = yb0 + ribbonHeight * 0.42f;
                float ym1 = yb1 + ribbonHeight * 0.42f;
                float yt0 = yb0 + ribbonHeight;
                float yt1 = yb1 + ribbonHeight;

                // Lower luminous curtain band (double-sided)
                doubleSidedGradientQuad(vc, entry,
                    x0, yb0, z0, x1, yb1, z1, x1, ym1, z1, x0, ym0, z0,
                    cBot[0], cBot[1], cBot[2], aBot0,
                    cBot[0], cBot[1], cBot[2], aBot1,
                    cTop[0], cTop[1], cTop[2], aMid1,
                    cTop[0], cTop[1], cTop[2], aMid0);

                // Upper soft fade-out curtain band (double-sided)
                doubleSidedGradientQuad(vc, entry,
                    x0, ym0, z0, x1, ym1, z1, x1, yt1, z1, x0, yt0, z0,
                    cTop[0], cTop[1], cTop[2], aMid0,
                    cTop[0], cTop[1], cTop[2], aMid1,
                    cTop[0], cTop[1], cTop[2], 0,
                    cTop[0], cTop[1], cTop[2], 0);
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
            default -> inner ? new int[] { 233, 213, 255 } : new int[] { 168, 85, 247 }; // amethyst_ring
        };
    }

    private static void renderJumpCircles(MatrixStack matrices, VertexConsumer vc, VoidClientConfig cfg, Vec3d camPos, List<double[]> circles) {
        long now = System.currentTimeMillis();
        long lifeMs = Math.max(500L, Math.round(cfg.jumpCircleDuration * 1000.0));
        float sizeScale = Math.max(0.5f, Math.min(2.0f, cfg.jumpCircleSize));
        int[] cInner = jumpCircleColor(cfg.jumpCircleStyle, true);
        int[] cOuter = jumpCircleColor(cfg.jumpCircleStyle, false);

        int segs = 36;
        for (double[] c : circles) {
            if (c == null || c.length < 4) continue;
            double p = (now - c[3]) / (double) lifeMs;
            if (p < 0.0 || p >= 1.0) continue;
            double ease = 1.0 - Math.pow(1.0 - p, 2.4);
            float radius = (float) ((0.22 + ease * 1.65) * sizeScale);
            float alphaFactor = (float) Math.pow(1.0 - p, 1.35);

            float dx = (float) (c[0] - camPos.x);
            float dy = (float) (c[1] - camPos.y + 0.03);
            float dz = (float) (c[2] - camPos.z);

            matrices.push();
            matrices.translate(dx, dy, dz);
            MatrixStack.Entry entry = matrices.peek();

            // Outer soft glow ribbon
            drawFlatRing(vc, entry, Math.max(0.05f, radius - 0.14f), radius + 0.14f, segs,
                cOuter[0], cOuter[1], cOuter[2], clampByte(115f * alphaFactor));
            // Crisp bright inner ring
            drawFlatRing(vc, entry, Math.max(0.04f, radius - 0.035f), radius + 0.035f, segs,
                cInner[0], cInner[1], cInner[2], clampByte(240f * alphaFactor));
            // Secondary trailing inner echo ring
            float echoR = radius * 0.68f;
            if (echoR > 0.12f) {
                drawFlatRing(vc, entry, echoR - 0.025f, echoR + 0.025f, segs,
                    cOuter[0], cOuter[1], cOuter[2], clampByte(160f * alphaFactor));
            }
            matrices.pop();
        }
    }

    private static void renderTargetGlow(MatrixStack matrices, VertexConsumer vc, String eff, Vec3d camPos, LivingEntity target, double t, float fade) {
        float tx = (float) (target.getX() - camPos.x);
        float ty = (float) (target.getY() - camPos.y);
        float tz = (float) (target.getZ() - camPos.z);
        float h = Math.max(1.2f, target.getHeight());
        int a255 = clampByte(240f * fade);
        int aSoft = clampByte(165f * fade);

        matrices.push();
        matrices.translate(tx, ty, tz);

        switch (eff) {
            case "birds" -> {
                for (int i = 0; i < 3; i++) {
                    double ang = t * 2.4 + i * (Math.PI * 2.0 / 3.0);
                    float r = 0.88f;
                    float y = h * (0.45f + 0.34f * (float) Math.sin(t * 2.1 + i * 2.0));
                    float flap = (float) Math.sin(t * 14.0 + i * 1.4) * 32f;
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -ang));
                    // Body
                    drawSolidBox(vc, matrices.peek(), -0.025f, -0.02f, -0.08f, 0.025f, 0.02f, 0.08f, 248, 250, 252, a255);
                    // Flapping white wings
                    for (int side = -1; side <= 1; side += 2) {
                        matrices.push();
                        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * flap));
                        float wx0 = side < 0 ? -0.22f : 0.02f;
                        float wx1 = side < 0 ? -0.02f : 0.22f;
                        doubleSidedQuad(vc, matrices.peek(), wx0, 0f, -0.07f, wx1, 0f, -0.04f, wx1, 0f, 0.06f, wx0, 0f, 0.02f, 248, 250, 252, a255);
                        matrices.pop();
                    }
                    matrices.pop();
                }
            }
            case "cards" -> {
                for (int i = 0; i < 4; i++) {
                    double ang = t * 2.1 + i * (Math.PI * 0.5);
                    float r = 0.92f;
                    float y = h * (0.38f + 0.28f * (float) Math.sin(t * 1.9 + i * 1.6));
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * 160.0 + i * 90.0)));
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(t * 3.0 + i) * 14f));
                    MatrixStack.Entry e = matrices.peek();
                    doubleSidedQuad(vc, e, -0.10f, -0.14f, 0f, 0.10f, -0.14f, 0f, 0.10f, 0.14f, 0f, -0.10f, 0.14f, 0f, 250, 248, 255, a255);
                    boolean red = (i == 1 || i == 2);
                    int er = red ? 225 : 109, eg = red ? 29 : 40, eb = red ? 72 : 217;
                    doubleSidedQuad(vc, e, -0.04f, -0.05f, 0.008f, 0.04f, -0.05f, 0.008f, 0.04f, 0.05f, 0.008f, -0.04f, 0.05f, 0.008f, er, eg, eb, a255);
                    matrices.pop();
                }
            }
            case "wind" -> {
                for (int i = 0; i < 3; i++) {
                    matrices.push();
                    matrices.translate(0f, h * (0.28f + i * 0.26f), 0f);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * (140 + i * 35) + i * 120)));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((i - 1) * 14f));
                    float r = 0.85f + i * 0.14f;
                    drawArcRibbon(vc, matrices.peek(), r, 0.07f, 12, 186, 230, 253, aSoft);
                    matrices.pop();
                }
            }
            case "dust" -> {
                for (int i = 0; i < 10; i++) {
                    double ang = t * 1.9 + i * (Math.PI * 2.0 / 10.0);
                    float r = 0.72f + (float) Math.sin(t * 2.4 + i) * 0.26f;
                    float y = h * (0.12f + (i % 5) * 0.18f) + (float) Math.sin(t * 3.0 + i) * 0.08f;
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * 90 + i * 36)));
                    drawSolidBox(vc, matrices.peek(), -0.055f, -0.055f, -0.055f, 0.055f, 0.055f, 0.055f, 214, 180, 140, aSoft);
                    matrices.pop();
                }
            }
            case "flames" -> {
                for (int i = 0; i < 4; i++) {
                    double ang = t * 2.8 + i * (Math.PI * 0.5);
                    float r = 0.78f;
                    float y = h * (0.24f + 0.48f * (float) (0.5 + 0.5 * Math.sin(t * 3.1 + i * 1.5)));
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * 210 + i * 90)));
                    drawSolidBox(vc, matrices.peek(), -0.06f, -0.09f, -0.06f, 0.06f, 0.09f, 0.06f, 251, 146, 60, a255);
                    drawSolidBox(vc, matrices.peek(), -0.03f, -0.02f, -0.03f, 0.03f, 0.13f, 0.03f, 254, 240, 138, a255);
                    matrices.pop();
                }
            }
            case "amethyst_shards" -> {
                for (int i = 0; i < 4; i++) {
                    double ang = t * 2.2 + i * (Math.PI * 0.5);
                    float r = 0.84f;
                    float y = h * (0.35f + 0.32f * (float) Math.sin(t * 2.0 + i * 1.7));
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * 140 + i * 90)));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25f));
                    drawSolidBox(vc, matrices.peek(), -0.05f, -0.14f, -0.05f, 0.05f, 0.14f, 0.05f, 179, 142, 243, a255);
                    drawSolidBox(vc, matrices.peek(), -0.03f, -0.09f, -0.03f, 0.03f, 0.09f, 0.03f, 254, 203, 230, a255);
                    matrices.pop();
                }
            }
            case "aurora_ring" -> {
                for (int i = 0; i < 2; i++) {
                    matrices.push();
                    matrices.translate(0f, h * (0.48f + i * 0.14f), 0f);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * (95 - i * 40))));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(i == 0 ? 18f : -22f));
                    int[] col = i == 0 ? new int[] { 110, 231, 183 } : new int[] { 196, 181, 253 };
                    drawFlatRing(vc, matrices.peek(), 0.78f, 0.96f, 28, col[0], col[1], col[2], aSoft);
                    matrices.pop();
                }
            }
            case "stars" -> {
                for (int i = 0; i < 5; i++) {
                    double ang = t * 2.5 + i * (Math.PI * 2.0 / 5.0);
                    float r = 0.85f;
                    float y = h * (0.30f + 0.45f * (float) (0.5 + 0.5 * Math.sin(t * 2.4 + i * 1.2)));
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * 180 + i * 72)));
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45f));
                    drawSolidBox(vc, matrices.peek(), -0.06f, -0.06f, -0.06f, 0.06f, 0.06f, 0.06f, 253, 224, 71, a255);
                    matrices.pop();
                }
            }
            case "butterflies" -> {
                for (int i = 0; i < 3; i++) {
                    double ang = t * 2.0 + i * (Math.PI * 2.0 / 3.0);
                    float r = 0.86f;
                    float y = h * (0.48f + 0.34f * (float) Math.sin(t * 2.6 + i * 2.2));
                    float flap = (float) Math.sin(t * 18.0 + i * 1.5) * 42f;
                    matrices.push();
                    matrices.translate((float) Math.cos(ang) * r, y, (float) Math.sin(ang) * r);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -ang));
                    for (int side = -1; side <= 1; side += 2) {
                        matrices.push();
                        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * flap));
                        float wx0 = side < 0 ? -0.16f : 0.01f;
                        float wx1 = side < 0 ? -0.01f : 0.16f;
                        int[] col = i % 2 == 0 ? new int[] { 216, 180, 254 } : new int[] { 110, 231, 183 };
                        doubleSidedQuad(vc, matrices.peek(), wx0, 0f, -0.09f, wx1, 0f, -0.05f, wx1, 0f, 0.09f, wx0, 0f, 0.06f, col[0], col[1], col[2], a255);
                        matrices.pop();
                    }
                    matrices.pop();
                }
            }
            default -> {}
        }

        matrices.pop();
    }

    private static void drawArcRibbon(VertexConsumer vc, MatrixStack.Entry e, float r, float halfH, int segs, int cr, int cg, int cb, int a) {
        double maxAng = Math.PI * 1.15;
        for (int i = 0; i < segs; i++) {
            double a0 = (i / (double) segs) * maxAng;
            double a1 = ((i + 1) / (double) segs) * maxAng;
            float x0 = (float) Math.cos(a0) * r;
            float z0 = (float) Math.sin(a0) * r;
            float x1 = (float) Math.cos(a1) * r;
            float z1 = (float) Math.sin(a1) * r;
            int sa0 = clampByte(a * (float) Math.sin((i / (double) segs) * Math.PI));
            int sa1 = clampByte(a * (float) Math.sin(((i + 1) / (double) segs) * Math.PI));
            doubleSidedGradientQuad(vc, e,
                x0, -halfH, z0, x1, -halfH, z1, x1, halfH, z1, x0, halfH, z0,
                cr, cg, cb, sa0, cr, cg, cb, sa1, cr, cg, cb, sa1, cr, cg, cb, sa0);
        }
    }

    private static void drawFlatRing(VertexConsumer vc, MatrixStack.Entry e, float rIn, float rOut, int segs, int r, int g, int b, int a) {
        for (int i = 0; i < segs; i++) {
            double a0 = (i / (double) segs) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) segs) * Math.PI * 2.0;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            doubleSidedQuad(vc, e,
                c0 * rIn, 0f, s0 * rIn,
                c0 * rOut, 0f, s0 * rOut,
                c1 * rOut, 0f, s1 * rOut,
                c1 * rIn, 0f, s1 * rIn,
                r, g, b, a);
        }
    }

    private static void drawSolidBox(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float z0, float x1, float y1, float z1, int r, int g, int b, int a) {
        quad(vc, e, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0f, 0f, 1f);
        quad(vc, e, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0f, 0f, -1f);
        quad(vc, e, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1f, 0f, 0f);
        quad(vc, e, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1f, 0f, 0f);
        quad(vc, e, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a, 0f, 1f, 0f);
        quad(vc, e, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, 0f, -1f, 0f);
    }

    private static void doubleSidedQuad(VertexConsumer vc, MatrixStack.Entry e,
        float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3,
        int r, int g, int b, int a) {
        quad(vc, e, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b, a, 0f, 1f, 0f);
        quad(vc, e, x3, y3, z3, x2, y2, z2, x1, y1, z1, x0, y0, z0, r, g, b, a, 0f, -1f, 0f);
    }

    private static void doubleSidedGradientQuad(VertexConsumer vc, MatrixStack.Entry e,
        float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3,
        int r0, int g0, int b0, int a0,
        int r1, int g1, int b1, int a1,
        int r2, int g2, int b2, int a2,
        int r3, int g3, int b3, int a3) {
        vtx(vc, e, x0, y0, z0, 0f, 0f, r0, g0, b0, a0, 0f, 0f, 1f);
        vtx(vc, e, x1, y1, z1, 1f, 0f, r1, g1, b1, a1, 0f, 0f, 1f);
        vtx(vc, e, x2, y2, z2, 1f, 1f, r2, g2, b2, a2, 0f, 0f, 1f);
        vtx(vc, e, x3, y3, z3, 0f, 1f, r3, g3, b3, a3, 0f, 0f, 1f);

        vtx(vc, e, x3, y3, z3, 0f, 1f, r3, g3, b3, a3, 0f, 0f, -1f);
        vtx(vc, e, x2, y2, z2, 1f, 1f, r2, g2, b2, a2, 0f, 0f, -1f);
        vtx(vc, e, x1, y1, z1, 1f, 0f, r1, g1, b1, a1, 0f, 0f, -1f);
        vtx(vc, e, x0, y0, z0, 0f, 0f, r0, g0, b0, a0, 0f, 0f, -1f);
    }

    private static void quad(VertexConsumer vc, MatrixStack.Entry e,
        float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3,
        int r, int g, int b, int a, float nx, float ny, float nz) {
        vtx(vc, e, x0, y0, z0, 0f, 0f, r, g, b, a, nx, ny, nz);
        vtx(vc, e, x1, y1, z1, 1f, 0f, r, g, b, a, nx, ny, nz);
        vtx(vc, e, x2, y2, z2, 1f, 1f, r, g, b, a, nx, ny, nz);
        vtx(vc, e, x3, y3, z3, 0f, 1f, r, g, b, a, nx, ny, nz);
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
