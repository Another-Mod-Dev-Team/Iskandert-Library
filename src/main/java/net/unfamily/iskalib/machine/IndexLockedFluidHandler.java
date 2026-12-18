package net.unfamily.iskalib.machine;

import java.util.Objects;
import java.util.function.IntPredicate;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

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
public final class IndexLockedFluidHandler implements IFluidHandlerMutable {
    private final IFluidHandlerMutable delegate;
    private final IntPredicate locked;

    public IndexLockedFluidHandler(IFluidHandlerMutable delegate, IntPredicate locked) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.locked = Objects.requireNonNull(locked, "locked");
    }

    public static IFluidHandler wrap(IFluidHandlerMutable delegate, IntPredicate locked) {
        if (locked == null) {
            return delegate;
        }
        return new IndexLockedFluidHandler(delegate, locked);
    }

    private boolean isLocked(int index) {
        return locked.test(index);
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
        return isLocked(tank) ? 0 : delegate.getTankCapacity(tank);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return !isLocked(tank) && delegate.isFluidValid(tank, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return 0;
        }
        int filled = 0;
        int left = resource.getAmount();
        for (int i = 0; i < delegate.getTanks() && left > 0; i++) {
            if (isLocked(i)) {
                continue;
            }
            FluidStack part = resource.copyWithAmount(left);
            int got = delegate.fill(part, action);
            filled += got;
            left -= got;
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        int drainedTotal = 0;
        for (int i = 0; i < delegate.getTanks(); i++) {
            if (isLocked(i)) {
                continue;
            }
            FluidStack tank = delegate.getFluidInTank(i);
            if (tank.isEmpty() || !FluidStack.isSameFluidSameComponents(tank, resource)) {
                continue;
            }
            int moved = Math.min(tank.getAmount(), resource.getAmount() - drainedTotal);
            if (moved > 0) {
                if (action.execute()) {
                    delegate.setStackInTank(
                            i,
                            tank.getAmount() - moved <= 0 ? FluidStack.EMPTY
                                    : tank.copyWithAmount(tank.getAmount() - moved));
                }
                drainedTotal += moved;
            }
            if (drainedTotal >= resource.getAmount()) {
                break;
            }
        }
        return drainedTotal <= 0 ? FluidStack.EMPTY
                : resource.copyWithAmount(drainedTotal);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (int i = 0; i < delegate.getTanks(); i++) {
            if (isLocked(i)) {
                continue;
            }
            FluidStack tank = delegate.getFluidInTank(i);
            if (tank.isEmpty()) {
                continue;
            }
            int moved = Math.min(tank.getAmount(), maxDrain);
            if (moved <= 0) {
                continue;
            }
            if (action.execute()) {
                delegate.setStackInTank(
                        i,
                        tank.getAmount() - moved <= 0 ? FluidStack.EMPTY
                                : tank.copyWithAmount(tank.getAmount() - moved));
            }
            return tank.copyWithAmount(moved);
        }
        return FluidStack.EMPTY;
    }

    @Override
    public void setStackInTank(int tank, FluidStack stack) {
        delegate.setStackInTank(tank, stack);
    }
}
