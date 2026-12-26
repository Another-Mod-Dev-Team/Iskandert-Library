package net.unfamily.iskalib.claim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * Vanilla explosions skip blocks (and entities) inside admin claims whose
 * {@code protectVanillaExplosions} flag is true. External claim mods keep their own vanilla hooks.
 */
public final class AdminClaimExplosionHooks {
    private AdminClaimExplosionHooks() {}

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        event.getAffectedBlocks().removeIf(pos -> AdminClaimApi.protectsVanillaExplosion(level, pos));
        event.getAffectedEntities().removeIf(entity -> protectsEntity(level, entity));
    }

    private static boolean protectsEntity(ServerLevel level, Entity entity) {
        if (entity == null) {
            return false;
        }
        BlockPos pos = entity.blockPosition();
        return AdminClaimApi.protectsVanillaExplosion(level, pos);
    }
}
