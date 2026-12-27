package net.unfamily.iskalib.mixin.client;

import dev.ftb.mods.ftbchunks.client.FTBChunksClient;
import dev.ftb.mods.ftbchunks.client.map.MapDimension;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.unfamily.iskalib.client.claim.map.FtbAdminClaimOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FTBChunksClient.class, remap = false)
public abstract class FtbChunksClientMinimapMixin {
    @Shadow
    private int getMinimapComponentsTotalHeight(
            Minecraft mc, MapDimension dim, double playerX, double playerY, double playerZ) {
        throw new AssertionError();
    }

    @Inject(
            method = "renderHud(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("TAIL"),
            remap = false)
    private void iskaLib$drawAdminClaims(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        int componentsHeight = 0;
        if (mc.player != null) {
            MapDimension dim = MapDimension.getCurrent().orElse(null);
            if (dim != null) {
                componentsHeight = getMinimapComponentsTotalHeight(
                        mc, dim, mc.player.getX(), mc.player.getY(), mc.player.getZ());
            }
        }
        FtbAdminClaimOverlay.drawMinimapHud(graphics, componentsHeight);
    }
}
