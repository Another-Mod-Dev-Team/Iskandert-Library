package net.unfamily.iskalib.client.claim.map;

import dev.ftb.mods.ftbchunks.api.client.minimap.MinimapLayerRenderer;
import dev.ftb.mods.ftbchunks.api.client.minimap.MinimapRenderContext;
import dev.ftb.mods.ftbchunks.api.neoforge.FTBChunksClientEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.NeoForge;
import net.unfamily.iskalib.IskaLib;
import org.joml.Matrix3x2fStack;

/**
 * Draws Library admin claims on the FTB Chunks minimap. Pose matches the terrain
 * layer: origin is the minimap centre, then rotation plus a shift to the top-left.
 * Large-map drawing is a mixin on {@code RegionMapPanel}.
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
    public void extractLayer(GuiGraphicsExtractor graphics, Matrix3x2fStack poseStack, MinimapRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ctx == null || poseStack == null || graphics == null) {
            return;
        }
        int size = ctx.size();
        poseStack.pushMatrix();
        poseStack.rotate(ctx.rotation() + Mth.PI);
        poseStack.translate(-size / 2f, -size / 2f);
        // Scissor is pose-transformed on 26.1.2; clip in minimap-local space.
        graphics.enableScissor(0, 0, size, size);
        FtbAdminClaimOverlay.drawMinimap(
                graphics,
                size,
                ctx.scale() * ctx.zoom(),
                ctx.playerPos().x,
                ctx.playerPos().z,
                mc.level.dimension());
        graphics.disableScissor();
        poseStack.popMatrix();
    }
}
