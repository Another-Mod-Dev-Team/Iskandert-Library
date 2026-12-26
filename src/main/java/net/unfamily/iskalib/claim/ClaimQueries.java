package net.unfamily.iskalib.claim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * OR-aggregates every registered {@link ClaimQuery}. A position is claimed if any source claims it.
 */
public final class ClaimQueries {
    private static final List<ClaimQuery> SOURCES = new ArrayList<>();

    private ClaimQueries() {}

    public static synchronized void register(ClaimQuery query) {
        if (query == null) {
            return;
        }
        SOURCES.removeIf(existing -> existing.id().equals(query.id()));
        SOURCES.add(query);
    }

    public static synchronized List<ClaimQuery> sources() {
        return List.copyOf(SOURCES);
    }

    public static boolean isClaimed(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) {
            return false;
        }
        for (ClaimQuery source : snapshot()) {
            if (source.isAvailable() && source.isClaimed(level, pos)) {
                return true;
            }
        }
        return false;
    }

    public static Optional<String> ownerKey(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null) {
            return Optional.empty();
        }
        for (ClaimQuery source : snapshot()) {
            if (!source.isAvailable() || !source.isClaimed(level, pos)) {
                continue;
            }
            Optional<String> owner = source.ownerKey(level, pos);
            if (owner.isPresent()) {
                return owner;
            }
        }
        return Optional.empty();
    }

    public static boolean protectsExplosions(ServerLevel level, BlockPos pos) {
        return protectsExplosions(level, pos, false);
    }

    /**
     * @param bypass when true, claim protection is ignored for this query (command / method flag)
     */
    public static boolean protectsExplosions(ServerLevel level, BlockPos pos, boolean bypass) {
        if (bypass || level == null || pos == null) {
            return false;
        }
        for (ClaimQuery source : snapshot()) {
            if (source.isAvailable() && source.protectsExplosions(level, pos)) {
                return true;
            }
        }
        return false;
    }

    private static synchronized List<ClaimQuery> snapshot() {
        return List.copyOf(SOURCES);
    }
}
