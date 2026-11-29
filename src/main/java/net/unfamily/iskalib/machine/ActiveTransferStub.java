package net.unfamily.iskalib.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Library-side no-op hook. Real push/pull lives in consuming mods and must respect
 * {@link SideFaceConfig#pushEnabled()} / {@link SideFaceConfig#pullEnabled()}.
 */
public final class ActiveTransferStub {
    private ActiveTransferStub() {}

    /**
     * @return always {@code false} (no transfer performed in the library stub)
     */
    public static boolean pushPullTick(
            Level level,
            BlockPos pos,
            MachineBlockEntity machine,
            Direction face,
            int budget) {
        return false;
    }
}
