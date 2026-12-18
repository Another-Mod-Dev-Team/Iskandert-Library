package net.unfamily.iskalib.machine;

import java.util.Objects;
import java.util.function.IntPredicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Blocks insert/extract on individual indices when {@code locked.test(index)} is true.
 * Used for machine slot-lock overlays (distinct from {@link RoleLockedResourceHandler}).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class IndexLockedResourceHandler implements IItemHandlerModifiable {
    private final IItemHandlerModifiable delegate;
    private final IntPredicate locked;

    public IndexLockedResourceHandler(IItemHandlerModifiable delegate, IntPredicate locked) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.locked = Objects.requireNonNull(locked, "locked");
    }

    public static IItemHandler wrap(IItemHandlerModifiable delegate, IntPredicate locked) {
        if (locked == null) {
            return delegate;
        }
        return new IndexLockedResourceHandler(delegate, locked);
    }

    private boolean isLocked(int index) {
        return locked.test(index);
    }

    @Override
    public int getSlots() {
        return delegate.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return delegate.getStackInSlot(slot);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        delegate.setStackInSlot(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (isLocked(slot)) {
            return stack;
        }
        return delegate.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (isLocked(slot)) {
            return ItemStack.EMPTY;
        }
        return delegate.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        // Must not advertise free space on locked indices (hoppers/pipes trust capacity).
        return isLocked(slot) ? 0 : delegate.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (isLocked(slot)) {
            return false;
        }
        return delegate.isItemValid(slot, stack);
    }
}
