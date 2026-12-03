package net.unfamily.iskalib.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Logical front for vertical machine models: front slot face is {@link Direction#UP},
 * secondary to the block's horizontal facing.
 *
 * @apiNote <strong>DO NOT USE from public mods yet.</strong> Incomplete machine engine — contracts
 *     may still change (breaking). Private WIP consumers only until the Library marks this ready.
 */
public final class MachineFacing {
    private MachineFacing() {}

    /** Face used for the "front" slot on vertical models. */
    public static Direction logicalFront() {
        return Direction.UP;
    }

    public static Direction horizontalFacing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction facing = state.getValue(BlockStateProperties.FACING);
            if (facing.getAxis().isHorizontal()) {
                return facing;
            }
        }
        return Direction.NORTH;
    }

    /** True when {@code side} is the logical front (top) of a vertical machine. */
    public static boolean isLogicalFront(Direction side) {
        return side == Direction.UP;
    }
}
