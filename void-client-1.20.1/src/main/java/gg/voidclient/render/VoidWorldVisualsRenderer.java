package gg.voidclient.render;

import gg.voidclient.VoidClientMod;
import gg.voidclient.config.VoidClientConfig;
import gg.voidclient.cosmetics.VoidCosmeticsManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import com.mojang.blaze3d.systems.RenderSystem;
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
    private static final Identifier TEX_SKY_STARS = new Identifier("void_client", "textures/sky/sky_stars.png");
    private static final Identifier TEX_SKY_AURORA = new Identifier("void_client", "textures/sky/aurora_blue_green.png");
    private static final Identifier TEX_BLACK_HOLE = new Identifier("void_client", "textures/sky/black_hole.png");
    private static final Identifier TEX_SKY_MILKY = new Identifier("void_client", "textures/sky/sky_milky_way.png");
    private static final Identifier TEX_SKY_NEBULA = new Identifier("void_client", "textures/sky/sky_nebula_purple.png");
    private static final Identifier TEX_SKY_CRYSTAL = new Identifier("void_client", "textures/sky/sky_crystal_night.png");
    private static final Identifier TEX_SKY_ECLIPSE = new Identifier("void_client", "textures/sky/sky_crimson_eclipse.png");
    private static final Identifier TEX_AURORA_MASK = new Identifier("void_client", "textures/sky/aurora_mask.png");
    private static final Identifier TEX_BH_GOLD = new Identifier("void_client", "textures/sky/black_hole_gold.png");
    private static final Identifier TEX_BH_VIOLET = new Identifier("void_client", "textures/sky/black_hole_violet.png");
    private static final Identifier TEX_STAR_GLINT = new Identifier("void_client", "textures/sky/sky_star_glint.png");

    private static final Identifier TEX_CIR_AMETHYST = new Identifier("void_client", "textures/effects/circles/ring_amethyst.png");
    private static final Identifier TEX_CIR_MANDALA  = new Identifier("void_client", "textures/effects/circles/ring_mandala.png");
    private static final Identifier TEX_CIR_HEX      = new Identifier("void_client", "textures/effects/circles/ring_hex_cyber.png");
    private static final Identifier TEX_CIR_COMPASS  = new Identifier("void_client", "textures/effects/circles/ring_compass.png");
    private static final Identifier TEX_CIR_RIPPLE   = new Identifier("void_client", "textures/effects/circles/ring_ripple.png");
    private static final Identifier TEX_CIR_SPIRAL   = new Identifier("void_client", "textures/effects/circles/ring_spiral.png");
    private static final Identifier TEX_CIR_AURORA   = new Identifier("void_client", "textures/effects/circles/ring_aurora.png");
    private static final Identifier TEX_CIR_RUNE     = new Identifier("void_client", "textures/effects/circles/ring_rune.png");
    private static final Identifier TEX_CIR_HEARTS   = new Identifier("void_client", "textures/effects/circles/ring_hearts.png");
    private static final Identifier TEX_CIR_STARS    = new Identifier("void_client", "textures/effects/circles/ring_stars.png");


    // Precomputed Fibonacci-hemisphere 3D twinkling stars (uniform density even at zenith, zero GC per frame)
    private static final int TWINKLE_STAR_COUNT = 140;
    private static final float[] STAR_DX = new float[TWINKLE_STAR_COUNT];
    private static final float[] STAR_DY = new float[TWINKLE_STAR_COUNT];
    private static final float[] STAR_DZ = new float[TWINKLE_STAR_COUNT];
    private static final float[] STAR_SIZE = new float[TWINKLE_STAR_COUNT];
    private static final float[] STAR_SPEED = new float[TWINKLE_STAR_COUNT];
    private static final float[] STAR_PHASE = new float[TWINKLE_STAR_COUNT];
    private static final int[] STAR_R = new int[TWINKLE_STAR_COUNT];
    private static final int[] STAR_G = new int[TWINKLE_STAR_COUNT];
    private static final int[] STAR_B = new int[TWINKLE_STAR_COUNT];

    static {
        long seed = 0x5A17C93BL;
        int[][] tints = {
            { 255, 255, 255 },
            { 225, 240, 255 },
            { 198, 224, 255 },
            { 236, 220, 255 },
            { 255, 242, 214 },
        };
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < TWINKLE_STAR_COUNT; i++) {
            // Deterministic hash PRNG (no Random allocation)
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float r1 = ((seed >>> 33) & 0xFFFF) / 65535.0f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            float r2 = ((seed >>> 33) & 0xFFFF) / 65535.0f;
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int tintIdx = (int) ((seed >>> 33) % tints.length);

            // Even coverage from elevation +5 deg all the way to zenith (+90 deg)
            float y = 0.08f + 0.91f * ((i + 0.5f) / TWINKLE_STAR_COUNT);
            float rad = (float) Math.sqrt(Math.max(0.0f, 1.0f - y * y));
            double ang = i * golden + r1 * 0.14;
            STAR_DX[i] = (float) Math.cos(ang) * rad;
            STAR_DY[i] = y;
            STAR_DZ[i] = (float) Math.sin(ang) * rad;

            boolean hero = (i % 13 == 0);
            STAR_SIZE[i] = hero ? (0.022f + r2 * 0.008f) : (0.009f + r2 * 0.007f);
            STAR_SPEED[i] = 1.1f + r1 * 2.4f;
            STAR_PHASE[i] = r2 * 6.28318f;
            STAR_R[i] = tints[tintIdx][0];
            STAR_G[i] = tints[tintIdx][1];
            STAR_B[i] = tints[tintIdx][2];
        }
    }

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

        if (cfg.auroraSky && mc.world.getDimension().hasSkyLight()) {
            renderCosmicSkyInWorld(mc, matrices, consumers, camera, cfg, t);
        }

        if (cfg.jumpCirclesEnabled) {
            List<double[]> circles = VoidClientMod.getActiveJumpCircles();
            if (!circles.isEmpty()) {
                VertexConsumer ringVc = consumers.getBuffer(RenderLayer.getEyes(jumpCircleTexture(cfg.jumpCirclePattern)));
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

    private static Identifier skyBgTexture(String style) {
        if (style == null) return TEX_SKY_STARS;
        return switch (style) {
            case "milky_way" -> TEX_SKY_MILKY;
            case "nebula_purple" -> TEX_SKY_NEBULA;
            case "crystal_night" -> TEX_SKY_CRYSTAL;
            case "crimson_eclipse" -> TEX_SKY_ECLIPSE;
            default -> TEX_SKY_STARS;
        };
    }

    private static Identifier blackHoleTexture(String style) {
        if (style == null) return TEX_BLACK_HOLE;
        return switch (style) {
            case "gold" -> TEX_BH_GOLD;
            case "violet" -> TEX_BH_VIOLET;
            default -> TEX_BLACK_HOLE;
        };
    }

    private static int[] auroraTint(String style) {
        if (style == null) return new int[] { 255, 255, 255 };
        return switch (style) {
            case "violet_mint" -> new int[] { 196, 148, 255 };
            case "emerald" -> new int[] { 40, 255, 165 };
            case "cosmic" -> new int[] { 125, 145, 255 };
            case "rose" -> new int[] { 255, 115, 200 };
            case "gold" -> new int[] { 255, 210, 82 };
            case "ice_cyan" -> new int[] { 92, 232, 255 };
            case "crimson" -> new int[] { 255, 88, 108 };
            case "white" -> new int[] { 245, 250, 255 };
            default -> new int[] { 255, 255, 255 }; // "blue_green" uses authentic cyan-emerald PNG
        };
    }

    private static Identifier jumpCircleTexture(String pattern) {
        if (pattern == null) return TEX_CIR_AMETHYST;
        return switch (pattern) {
            case "mandala" -> TEX_CIR_MANDALA;
            case "hex_cyber" -> TEX_CIR_HEX;
            case "compass" -> TEX_CIR_COMPASS;
            case "ripple" -> TEX_CIR_RIPPLE;
            case "spiral" -> TEX_CIR_SPIRAL;
            case "aurora" -> TEX_CIR_AURORA;
            case "rune" -> TEX_CIR_RUNE;
            case "hearts" -> TEX_CIR_HEARTS;
            case "stars" -> TEX_CIR_STARS;
            default -> TEX_CIR_AMETHYST;
        };
    }

    private static void renderCosmicSkyInWorld(
        MinecraftClient mc,
        MatrixStack matrices,
        VertexConsumerProvider consumers,
        Camera camera,
        VoidClientConfig cfg,
        double t
    ) {
        float viewDistBlocks = mc.options.getViewDistance().getValue() * 16.0f;
        float farPlane = mc.gameRenderer.getFarPlaneDistance();
        // Keep the entire spherical dome strictly inside farPlane and strictly behind loaded chunks
        float skyR = Math.min(farPlane * 0.85f, Math.max(viewDistBlocks + 48.0f, 160.0f));
        float intensity = Math.max(0.25f, Math.min(1.5f, cfg.auroraIntensity));
        float heightScale = Math.max(0.6f, Math.min(1.5f, cfg.auroraHeight / 62.0f));
        double animT = t * Math.max(0.2f, Math.min(2.5f, cfg.auroraSpeed)) * 0.42;

        boolean pureBlack = "pure_black".equals(cfg.skyBgStyle);
        boolean isStars = cfg.skyBgStyle == null || "stars".equals(cfg.skyBgStyle);
        Identifier bgTex = skyBgTexture(cfg.skyBgStyle);
        boolean isBlueGreen = cfg.auroraStyle == null || "blue_green".equals(cfg.auroraStyle);
        Identifier aurTex = isBlueGreen ? TEX_SKY_AURORA : TEX_AURORA_MASK;
        int[] tint = auroraTint(cfg.auroraStyle);

        VertexConsumerProvider.Immediate imm = (consumers instanceof VertexConsumerProvider.Immediate i) ? i : null;
        // Emissive unlit layers eliminate directional cube-face brightness seams & dark overhead patches
        RenderLayer starsLayer = RenderLayer.getEntityTranslucentEmissive(bgTex);
        RenderLayer twinkleLayer = RenderLayer.getEyes(TEX_STAR_GLINT);
        RenderLayer auroraLayer = RenderLayer.getEyes(aurTex);
        RenderLayer bhLayer = RenderLayer.getEntityTranslucentEmissive(blackHoleTexture(cfg.blackHoleStyle));

        float oldFogStart = RenderSystem.getShaderFogStart();
        float oldFogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(1_000_000.0f);
        RenderSystem.setShaderFogEnd(1_000_001.0f);
        try {
            // 1) Seamless 360-degree spherical sky dome (zero corners, zero directional seams, zero far-plane holes)
            matrices.push();
            MatrixStack.Entry skyEntry = matrices.peek();
            VertexConsumer starVc = consumers.getBuffer(starsLayer);
            if (pureBlack) {
                drawSkySphereColored(starVc, skyEntry, skyR, 40, 20, 1, 0, 0, 0, 255);
            } else {
                drawSkySphereColored(starVc, skyEntry, skyR, 40, 20, 1, 255, 255, 255, 255);
            }
            matrices.pop();
            if (imm != null) imm.draw(starsLayer);

            // 1b) Living 3D twinkling stars (uniform Fibonacci hemisphere up to zenith) + subtle shooting star
            if (!pureBlack) {
                VertexConsumer twVc = consumers.getBuffer(twinkleLayer);
                renderTwinklingStarsAndMeteor(matrices, twVc, camera, skyR, t, isStars);
                if (imm != null) imm.draw(twinkleLayer);
            }

            // 2) Spherical-curved additive Aurora Borealis ribbons (strictly inside skyR, never clips ceiling!)
            if (cfg.auroraEnabled) {
                matrices.push();
                MatrixStack.Entry aurEntry = matrices.peek();
                VertexConsumer aurVc = consumers.getBuffer(auroraLayer);
                float br = Math.min(1.0f, 0.48f + 0.36f * intensity);
                int ar = clampByte(tint[0] * br);
                int ag = clampByte(tint[1] * br);
                int ab = clampByte(tint[2] * br);
                int aa = clampByte(220f * Math.min(1.0f, intensity));

                float elevTop1 = Math.min(1.12f, 0.52f * heightScale);
                float elevTop2 = Math.min(1.22f, 0.66f * heightScale);
                drawAuroraArcSphere(aurVc, aurEntry, skyR * 0.86f, 0.08f, elevTop1, 40, animT, 0.0, ar, ag, ab, aa);
                drawAuroraArcSphere(aurVc, aurEntry, skyR * 0.81f, 0.16f, elevTop2, 36, -animT * 0.85, 1.9, ar, ag, ab, clampByte(aa * 0.72f));
                matrices.pop();
                if (imm != null) imm.draw(auroraLayer);
            }

            // 3) Live-switching floating Black Hole (strictly inside aurora & sky dome)
            if (cfg.blackHoleEnabled) {
                float bhDist = skyR * 0.74f;
                float bhHalf = skyR * 0.15f;
                float bx = 0.42f * bhDist;
                float by = 0.45f * bhDist;
                float bz = -0.78f * bhDist;
                matrices.push();
                matrices.translate(bx, by, bz);
                matrices.multiply(camera.getRotation());
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) (Math.sin(t * 0.18) * 3.0)));
                VertexConsumer bhVc = consumers.getBuffer(bhLayer);
                texturedVerticalQuad(bhVc, matrices.peek(), bhHalf, bhHalf, 255, 255, 255, 255);
                matrices.pop();
                if (imm != null) imm.draw(bhLayer);
            }
        } finally {
            RenderSystem.setShaderFogStart(oldFogStart);
            RenderSystem.setShaderFogEnd(oldFogEnd);
        }
    }

    private static void drawSkySphereColored(
        VertexConsumer vc,
        MatrixStack.Entry e,
        float radius,
        int lonSegs,
        int latSegs,
        int uRepeat,
        int cr, int cg, int cb, int ca
    ) {
        // Uniform upward normal keeps shading 100% consistent across all rings (no zenith seam)
        int segsPerTile = Math.max(1, lonSegs / Math.max(1, uRepeat));
        for (int lat = 0; lat < latSegs; lat++) {
            float v0 = lat / (float) latSegs;       // 0 = zenith (+90 deg)
            float v1 = (lat + 1) / (float) latSegs; // 1 = nadir (-90 deg)
            double phi0 = Math.PI * 0.5 - v0 * Math.PI;
            double phi1 = Math.PI * 0.5 - v1 * Math.PI;
            float cos0 = (float) Math.cos(phi0);
            float sin0 = (float) Math.sin(phi0);
            float cos1 = (float) Math.cos(phi1);
            float sin1 = (float) Math.sin(phi1);
            float y0 = sin0 * radius;
            float y1 = sin1 * radius;

            for (int lon = 0; lon < lonSegs; lon++) {
                // Segment-local [0, 1] UVs work cleanly even with CLAMP_TO_EDGE wrapping
                int tileIdx = lon % segsPerTile;
                float u0 = tileIdx / (float) segsPerTile;
                float u1 = (tileIdx + 1) / (float) segsPerTile;
                double theta0 = (lon / (double) lonSegs) * Math.PI * 2.0;
                double theta1 = ((lon + 1) / (double) lonSegs) * Math.PI * 2.0;
                float c0 = (float) Math.cos(theta0), s0 = (float) Math.sin(theta0);
                float c1 = (float) Math.cos(theta1), s1 = (float) Math.sin(theta1);

                float x00 = c0 * cos0 * radius, z00 = s0 * cos0 * radius;
                float x10 = c1 * cos0 * radius, z10 = s1 * cos0 * radius;
                float x11 = c1 * cos1 * radius, z11 = s1 * cos1 * radius;
                float x01 = c0 * cos1 * radius, z01 = s0 * cos1 * radius;

                // Inward-facing quad winding
                vtx(vc, e, x01, y1, z01, u0, v1, cr, cg, cb, ca, 0f, 1f, 0f);
                vtx(vc, e, x11, y1, z11, u1, v1, cr, cg, cb, ca, 0f, 1f, 0f);
                vtx(vc, e, x10, y0, z10, u1, v0, cr, cg, cb, ca, 0f, 1f, 0f);
                vtx(vc, e, x00, y0, z00, u0, v0, cr, cg, cb, ca, 0f, 1f, 0f);
            }
        }
    }

    private static void drawAuroraArcSphere(
        VertexConsumer vc,
        MatrixStack.Entry e,
        float baseR,
        float elevBotBase,
        float elevTopBase,
        int segs,
        double animT,
        double phase,
        int r, int g, int b, int a
    ) {
        int segsPerTile = Math.max(1, segs / 2);
        for (int i = 0; i < segs; i++) {
            int tileIdx = i % segsPerTile;
            float tu0 = tileIdx / (float) segsPerTile;
            float tu1 = (tileIdx + 1) / (float) segsPerTile;
            double a0 = (i / (double) segs) * Math.PI * 2.0;
            double a1 = ((i + 1) / (double) segs) * Math.PI * 2.0;

            float waveR0 = (float) (Math.sin(a0 * 3.0 + animT + phase) * 0.025 + Math.cos(a0 * 5.0 - animT * 0.7) * 0.012);
            float waveR1 = (float) (Math.sin(a1 * 3.0 + animT + phase) * 0.025 + Math.cos(a1 * 5.0 - animT * 0.7) * 0.012);
            float r0 = baseR * (1.0f + waveR0);
            float r1 = baseR * (1.0f + waveR1);

            float dEl0 = (float) Math.sin(a0 * 2.0 + animT * 0.8 + phase) * 0.045f;
            float dEl1 = (float) Math.sin(a1 * 2.0 + animT * 0.8 + phase) * 0.045f;
            float eBot0 = Math.max(0.02f, elevBotBase + dEl0);
            float eBot1 = Math.max(0.02f, elevBotBase + dEl1);
            float eTop0 = Math.min(1.24f, Math.max(eBot0 + 0.16f, elevTopBase + dEl0));
            float eTop1 = Math.min(1.24f, Math.max(eBot1 + 0.16f, elevTopBase + dEl1));

            float cb0 = (float) Math.cos(eBot0), sb0 = (float) Math.sin(eBot0);
            float cb1 = (float) Math.cos(eBot1), sb1 = (float) Math.sin(eBot1);
            float ct0 = (float) Math.cos(eTop0), st0 = (float) Math.sin(eTop0);
            float ct1 = (float) Math.cos(eTop1), st1 = (float) Math.sin(eTop1);

            float ca0 = (float) Math.cos(a0), sa0 = (float) Math.sin(a0);
            float ca1 = (float) Math.cos(a1), sa1 = (float) Math.sin(a1);

            // Single-sided inward spherical ribbon (no double-additive blowout, never clips sky ceiling!)
            vtx(vc, e, ca0 * cb0 * r0, sb0 * r0, sa0 * cb0 * r0, tu0, 1f, r, g, b, a, 0f, 1f, 0f);
            vtx(vc, e, ca1 * cb1 * r1, sb1 * r1, sa1 * cb1 * r1, tu1, 1f, r, g, b, a, 0f, 1f, 0f);
            vtx(vc, e, ca1 * ct1 * r1, st1 * r1, sa1 * ct1 * r1, tu1, 0f, r, g, b, a, 0f, 1f, 0f);
            vtx(vc, e, ca0 * ct0 * r0, st0 * r0, sa0 * ct0 * r0, tu0, 0f, r, g, b, a, 0f, 1f, 0f);
        }
    }

    private static int[] jumpCircleColor(String style, boolean inner) {
        if (style == null) style = "amethyst_ring";
        return switch (style) {
            case "aurora" -> inner ? new int[] { 80, 255, 200 } : new int[] { 34, 211, 238 };
            case "neon_violet" -> inner ? new int[] { 240, 130, 255 } : new int[] { 147, 51, 234 };
            case "crystal_white" -> inner ? new int[] { 255, 255, 255 } : new int[] { 165, 212, 255 };
            case "emerald" -> inner ? new int[] { 110, 255, 195 } : new int[] { 16, 185, 129 };
            case "sakura" -> inner ? new int[] { 255, 205, 230 } : new int[] { 244, 114, 182 };
            case "solar_gold" -> inner ? new int[] { 255, 240, 150 } : new int[] { 245, 158, 11 };
            case "crimson" -> inner ? new int[] { 255, 155, 165 } : new int[] { 239, 68, 68 };
            default -> inner ? new int[] { 238, 215, 255 } : new int[] { 168, 85, 247 };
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
            texturedFlatQuad(vc, matrices.peek(), radius, cOuter[0], cOuter[1], cOuter[2], clampByte(230f * alphaFactor));
            matrices.translate(0f, 0.008f, 0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (-p * 180.0)));
            texturedFlatQuad(vc, matrices.peek(), radius * 0.72f, cInner[0], cInner[1], cInner[2], clampByte(245f * alphaFactor));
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


    private static void renderTwinklingStarsAndMeteor(
        MatrixStack matrices,
        VertexConsumer vc,
        Camera camera,
        float skyR,
        double t,
        boolean extraDense
    ) {
        float starDist = skyR * 0.92f;
        int count = extraDense ? TWINKLE_STAR_COUNT : (TWINKLE_STAR_COUNT / 2);
        for (int i = 0; i < count; i++) {
            float tw = 0.5f + 0.5f * (float) Math.sin(t * STAR_SPEED[i] + STAR_PHASE[i]);
            float br = 0.28f + 0.72f * (tw * tw);
            float half = starDist * STAR_SIZE[i] * (0.82f + 0.26f * tw);
            int cr = clampByte(STAR_R[i] * br);
            int cg = clampByte(STAR_G[i] * br);
            int cb = clampByte(STAR_B[i] * br);
            int ca = clampByte(255f * br);

            matrices.push();
            matrices.translate(STAR_DX[i] * starDist, STAR_DY[i] * starDist, STAR_DZ[i] * starDist);
            matrices.multiply(camera.getRotation());
            singleSidedQuad(vc, matrices.peek(), -half, -half, 0f, half, -half, 0f, half, half, 0f, -half, half, 0f, cr, cg, cb, ca, 0f, 0f, 1f);
            matrices.pop();
        }

        // Occasional subtle shooting star gliding gracefully high across the dome every ~9s
        double cycle = 9.0;
        double localT = t % cycle;
        if (localT < 1.35) {
            float p = (float) (localT / 1.35);
            float fade = (float) Math.sin(p * Math.PI);
            long eventIdx = (long) Math.floor(t / cycle);
            double baseAz = (eventIdx * 2.39996) % (Math.PI * 2.0);
            double az = baseAz + p * 0.42;
            double el = 0.68 - p * 0.26;
            float mDist = skyR * 0.90f;

            for (int seg = 0; seg < 6; seg++) {
                float back = seg * 0.022f;
                double saz = az - back * 1.45;
                double sel = el + back * 0.90;
                float cx = (float) (Math.cos(sel) * Math.cos(saz)) * mDist;
                float cy = (float) Math.sin(sel) * mDist;
                float cz = (float) (Math.cos(sel) * Math.sin(saz)) * mDist;
                float k = (1.0f - seg / 6.0f);
                float br = fade * k * k;
                float half = mDist * (seg == 0 ? 0.024f : 0.013f * k);
                int cr = clampByte((seg == 0 ? 255 : 210) * br);
                int cg = clampByte((seg == 0 ? 255 : 228) * br);
                int cb = clampByte(255 * br);
                int ca = clampByte(255 * br);

                matrices.push();
                matrices.translate(cx, cy, cz);
                matrices.multiply(camera.getRotation());
                singleSidedQuad(vc, matrices.peek(), -half, -half, 0f, half, -half, 0f, half, half, 0f, -half, half, 0f, cr, cg, cb, ca, 0f, 0f, 1f);
                matrices.pop();
            }
        }
    }

    private static int clampByte(float v) {
        return Math.max(0, Math.min(255, Math.round(v)));
    }
}
