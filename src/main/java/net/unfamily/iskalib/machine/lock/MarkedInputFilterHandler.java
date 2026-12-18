package net.unfamily.iskalib.machine.lock;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.IntPredicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Rejects automation inserts into input indices when the stack fails the mark predicate.
 * Wraps the delegate with {@link RangedWrapper} per allowed slot so hoppers see a target only
 * when the mark accepts them.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class MarkedInputFilterHandler implements IItemHandlerModifiable {
    private final IItemHandlerModifiable delegate;
    private final IntPredicate inputIndex;
    private final BiPredicate<Integer, ItemStack> accepts;

    public MarkedInputFilterHandler(
            IItemHandlerModifiable delegate,
            IntPredicate inputIndex,
            BiPredicate<Integer, ItemStack> accepts) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.inputIndex = Objects.requireNonNull(inputIndex, "inputIndex");
        this.accepts = Objects.requireNonNull(accepts, "accepts");
    }

    public static IItemHandler wrap(
            IItemHandlerModifiable delegate,
            IntPredicate inputIndex,
            BiPredicate<Integer, ItemStack> accepts) {
        if (delegate == null || inputIndex == null || accepts == null) {
            return delegate;
        }
        return new MarkedInputFilterHandler(delegate, inputIndex, accepts);
    }

    private boolean allows(int index, ItemStack stack) {
        if (!inputIndex.test(index)) {
            return true;
        }
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return accepts.test(index, stack.copyWithCount(1));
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
        if (!allows(slot, stack)) {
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
        if (inputIndex.test(slot)) {
            // Marked inputs advertise capacity 0 to hopper sweeps that probe limits directly.
            return delegate.getSlotLimit(slot) == 0 ? 0 : 0;
        }
        return delegate.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return allows(slot, stack) && delegate.isItemValid(slot, stack);
    }
}
