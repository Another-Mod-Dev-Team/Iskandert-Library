package net.unfamily.iskalib.machine;

import java.util.Objects;
import java.util.function.BiPredicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Rejects automation inserts (and advertises zero capacity) when {@code allowsInsert} is false for
 * that index + stack. Applied per slot-block in {@link MachineSideAccess} so hoppers/pipes see
 * the same validity as Pattern-Crafter-style {@code isItemValid} filters.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class InsertFilterResourceHandler implements IItemHandlerModifiable {
    private final IItemHandlerModifiable delegate;
    private final BiPredicate<Integer, ItemStack> allowsInsert;

    public InsertFilterResourceHandler(
            IItemHandlerModifiable delegate, BiPredicate<Integer, ItemStack> allowsInsert) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.allowsInsert = Objects.requireNonNull(allowsInsert, "allowsInsert");
    }

    public static IItemHandler wrap(
            IItemHandlerModifiable delegate, BiPredicate<Integer, ItemStack> allowsInsert) {
        if (delegate == null || allowsInsert == null) {
            return delegate;
        }
        return new InsertFilterResourceHandler(delegate, allowsInsert);
    }

    private boolean allows(int index, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return true;
        }
        return allowsInsert.test(index, stack);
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
        if (stack == null || stack.isEmpty()) {
            return stack;
        }
        if (!allows(slot, stack.copyWithCount(1))) {
            return stack;
        }
        return delegate.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return delegate.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return delegate.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return allows(slot, stack.copyWithCount(1)) && delegate.isItemValid(slot, stack);
    }
}
