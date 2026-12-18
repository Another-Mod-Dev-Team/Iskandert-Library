package net.unfamily.iskalib.machine;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Combined fluid handler over multiple tank slot-blocks (fill: first matching/empty tank;
 * drain: aggregate per tank).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class CombinedFluidHandler implements IFluidHandler {
    private final IFluidHandler[] parts;

    public CombinedFluidHandler(IFluidHandler[] parts) {
        this.parts = parts.clone();
    }

    @Override
    public int getTanks() {
        int total = 0;
        for (IFluidHandler part : parts) {
            total += part.getTanks();
        }
        return total;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        int local = tank;
        for (IFluidHandler part : parts) {
            int count = part.getTanks();
            if (local < count) {
                return part.getFluidInTank(local);
            }
            local -= count;
        }
        return FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        int local = tank;
        for (IFluidHandler part : parts) {
            int count = part.getTanks();
            if (local < count) {
                return part.getTankCapacity(local);
            }
            local -= count;
        }
        return 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        int local = tank;
        for (IFluidHandler part : parts) {
            int count = part.getTanks();
            if (local < count) {
                return part.isFluidValid(local, stack);
            }
            local -= count;
        }
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return 0;
        }
        int filled = 0;
        int left = resource.getAmount();
        for (IFluidHandler part : parts) {
            if (left <= 0) {
                break;
            }
            FluidStack partStack = resource.copyWithAmount(left);
            int got = part.fill(partStack, action);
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
        for (IFluidHandler part : parts) {
            if (drainedTotal >= resource.getAmount()) {
                break;
            }
            FluidStack partRequest = resource.copyWithAmount(resource.getAmount() - drainedTotal);
            FluidStack drained = part.drain(partRequest, action);
            if (!drained.isEmpty()) {
                drainedTotal += drained.getAmount();
            }
        }
        return drainedTotal <= 0 ? FluidStack.EMPTY
                : resource.copyWithAmount(drainedTotal);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        // Drain the first non-empty tank fluid.
        for (IFluidHandler part : parts) {
            FluidStack probe = part.drain(maxDrain, FluidAction.SIMULATE);
            if (!probe.isEmpty()) {
                return part.drain(probe.copyWithAmount(maxDrain), action);
            }
        }
        return FluidStack.EMPTY;
    }

    /** Sub-handlers (for engine code needing raw access). */
    public List<IFluidHandler> parts() {
        return List.of(parts);
    }
}
