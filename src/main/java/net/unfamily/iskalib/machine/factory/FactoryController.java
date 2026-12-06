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
}
