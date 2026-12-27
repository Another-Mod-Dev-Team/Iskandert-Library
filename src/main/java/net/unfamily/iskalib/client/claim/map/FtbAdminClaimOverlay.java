package net.unfamily.iskalib.client.claim.map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ftb.mods.ftbchunks.FTBChunksWorldConfig;
import dev.ftb.mods.ftbchunks.client.FTBChunksClient;
import dev.ftb.mods.ftbchunks.client.FTBChunksClientConfig;
import dev.ftb.mods.ftbchunks.client.MinimapPosition;
import dev.ftb.mods.ftbchunks.client.map.MapDimension;
import dev.ftb.mods.ftbchunks.client.map.MapManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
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
    private static final float ZOOM_FUDGE = 3.5f;

    private FtbAdminClaimOverlay() {}

    public static void drawLargeMap(
            GuiGraphics graphics,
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

    public static void drawMinimapHud(GuiGraphics graphics, int componentsHeight) {
        if (graphics == null || !AdminClaimMapBootstrap.overlaysEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        if (MapManager.getInstance().isEmpty() || MapDimension.getCurrent().isEmpty()) {
            return;
        }
        if (!Boolean.TRUE.equals(FTBChunksClientConfig.MINIMAP_ENABLED.get())
                || FTBChunksClientConfig.MINIMAP_VISIBILITY.get() == 0
                || !FTBChunksWorldConfig.shouldShowMinimap(player)) {
            return;
        }
        if (ClientAdminClaimCache.inDimension(mc.level.dimension()).isEmpty()) {
            return;
        }

        double guiScale = mc.getWindow().getGuiScale();
        int scaledWidth = mc.getWindow().getGuiScaledWidth();
        int scaledHeight = mc.getWindow().getGuiScaledHeight();
        float minimapScale;
        if (Boolean.TRUE.equals(FTBChunksClientConfig.MINIMAP_PROPORTIONAL.get())) {
            minimapScale = (float) (4.0 / guiScale);
            minimapScale = (float) (minimapScale * ((scaledWidth / 10f) / (minimapScale * 64f)
                    * FTBChunksClientConfig.MINIMAP_SCALE.get()));
        } else {
            minimapScale = (float) (FTBChunksClientConfig.MINIMAP_SCALE.get() * 4.0 / guiScale);
        }
        boolean rotationLocked = Boolean.TRUE.equals(FTBChunksClientConfig.MINIMAP_LOCKED_NORTH.get())
                || Boolean.TRUE.equals(FTBChunksClientConfig.SQUARE_MINIMAP.get());
        float rotation = (rotationLocked ? 180f : -player.getYRot()) % 360f;
        int size = (int) (64.0 * minimapScale);
        if (size <= 0) {
            return;
        }
        MinimapPosition position = FTBChunksClientConfig.MINIMAP_POSITION.get();
        int mapX = position.getX(scaledWidth, size);
        int mapY = position.getY(scaledHeight, size);
        int offsetX = FTBChunksClientConfig.MINIMAP_OFFSET_X.get();
        int offsetY = FTBChunksClientConfig.MINIMAP_OFFSET_Y.get();
        if (FTBChunksClientConfig.MINIMAP_POSITION_OFFSET_CONDITION.get().test(position)) {
            mapX += position.posX != 0 ? -offsetX : offsetX;
            mapY -= position.posY > 1 ? -offsetY : offsetY;
        }
        mapY += yAdjust(mapY, size, Math.max(0, componentsHeight), scaledHeight);

        float pixelsPerBlock = minimapScale * (FTBChunksClient.INSTANCE.getZoom() / ZOOM_FUDGE);
        graphics.flush();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(mapX + size / 2f, mapY + size / 2f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(rotation + 180f));
        pose.translate(-size / 2f, -size / 2f, 0);
        graphics.enableScissor(mapX, mapY, mapX + size, mapY + size);
        float half = size / 2f;
        for (AdminClaimSyncS2CPayload.Entry claim : ClientAdminClaimCache.inDimension(mc.level.dimension())) {
            int x0 = Math.round(half + (float) ((claim.blockMinX() - player.getX()) * pixelsPerBlock));
            int z0 = Math.round(half + (float) ((claim.blockMinZ() - player.getZ()) * pixelsPerBlock));
            int x1 = Math.round(half + (float) ((claim.blockMaxX() + 1 - player.getX()) * pixelsPerBlock));
            int z1 = Math.round(half + (float) ((claim.blockMaxZ() + 1 - player.getZ()) * pixelsPerBlock));
            fill(graphics, x0, z0, x1, z1, (claim.color() & 0x00FFFFFF) | FILL_ALPHA);
        }
        graphics.disableScissor();
        pose.popPose();
    }

    public static void addHover(List<Component> out, ResourceKey<Level> dimension, int blockX, int blockZ) {
        if (out == null || !AdminClaimMapBootstrap.overlaysEnabled() || dimension == null) {
            return;
        }
        for (AdminClaimSyncS2CPayload.Entry claim :
                ClientAdminClaimCache.coveringChunk(dimension.location(), blockX >> 4, blockZ >> 4)) {
            out.add(Component.literal(claim.id()));
        }
    }

    private static int yAdjust(int mapY, int size, int componentsHeight, int guiScaledHeight) {
        if (Boolean.TRUE.equals(FTBChunksClientConfig.TEXT_ABOVE_MINIMAP.get())) {
            int componentsY = mapY - componentsHeight;
            if (componentsY <= 0) {
                return -componentsY + 1;
            }
        } else {
            int renderY = mapY + size + componentsHeight;
            if (renderY >= guiScaledHeight) {
                return -componentsHeight - 1;
            }
        }
        return 0;
    }

    private static void fill(GuiGraphics graphics, int x0, int z0, int x1, int z1, int color) {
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
