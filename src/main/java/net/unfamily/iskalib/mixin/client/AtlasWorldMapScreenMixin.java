package net.unfamily.iskalib.mixin.client;

import dev.tysontheember.embersatlas.client.claims.ClaimsLink;
import dev.tysontheember.embersatlas.client.worldmap.WorldMapScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.unfamily.iskalib.client.claim.map.AtlasAdminClaimOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldMapScreen.class, remap = false)
public abstract class AtlasWorldMapScreenMixin {
    @Shadow
    private static double camX;
    @Shadow
    private static double camZ;
    @Shadow
    private static float zoom;
    @Shadow
    private static Identifier viewDimension;

    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/tysontheember/embersatlas/client/claims/ClaimsLink;active()Z"),
            remap = false)
    private boolean iskaLib$emberOrAdminClaims() {
        return ClaimsLink.active() || AtlasAdminClaimOverlay.hasClaims(viewDimension);
    }

    @Inject(
            method = "drawClaims(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("TAIL"),
            remap = false)
    private void iskaLib$drawAdminClaims(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        AtlasAdminClaimOverlay.drawWorldMap(graphics, screen.width, screen.height, zoom, camX, camZ, viewDimension);
    }
}
