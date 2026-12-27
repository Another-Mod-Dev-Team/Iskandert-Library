package net.unfamily.iskalib.client.claim.map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;

import java.util.List;

/**
 * Draws Library admin claims on FTB Chunks large maps and minimaps.
 */
public final class FtbAdminClaimOverlay {
    private static final int FILL_ALPHA = 0x55000000;

    private FtbAdminClaimOverlay() {}

    public static void drawLargeMap(
            GuiGraphicsExtractor graphics,
            int panelX,
            int panelY,
            int panelW,
            int panelH,
            double scrollX,
            double scrollY,
            int regionMinX,
            int regionMinZ,
            int tileSize,
            ResourceKey<Level> dimension) {
        if (graphics == null || tileSize <= 0 || !AdminClaimMapBootstrap.overlaysEnabled() || dimension == null) {
            return;
        }
        List<AdminClaimSyncS2CPayload.Entry> claims = ClientAdminClaimCache.inDimension(dimension);
        if (claims.isEmpty()) {
            return;
        }
        graphics.enableScissor(panelX, panelY, panelX + panelW, panelY + panelH);
        for (AdminClaimSyncS2CPayload.Entry claim : claims) {
            int x0 = (int) Math.round(panelX - scrollX + (claim.blockMinX() / 512.0 - regionMinX) * tileSize);
            int z0 = (int) Math.round(panelY - scrollY + (claim.blockMinZ() / 512.0 - regionMinZ) * tileSize);
            int x1 = (int) Math.round(panelX - scrollX + ((claim.blockMaxX() + 1) / 512.0 - regionMinX) * tileSize);
            int z1 = (int) Math.round(panelY - scrollY + ((claim.blockMaxZ() + 1) / 512.0 - regionMinZ) * tileSize);
            fill(graphics, x0, z0, x1, z1, (claim.color() & 0x00FFFFFF) | FILL_ALPHA);
        }
        graphics.disableScissor();
    }

    public static void drawMinimap(
            GuiGraphicsExtractor graphics,
            float size,
            float pixelsPerBlock,
            double playerX,
            double playerZ,
            ResourceKey<Level> dimension) {
        if (graphics == null || size <= 0f || pixelsPerBlock <= 0f
                || !AdminClaimMapBootstrap.overlaysEnabled() || dimension == null) {
            return;
        }
        float half = size / 2f;
        for (AdminClaimSyncS2CPayload.Entry claim : ClientAdminClaimCache.inDimension(dimension)) {
            int x0 = Math.round(half + (float) ((claim.blockMinX() - playerX) * pixelsPerBlock));
            int z0 = Math.round(half + (float) ((claim.blockMinZ() - playerZ) * pixelsPerBlock));
            int x1 = Math.round(half + (float) ((claim.blockMaxX() + 1 - playerX) * pixelsPerBlock));
            int z1 = Math.round(half + (float) ((claim.blockMaxZ() + 1 - playerZ) * pixelsPerBlock));
            fill(graphics, x0, z0, x1, z1, (claim.color() & 0x00FFFFFF) | FILL_ALPHA);
        }
    }

    public static void addHover(List<Component> out, ResourceKey<Level> dimension, int blockX, int blockZ) {
        if (out == null || !AdminClaimMapBootstrap.overlaysEnabled() || dimension == null) {
            return;
        }
        for (AdminClaimSyncS2CPayload.Entry claim :
                ClientAdminClaimCache.coveringChunk(dimension.identifier(), blockX >> 4, blockZ >> 4)) {
            out.add(Component.literal(claim.id()));
        }
    }

    private static void fill(GuiGraphicsExtractor graphics, int x0, int z0, int x1, int z1, int color) {
        int left = Math.min(x0, x1);
        int top = Math.min(z0, z1);
        int right = Math.max(x0, x1);
        int bottom = Math.max(z0, z1);
        if (right <= left) {
            right = left + 1;
        }
        if (bottom <= top) {
            bottom = top + 1;
        }
        graphics.fill(left, top, right, bottom, color);
    }
}
