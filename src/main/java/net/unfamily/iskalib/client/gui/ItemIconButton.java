package net.unfamily.iskalib.client.gui;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Vanilla/NeoForge {@link Button} with a centered item or texture icon, optional disabled overlay,
 * optional tint, and right-click / shift-click hooks for machine GUIs.
 */
public class ItemIconButton extends Button {
    private Supplier<ItemStack> itemIcon = () -> ItemStack.EMPTY;
    @Nullable
    private Identifier textureIcon;
    /** Optional dynamic overlay (e.g. redstone_gui.png for HIGH mode), drawn instead of the item when non-null. */
    @Nullable
    private Supplier<Identifier> overlayTexture;
    /** When true, the item icon is drawn first and the overlay texture is blit on top of it. */
    private boolean overlayOverItem;
    /**
     * Optional letter/label drawn when no item/texture icon is present (factory face overview).
     * Must use opaque ARGB via {@link GuiTextColors} when rendered.
     */
    @Nullable
    private Supplier<String> labelSupplier;
    private BooleanSupplier disabledOverlay = () -> false;
    /** When true, the item icon is drawn then washed with a grayscale multiply tint (no extra assets). */
    private BooleanSupplier itemGrayscale = () -> false;
    private IntSupplier tint = () -> 0;
    @Nullable
    private Supplier<Component> tooltipSupplier;
    @Nullable
    private Runnable onRightPress;
    /** Shift + left-click; when set, consumes the click instead of the normal onPress. */
    @Nullable
    private Runnable onShiftPress;
    @Nullable
    private Component lastTooltip;

    public ItemIconButton(int width, int height, OnPress onPress) {
        super(0, 0, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
    }

    /** Item icon drawn at 16×16 (scaled down when the button is smaller). */
    public ItemIconButton item(Supplier<ItemStack> icon) {
        this.itemIcon = icon;
        return this;
    }

    /** 16×16 texture icon; takes precedence over the item icon when non-null. */
    public ItemIconButton icon(Identifier texture) {
        this.textureIcon = texture;
        return this;
    }

    /**
     * Dynamic overlay texture. When the supplier returns non-null, that texture is drawn instead of
     * the item icon for this frame.
     */
    public ItemIconButton overlayTexture(Supplier<Identifier> overlay) {
        this.overlayTexture = overlay;
        return this;
    }

    /** Draw the item icon under {@link #overlayTexture} instead of replacing it. */
    public ItemIconButton overlayOverItem(boolean overlayOverItem) {
        this.overlayOverItem = overlayOverItem;
        return this;
    }

    /** Letter/label shown when the item icon is empty (e.g. U/D/F/B/L/R on factory face overview). */
    public ItemIconButton label(Supplier<String> label) {
        this.labelSupplier = label;
        return this;
    }

    /** Draws the shared disabled overlay over the icon while the supplier is true. */
    public ItemIconButton disabledOverlay(BooleanSupplier overlay) {
        this.disabledOverlay = overlay;
        return this;
    }

    /**
     * After drawing the item icon, applies a luminance-style gray wash so the item reads as
     * black-and-white without a second texture.
     */
    public ItemIconButton itemGrayscale(BooleanSupplier grayscale) {
        this.itemGrayscale = grayscale;
        return this;
    }

    /** RGB tint (0 = none) blended over the inner button face. */
    public ItemIconButton tint(IntSupplier tint) {
        this.tint = tint;
        return this;
    }

    public ItemIconButton tooltip(Supplier<Component> tooltip) {
        this.tooltipSupplier = tooltip;
        return this;
    }

    public ItemIconButton onRightPress(Runnable action) {
        this.onRightPress = action;
        return this;
    }

    public ItemIconButton onShiftPress(Runnable action) {
        this.onShiftPress = action;
        return this;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (active && visible && isMouseOver(event.x(), event.y())) {
            if (event.button() == 1) {
                playDownSound(net.minecraft.client.Minecraft.getInstance().getSoundManager());
                if (onRightPress != null) {
                    onRightPress.run();
                } else {
                    onPress.onPress(this);
                }
                return true;
            }
            if (event.button() == 0
                    && onShiftPress != null
                    && net.minecraft.client.Minecraft.getInstance().hasShiftDown()) {
                playDownSound(net.minecraft.client.Minecraft.getInstance().getSoundManager());
                onShiftPress.run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void refreshTooltip() {
        if (tooltipSupplier == null) {
            return;
        }
        Component current = tooltipSupplier.get();
        if (!current.equals(lastTooltip)) {
            lastTooltip = current;
            setTooltip(Tooltip.create(current));
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        refreshTooltip();
        extractDefaultSprite(graphics);

        int rgb = tint.getAsInt();
        if (rgb != 0) {
            graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1,
                    0x90000000 | (rgb & 0xFFFFFF));
        }

        int iconSize = Math.min(16, Math.min(getWidth(), getHeight()) - 2);
        int ix = getX() + (getWidth() - iconSize) / 2;
        int iy = getY() + (getHeight() - iconSize) / 2;
        boolean drewIcon = false;
        Identifier overlay = overlayTexture != null ? overlayTexture.get() : null;
        boolean drawItem = overlay == null || overlayOverItem;
        if (drawItem && textureIcon == null) {
            ItemStack stack = itemIcon.get();
            if (!stack.isEmpty()) {
                graphics.pose().pushMatrix();
                graphics.pose().translate(ix, iy);
                float scale = iconSize / 16.0F;
                graphics.pose().scale(scale, scale);
                graphics.item(stack, 0, 0);
                if (itemGrayscale.getAsBoolean()) {
                    graphics.fill(0, 0, 16, 16, 0xA0A8A8A8);
                    graphics.fill(0, 0, 16, 16, 0x50909090);
                }
                graphics.pose().popMatrix();
                drewIcon = true;
            }
        }
        if (overlay != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, overlay, ix, iy, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize);
            drewIcon = true;
        } else if (textureIcon != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, textureIcon, ix, iy, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize);
            drewIcon = true;
        }
        if (!drewIcon && labelSupplier != null) {
            String label = labelSupplier.get();
            if (label != null && !label.isEmpty()) {
                var font = net.minecraft.client.Minecraft.getInstance().font;
                int tw = font.width(label);
                graphics.text(
                        font,
                        Component.literal(label),
                        getX() + (getWidth() - tw) / 2,
                        getY() + (getHeight() - 8) / 2,
                        GuiTextColors.TITLE,
                        false);
            }
        }
        if (disabledOverlay.getAsBoolean()) {
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    MachineGuiTextures.DISABLED,
                    ix,
                    iy,
                    0.0F,
                    0.0F,
                    iconSize,
                    iconSize,
                    iconSize,
                    iconSize);
        }
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
