package net.unfamily.iskalib.integration.opac;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.unfamily.iskalib.team.ExternalTeamSnapshot;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Optional Open Parties and Claims party bridge. No hard references to OPAC types.
 */
public final class OpacTeamsBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "openpartiesandclaims";
    private static final String CLS_API = "xaero.pac.common.server.api.OpenPACServerAPI";

    private OpacTeamsBridge() {}

    public static boolean isAvailable() {
        try {
            if (!ModList.get().isLoaded(MOD_ID)) {
                return false;
            }
            Class.forName(CLS_API, false, OpacTeamsBridge.class.getClassLoader());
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
            Object party = partyByMember(server, player.getUUID());
            if (party == null) {
                return Optional.empty();
            }
            return Optional.of(toSnapshot(party));
        } catch (Throwable t) {
            LOGGER.debug("OPAC party snapshotFor failed: {}", t.getMessage());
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
            Object manager = partyManager(server);
            Object party = manager.getClass().getMethod("getPartyById", UUID.class).invoke(manager, id);
            if (party == null) {
                return Optional.empty();
            }
            return Optional.of(toSnapshot(party));
        } catch (Throwable t) {
            LOGGER.debug("OPAC party snapshotByKey failed: {}", t.getMessage());
            return Optional.empty();
        }
    }

    private static Object partyByMember(MinecraftServer server, UUID playerId) throws Exception {
        Object manager = partyManager(server);
        return manager.getClass().getMethod("getPartyByMember", UUID.class).invoke(manager, playerId);
    }

    private static Object partyManager(MinecraftServer server) throws Exception {
        Class<?> apiClass = Class.forName(CLS_API);
        Object api = apiClass.getMethod("get", MinecraftServer.class).invoke(null, server);
        return api.getClass().getMethod("getPartyManager").invoke(api);
    }

    private static ExternalTeamSnapshot toSnapshot(Object party) throws Exception {
        UUID partyId = (UUID) party.getClass().getMethod("getId").invoke(party);
        String display = (String) party.getClass().getMethod("getEffectiveName").invoke(party);
        Object ownerMember = party.getClass().getMethod("getOwner").invoke(party);
        UUID ownerId = ownerMember != null
                ? (UUID) ownerMember.getClass().getMethod("getUUID").invoke(ownerMember)
                : null;

        Set<UUID> members = new HashSet<>();
        Set<UUID> assistants = new HashSet<>();
        Object streamObj = party.getClass().getMethod("getMemberInfoStream").invoke(party);
        if (streamObj instanceof Stream<?> stream) {
            stream.forEach(member -> collectMember(member, ownerId, members, assistants));
        }
        if (ownerId != null) {
            members.add(ownerId);
        }
        if (display == null || display.isBlank()) {
            display = partyId.toString();
        }
        return new ExternalTeamSnapshot(partyId.toString(), display, ownerId, members, assistants);
    }

    private static void collectMember(Object member, UUID ownerId, Set<UUID> members, Set<UUID> assistants) {
        try {
            UUID id = (UUID) member.getClass().getMethod("getUUID").invoke(member);
            if (id == null) {
                return;
            }
            members.add(id);
            Object rank = member.getClass().getMethod("getRank").invoke(member);
            String rankName = rank != null ? rank.toString() : "";
            boolean owner = Boolean.TRUE.equals(member.getClass().getMethod("isOwner").invoke(member))
                    || (ownerId != null && ownerId.equals(id));
            if (!owner && ("ADMIN".equals(rankName) || "MODERATOR".equals(rankName))) {
                assistants.add(id);
            }
        } catch (Throwable ignored) {
            // skip malformed member
        }
    }

    private static MinecraftServer currentServer() {
        try {
            return net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        } catch (Throwable t) {
            return null;
        }
    }
}
