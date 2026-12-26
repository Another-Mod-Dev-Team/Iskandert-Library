package net.unfamily.iskalib.client.claim.map;

import dev.ftb.mods.ftbchunks.api.client.minimap.MinimapLayerRenderer;
import dev.ftb.mods.ftbchunks.api.client.minimap.MinimapRenderContext;
import dev.ftb.mods.ftbchunks.api.neoforge.FTBChunksClientEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.client.claim.ClientAdminClaimCache;
import net.unfamily.iskalib.network.AdminClaimSyncS2CPayload;
import org.joml.Matrix3x2fStack;

/**
 * Draws Library admin claims on the FTB Chunks minimap. Large-map polygon drawing
 * is not exposed by the FTB client API; waypoints/icons are not used as a substitute
 * for other mods' claims.
 */
public final class FtbChunksAdminClaimLayer implements MinimapLayerRenderer {
    private FtbChunksAdminClaimLayer() {}

    public static void install() {
        NeoForge.EVENT_BUS.addListener(FtbChunksAdminClaimLayer::onAddLayer);
    }

    private static void onAddLayer(FTBChunksClientEvent.AddMinimapLayer event) {
        event.getEventData().addLayer(
                Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "admin_claims"),
                new FtbChunksAdminClaimLayer());
    }

    @Override
    public boolean shouldExtract(MinimapRenderContext context) {
        return AdminClaimMapBootstrap.overlaysEnabled();
    }

    @Override
    public void extractLayer(GuiGraphicsExtractor graphics, Matrix3x2fStack pose, MinimapRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || context == null) {
            return;
        }
        Vec3 player = context.playerPos();
        int size = context.size();
        float scale = Math.max(0.01f, context.scale() * Math.max(0.01f, context.zoom()));
        int half = size / 2;
        for (AdminClaimSyncS2CPayload.Entry claim : ClientAdminClaimCache.inDimension(mc.level.dimension())) {
            int x0 = half + Math.round((claim.blockMinX() - (float) player.x) * scale);
            int z0 = half + Math.round((claim.blockMinZ() - (float) player.z) * scale);
            int x1 = half + Math.round((claim.blockMaxX() + 1 - (float) player.x) * scale);
            int z1 = half + Math.round((claim.blockMaxZ() + 1 - (float) player.z) * scale);
            int color = (claim.color() & 0x00FFFFFF) | 0x55000000;
            graphics.fill(Math.min(x0, x1), Math.min(z0, z1), Math.max(x0, x1), Math.max(z0, z1), color);
        }
    }
}
