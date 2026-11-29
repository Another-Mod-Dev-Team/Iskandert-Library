package net.unfamily.iskalib.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Concrete smoke machine BE for compile/runtime checks: FE + item in/out + fluid + side-config stub.
 * Consumer mods register the {@link BlockEntityType}; Library does not place a world block.
 */
public class SmokeMachineBlockEntity extends MachineBlockEntity {
    public SmokeMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, MachineLayout.smokeWorkBench());
    }
}