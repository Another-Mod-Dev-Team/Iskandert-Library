package net.unfamily.iskalib.machine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Extension of {@link IFluidHandler} with a direct setter for internal moves (marks, transfer
 * sweep, slot-lock overlays). Backed handlers like
 * {@link ResizableFluidStacksResourceHandler#setStackInTank} implement it natively; plain wrappers
 * forward to the underlying mutable handler.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public interface IFluidHandlerMutable extends IFluidHandler {
    /** Direct setter bypassing fill/drain semantics (internal engine moves only). */
    void setStackInTank(int tank, @Nullable FluidStack stack);

    /** Adapts any {@link IFluidHandler} without a setter (setter becomes a no-op). */
    static IFluidHandlerMutable of(IFluidHandler handler) {
        if (handler instanceof IFluidHandlerMutable mutable) {
            return mutable;
        }
        return new IFluidHandlerMutable() {
            @Override
            public int getTanks() {
                return handler.getTanks();
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                return handler.getFluidInTank(tank);
            }

            @Override
            public int getTankCapacity(int tank) {
                return handler.getTankCapacity(tank);
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return handler.isFluidValid(tank, stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return handler.fill(resource, action);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return handler.drain(resource, action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return handler.drain(maxDrain, action);
            }

            @Override
            public void setStackInTank(int tank, @Nullable FluidStack stack) {
                throw new UnsupportedOperationException("read-only fluid handler");
            }
        };
    }
}
