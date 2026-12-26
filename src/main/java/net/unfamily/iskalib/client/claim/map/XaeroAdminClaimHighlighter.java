package net.unfamily.iskalib.client.claim.map;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;
import xaero.map.highlight.ChunkHighlighter;

import java.util.List;

public final class XaeroAdminClaimHighlighter extends ChunkHighlighter {
    public XaeroAdminClaimHighlighter() {
        super(true);
    }

    @Override
    public int calculateRegionHash(ResourceKey<Level> dimension, int regionX, int regionZ) {
        int hash = 1;
        for (AdminClaimSyncS2CPayload.Entry claim : ClientAdminClaimCache.inDimension(dimension)) {
            hash = 31 * hash + claim.id().hashCode();
        }
        return hash;
    }

    @Override
    public boolean regionHasHighlights(ResourceKey<Level> dimension, int regionX, int regionZ) {
        return !ClientAdminClaimCache.inDimension(dimension).isEmpty();
    }

    @Override
    public boolean chunkIsHighlit(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        return AdminClaimMapBootstrap.overlaysEnabled()
                && ClientAdminClaimCache.coveringChunk(dimension, chunkX, chunkZ) != null;
    }

    @Override
    protected int[] getColors(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        AdminClaimSyncS2CPayload.Entry claim = ClientAdminClaimCache.coveringChunk(dimension, chunkX, chunkZ);
        if (claim == null) {
            return null;
        }
        int fill = (claim.color() & 0x00FFFFFF) | 0x55000000;
        int[] colors = new int[5];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = fill;
        }
        return colors;
    }

    @Override
    public Component getChunkHighlightSubtleTooltip(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        AdminClaimSyncS2CPayload.Entry claim = ClientAdminClaimCache.coveringChunk(dimension, chunkX, chunkZ);
        return claim == null ? null : Component.literal(claim.id());
    }

    @Override
    public Component getChunkHighlightBluntTooltip(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        return getChunkHighlightSubtleTooltip(dimension, chunkX, chunkZ);
    }

    @Override
    public void addMinimapBlockHighlightTooltips(
            List<Component> list, ResourceKey<Level> dimension, int blockX, int blockY, int blockZ) {
        AdminClaimSyncS2CPayload.Entry claim = ClientAdminClaimCache.coveringChunk(dimension, blockX >> 4, blockZ >> 4);
        if (claim != null) {
            list.add(Component.literal(claim.id()));
        }
    }
}
