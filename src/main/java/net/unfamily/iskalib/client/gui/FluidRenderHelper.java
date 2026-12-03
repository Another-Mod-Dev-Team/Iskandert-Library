package net.unfamily.iskalib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * GUI fluid fill — same approach as Colossal {@code FluidRenderHelper}: still sprite + tint,
 * tiled bottom-up with scissor clipping (not stretched).
 */
public final class FluidRenderHelper {
    private static final int TILE_SIZE = 16;

    private FluidRenderHelper() {}

    public static void drawFluidInTank(
            GuiGraphicsExtractor graphics, FluidStack fluidStack, int x, int y, int width, int height) {
        if (fluidStack.isEmpty() || fluidStack.getFluid() == Fluids.EMPTY || width <= 0 || height <= 0) {
            return;
        }
        Fluid fluid = fluidStack.getFluid();
        FluidModel model =
                Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
        TextureAtlasSprite sprite = model.stillMaterial().sprite();
        FluidTintSource tintSource = model.fluidTintSource();
        int tint = tintSource != null ? tintSource.color(fluid.defaultFluidState()) : 0xFFFFFF;
        int color = ARGB.color(255, (tint >> 16) & 0xFF, (tint >> 8) & 0xFF, tint & 0xFF);
        drawTiledSpriteBottomUp(graphics, sprite, x, y, width, height, color);
    }

    private static void drawTiledSpriteBottomUp(
            GuiGraphicsExtractor graphics,
            TextureAtlasSprite sprite,
            int x,
            int y,
            int width,
            int height,
            int color) {
        int remainingHeight = height;
        int tileBottom = y + height;
        while (remainingHeight > 0) {
            int tileH = Math.min(TILE_SIZE, remainingHeight);
            tileBottom -= tileH;
            for (int dx = 0; dx < width; dx += TILE_SIZE) {
                int tileW = Math.min(TILE_SIZE, width - dx);
                int tileX = x + dx;
                graphics.enableScissor(tileX, tileBottom, tileX + tileW, tileBottom + tileH);
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED, sprite, tileX, tileBottom, TILE_SIZE, TILE_SIZE, color);
                graphics.disableScissor();
            }
            remainingHeight -= tileH;
        }
    }
}
