package net.unfamily.iskalib.machine.lock;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.IntPredicate;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Rejects automation inserts into fluid indices when the fluid fails the mark predicate.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class MarkedFluidFilterHandler implements IFluidHandler {
    private final IFluidHandler delegate;
    private final IntPredicate inputIndex;
    private final BiPredicate<Integer, FluidStack> accepts;

    public MarkedFluidFilterHandler(
            IFluidHandler delegate,
            IntPredicate inputIndex,
            BiPredicate<Integer, FluidStack> accepts) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.inputIndex = Objects.requireNonNull(inputIndex, "inputIndex");
        this.accepts = Objects.requireNonNull(accepts, "accepts");
    }

    public static IFluidHandler wrap(
            IFluidHandler delegate,
            IntPredicate inputIndex,
            BiPredicate<Integer, FluidStack> accepts) {
        if (delegate == null || inputIndex == null || accepts == null) {
            return delegate;
        }
        return new MarkedFluidFilterHandler(delegate, inputIndex, accepts);
    }

    private boolean allows(int index, FluidStack resource) {
        if (!inputIndex.test(index)) {
            return true;
        }
        if (resource == null || resource.isEmpty()) {
            return false;
        }
        return accepts.test(index, resource.copyWithAmount(1));
    }

    @Override
    public int getTanks() {
        return delegate.getTanks();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return delegate.getFluidInTank(tank);
    }

    @Override
    public int getTankCapacity(int tank) {
        return delegate.getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return allows(tank, stack) && delegate.isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return 0;
        }
        int filled = 0;
        int left = resource.getAmount();
        for (int i = 0; i < delegate.getTanks() && left > 0; i++) {
            if (!allows(i, resource)) {
                continue;
            }
            FluidStack part = resource.copyWithAmount(left);
            int got = delegate.fill(part, action);
            filled += got;
            left -= got;
            if (action.simulate() && got > 0) {
                // Simulation: stop at first acceptance to avoid double-count.
                break;
            }
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return delegate.drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return delegate.drain(maxDrain, action);
    }
}
