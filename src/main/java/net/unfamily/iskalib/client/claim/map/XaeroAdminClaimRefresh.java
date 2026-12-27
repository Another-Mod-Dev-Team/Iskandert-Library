package net.unfamily.iskalib.client.claim.map;

import net.neoforged.fml.ModList;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import xaero.common.XaeroMinimapSession;
import xaero.common.minimap.highlight.DimensionHighlighterHandler;
import xaero.map.MapProcessor;
import xaero.map.WorldMapSession;
import xaero.map.world.MapDimension;
import xaero.map.world.MapWorld;

/**
 * Xaero caches region highlight hashes. After a claim sync the cache must be
 * cleared or overlays stay empty on regions that were hashed too early.
 */
public final class XaeroAdminClaimRefresh {
    private XaeroAdminClaimRefresh() {}

    public static void install() {
        ClientAdminClaimCache.addListener(XaeroAdminClaimRefresh::refresh);
    }

    public static void refresh() {
        if (!AdminClaimMapBootstrap.overlaysEnabled()) {
            return;
        }
        if (ModList.get().isLoaded("xaeroworldmap")) {
            refreshWorldMap();
        }
        if (ModList.get().isLoaded("xaerominimap")) {
            refreshMinimap();
        }
    }

    private static void refreshWorldMap() {
        try {
            WorldMapSession session = WorldMapSession.getCurrentSession();
            if (session == null || !session.isUsable()) {
                return;
            }
            MapProcessor processor = session.getMapProcessor();
            if (processor == null || !processor.isMapWorldUsable()) {
                return;
            }
            MapWorld world = processor.getMapWorld();
            if (world == null) {
                return;
            }
            for (MapDimension dimension : world.getDimensionsList()) {
                if (dimension == null) {
                    continue;
                }
                if (dimension.getHighlightHandler() != null) {
                    dimension.getHighlightHandler().clearCachedHashes();
                }
                dimension.onClearCachedHighlightHashes();
            }
        } catch (Throwable t) {
            IskaLib.LOGGER.debug("Xaero world map admin claim refresh failed: {}", t.getMessage());
        }
    }

    private static void refreshMinimap() {
        try {
            XaeroMinimapSession session = XaeroMinimapSession.getCurrentSession();
            if (session == null || session.getMinimapProcessor() == null) {
                return;
            }
            if (session.getMinimapProcessor().getMinimapWriter() == null) {
                return;
            }
            DimensionHighlighterHandler handler =
                    session.getMinimapProcessor().getMinimapWriter().getDimensionHighlightHandler();
            if (handler != null) {
                handler.requestRefresh();
            }
        } catch (Throwable t) {
            IskaLib.LOGGER.debug("Xaero minimap admin claim refresh failed: {}", t.getMessage());
        }
    }
}
