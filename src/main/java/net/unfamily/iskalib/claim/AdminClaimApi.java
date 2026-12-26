package net.unfamily.iskalib.claim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.unfamily.iskalib.IskaLibConfig;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Public query API for admin internal claims (geometry, explosion flags, chunkload, overlay color, stage-rule bind).
 */
public final class AdminClaimApi {
    private AdminClaimApi() {}

    public static boolean enforcementEnabled() {
        if (!IskaLibConfig.SPEC.isLoaded()) {
            return IskaLibConfig.INTERNAL_CLAIMS_ENABLED.getDefault();
        }
        return IskaLibConfig.INTERNAL_CLAIMS_ENABLED.get();
    }

    public static Optional<AdminClaim> at(ServerLevel level, BlockPos pos) {
        List<AdminClaim> all = matching(level, pos);
        return all.isEmpty() ? Optional.empty() : Optional.of(all.getFirst());
    }

    public static List<AdminClaim> matching(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || level.getServer() == null) {
            return List.of();
        }
        return AdminClaimSavedData.get(level.getServer()).matching(level.dimension().identifier(), pos);
    }

    public static Collection<AdminClaim> all(MinecraftServer server) {
        if (server == null) {
            return List.of();
        }
        return AdminClaimSavedData.get(server).all();
    }

    public static boolean protectsLibraryExplosion(ServerLevel level, BlockPos pos) {
        if (!enforcementEnabled()) {
            return false;
        }
        for (AdminClaim claim : matching(level, pos)) {
            if (claim.protectLibraryExplosions()) {
                return true;
            }
        }
        return false;
    }

    public static boolean protectsVanillaExplosion(ServerLevel level, BlockPos pos) {
        if (!enforcementEnabled()) {
            return false;
        }
        for (AdminClaim claim : matching(level, pos)) {
            if (claim.protectVanillaExplosions()) {
                return true;
            }
        }
        return false;
    }

    public static List<ChunkPos> chunkColumns(AdminClaim claim) {
        List<ChunkPos> out = new ArrayList<>();
        int minCx;
        int maxCx;
        int minCz;
        int maxCz;
        if (claim.shape() == AdminClaimShape.CHUNK) {
            minCx = claim.minX();
            maxCx = claim.maxX();
            minCz = claim.minZ();
            maxCz = claim.maxZ();
        } else if (claim.shape() == AdminClaimShape.CUBIC) {
            minCx = claim.minX();
            maxCx = claim.maxX();
            minCz = claim.minZ();
            maxCz = claim.maxZ();
        } else {
            minCx = claim.minX() >> 4;
            maxCx = claim.maxX() >> 4;
            minCz = claim.minZ() >> 4;
            maxCz = claim.maxZ() >> 4;
        }
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                out.add(new ChunkPos(cx, cz));
            }
        }
        return out;
    }
}
