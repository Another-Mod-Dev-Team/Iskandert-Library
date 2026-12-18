package net.unfamily.iskalib.machine;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * Item handler that can realign its stack list size to the live {@link MachineLayout} after NBT
 * load. NeoForge {@code StacksResourceHandler.deserialize} replaces {@code stacks} with the saved
 * length, so without this step a machine created under a smaller layout keeps a truncated handler
 * forever (GUI / automation “lose” higher parallel lanes).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public class ResizableItemStacksResourceHandler extends ItemStacksResourceHandler {
    public ResizableItemStacksResourceHandler(int size) {
        super(size);
    }

    public ResizableItemStacksResourceHandler(NonNullList<ItemStack> stacks) {
        super(stacks);
    }

    /**
     * Grow (pad empty) or shrink (drop trailing slots) so {@link #size()} matches {@code layoutSize}.
     * No-op when already aligned.
     */
    public void alignToSize(int layoutSize) {
        if (layoutSize <= 0 || size() == layoutSize) {
            return;
        }
        NonNullList<ItemStack> current = copyToList();
        NonNullList<ItemStack> aligned = NonNullList.withSize(layoutSize, ItemStack.EMPTY);
        int copy = Math.min(current.size(), layoutSize);
        for (int i = 0; i < copy; i++) {
            ItemStack stack = current.get(i);
            aligned.set(i, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        setStacks(aligned);
    }
}
