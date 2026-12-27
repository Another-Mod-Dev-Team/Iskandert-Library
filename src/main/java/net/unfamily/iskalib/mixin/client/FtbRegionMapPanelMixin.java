package net.unfamily.iskalib.mixin.client;

import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbchunks.client.gui.map.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.gui.map.RegionMapPanel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.unfamily.iskalib.client.claim.map.FtbAdminClaimOverlay;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = RegionMapPanel.class, remap = false)
public abstract class FtbRegionMapPanelMixin {
    @Shadow
    @Final
    LargeMapScreen largeMapScreen;
    @Shadow
    int regionMinX;
    @Shadow
    int regionMinZ;
    @Shadow
    int blockX;
    @Shadow
    int blockZ;

    @Inject(
            method = "draw(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ldev/ftb/mods/ftblibrary/client/gui/theme/Theme;IIII)V",
            at = @At("TAIL"),
            remap = false)
    private void iskaLib$drawAdminClaims(
            GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
        RegionMapPanel panel = (RegionMapPanel) (Object) this;
        FtbAdminClaimOverlay.drawLargeMap(
                graphics,
                x,
                y,
                w,
                h,
                panel.getScrollX(),
                panel.getScrollY(),
                regionMinX,
                regionMinZ,
                largeMapScreen.getRegionTileSize(),
                largeMapScreen.currentDimension());
    }

    @Inject(method = "addMouseOverText", at = @At("TAIL"), remap = false)
    private void iskaLib$hoverAdminClaims(TooltipList list, CallbackInfo ci) {
        if (list == null) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        FtbAdminClaimOverlay.addHover(lines, largeMapScreen.currentDimension(), blockX, blockZ);
        for (Component line : lines) {
            list.add(line);
        }
    }
}
