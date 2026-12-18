package net.unfamily.iskalib.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Concrete smoke machine BE for compile/runtime checks: FE + item in/out + fluid + side-config stub.
 * Consumer mods register the {@link BlockEntityType}; Library does not place a world block.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public class SmokeMachineBlockEntity extends MachineBlockEntity {
    public SmokeMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, MachineLayout.smokeWorkBench());
    }
}