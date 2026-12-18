package net.unfamily.iskalib.machine;

import java.util.Arrays;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Fluid (or gas) tank handler with runtime capacity updates for module bonuses, and size alignment
 * after NBT load (same deserialize trap as items — see {@link ResizableItemStacksResourceHandler}).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public class ResizableFluidStacksResourceHandler implements IFluidHandlerMutable {
    protected FluidStack[] tanks;
    protected int capacity;
    private final Runnable onChanged;

    public ResizableFluidStacksResourceHandler(int size, int capacity) {
        this(size, capacity, null);
    }

    public ResizableFluidStacksResourceHandler(int size, int capacity, @Nullable Runnable onChanged) {
        this.tanks = new FluidStack[Math.max(0, size)];
        Arrays.fill(this.tanks, FluidStack.EMPTY);
        this.capacity = Math.max(0, capacity);
        this.onChanged = onChanged;
    }

    /** Invoked after any successful mutation. */
    protected void onContentsChanged(int slot) {
        if (onChanged != null) {
            onChanged.run();
        }
    }

    public int size() {
        return tanks.length;
    }

    /**
     * Updates per-tank capacity. When shrinking below current amount, excess fluid is destroyed
     * (same policy as {@link ResizableEnergyHandler#setCapacity(int)} for FE).
     */
    public void setCapacity(int newCapacity) {
        if (newCapacity < 0) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        this.capacity = newCapacity;
        for (int i = 0; i < tanks.length; i++) {
            FluidStack stack = tanks[i];
            if (stack.isEmpty() || stack.getAmount() <= newCapacity) {
                continue;
            }
            if (newCapacity <= 0) {
                tanks[i] = FluidStack.EMPTY;
            } else {
                tanks[i] = stack.copyWithAmount(newCapacity);
            }
            onContentsChanged(i);
        }
    }

    public int capacity() {
        return capacity;
    }

    /**
     * Grow (pad empty) or shrink (drop trailing tanks) so {@link #size()} matches {@code layoutSize}.
     */
    public void alignToSize(int layoutSize) {
        if (layoutSize <= 0 || tanks.length == layoutSize) {
            return;
        }
        FluidStack[] aligned = new FluidStack[layoutSize];
        Arrays.fill(aligned, FluidStack.EMPTY);
        int copy = Math.min(tanks.length, layoutSize);
        for (int i = 0; i < copy; i++) {
            FluidStack stack = tanks[i];
            aligned[i] = stack.isEmpty() ? FluidStack.EMPTY : stack.copy();
        }
        this.tanks = aligned;
    }

    public void save(CompoundTag tag) {
        tag.putInt("size", tanks.length);
        tag.putInt("capacity", capacity);
        ListTag list = new ListTag();
        for (FluidStack stack : tanks) {
            CompoundTag child = new CompoundTag();
            if (!stack.isEmpty()) {
                child.putString("fluid", BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString());
                child.putInt("amount", stack.getAmount());
            }
            list.add(child);
        }
        tag.put("tanks", list);
    }

    public void load(CompoundTag tag) {
        int savedSize = tag.contains("size") ? tag.getInt("size") : tanks.length;
        this.capacity = tag.contains("capacity") ? tag.getInt("capacity") : capacity;
        ListTag list = tag.getList("tanks", Tag.TAG_COMPOUND);
        FluidStack[] loaded = new FluidStack[savedSize];
        Arrays.fill(loaded, FluidStack.EMPTY);
        for (int i = 0; i < list.size() && i < savedSize; i++) {
            CompoundTag child = list.getCompound(i);
            String fluidId = child.getString("fluid");
            if (fluidId.isEmpty()) {
                continue;
            }
            Fluid fluid = BuiltInRegistries.FLUID.getOptional(ResourceLocation.tryParse(fluidId)).orElse(Fluids.EMPTY);
            if (fluid == Fluids.EMPTY) {
                continue;
            }
            loaded[i] = new FluidStack(fluid, child.contains("amount") ? child.getInt("amount") : 0);
        }
        this.tanks = loaded;
    }

    // ------------------------------------------------------------------ IFluidHandler

    @Override
    public int getTanks() {
        return tanks.length;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        if (tank < 0 || tank >= tanks.length) {
            return FluidStack.EMPTY;
        }
        return tanks[tank];
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack != null && !stack.isEmpty();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return 0;
        }
        int remaining = resource.getAmount();
        // Top up partially-filled matching tanks first.
        for (int i = 0; i < tanks.length && remaining > 0; i++) {
            FluidStack tank = tanks[i];
            if (!tank.isEmpty() && FluidStack.isSameFluidSameComponents(tank, resource)) {
                int space = capacity - tank.getAmount();
                if (space > 0) {
                    int moved = Math.min(space, remaining);
                    if (action.execute()) {
                        tanks[i] = tank.copyWithAmount(tank.getAmount() + moved);
                        onContentsChanged(i);
                    }
                    remaining -= moved;
                }
            }
        }
        // Then fill empty tanks.
        for (int i = 0; i < tanks.length && remaining > 0; i++) {
            if (tanks[i].isEmpty()) {
                int moved = Math.min(capacity, remaining);
                if (moved > 0) {
                    if (action.execute()) {
                        tanks[i] = resource.copyWithAmount(moved);
                        onContentsChanged(i);
                    }
                    remaining -= moved;
                }
            }
        }
        return resource.getAmount() - remaining;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        int drainedTotal = 0;
        for (int i = 0; i < tanks.length; i++) {
            FluidStack tank = tanks[i];
            if (tank.isEmpty() || !FluidStack.isSameFluidSameComponents(tank, resource)) {
                continue;
            }
            int moved = Math.min(tank.getAmount(), resource.getAmount() - drainedTotal);
            if (moved > 0) {
                if (action.execute()) {
                    int left = tank.getAmount() - moved;
                    tanks[i] = left <= 0 ? FluidStack.EMPTY
                            : tank.copyWithAmount(left);
                    onContentsChanged(i);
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
        if (maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        // Drain the first non-empty tank (single-fluid semantics per tank row).
        for (int i = 0; i < tanks.length; i++) {
            FluidStack tank = tanks[i];
            if (tank.isEmpty()) {
                continue;
            }
            int moved = Math.min(tank.getAmount(), maxDrain);
            if (moved <= 0) {
                continue;
            }
            if (action.execute()) {
                int left = tank.getAmount() - moved;
                tanks[i] = left <= 0 ? FluidStack.EMPTY
                        : tank.copyWithAmount(left);
                onContentsChanged(i);
            }
            return tank.copyWithAmount(moved);
        }
        return FluidStack.EMPTY;
    }

    /** Direct setter for internal moves (marks / transfer sweep). Not part of fill/drain. */
    @Override
    public void setStackInTank(int tank, FluidStack stack) {
        if (tank < 0 || tank >= tanks.length) {
            return;
        }
        tanks[tank] = stack == null || stack.isEmpty() ? FluidStack.EMPTY : stack;
        onContentsChanged(tank);
    }
}
