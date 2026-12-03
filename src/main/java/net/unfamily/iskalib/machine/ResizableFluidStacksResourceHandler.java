package net.unfamily.iskalib.machine;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

/**
 * Fluid (or gas) tank handler with runtime capacity updates for module bonuses.
 *
 * @apiNote <strong>DO NOT USE from public mods yet.</strong> Incomplete machine engine — contracts
 *     may still change (breaking). Private WIP consumers only until the Library marks this ready.
 */
public class ResizableFluidStacksResourceHandler extends FluidStacksResourceHandler {
    public ResizableFluidStacksResourceHandler(int size, int capacity) {
        super(size, capacity);
    }

    public void setCapacity(int newCapacity) {
        TransferPreconditions.checkNonNegative(newCapacity);
        this.capacity = newCapacity;
    }

    public int capacity() {
        return capacity;
    }
}
