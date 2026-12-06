package net.unfamily.iskalib.machine;

import net.minecraft.core.NonNullList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

/**
 * Fluid (or gas) tank handler with runtime capacity updates for module bonuses, and size alignment
 * after NBT load (same deserialize trap as items — see {@link ResizableItemStacksResourceHandler}).
 *
 * @apiNote <strong>DO NOT USE from public mods yet.</strong> Incomplete machine engine — contracts
 *     may still change (breaking). Private WIP consumers only until the Library marks this ready.
 */
public class ResizableFluidStacksResourceHandler extends FluidStacksResourceHandler {
    public ResizableFluidStacksResourceHandler(int size, int capacity) {
        super(size, capacity);
    }

    /**
     * Updates per-tank capacity. When shrinking below current amount, excess fluid is destroyed
     * (same policy as {@link ResizableEnergyHandler#setCapacity(int)} for FE).
     */
    public void setCapacity(int newCapacity) {
        TransferPreconditions.checkNonNegative(newCapacity);
        this.capacity = newCapacity;
        for (int i = 0; i < size(); i++) {
            FluidResource resource = getResource(i);
            int amount = getAmountAsInt(i);
            if (resource.isEmpty() || amount <= newCapacity) {
                continue;
            }
            if (newCapacity <= 0) {
                set(i, FluidResource.EMPTY, 0);
            } else {
                set(i, resource, newCapacity);
            }
        }
    }

    public int capacity() {
        return capacity;
    }

    /**
     * Grow (pad empty) or shrink (drop trailing tanks) so {@link #size()} matches {@code layoutSize}.
     */
    public void alignToSize(int layoutSize) {
        if (layoutSize <= 0 || size() == layoutSize) {
            return;
        }
        NonNullList<FluidStack> current = copyToList();
        NonNullList<FluidStack> aligned = NonNullList.withSize(layoutSize, FluidStack.EMPTY);
        int copy = Math.min(current.size(), layoutSize);
        for (int i = 0; i < copy; i++) {
            FluidStack stack = current.get(i);
            aligned.set(i, stack.isEmpty() ? FluidStack.EMPTY : stack.copy());
        }
        setStacks(aligned);
    }
}
