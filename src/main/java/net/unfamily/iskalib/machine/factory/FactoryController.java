package net.unfamily.iskalib.machine.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.unfamily.iskalib.machine.lock.FluidInputMarks;
import net.unfamily.iskalib.machine.lock.InputMarks;
import net.unfamily.iskalib.machine.lock.SlotLocks;
import org.jetbrains.annotations.Nullable;

/**
 * SPI for formed / parallel factory controllers. Consumer mods implement this on their BE
 * (plus any menu-provider / auto-assemble APIs they need).
  * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public interface FactoryController {
    boolean isFormed();

    /** Active parallel lane count when formed (1 when standalone). */
    int parallel();

    boolean autoSplitEnabled();

    void setAutoSplitEnabled(boolean enabled);

    default boolean foldFactoryInventory() {
        return false;
    }

    default void setFoldFactoryInventory(boolean fold) {}

    /** Lane currently shown in the GUI (0-based). */
    int factoryViewLane();

    void setFactoryViewLane(int lane);

    SlotLocks slotLocks();

    InputMarks inputMarks();

    /** Optional fluid marks; default unused empty marks for machines without fluid marking. */
    default FluidInputMarks fluidInputMarks() {
        return new FluidInputMarks();
    }

    @Nullable
    default BlockPos factoryMinCorner() {
        return null;
    }

    @Nullable
    default Direction factoryFacing() {
        return null;
    }

    default int factoryCellCount() {
        return FactoryGrid.TOTAL_CELLS;
    }

    /**
     * Parametric factory geometry of the formed factory. Default: legacy 3×3×3 derived from
     * {@link #factoryMinCorner()} + {@link #factoryFacing()}. Consumers with custom multiblock
     * shapes override this (see {@code FactoryShapeDefinition} JSON loading).
     */
    default FactoryShape factoryShape() {
        BlockPos min = factoryMinCorner();
        Direction facing = factoryFacing();
        if (min == null || facing == null) {
            return FactoryShape.legacy(BlockPos.ZERO, Direction.NORTH);
        }
        return FactoryShape.legacy(min, facing);
    }

    /**
     * When {@code true}, the machine only works as a formed factory (no standalone processing /
     * transfer). Consumers use this to skip the standalone loop and to disable GUI controls.
     */
    default boolean requiresFactory() {
        return false;
    }

    /**
     * Whether lane / auto-split controls make sense for this machine right now. Default:
     * {@code parallel() > 1} — single-lane factories and standalone machines hide the lane keys.
     * Consumers may override for custom GUI rules (e.g. {@code requiresFactory() && parallel() > 1}).
     */
    default boolean showParallelControls() {
        return parallel() > 1;
    }
}
