package net.unfamily.iskalib.machine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Capability-facing wrapper that applies {@link SlotRole} insert/extract locks for automation
 * (pipes, hoppers, push/pull). Raw {@link MachineStorage} handlers stay unrestricted so the
 * machine's own process loop can still move items into output slots.
 *
 * <ul>
 *   <li>{@link SlotRole#INPUT} — insert OK, extract blocked (player GUI uses the raw handler)
 *   <li>{@link SlotRole#OUTPUT} — extract OK, insert blocked for everyone via capability / GUI
 *   <li>{@link SlotRole#BOTH} — no wrap
 * </ul>
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class RoleLockedResourceHandler implements IItemHandlerModifiable {
    private final IItemHandlerModifiable delegate;
    private final boolean allowInsert;
    private final boolean allowExtract;

    public RoleLockedResourceHandler(IItemHandlerModifiable delegate, boolean allowInsert, boolean allowExtract) {
        this.delegate = delegate;
        this.allowInsert = allowInsert;
        this.allowExtract = allowExtract;
    }

    /** Wrap for side/capability exposure according to slot-block role. */
    public static IItemHandler forAutomation(IItemHandlerModifiable delegate, SlotRole role) {
        return switch (role) {
            case INPUT -> new RoleLockedResourceHandler(delegate, true, false);
            case OUTPUT -> new RoleLockedResourceHandler(delegate, false, true);
            case BOTH -> delegate;
        };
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
        if (!allowInsert) {
            return stack;
        }
        return delegate.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!allowExtract) {
            return ItemStack.EMPTY;
        }
        return delegate.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        // Output / extract-locked slots must not advertise free space: extract-first pipes can
        // void on failed insert when capacity is misreported.
        return allowInsert ? delegate.getSlotLimit(slot) : 0;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return allowInsert && delegate.isItemValid(slot, stack);
    }
}
