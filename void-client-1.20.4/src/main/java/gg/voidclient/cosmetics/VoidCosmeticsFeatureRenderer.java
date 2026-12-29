package gg.voidclient.cosmetics;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Renders 3D Void Client cosmetics directly on the local player model in-game:
 * - Procedural / Custom PNG waving Cape (with physics sway)
 * - Head Accessories: Glowing Halo, Golden Crown, Cyberpunk Visor
 * - Animated Wings: Void Dragon Wings & Translucent Ice Wings
 * - Rotating Auras: Ice Energy Ring & Spiraling Stardust Shards
 */
public final class VoidCosmeticsFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public VoidCosmeticsFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    @Override
    public void render(
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        AbstractClientPlayerEntity player,
        float limbAngle,
        float limbDistance,
        float tickDelta,
        float animationProgress,
        float headYaw,
        float headPitch
    ) {
        MinecraftClient mc = MinecraftClient.getInstance();
        VoidClientConfig cfg = VoidClientMod.CONFIG;
        if (!cfg.cosmeticsEnabled || mc.player == null || player.getId() != mc.player.getId()) return;
        if (player.isInvisible()) return;

        double t = (System.currentTimeMillis() % 1_000_000L) / 1000.0;
        double speed = player.getVelocity().horizontalLength();
        boolean wearingElytra = player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);

        // 1. Waving Cape (hides gracefully when wearing Elytra)
        if (!wearingElytra && cfg.capeId != null && !cfg.capeId.equals("none") && !cfg.capeId.equals("official")) {
            Identifier capeTex = VoidCosmeticsManager.getCapeTexture(cfg.capeId);
            if (capeTex != null) {
                renderCape(matrices, vertexConsumers, light, capeTex, t, speed, player.isInSneakingPose());
            }
        }

        // 2. Wings (Void / Ice)
        if (!wearingElytra && cfg.wings != null && !cfg.wings.equals("none")) {
            renderWings(matrices, vertexConsumers, light, cfg.wings, t, speed);
        }

        // 3. Head Accessory (Halo / Crown / Visor)
        if (cfg.headAccessory != null && !cfg.headAccessory.equals("none")) {
            renderHeadAccessory(matrices, vertexConsumers, cfg.headAccessory, t);
        }

        // 4. Aura (Ice Ring / Stardust)
        if (cfg.aura != null && !cfg.aura.equals("none")) {
            renderAura(matrices, vertexConsumers, cfg.aura, t);
        }
    }

    private void renderCape(
        MatrixStack matrices,
        VertexConsumerProvider consumers,
        int light,
        Identifier tex,
        double t,
        double speed,
        boolean sneaking
    ) {
        matrices.push();
        this.getContextModel().body.rotate(matrices);
        // Attach at upper back shoulders
        matrices.translate(0.0f, sneaking ? 0.08f : 0.0f, 0.135f);
        float baseTilt = sneaking ? 24f : 8f;
        float speedLift = (float) Math.min(58.0, speed * 210.0);
        float sway = (float) Math.sin(t * (2.6 + speed * 8.0)) * (3.2f + (float) Math.min(8.0, speed * 26.0));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(baseTilt + speedLift + sway));

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex));
        MatrixStack.Entry entry = matrices.peek();

        float w = 0.3125f; // half-width (10px)
        float h = 0.96f;   // cape length (~15.5px)
        float d = 0.045f;  // subtle cloth thickness

        // Back outer face (facing away from player -> UV 1..11, 1..17)
        float u0 = 1f / 64f, u1 = 11f / 64f, v0 = 1f / 32f, v1 = 17f / 32f;
        quad(vc, entry, -w, 0f, d, w, 0f, d, w, h, d, -w, h, d, u0, v0, u1, v1, 255, 255, 255, 255, light, 0f, 0f, 1f);
        // Inner face (UV 12..22, 1..17)
        float iu0 = 12f / 64f, iu1 = 22f / 64f;
        quad(vc, entry, w, 0f, 0f, -w, 0f, 0f, -w, h, 0f, w, h, 0f, iu0, v0, iu1, v1, 225, 235, 245, 255, light, 0f, 0f, -1f);
        // Sides
        quad(vc, entry, -w, 0f, 0f, -w, 0f, d, -w, h, d, -w, h, 0f, 0f, v0, 1f / 64f, v1, 210, 225, 240, 255, light, -1f, 0f, 0f);
        quad(vc, entry, w, 0f, d, w, 0f, 0f, w, h, 0f, w, h, d, 11f / 64f, v0, 12f / 64f, v1, 210, 225, 240, 255, light, 1f, 0f, 0f);
        quad(vc, entry, -w, 0f, 0f, w, 0f, 0f, w, 0f, d, -w, 0f, d, u0, 0f, u1, v0, 255, 255, 255, 255, light, 0f, -1f, 0f);
        quad(vc, entry, -w, h, d, w, h, d, w, h, 0f, -w, h, 0f, iu0, 0f, iu1, v0, 235, 240, 250, 255, light, 0f, 1f, 0f);

        matrices.pop();
    }

    private void renderHeadAccessory(MatrixStack matrices, VertexConsumerProvider consumers, String id, double t) {
        matrices.push();
        this.getContextModel().head.rotate(matrices);
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityTranslucent(VoidCosmeticsManager.getWhiteTexture()));
        int glow = 0x00F000F0;

        if (id.equals("halo")) {
            float bob = (float) Math.sin(t * 2.8) * 0.03f;
            matrices.translate(0.0f, -0.68f + bob, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) ((t * 45.0) % 360.0)));
            int segs = 12;
            float rad = 0.30f;
            for (int i = 0; i < segs; i++) {
                float a = (float) (i * (Math.PI * 2.0 / segs));
                matrices.push();
                matrices.translate((float) Math.cos(a) * rad, 0f, (float) Math.sin(a) * rad);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -a));
                // Glowing icy-cyan outer halo segment
                drawBox(vc, matrices.peek(), -0.025f, -0.022f, -0.088f, 0.025f, 0.022f, 0.088f, 125, 211, 252, 235, glow);
                // Bright inner white core
                drawBox(vc, matrices.peek(), -0.015f, -0.012f, -0.075f, 0.015f, 0.012f, 0.075f, 240, 249, 255, 255, glow);
                matrices.pop();
            }
        } else if (id.equals("crown")) {
            matrices.translate(0.0f, -0.52f, 0.0f);
            MatrixStack.Entry entry = matrices.peek();
            // Golden band around head top
            drawBox(vc, entry, -0.27f, -0.04f, -0.27f, 0.27f, 0.05f, -0.23f, 245, 185, 36, 255, glow);
            drawBox(vc, entry, -0.27f, -0.04f, 0.23f, 0.27f, 0.05f, 0.27f, 230, 165, 25, 255, glow);
            drawBox(vc, entry, -0.27f, -0.04f, -0.23f, -0.23f, 0.05f, 0.23f, 235, 175, 30, 255, glow);
            drawBox(vc, entry, 0.23f, -0.04f, -0.23f, 0.27f, 0.05f, 0.23f, 235, 175, 30, 255, glow);
            // Crown peaks
            float[] px = { -0.24f, 0.0f, 0.24f };
            for (float x : px) {
                drawBox(vc, entry, x - 0.045f, -0.14f, -0.27f, x + 0.045f, -0.04f, -0.23f, 254, 226, 100, 255, glow);
                drawBox(vc, entry, x - 0.045f, -0.12f, 0.23f, x + 0.045f, -0.04f, 0.27f, 250, 204, 70, 255, glow);
            }
            drawBox(vc, entry, -0.27f, -0.12f, -0.04f, -0.23f, -0.04f, 0.04f, 250, 204, 70, 255, glow);
            drawBox(vc, entry, 0.23f, -0.12f, -0.04f, 0.27f, -0.04f, 0.04f, 250, 204, 70, 255, glow);
            // Glowing cyan center jewel on front
            drawBox(vc, entry, -0.04f, -0.03f, -0.288f, 0.04f, 0.03f, -0.268f, 125, 211, 252, 255, glow);
        } else if (id.equals("visor")) {
            matrices.translate(0.0f, -0.24f, 0.0f);
            MatrixStack.Entry entry = matrices.peek();
            // Sleek obsidian outer frame
            drawBox(vc, entry, -0.27f, -0.065f, -0.285f, 0.27f, 0.065f, -0.25f, 10, 18, 34, 250, glow);
            // Glowing cyan eye lens strip
            drawBox(vc, entry, -0.23f, -0.036f, -0.292f, 0.23f, 0.036f, -0.272f, 56, 189, 248, 225, glow);
            // Specular white highlight band
            drawBox(vc, entry, -0.20f, -0.024f, -0.295f, -0.04f, -0.008f, -0.288f, 224, 242, 254, 240, glow);
            // Side strap arms
            drawBox(vc, entry, -0.272f, -0.03f, -0.25f, -0.248f, 0.03f, 0.06f, 15, 23, 42, 240, glow);
            drawBox(vc, entry, 0.248f, -0.03f, -0.25f, 0.272f, 0.03f, 0.06f, 15, 23, 42, 240, glow);
        }

        matrices.pop();
    }

    private void renderWings(MatrixStack matrices, VertexConsumerProvider consumers, int light, String id, double t, double speed) {
        if (VoidCosmeticsManager.isBlazingWing(id)) {
            renderBlazingWings(matrices, consumers, id, t, speed);
            return;
        }
        boolean ice = id.equals("ice_wings");
        int glow = ice ? 0x00F000F0 : light;
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityTranslucent(VoidCosmeticsManager.getWhiteTexture()));

        float flap = (float) Math.sin(t * (2.4 + speed * 9.0)) * (11f + (float) Math.min(18.0, speed * 42.0));

        matrices.push();
        this.getContextModel().body.rotate(matrices);
        matrices.translate(0.0f, 0.14f, 0.145f);

        for (int side = -1; side <= 1; side += 2) {
            matrices.push();
            matrices.translate(side * 0.08f, 0.0f, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (24f + flap)));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -14f));
            MatrixStack.Entry entry = matrices.peek();

            // Main sculpted feather blades (5 layered blades per wing)
            float[] lengths = { 0.88f, 0.78f, 0.64f, 0.48f, 0.34f };
            float[] heights = { 0.14f, 0.12f, 0.11f, 0.10f, 0.08f };
            float[] ys = { -0.10f, 0.03f, 0.16f, 0.28f, 0.39f };
            for (int i = 0; i < lengths.length; i++) {
                float x0 = side < 0 ? -lengths[i] : 0.0f;
                float x1 = side < 0 ? 0.0f : lengths[i];
                if (ice) {
                    int a = 195 - i * 16;
                    drawBox(vc, entry, x0, ys[i], -0.018f, x1, ys[i] + heights[i], 0.018f, 125, 211, 252, a, 0x00F000F0);
                    float tx0 = side < 0 ? x0 : x1 - 0.16f;
                    float tx1 = side < 0 ? x0 + 0.16f : x1;
                    drawBox(vc, entry, tx0, ys[i] + 0.01f, -0.021f, tx1, ys[i] + heights[i] - 0.01f, 0.021f, 240, 249, 255, 235, 0x00F000F0);
                } else {
                    drawBox(vc, entry, x0, ys[i], -0.02f, x1, ys[i] + heights[i], 0.02f, 14, 18, 38, 245, glow);
                    float tx0 = side < 0 ? x0 : x1 - 0.14f;
                    float tx1 = side < 0 ? x0 + 0.14f : x1;
                    drawBox(vc, entry, tx0, ys[i] + 0.015f, -0.023f, tx1, ys[i] + heights[i] - 0.015f, 0.023f, 56, 189, 248, 230, 0x00F000F0);
                }
            }
            matrices.pop();
        }

        matrices.pop();
    }


    private void renderBlazingWings(MatrixStack matrices, VertexConsumerProvider consumers, String id, double t, double speed) {
        boolean isEnergy = VoidCosmeticsManager.isEnergyWing(id);
        boolean isArch = VoidCosmeticsManager.isArchWing(id);
        boolean isRedBull = id.equals("bp_energy");

        Identifier texRight = VoidCosmeticsManager.getWingTexture(id, false);
        if (texRight == null) return;
        Identifier texLeft = isRedBull ? VoidCosmeticsManager.getWingTexture(id, true) : texRight;
        int glow = 0x00F000F0;

        // Classic 2-segment articulated BlazingPack flapping (shoulder + delayed elbow flex!)
        double wingRate = 2.4 + speed * 9.0;
        float flap = (float) Math.sin(t * wingRate) * (14f + (float) Math.min(18.0, speed * 38.0));
        float elbowFlex = (float) Math.sin(t * wingRate - 0.65) * (16f + (float) Math.min(16.0, speed * 32.0));

        float elbowU = isArch ? 0.375f : 0.4375f;
        float totalW = isArch ? 1.88f : (isEnergy ? 1.68f : 1.62f);
        float totalH = totalW;
        float innerW = totalW * elbowU;
        float outerW = totalW * (1f - elbowU);
        float yTop = isArch ? -1.16f : -0.78f;
        float yBot = yTop + totalH;
        float d = 0.011f;
        float baseSweep = isArch ? 18f : 26f;

        matrices.push();
        this.getContextModel().body.rotate(matrices);
        matrices.translate(0.0f, isArch ? 0.14f : 0.22f, 0.145f);
        for (int side = -1; side <= 1; side += 2) {
            Identifier sideTex = (side > 0) ? texLeft : texRight;
            VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityTranslucent(sideTex));
            matrices.push();
            matrices.translate(side * (isArch ? 0.06f : 0.075f), 0.0f, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * (baseSweep + flap)));
            drawDoubleTexturedPlane(vc, matrices.peek(), side, 0.0f, innerW, yTop, yBot, d, 0.0f, elbowU, glow);
            matrices.translate(side * innerW, 0.0f, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * (10f + elbowFlex)));
            drawDoubleTexturedPlane(vc, matrices.peek(), side, 0.0f, outerW, yTop, yBot, d, elbowU, 1.0f, glow);
            matrices.pop();
        }
        // Spanning twin-bull + golden-sun Red Bull back emblem bridging both wing shoulders!
        if (isRedBull) {
            Identifier embTex = VoidCosmeticsManager.getRedBullEmblemTexture();
            VertexConsumer evc = consumers.getBuffer(RenderLayer.getEntityTranslucent(embTex));
            float ew = 0.56f;
            float ey0 = 0.04f;
            float ey1 = 0.51f;
            float ez = 0.032f;
            quad(evc, matrices.peek(), -ew, ey0, ez, ew, ey0, ez, ew, ey1, ez, -ew, ey1, ez,
                1f, 0f, 0f, 1f, 255, 255, 255, 255, glow, 0f, 0f, 1f);
            quad(evc, matrices.peek(), ew, ey0, ez - 0.015f, -ew, ey0, ez - 0.015f, -ew, ey1, ez - 0.015f, ew, ey1, ez - 0.015f,
                0f, 0f, 1f, 1f, 240, 240, 240, 255, glow, 0f, 0f, -1f);
        }
        matrices.pop();
    }

    private static void drawDoubleTexturedPlane(
        VertexConsumer vc,
        MatrixStack.Entry entry,
        int side,
        float xStart,
        float segW,
        float yTop,
        float yBot,
        float halfThick,
        float uInner,
        float uOuter,
        int light
    ) {
        float x0 = side > 0 ? xStart : -segW;
        float x1 = side > 0 ? xStart + segW : xStart;
        float u0 = side > 0 ? uInner : uOuter;
        float u1 = side > 0 ? uOuter : uInner;
        // Back face (+Z, faces camera in F5 back view)
        quad(vc, entry, x0, yTop, halfThick, x1, yTop, halfThick, x1, yBot, halfThick, x0, yBot, halfThick,
            u0, 0f, u1, 1f, 255, 255, 255, 255, light, 0f, 0f, 1f);
        // Front face (-Z, faces camera in F5 front view)
        quad(vc, entry, x1, yTop, -halfThick, x0, yTop, -halfThick, x0, yBot, -halfThick, x1, yBot, -halfThick,
            u1, 0f, u0, 1f, 240, 244, 250, 255, light, 0f, 0f, -1f);
    }

    private void renderAura(MatrixStack matrices, VertexConsumerProvider consumers, String id, double t) {
        matrices.push();
        this.getContextModel().body.rotate(matrices);
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityTranslucent(VoidCosmeticsManager.getWhiteTexture()));
        int glow = 0x00F000F0;

        if (id.equals("ice_ring")) {
            matrices.translate(0.0f, 0.44f + (float) Math.sin(t * 2.1) * 0.06f, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) ((t * 68.0) % 360.0)));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float) Math.sin(t * 1.4) * 10f));
            int segs = 16;
            float r = 0.68f;
            for (int i = 0; i < segs; i++) {
                float a = (float) (i * (Math.PI * 2.0 / segs));
                matrices.push();
                matrices.translate((float) Math.cos(a) * r, 0f, (float) Math.sin(a) * r);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-a));
                boolean shard = (i % 4 == 0);
                if (shard) {
                    drawBox(vc, matrices.peek(), -0.045f, -0.065f, -0.045f, 0.045f, 0.065f, 0.045f, 224, 242, 254, 245, glow);
                } else {
                    drawBox(vc, matrices.peek(), -0.018f, -0.018f, -0.105f, 0.018f, 0.018f, 0.105f, 56, 189, 248, 175, glow);
                }
                matrices.pop();
            }
        } else if (id.equals("stardust")) {
            int stars = 8;
            for (int i = 0; i < stars; i++) {
                double a = t * 1.9 + i * (Math.PI * 2.0 / stars);
                float r = 0.62f + (float) Math.sin(t * 2.5 + i) * 0.10f;
                float y = 0.10f + (float) ((Math.sin(t * 1.6 + i * 1.3) * 0.5 + 0.5) * 0.92);
                matrices.push();
                matrices.translate((float) Math.cos(a) * r, y, (float) Math.sin(a) * r);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (t * 120.0 + i * 45.0)));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(45f));
                int cr = i % 3 == 0 ? 196 : (i % 3 == 1 ? 125 : 240);
                int cg = i % 3 == 0 ? 181 : (i % 3 == 1 ? 211 : 249);
                int cb = i % 3 == 0 ? 253 : (i % 3 == 1 ? 252 : 255);
                drawBox(vc, matrices.peek(), -0.042f, -0.042f, -0.042f, 0.042f, 0.042f, 0.042f, cr, cg, cb, 235, glow);
                matrices.pop();
            }
        }

        matrices.pop();
    }

    private static void drawBox(
        VertexConsumer vc,
        MatrixStack.Entry entry,
        float x0, float y0, float z0,
        float x1, float y1, float z1,
        int r, int g, int b, int a,
        int light
    ) {
        // Front (+Z)
        quad(vc, entry, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, 1f, r, g, b, a, light, 0f, 0f, 1f);
        // Back (-Z)
        quad(vc, entry, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, 1f, 1f, r, g, b, a, light, 0f, 0f, -1f);
        // Left (-X)
        quad(vc, entry, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, 0f, 0f, 1f, 1f, r, g, b, a, light, -1f, 0f, 0f);
        // Right (+X)
        quad(vc, entry, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 0f, 0f, 1f, 1f, r, g, b, a, light, 1f, 0f, 0f);
        // Top (-Y in model space)
        quad(vc, entry, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, 0f, 1f, 1f, r, g, b, a, light, 0f, -1f, 0f);
        // Bottom (+Y in model space)
        quad(vc, entry, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 0f, 1f, 1f, r, g, b, a, light, 0f, 1f, 0f);
    }

    private static void quad(
        VertexConsumer vc,
        MatrixStack.Entry entry,
        float x0, float y0, float z0,
        float x1, float y1, float z1,
        float x2, float y2, float z2,
        float x3, float y3, float z3,
        float u0, float v0, float u1, float v1,
        int r, int g, int b, int a,
        int light,
        float nx, float ny, float nz
    ) {
        vc.vertex(entry.getPositionMatrix(), x0, y0, z0).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry.getNormalMatrix(), nx, ny, nz).next();
        vc.vertex(entry.getPositionMatrix(), x1, y1, z1).color(r, g, b, a).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry.getNormalMatrix(), nx, ny, nz).next();
        vc.vertex(entry.getPositionMatrix(), x2, y2, z2).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry.getNormalMatrix(), nx, ny, nz).next();
        vc.vertex(entry.getPositionMatrix(), x3, y3, z3).color(r, g, b, a).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry.getNormalMatrix(), nx, ny, nz).next();
    }
}
