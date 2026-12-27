package net.unfamily.iskalib.client.claim.map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;

/**
 * Xaero chunk-highlight colors. The map buffer stores alpha in the low byte:
 * {@code (B << 24) | (G << 16) | (R << 8) | A}. Minecraft ARGB must be packed
 * that way or most fills become fully transparent.
 */
public final class XaeroClaimHighlight {
    public static final int FILL_ALPHA = 0x55;
    public static final int BORDER_ALPHA = 0xCC;

    private XaeroClaimHighlight() {}

    public static int pack(int argb, int alpha) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return (b << 24) | (g << 16) | (r << 8) | (alpha & 0xFF);
    }

    /**
     * Five colors: fill, then north / east / south / west edges.
     * A side uses the border alpha when the neighboring chunk is not the same claim.
     */
    public static int[] colors(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        AdminClaimSyncS2CPayload.Entry claim = ClientAdminClaimCache.coveringChunk(dimension, chunkX, chunkZ);
        if (claim == null) {
            return null;
        }
        int fill = pack(claim.color(), FILL_ALPHA);
        int border = pack(claim.color(), BORDER_ALPHA);
        int[] colors = new int[5];
        colors[0] = fill;
        colors[1] = sameClaim(dimension, chunkX, chunkZ - 1, claim) ? fill : border;
        colors[2] = sameClaim(dimension, chunkX + 1, chunkZ, claim) ? fill : border;
        colors[3] = sameClaim(dimension, chunkX, chunkZ + 1, claim) ? fill : border;
        colors[4] = sameClaim(dimension, chunkX - 1, chunkZ, claim) ? fill : border;
        return colors;
    }

    private static boolean sameClaim(
            ResourceKey<Level> dimension, int chunkX, int chunkZ, AdminClaimSyncS2CPayload.Entry claim) {
        AdminClaimSyncS2CPayload.Entry neighbor = ClientAdminClaimCache.coveringChunk(dimension, chunkX, chunkZ);
        return neighbor != null && claim.id().equals(neighbor.id());
    }
}
