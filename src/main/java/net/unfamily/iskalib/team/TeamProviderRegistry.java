package net.unfamily.iskalib.team;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.unfamily.iskalib.IskaLibConfig;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Ordered team providers. Sync walks {@link IskaLibConfig#TEAM_PROVIDER_PRIORITY} and uses only
 * the first available provider that has a team for the player. Never merges two providers.
 */
public final class TeamProviderRegistry {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Map<String, TeamProvider> PROVIDERS = new LinkedHashMap<>();
    private static boolean initialized;

    private TeamProviderRegistry() {}

    public static synchronized void register(TeamProvider provider) {
        if (provider == null || provider.id() == null || provider.id().isBlank()) {
            return;
        }
        PROVIDERS.put(provider.id().toLowerCase(), provider);
    }

    public static synchronized void initAvailable() {
        if (initialized) {
            return;
        }
        initialized = true;
        for (TeamProvider provider : orderedAvailable()) {
            try {
                provider.init();
            } catch (Throwable t) {
                LOGGER.error("Failed to initialize team provider {}", provider.id(), t);
            }
        }
    }

    public static List<TeamProvider> orderedAvailable() {
        List<TeamProvider> out = new ArrayList<>();
        for (String id : priorityIds()) {
            TeamProvider provider = PROVIDERS.get(id);
            if (provider != null && provider.isAvailable()) {
                out.add(provider);
            }
        }
        return out;
    }

    /**
     * First provider in config order that is loaded and has a team for {@code player}.
     */
    public static Optional<ResolvedTeam> resolve(ServerPlayer player) {
        if (player == null) {
            return Optional.empty();
        }
        if (!syncEnabled()) {
            return Optional.empty();
        }
        for (TeamProvider provider : orderedAvailable()) {
            if ("ftbteams".equals(provider.id()) && !ftbSyncEnabled()) {
                continue;
            }
            try {
                Optional<ExternalTeamSnapshot> snap = provider.snapshotFor(player);
                if (snap.isPresent()) {
                    return Optional.of(new ResolvedTeam(provider, snap.get()));
                }
            } catch (Throwable t) {
                LOGGER.debug("Team provider {} snapshotFor failed: {}", provider.id(), t.getMessage());
            }
        }
        return Optional.empty();
    }

    public static Optional<ExternalTeamSnapshot> snapshotByKey(String teamKey) {
        if (teamKey == null || teamKey.isBlank() || !syncEnabled()) {
            return Optional.empty();
        }
        for (TeamProvider provider : orderedAvailable()) {
            if ("ftbteams".equals(provider.id()) && !ftbSyncEnabled()) {
                continue;
            }
            try {
                Optional<ExternalTeamSnapshot> snap = provider.snapshotByKey(teamKey);
                if (snap.isPresent()) {
                    return snap;
                }
            } catch (Throwable t) {
                LOGGER.debug("Team provider {} snapshotByKey failed: {}", provider.id(), t.getMessage());
            }
        }
        return Optional.empty();
    }

    public static boolean anyExternalSync() {
        return syncEnabled() && !orderedAvailable().isEmpty();
    }

    private static List<String> priorityIds() {
        List<String> ids = new ArrayList<>();
        List<? extends String> configured = IskaLibConfig.SPEC.isLoaded()
                ? IskaLibConfig.TEAM_PROVIDER_PRIORITY.get()
                : IskaLibConfig.TEAM_PROVIDER_PRIORITY.getDefault();
        for (String raw : configured) {
            if (raw == null) {
                continue;
            }
            String id = raw.trim().toLowerCase();
            if (!id.isEmpty() && !ids.contains(id)) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            ids.add("ftbteams");
        }
        return ids;
    }

    private static boolean syncEnabled() {
        return true;
    }

    private static boolean ftbSyncEnabled() {
        if (!IskaLibConfig.SPEC.isLoaded()) {
            return IskaLibConfig.FTB_TEAMS_SYNC_ENABLED.getDefault();
        }
        return IskaLibConfig.FTB_TEAMS_SYNC_ENABLED.get();
    }

    public record ResolvedTeam(TeamProvider provider, ExternalTeamSnapshot snapshot) {}
}
