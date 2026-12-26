package net.unfamily.iskalib.claim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

/**
 * Query whether a world position is covered by a claim (external mod or Library admin claim).
 *
 * <p>Library systems (explosions, later stage claims) must use {@link ClaimQueries} instead of talking
 * to a specific claim mod.
 */
public interface ClaimQuery {
    /** Stable source id, e.g. {@code ftbchunks} or {@code iska_lib_admin}. */
    String id();

    boolean isAvailable();

    boolean isClaimed(ServerLevel level, BlockPos pos);

    /** Owner key when the source can report one (team id, player UUID, region name). */
    Optional<String> ownerKey(ServerLevel level, BlockPos pos);

    /**
     * Whether Library progressive explosions should skip this position.
     * Default: claimed positions are protected.
     */
    default boolean protectsExplosions(ServerLevel level, BlockPos pos) {
        return isClaimed(level, pos);
    }
}
