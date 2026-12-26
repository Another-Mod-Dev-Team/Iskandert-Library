package net.unfamily.iskalib.client.claim.map;

import net.unfamily.iskalib.IskaLib;

/**
 * FTB Chunks 1.21.1 exposes minimap info lines and map icons, not a minimap layer
 * or large-map polygon API. Waypoints/icons are not used as a substitute.
 * JourneyMap and Xaero still draw Library admin claims on this Minecraft line.
 */
public final class FtbChunksAdminClaimLayer {
    private FtbChunksAdminClaimLayer() {}

    public static void install() {
        IskaLib.LOGGER.debug(
                "FTB Chunks 1.21.1 has no minimap layer API; admin claims are not drawn on FTB maps");
    }
}
