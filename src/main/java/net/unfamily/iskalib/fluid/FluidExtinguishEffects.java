package net.unfamily.iskalib.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.fluids.FluidType;
import net.unfamily.iskalib.IskaLib;

/**
 * NeoForge 26 applies {@code InsideBlockEffectType} in enum order per movement step, then concatenates
 * steps. A later molten {@code LAVA_IGNITE} can re-light the entity after water's {@code EXTINGUISH}
 * in the same tick, which feels like “burning in water”. Clear fire after the entity tick whenever
 * the feet or eyes are in vanilla water or an extinguishing / water-like API fluid.
 */
@EventBusSubscriber(modid = IskaLib.MOD_ID)
public final class FluidExtinguishEffects {
    private FluidExtinguishEffects() {}

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide() || !entity.isOnFire()) {
            return;
        }
        Level level = entity.level();
        BlockPos feet = entity.blockPosition();
        BlockPos eyes = BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ());
        if (shouldExtinguish(level, feet, entity) || shouldExtinguish(level, eyes, entity)) {
            entity.clearFire();
        }
    }

    private static boolean shouldExtinguish(Level level, BlockPos pos, Entity entity) {
        FluidState state = level.getFluidState(pos);
        if (state.isEmpty()) {
            return false;
        }
        if (state.is(FluidTags.WATER)) {
            return true;
        }
        FluidType type = state.getFluidType();
        PathType path = type.getBlockPathType(state, level, pos, null, false);
        if (path == PathType.LAVA) {
            return false;
        }
        return type.canExtinguish(entity) || type.getIsWaterLike();
    }
}
