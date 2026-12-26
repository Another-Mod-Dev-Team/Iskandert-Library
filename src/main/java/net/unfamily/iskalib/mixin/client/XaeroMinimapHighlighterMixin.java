package net.unfamily.iskalib.mixin.client;

import net.unfamily.iskalib.client.claim.map.AdminClaimMapBootstrap;
import net.unfamily.iskalib.client.claim.map.XaeroMinimapAdminClaimHighlighter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xaero.common.minimap.highlight.HighlighterRegistry;

@Mixin(value = HighlighterRegistry.class, remap = false)
public class XaeroMinimapHighlighterMixin {
    @Inject(method = "end", at = @At("HEAD"), remap = false)
    private void iskaLib$registerAdminClaims(CallbackInfo ci) {
        if (AdminClaimMapBootstrap.overlaysEnabled()) {
            ((HighlighterRegistry) (Object) this).register(new XaeroMinimapAdminClaimHighlighter());
        }
    }
}
