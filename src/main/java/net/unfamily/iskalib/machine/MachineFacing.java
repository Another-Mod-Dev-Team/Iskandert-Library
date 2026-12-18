package net.unfamily.iskalib.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Logical front for vertical machine models: front slot face is {@link Direction#UP},
 * secondary to the block's horizontal facing.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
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
