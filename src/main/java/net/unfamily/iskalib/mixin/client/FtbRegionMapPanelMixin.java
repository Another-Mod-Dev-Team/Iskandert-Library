package net.unfamily.iskalib.mixin.client;

import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbchunks.client.gui.LargeMapScreen;
import dev.ftb.mods.ftbchunks.client.gui.RegionMapPanel;
import net.minecraft.client.gui.GuiGraphics;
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
    LargeMapScreen largeMap;
    @Shadow
    int regionMinX;
    @Shadow
    int regionMinZ;
    @Shadow
    int blockX;
    @Shadow
    int blockZ;

    @Inject(
            method = "draw(Lnet/minecraft/client/gui/GuiGraphics;Ldev/ftb/mods/ftblibrary/ui/Theme;IIII)V",
            at = @At("TAIL"),
            remap = false)
    private void iskaLib$drawAdminClaims(
            GuiGraphics graphics, Theme theme, int x, int y, int w, int h, CallbackInfo ci) {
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
                largeMap.getRegionTileSize(),
                largeMap.currentDimension());
    }

    @Inject(method = "addMouseOverText", at = @At("TAIL"), remap = false)
    private void iskaLib$hoverAdminClaims(TooltipList list, CallbackInfo ci) {
        if (list == null) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        FtbAdminClaimOverlay.addHover(lines, largeMap.currentDimension(), blockX, blockZ);
        for (Component line : lines) {
            list.add(line);
        }
    }
}
