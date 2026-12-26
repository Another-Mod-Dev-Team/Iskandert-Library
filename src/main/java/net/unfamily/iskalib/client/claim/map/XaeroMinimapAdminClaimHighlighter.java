package net.unfamily.iskalib.client.claim.map;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;
import xaero.common.minimap.highlight.ChunkHighlighter;
import xaero.hud.minimap.info.render.compile.InfoDisplayCompiler;

public final class XaeroMinimapAdminClaimHighlighter extends ChunkHighlighter {
    public XaeroMinimapAdminClaimHighlighter() {
        super(true);
    }

    @Override
    public boolean regionHasHighlights(ResourceKey<Level> dimension, int regionX, int regionZ) {
        return AdminClaimMapBootstrap.overlaysEnabled()
                && ClientAdminClaimCache.regionHasClaim(dimension, regionX, regionZ, 8);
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
    public void addChunkHighlightTooltips(
            InfoDisplayCompiler compiler, ResourceKey<Level> dimension, int chunkX, int chunkZ, int y) {
        AdminClaimSyncS2CPayload.Entry claim = ClientAdminClaimCache.coveringChunk(dimension, chunkX, chunkZ);
        if (claim != null) {
            compiler.addLine(Component.literal(claim.id()));
        }
    }
}
