package net.unfamily.iskalib.team;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.unfamily.iskalib.IskaLib;

/**
 * Applies the selected external team snapshot when a player logs in.
 */
@EventBusSubscriber(modid = IskaLib.MOD_ID)
public final class TeamSyncEvents {
    private TeamSyncEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        TeamProviderRegistry.resolve(player).ifPresent(resolved -> {
            ExternalTeamSnapshot snap = resolved.snapshot();
            ShopTeamManager.getInstance(level.getServer().overworld())
                    .applyExternalTeamSnapshot(
                            snap.teamKey(),
                            snap.displayName(),
                            snap.ownerId(),
                            snap.members(),
                            snap.assistants());
        });
    }
}
