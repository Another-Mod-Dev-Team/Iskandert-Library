package net.unfamily.iskalib.machine.lock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jetbrains.annotations.Nullable;

/**
 * Fluid mark for a machine-wide tank template (per-lane storage; mark is shared).
 * Match by fluid identity; amount is ignored for accepts().
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class FluidInputMarks {
    private FluidStack filter = FluidStack.EMPTY;

    public FluidStack filter() {
        return filter;
    }

    public boolean isMarked() {
        return !filter.isEmpty();
    }

    public void set(@Nullable FluidStack stack) {
        if (stack == null || stack.isEmpty() || stack.getFluid() == Fluids.EMPTY) {
            filter = FluidStack.EMPTY;
            return;
        }
        filter = stack.copyWithAmount(1);
    }

    public void clear() {
        filter = FluidStack.EMPTY;
    }

    /** True when unmarked, or {@code resource} matches the marked fluid. */
    public boolean accepts(@Nullable FluidResource resource) {
        if (!isMarked()) {
            return true;
        }
        if (resource == null || resource.isEmpty()) {
            return false;
        }
        return FluidStack.isSameFluidSameComponents(filter, new FluidStack(resource.getFluid(), 1));
    }

    public boolean accepts(@Nullable FluidStack stack) {
        if (!isMarked()) {
            return true;
        }
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return FluidStack.isSameFluidSameComponents(filter, stack);
    }

    /** Copy fluid from tank index 0 into the mark when non-empty. */
    public void markFromHandler(@Nullable ResourceHandler<FluidResource> tank) {
        markFromHandler(tank, 0);
    }

    /** Copy fluid from {@code index} into the mark when that slot is non-empty. */
    public void markFromHandler(@Nullable ResourceHandler<FluidResource> tank, int index) {
        if (tank == null || index < 0 || index >= tank.size()) {
            return;
        }
        FluidResource resource = tank.getResource(index);
        long amount = tank.getAmountAsLong(index);
        if (resource.isEmpty() || amount <= 0L) {
            return;
        }
        filter = new FluidStack(resource.getFluid(), 1);
    }

    /** Clear the mark when tank index 0 is empty or no longer matches. */
    public void clearEmptyOrMismatch(@Nullable ResourceHandler<FluidResource> tank) {
        clearEmptyOrMismatch(tank, 0);
    }

    /** Clear the mark when {@code index} is empty or no longer matches. */
    public void clearEmptyOrMismatch(@Nullable ResourceHandler<FluidResource> tank, int index) {
        if (!isMarked()) {
            return;
        }
        if (tank == null || index < 0 || index >= tank.size()) {
            clear();
            return;
        }
        FluidResource resource = tank.getResource(index);
        long amount = tank.getAmountAsLong(index);
        if (resource.isEmpty() || amount <= 0L || !accepts(resource)) {
            clear();
        }
    }

    public void save(ValueOutput output) {
        if (!isMarked()) {
            return;
        }
        Identifier id = BuiltInRegistries.FLUID.getKey(filter.getFluid());
        if (id == null) {
            return;
        }
        ValueOutput child = output.child("fluidInputMark");
        child.putString("id", id.toString());
    }

    public void load(ValueInput input) {
        clear();
        input.child("fluidInputMark").ifPresent(child -> {
            Identifier id = Identifier.tryParse(child.getStringOr("id", ""));
            if (id == null) {
                return;
            }
            Fluid fluid = BuiltInRegistries.FLUID.getOptional(id).orElse(null);
            if (fluid == null || fluid == Fluids.EMPTY) {
                return;
            }
            filter = new FluidStack(fluid, 1);
        });
    }

    /**
     * Resolve a markable fluid from a JEI/REI drop: raw {@link FluidStack}, or fluid inside a
     * container item (bucket, etc.). Returns empty when the ingredient is not fluid-related.
     */
    public static FluidStack fluidFromIngredient(@Nullable Object ingredient) {
        if (ingredient instanceof FluidStack fluid && !fluid.isEmpty()) {
            return fluid.copyWithAmount(1);
        }
        if (ingredient instanceof ItemStack stack && !stack.isEmpty()) {
            return containedFluid(stack);
        }
        return FluidStack.EMPTY;
    }

    /** First non-empty fluid contained by {@code stack}, or empty when not a fluid container. */
    public static FluidStack containedFluid(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return FluidStack.EMPTY;
        }
        try {
            ResourceHandler<FluidResource> handler =
                    ItemAccess.forStack(stack.copyWithCount(1)).getCapability(Capabilities.Fluid.ITEM);
            if (handler == null) {
                return FluidStack.EMPTY;
            }
            for (int i = 0; i < handler.size(); i++) {
                FluidResource resource = handler.getResource(i);
                long amount = handler.getAmountAsLong(i);
                if (!resource.isEmpty() && amount > 0L) {
                    return new FluidStack(resource.getFluid(), 1);
                }
            }
        } catch (RuntimeException ignored) {
            return FluidStack.EMPTY;
        }
        return FluidStack.EMPTY;
    }

    public static boolean isFluidIngredient(@Nullable Object ingredient) {
        return !fluidFromIngredient(ingredient).isEmpty();
    }
}
