package net.unfamily.iskalib.team;

import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Optional external team system (FTB Teams, Open Parties and Claims, Ember, ...).
 *
 * <p>Implementations must not hard-require the third-party mod: {@link #isAvailable()} is false when
 * the mod is absent.
 */
public interface TeamProvider {
    /** Config id, e.g. {@code ftbteams}. */
    String id();

    /** True when the backing mod is loaded and its API can be queried. */
    boolean isAvailable();

    /**
     * Team the player currently belongs to in this provider.
     * Empty when the player has no team to sync.
     */
    Optional<ExternalTeamSnapshot> snapshotFor(ServerPlayer player);

    /** Snapshot by the provider's team key, used when the leader UUID is missing. */
    Optional<ExternalTeamSnapshot> snapshotByKey(String teamKey);

    /** Register event listeners. Called once when this provider is selected or available. */
    default void init() {}
}
