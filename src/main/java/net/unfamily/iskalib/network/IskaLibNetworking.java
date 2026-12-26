package net.unfamily.iskalib.network;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.claim.AdminClaimApi;

@EventBusSubscriber(modid = IskaLib.MOD_ID)
public final class IskaLibNetworking {
    private IskaLibNetworking() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                AdminClaimSyncS2CPayload.TYPE,
                AdminClaimSyncS2CPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (IskaLib.isPhysicalClient()) {
                        try {
                            Class.forName("net.unfamily.iskalib.client.claim.ClientAdminClaimCache")
                                    .getMethod("apply", AdminClaimSyncS2CPayload.class)
                                    .invoke(null, payload);
                        } catch (Throwable t) {
                            IskaLib.LOGGER.debug("Admin claim client cache unavailable: {}", t.getMessage());
                        }
                    }
                }));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncTo(player);
        }
    }

    public static void syncTo(ServerPlayer player) {
        if (player == null || player.level().getServer() == null) {
            return;
        }
        PacketDistributor.sendToPlayer(
                player, AdminClaimSyncS2CPayload.fromClaims(AdminClaimApi.all(player.level().getServer())));
    }

    public static void syncAll(MinecraftServer server) {
        if (server == null) {
            return;
        }
        AdminClaimSyncS2CPayload payload = AdminClaimSyncS2CPayload.fromClaims(AdminClaimApi.all(server));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
