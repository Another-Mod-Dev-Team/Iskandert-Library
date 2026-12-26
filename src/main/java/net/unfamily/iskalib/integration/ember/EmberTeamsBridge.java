package net.unfamily.iskalib.integration.ember;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.unfamily.iskalib.team.ExternalTeamSnapshot;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Optional Ember's Teams and Claims party bridge. No hard references to Ember types.
 */
public final class EmberTeamsBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "embersteamsandclaims";
    private static final String CLS_STORE = "dev.tysontheember.embersteamsandclaims.team.TeamStore";

    private EmberTeamsBridge() {}

    public static boolean isAvailable() {
        try {
            if (!ModList.get().isLoaded(MOD_ID)) {
                return false;
            }
            Class.forName(CLS_STORE, false, EmberTeamsBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static Optional<ExternalTeamSnapshot> snapshotFor(ServerPlayer player) {
        if (player == null || !isAvailable()) {
            return Optional.empty();
        }
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return Optional.empty();
        }
        try {
            Object store = teamStore(server);
            Object team = store.getClass().getMethod("party", UUID.class).invoke(store, player.getUUID());
            if (team == null) {
                return Optional.empty();
            }
            if (Boolean.TRUE.equals(team.getClass().getMethod("personal").invoke(team))) {
                return Optional.empty();
            }
            return Optional.of(toSnapshot(team));
        } catch (Throwable t) {
            LOGGER.debug("Ember party snapshotFor failed: {}", t.getMessage());
            return Optional.empty();
        }
    }

    public static Optional<ExternalTeamSnapshot> snapshotByKey(String teamKey) {
        if (teamKey == null || teamKey.isBlank() || !isAvailable()) {
            return Optional.empty();
        }
        try {
            UUID id = UUID.fromString(teamKey);
            MinecraftServer server = currentServer();
            if (server == null) {
                return Optional.empty();
            }
            Object store = teamStore(server);
            Object team = store.getClass().getMethod("get", UUID.class).invoke(store, id);
            if (team == null) {
                return Optional.empty();
            }
            return Optional.of(toSnapshot(team));
        } catch (Throwable t) {
            LOGGER.debug("Ember party snapshotByKey failed: {}", t.getMessage());
            return Optional.empty();
        }
    }

    static Object teamStore(MinecraftServer server) throws Exception {
        Class<?> storeClass = Class.forName(CLS_STORE);
        return storeClass.getMethod("get", MinecraftServer.class).invoke(null, server);
    }

    private static ExternalTeamSnapshot toSnapshot(Object team) throws Exception {
        UUID teamId = (UUID) team.getClass().getMethod("id").invoke(team);
        String display = (String) team.getClass().getMethod("name").invoke(team);
        UUID ownerId = (UUID) team.getClass().getMethod("owner").invoke(team);
        Set<UUID> members = new HashSet<>();
        Set<UUID> assistants = new HashSet<>();
        Object rawMembers = team.getClass().getMethod("members").invoke(team);
        if (rawMembers instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof UUID id)) {
                    continue;
                }
                members.add(id);
                String rank = entry.getValue() != null ? entry.getValue().toString() : "";
                if ("OFFICER".equals(rank) && (ownerId == null || !ownerId.equals(id))) {
                    assistants.add(id);
                }
            }
        }
        if (ownerId != null) {
            members.add(ownerId);
        }
        if (display == null || display.isBlank()) {
            display = teamId.toString();
        }
        return new ExternalTeamSnapshot(teamId.toString(), display, ownerId, members, assistants);
    }

    private static MinecraftServer currentServer() {
        try {
            return net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        } catch (Throwable t) {
            return null;
        }
    }
}
