package net.unfamily.iskalib.client.rift;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.flux.IskaLibParticles;
import net.unfamily.iskalib.rift.RiftDebugPose;

import java.util.List;

/**
 * Test renderer for debug rifts. Builds a tapered 3D tear along a wavy spine.
 * Custom pipeline with or without an Iris pack; debug quads only when that pipeline is unavailable
 * and no pack is active. Vertex color packing for the custom shader: u=rim, v=along, b=layer, a=corruption.
 */
public final class RiftRenderer {
    private static final Identifier SHADER = Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "core/rift");
    private static final Identifier PIPELINE_ID = Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "pipeline/rift");
    private static final Identifier RIM_PIPELINE_ID = Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "pipeline/rift_rim");
    private static final int SEGMENTS = 96;
    private static final int RADIAL = 64;
    private static final float HEIGHT = 2.55f;
    private static final float MAX_HALF_WIDTH = 0.26f;
    private static final float MAX_HALF_DEPTH = 0.10f;
    private static final float CORE_SCALE = 1.00f;
    private static final float RIM_SCALE = 1.22f;

    // Healthy palette from Unknown Flux (#384994) plus rift/stable crystal teals and blues.
    private static final float[] HEALTHY_CORE = {0.02f, 0.16f, 0.28f};
    private static final float[] HEALTHY_MID = {0.00f, 0.48f, 0.56f};
    private static final float[] HEALTHY_RIM = {0.18f, 0.92f, 0.96f};
    // Corrupted palette from dark_rift_crystal.
    private static final float[] DARK_CORE = {0.04f, 0.05f, 0.08f};
    private static final float[] DARK_MID = {0.03f, 0.12f, 0.20f};
    private static final float[] DARK_RIM = {0.16f, 0.46f, 0.64f};

    private static RenderPipeline riftPipeline;
    private static RenderPipeline riftRimPipeline;
    private static RenderType riftDrawType;
    private static RenderType riftRimDrawType;
    private static boolean customTypeFailed;
    private static long lastParticleTick = Long.MIN_VALUE;

    private RiftRenderer() {}

    public static void registerPipeline(RegisterRenderPipelinesEvent event) {
        // Opaque core writes depth so the world behind the body stays hidden.
        riftPipeline = riftPipelineBuilder(PIPELINE_ID, false).build();
        // Outer halo stays blended and does not write depth.
        riftRimPipeline = riftPipelineBuilder(RIM_PIPELINE_ID, true).build();
        event.registerPipeline(riftPipeline);
        event.registerPipeline(riftRimPipeline);
    }

    private static RenderPipeline.Builder riftPipelineBuilder(Identifier id, boolean translucentRim) {
        return RenderPipeline.builder()
                .withLocation(id)
                .withVertexShader(SHADER)
                .withFragmentShader(SHADER)
                .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                .withUniform("Globals", UniformType.UNIFORM_BUFFER)
                .withColorTargetState(
                        translucentRim
                                ? new ColorTargetState(BlendFunction.TRANSLUCENT)
                                : ColorTargetState.DEFAULT)
                .withCull(false)
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, !translucentRim));
    }

    public static void render(RenderLevelStageEvent.AfterTranslucentBlocks event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        List<RiftDebugPose> rifts = RiftDebugClientCache.rifts();
        if (rifts.isEmpty()) {
            return;
        }

        String dimension = mc.level.dimension().identifier().toString();
        float time = mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        spawnRiftParticles(mc.level, rifts, dimension);
        Vec3 cam = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);
        PoseStack.Pose pose = poseStack.last();

        boolean irisPack = IrisShaderCompat.isShaderPackInUse();
        // Keep the custom rift pipelines with a pack: they are POSITION_COLOR and declare no Sampler1.
        RenderType customCore = customDrawType(false);
        RenderType customRim = customDrawType(true);
        boolean useCustom = customCore != null && customRim != null;
        if (irisPack && !useCustom) {
            poseStack.popPose();
            return;
        }
        RenderType coreType = useCustom ? customCore : RenderTypes.debugQuads();
        RenderType rimType = useCustom ? customRim : RenderTypes.debugQuads();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        try {
            boolean drew = false;
            VertexConsumer coreConsumer = buffers.getBuffer(coreType);
            for (RiftDebugPose rift : rifts) {
                if (!dimension.equals(rift.dimension())) {
                    continue;
                }
                emitRift(coreConsumer, pose, rift, useCustom, cam, time, false);
                drew = true;
            }
            if (drew) {
                buffers.endBatch(coreType);
            }
            if (drew) {
                VertexConsumer rimConsumer = buffers.getBuffer(rimType);
                for (RiftDebugPose rift : rifts) {
                    if (!dimension.equals(rift.dimension())) {
                        continue;
                    }
                    emitRift(rimConsumer, pose, rift, useCustom, cam, time, true);
                }
                buffers.endBatch(rimType);
            }
        } catch (Throwable ignored) {
            // Shader-pack pipelines can reject custom or fallback draws; never crash the client.
        } finally {
            poseStack.popPose();
        }
    }

    private static RenderType customDrawType(boolean rim) {
        if (customTypeFailed) {
            return null;
        }
        RenderType cached = rim ? riftRimDrawType : riftDrawType;
        if (cached != null) {
            return cached;
        }
        RenderPipeline pipeline = rim ? riftRimPipeline : riftPipeline;
        if (pipeline == null) {
            customTypeFailed = true;
            return null;
        }
        try {
            RenderSetup setup = RenderSetup.builder(pipeline).createRenderSetup();
            RenderType created = RenderType.create(rim ? "iska_lib/rift_rim" : "iska_lib/rift", setup);
            if (rim) {
                riftRimDrawType = created;
            } else {
                riftDrawType = created;
            }
            return created;
        } catch (Throwable ignored) {
            customTypeFailed = true;
            return null;
        }
    }

    private static void emitRift(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            RiftDebugPose rift,
            boolean customUv,
            Vec3 cam,
            float time,
            boolean rimShell) {
        float yaw = (float) Math.toRadians(rift.yaw());
        float rightX = (float) Math.cos(yaw);
        float rightZ = (float) Math.sin(yaw);
        float fwdX = -rightZ;
        float fwdZ = rightX;
        float cx = (float) rift.x();
        float cy = (float) rift.y();
        float cz = (float) rift.z();
        int seed = hashSeed(rift);
        float corruption = rift.corruption();
        float camX = (float) cam.x;
        float camY = (float) cam.y;
        float camZ = (float) cam.z;
        float scale = rimShell ? RIM_SCALE : CORE_SCALE;
        float fresnelScale = rimShell ? 1.0f : 0.55f;

        Vec[][] rings = new Vec[SEGMENTS + 1][RADIAL];
        float[][] rimU = new float[SEGMENTS + 1][RADIAL];
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = i / (float) SEGMENTS;
            rings[i] = ringAt(cx, cy, cz, rightX, rightZ, fwdX, fwdZ, t, seed, scale, time);
            fillFresnel(rings[i], rimU[i], cx, cy, cz, rightX, rightZ, fwdX, fwdZ, t, seed, camX, camY, camZ, fresnelScale, time);
        }

        emitShell(consumer, pose, rings, rimU, customUv, rimShell ? 1.0f : 0.0f, corruption, rimShell);
    }

    private static void fillFresnel(
            Vec[] ring,
            float[] outU,
            float cx,
            float cy,
            float cz,
            float rightX,
            float rightZ,
            float fwdX,
            float fwdZ,
            float t,
            int seed,
            float camX,
            float camY,
            float camZ,
            float scale,
            float time) {
        float taper = tipTaper(t);
        float waveX = spineWaveX(t, seed, taper, time);
        float waveZ = spineWaveZ(t, seed, taper, time);
        float spineX = cx + rightX * waveX + fwdX * waveZ;
        float spineZ = cz + rightZ * waveX + fwdZ * waveZ;
        for (int k = 0; k < RADIAL; k++) {
            Vec p = ring[k];
            float nx = p.x - spineX;
            float ny = 0.0f;
            float nz = p.z - spineZ;
            float vx = camX - p.x;
            float vy = camY - p.y;
            float vz = camZ - p.z;
            float nLen = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            float vLen = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
            float ndotv = 1.0f;
            if (nLen > 1.0e-5f && vLen > 1.0e-5f) {
                ndotv = Math.abs((nx * vx + ny * vy + nz * vz) / (nLen * vLen));
            }
            float fresnel = (float) Math.pow(1.0f - ndotv, 1.35);
            outU[k] = Math.min(1.0f, fresnel * scale);
        }
    }

    private static Vec[] ringAt(
            float cx,
            float cy,
            float cz,
            float rightX,
            float rightZ,
            float fwdX,
            float fwdZ,
            float t,
            int seed,
            float scale,
            float time) {
        float taper = tipTaper(t);
        float y = cy + (t - 0.5f) * HEIGHT;
        float waveX = spineWaveX(t, seed, taper, time);
        float waveZ = spineWaveZ(t, seed, taper, time);
        float spineX = cx + rightX * waveX + fwdX * waveZ;
        float spineZ = cz + rightZ * waveX + fwdZ * waveZ;
        float halfW = MAX_HALF_WIDTH * taper * scale;
        float halfD = MAX_HALF_DEPTH * taper * scale;
        Vec[] ring = new Vec[RADIAL];
        for (int k = 0; k < RADIAL; k++) {
            float ang = (float) (k * (Math.PI * 2.0 / RADIAL));
            float localX = (float) Math.cos(ang) * halfW;
            float localZ = (float) Math.sin(ang) * halfD;
            ring[k] = point(spineX, y, spineZ, rightX, rightZ, fwdX, fwdZ, localX, localZ);
        }
        return ring;
    }

    private static void emitShell(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec[][] rings,
            float[][] rimU,
            boolean customUv,
            float layer,
            float corruption,
            boolean rimShell) {
        for (int i = 0; i < SEGMENTS; i++) {
            float v0 = i / (float) SEGMENTS;
            float v1 = (i + 1) / (float) SEGMENTS;
            for (int k = 0; k < RADIAL; k++) {
                int k2 = (k + 1) % RADIAL;
                vertex(consumer, pose, rings[i][k], rimU[i][k], v0, customUv, layer, corruption, rimShell);
                vertex(consumer, pose, rings[i][k2], rimU[i][k2], v0, customUv, layer, corruption, rimShell);
                vertex(consumer, pose, rings[i + 1][k2], rimU[i + 1][k2], v1, customUv, layer, corruption, rimShell);
                vertex(consumer, pose, rings[i + 1][k], rimU[i + 1][k], v1, customUv, layer, corruption, rimShell);
            }
        }
    }

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec p,
            float u,
            float v,
            boolean customUv,
            float layer,
            float corruption,
            boolean rimShell) {
        if (customUv) {
            consumer.addVertex(pose, p.x, p.y, p.z).setColor(u, v, layer, corruption);
            return;
        }
        float look = Math.min(corruption, 0.75f);
        float vis = look <= 0.10f ? 0.0f : Math.min(1.0f, (look - 0.10f) / 0.90f);
        float[] core = mixRgb(HEALTHY_CORE, DARK_CORE, vis);
        float[] mid = mixRgb(HEALTHY_MID, DARK_MID, vis);
        float[] rim = mixRgb(HEALTHY_RIM, DARK_RIM, vis);
        float[] rgb = rimShell ? mixRgb(mid, rim, u) : mixRgb(core, mid, u * 0.45f);
        float alpha = rimShell ? 0.08f + 0.62f * u : 1.0f;
        consumer.addVertex(pose, p.x, p.y, p.z).setColor(rgb[0], rgb[1], rgb[2], alpha);
    }

    private static float[] mixRgb(float[] a, float[] b, float t) {
        float u = Math.max(0.0f, Math.min(1.0f, t));
        return new float[] {
            a[0] + (b[0] - a[0]) * u,
            a[1] + (b[1] - a[1]) * u,
            a[2] + (b[2] - a[2]) * u
        };
    }

    private static Vec point(
            float spineX,
            float y,
            float spineZ,
            float rightX,
            float rightZ,
            float fwdX,
            float fwdZ,
            float localX,
            float localZ) {
        return new Vec(
                spineX + rightX * localX + fwdX * localZ,
                y,
                spineZ + rightZ * localX + fwdZ * localZ);
    }

    private static float spineWaveX(float t, int seed, float taper, float time) {
        return (float) (Math.sin(t * 5.4 + seed * 0.17) * 0.20
                + Math.sin(t * 11.2 + seed * 0.31) * 0.05
                + Math.sin(time * 0.09 + t * 3.4 + seed * 0.07) * 0.035
                + Math.sin(time * 0.05 + t * 1.6) * 0.018) * taper;
    }

    private static float spineWaveZ(float t, int seed, float taper, float time) {
        return (float) (Math.cos(t * 4.6 + seed * 0.23) * 0.14
                + Math.sin(t * 8.8 + seed * 0.11) * 0.03
                + Math.cos(time * 0.08 + t * 2.8 + seed * 0.05) * 0.028
                + Math.sin(time * 0.045 + t * 1.3) * 0.014) * taper;
    }

    private static void spawnRiftParticles(ClientLevel level, List<RiftDebugPose> rifts, String dimension) {
        long tick = level.getGameTime();
        if (tick == lastParticleTick) {
            return;
        }
        lastParticleTick = tick;
        RandomSource random = level.getRandom();
        for (RiftDebugPose rift : rifts) {
            if (!dimension.equals(rift.dimension())) {
                continue;
            }
            float corruption = rift.corruption();
            // Healthy UF sparks stay occasional until the rift is fully corrupted.
            if (corruption < 1.0f && random.nextFloat() < 0.07f) {
                spawnSpark(level, rift, random, false);
            }
            if (corruption > 0.0f && random.nextFloat() < corruption * 0.22f) {
                spawnSpark(level, rift, random, true);
            }
        }
    }

    private static void spawnSpark(ClientLevel level, RiftDebugPose rift, RandomSource random, boolean corrupted) {
        float along = random.nextFloat();
        float taper = tipTaper(along);
        double y = rift.y() + (along - 0.5) * HEIGHT;
        double radius = 0.08 + 0.18 * taper;
        double ang = random.nextDouble() * Math.PI * 2.0;
        double x = rift.x() + Math.cos(ang) * radius;
        double z = rift.z() + Math.sin(ang) * radius;
        double xd = (random.nextDouble() - 0.5) * 0.04;
        double yd = 0.01 + random.nextDouble() * 0.03;
        double zd = (random.nextDouble() - 0.5) * 0.04;
        level.addParticle(
                corrupted ? IskaLibParticles.RIFT_CORRUPT.get() : IskaLibParticles.UNKNOWN_FLUX_HIT.get(),
                x,
                y,
                z,
                xd,
                yd,
                zd);
    }

    private static float tipTaper(float t) {
        float s = (float) Math.sin(Math.PI * t);
        return Math.max(0.02f, (float) Math.pow(s, 0.82));
    }

    private static int hashSeed(RiftDebugPose rift) {
        int h = rift.dimension().hashCode();
        h = 31 * h + Float.floatToIntBits((float) rift.x());
        h = 31 * h + Float.floatToIntBits((float) rift.y());
        h = 31 * h + Float.floatToIntBits((float) rift.z());
        h = 31 * h + Float.floatToIntBits(rift.yaw());
        return h;
    }

    private record Vec(float x, float y, float z) {}
}
