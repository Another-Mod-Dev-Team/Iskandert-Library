package net.unfamily.iskalib.client.claim.map;

import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.model.MapPolygon;
import journeymap.api.v2.client.model.ShapeProperties;
import net.minecraft.core.BlockPos;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;

/**
 * JourneyMap polygons for Library admin claims only.
 */
public final class JourneyMapAdminClaimOverlays {
    private static IClientAPI api;

    private JourneyMapAdminClaimOverlays() {}

    public static void install() {
        ClientAdminClaimCache.addListener(JourneyMapAdminClaimOverlays::refresh);
    }

    public static void bind(IClientAPI clientApi) {
        api = clientApi;
        refresh();
    }

    public static void refresh() {
        if (api == null || !AdminClaimMapBootstrap.overlaysEnabled()) {
            return;
        }
        try {
            api.removeAll(IskaLib.MOD_ID);
            for (AdminClaimSyncS2CPayload.Entry claim : ClientAdminClaimCache.all()) {
                int x0 = claim.blockMinX();
                int z0 = claim.blockMinZ();
                int x1 = claim.blockMaxX() + 1;
                int z1 = claim.blockMaxZ() + 1;
                MapPolygon polygon = new MapPolygon(
                        new BlockPos(x0, 64, z1),
                        new BlockPos(x1, 64, z1),
                        new BlockPos(x1, 64, z0),
                        new BlockPos(x0, 64, z0));
                int color = claim.color();
                ShapeProperties props = new ShapeProperties()
                        .setFillColor(color)
                        .setFillOpacity(0.25f)
                        .setStrokeColor(color)
                        .setStrokeOpacity(0.8f)
                        .setStrokeWidth(2);
                PolygonOverlay overlay = new PolygonOverlay(
                        IskaLib.MOD_ID,
                        ClientAdminClaimCache.dimensionKey(claim.dimension()),
                        props,
                        polygon);
                overlay.setTitle(claim.id());
                overlay.setOverlayGroupName("iska_lib_admin_claims");
                api.show(overlay);
            }
        } catch (Throwable t) {
            IskaLib.LOGGER.debug("JourneyMap admin claim refresh failed: {}", t.getMessage());
        }
    }
}
