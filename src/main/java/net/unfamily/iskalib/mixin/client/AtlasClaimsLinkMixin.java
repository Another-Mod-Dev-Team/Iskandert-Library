package net.unfamily.iskalib.mixin.client;

import dev.tysontheember.embersatlas.client.claims.ClaimsLink;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.unfamily.iskalib.client.claim.map.AtlasAdminClaimOverlay;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = ClaimsLink.class, remap = false)
public abstract class AtlasClaimsLinkMixin {
    @Inject(
            method = "draw(Lorg/joml/Matrix4f;Lnet/minecraft/resources/ResourceLocation;DDDDFZ)V",
            at = @At("RETURN"),
            remap = false)
    private static void iskaLib$drawAdminClaims(
            Matrix4f matrix,
            ResourceLocation dimension,
            double camX,
            double camZ,
            double halfW,
            double halfH,
            float blocksPerPixel,
            boolean target,
            CallbackInfo ci) {
        // World map draws from WorldMapScreen.drawClaims; this path is the minimap target.
        if (target) {
            AtlasAdminClaimOverlay.draw(matrix, dimension, camX, camZ, halfW, halfH, blocksPerPixel, true);
        }
    }

    @Inject(
            method = "hover(Lnet/minecraft/resources/ResourceLocation;II)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false)
    private static void iskaLib$hoverAdminClaims(
            ResourceLocation dimension,
            int chunkX,
            int chunkZ,
            CallbackInfoReturnable<List<Component>> cir) {
        List<Component> extra = AtlasAdminClaimOverlay.hover(dimension, chunkX, chunkZ);
        if (extra.isEmpty()) {
            return;
        }
        List<Component> merged = new ArrayList<>();
        List<Component> original = cir.getReturnValue();
        if (original != null && !original.isEmpty()) {
            merged.addAll(original);
        }
        merged.addAll(extra);
        cir.setReturnValue(merged);
    }
}
