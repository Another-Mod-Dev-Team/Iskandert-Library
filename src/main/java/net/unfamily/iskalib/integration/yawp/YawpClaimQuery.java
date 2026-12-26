package net.unfamily.iskalib.integration.yawp;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.unfamily.iskalib.claim.ClaimQuery;
import net.unfamily.iskalib.claim.ExternalClaimGrief;

import java.util.Optional;

public final class YawpClaimQuery implements ClaimQuery {
    public static final String ID = "yawp";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return YawpClaimsBridge.isAvailable();
    }

    @Override
    public boolean isClaimed(ServerLevel level, BlockPos pos) {
        return YawpClaimsBridge.isClaimed(level, pos);
    }

    @Override
    public Optional<String> ownerKey(ServerLevel level, BlockPos pos) {
        return YawpClaimsBridge.ownerKey(level, pos);
    }

    @Override
    public boolean protectsExplosions(ServerLevel level, BlockPos pos) {
        return !ExternalClaimGrief.allowed() && isClaimed(level, pos);
    }
}
