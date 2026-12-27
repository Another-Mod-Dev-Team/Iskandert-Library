package net.unfamily.iskalib.client.claim.map;

/**
 * FTB Chunks 1.21.1 has no minimap layer API. Large-map and minimap overlays are
 * applied by mixins on {@code RegionMapPanel} and {@code FTBChunksClient.renderHud}.
 */
public final class FtbChunksAdminClaimLayer {
    private FtbChunksAdminClaimLayer() {}

    public static void install() {
        // Mixins draw the overlays when FTB Chunks is present.
    }
}
