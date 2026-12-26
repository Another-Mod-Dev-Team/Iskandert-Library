package net.unfamily.iskalib.mixin.client;

import net.unfamily.iskalib.client.claim.map.AdminClaimMapBootstrap;
import net.unfamily.iskalib.client.claim.map.XaeroAdminClaimHighlighter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.map.highlight.HighlighterRegistry;

@Mixin(value = HighlighterRegistry.class, remap = false)
public class XaeroWorldMapHighlighterMixin {
    @Inject(method = "end", at = @At("HEAD"), remap = false)
    private void iskaLib$registerAdminClaims(CallbackInfo ci) {
        if (AdminClaimMapBootstrap.overlaysEnabled()) {
            ((HighlighterRegistry) (Object) this).register(new XaeroAdminClaimHighlighter());
        }
    }
}
