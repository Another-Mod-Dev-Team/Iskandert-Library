package net.unfamily.iskalib.client.claim.map;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws Library admin claims on Ember's Atlas world map and minimap.
 * Atlas has no public polygon overlay API; this renderer is called from mixins.
 */
public final class AtlasAdminClaimOverlay {
    private static final int FILL_ALPHA = 0x55000000;
    private static final int EDGE_ALPHA = 0xE0000000;
    private static final int DETAIL_PIXELS = 3;

    private AtlasAdminClaimOverlay() {}

    public static boolean hasClaims(ResourceLocation dimension) {
        return AdminClaimMapBootstrap.overlaysEnabled()
                && dimension != null
                && !ClientAdminClaimCache.inDimension(dimension).isEmpty();
    }

    public static List<Component> hover(ResourceLocation dimension, int chunkX, int chunkZ) {
        if (!AdminClaimMapBootstrap.overlaysEnabled() || dimension == null) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        for (AdminClaimSyncS2CPayload.Entry claim : ClientAdminClaimCache.coveringChunk(dimension, chunkX, chunkZ)) {
            lines.add(Component.literal(claim.id()));
        }
        return lines;
    }

    public static void drawWorldMap(
            GuiGraphics graphics,
            int width,
            int height,
            float zoom,
            double camX,
            double camZ,
            ResourceLocation dimension) {
        if (graphics == null || zoom <= 0f || !hasClaims(dimension)) {
            return;
        }
        graphics.flush();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(width / 2f, height / 2f, 0);
        pose.scale(zoom, zoom, 1f);
        draw(pose.last().pose(), dimension, camX, camZ, width / 2.0 / zoom, height / 2.0 / zoom, 1f / zoom, false);
        pose.popPose();
    }

    public static void draw(
            Matrix4f matrix,
            ResourceLocation dimension,
            double camX,
            double camZ,
            double halfW,
            double halfH,
            float blocksPerPixel,
            boolean target) {
        if (matrix == null || !hasClaims(dimension)) {
            return;
        }
        List<AdminClaimSyncS2CPayload.Entry> claims = ClientAdminClaimCache.inDimension(dimension);
        RenderSystem.enableBlend();
        if (target) {
            RenderSystem.blendFuncSeparate(
                    GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        boolean detail = blocksPerPixel > 0f && 16f / blocksPerPixel >= DETAIL_PIXELS;
        float line = Math.min(1.5f * Math.max(blocksPerPixel, 0.01f), 2f);
        double minViewX = camX - halfW;
        double maxViewX = camX + halfW;
        double minViewZ = camZ - halfH;
        double maxViewZ = camZ + halfH;
        for (AdminClaimSyncS2CPayload.Entry claim : claims) {
            float x0 = (float) (claim.blockMinX() - camX);
            float z0 = (float) (claim.blockMinZ() - camZ);
            float x1 = (float) (claim.blockMaxX() + 1 - camX);
            float z1 = (float) (claim.blockMaxZ() + 1 - camZ);
            if (claim.blockMaxX() + 1 < minViewX || claim.blockMinX() > maxViewX
                    || claim.blockMaxZ() + 1 < minViewZ || claim.blockMinZ() > maxViewZ) {
                continue;
            }
            int rgb = claim.color() & 0x00FFFFFF;
            quad(buffer, matrix, x0, z0, x1, z1, rgb | FILL_ALPHA);
            if (!detail) {
                continue;
            }
            int edge = rgb | EDGE_ALPHA;
            quad(buffer, matrix, x0, z0, x1, z0 + line, edge);
            quad(buffer, matrix, x0, z1 - line, x1, z1, edge);
            quad(buffer, matrix, x0, z0, x0 + line, z1, edge);
            quad(buffer, matrix, x1 - line, z0, x1, z1, edge);
        }
        MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.defaultBlendFunc();
        if (target) {
            RenderSystem.disableBlend();
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
    }

    private static void quad(BufferBuilder buffer, Matrix4f matrix, float x0, float z0, float x1, float z1, int color) {
        buffer.addVertex(matrix, x0, z0, 0).setColor(color);
        buffer.addVertex(matrix, x0, z1, 0).setColor(color);
        buffer.addVertex(matrix, x1, z1, 0).setColor(color);
        buffer.addVertex(matrix, x1, z0, 0).setColor(color);
    }
}
