package net.unfamily.iskalib.machine;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Item handler that can realign its stack list size to the live {@link MachineLayout} after NBT
 * load. Legacy {@code ItemStackHandler#deserializeNBT} writes only the saved slot count into the
 * backing list view, so without this step a machine created under a smaller layout can keep a
 * truncated handler forever (GUI / automation "lose" higher parallel lanes).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public class ResizableItemStacksResourceHandler extends ItemStackHandler {
    public ResizableItemStacksResourceHandler(int size) {
        super(size);
    }

    public ResizableItemStacksResourceHandler(NonNullList<ItemStack> stacks) {
        super(stacks);
    }

    /**
     * Grow (pad empty) or shrink (drop trailing slots) so {@link #getSlots()} matches
     * {@code layoutSize}. No-op when already aligned.
     */
    public void alignToSize(int layoutSize) {
        if (layoutSize <= 0 || getSlots() == layoutSize) {
            return;
        }
        NonNullList<ItemStack> aligned = NonNullList.withSize(layoutSize, ItemStack.EMPTY);
        int copy = Math.min(getSlots(), layoutSize);
        for (int i = 0; i < copy; i++) {
            ItemStack stack = getStackInSlot(i);
            aligned.set(i, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        this.stacks = aligned;
    }

    @Override
    protected void onContentsChanged(int slot) {
        // Subclasses override with (slot); the 26.1.2 signature (slot, previous) is not available here.
    }
}
