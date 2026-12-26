package net.unfamily.iskalib.integration.ftbchunks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.unfamily.iskalib.claim.ClaimQuery;
import net.unfamily.iskalib.claim.ExternalClaimGrief;

import java.util.Optional;

/**
 * FTB Chunks adapter. Explosion protection still honours {@code explosionGriefFtbClaims}.
 */
public final class FtbChunksClaimQuery implements ClaimQuery {
    public static final String ID = "ftbchunks";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return FtbChunksBridge.isAvailable();
    }

    @Override
    public boolean isClaimed(ServerLevel level, BlockPos pos) {
        return FtbChunksBridge.isChunkClaimed(level, pos);
    }

    @Override
    public Optional<String> ownerKey(ServerLevel level, BlockPos pos) {
        return FtbChunksBridge.ownerKey(level, pos);
    }

    @Override
    public boolean protectsExplosions(ServerLevel level, BlockPos pos) {
        if (ExternalClaimGrief.allowed()) {
            return false;
        }
        return isClaimed(level, pos);
    }
}
