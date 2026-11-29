package net.unfamily.iskalib.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;

/**
 * Declares the active push/pull API. Implementation is a no-op until serialization / tick mapping
 * (still <strong>OPEN</strong>) is closed. Passive pipe access uses capabilities instead.
 */
public final class ActiveTransferStub {
    private ActiveTransferStub() {}

    /**
     * @return always {@code false} in the stub (no transfer performed)
     */
    public static boolean pushPullTick(
            Level level,
            BlockPos pos,
            MachineBlockEntity machine,
            Direction face,
            int budget) {
        // OPEN: real push/pull will read SideFaceConfig + slot-block filters and move resources.
        return false;
    }
}
