package net.unfamily.iskalib.integration.opac;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.unfamily.iskalib.claim.ClaimQuery;
import net.unfamily.iskalib.claim.ExternalClaimGrief;

import java.util.Optional;

public final class OpacClaimQuery implements ClaimQuery {
    public static final String ID = "openpartiesandclaims";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return OpacClaimsBridge.isAvailable();
    }

    @Override
    public boolean isClaimed(ServerLevel level, BlockPos pos) {
        return OpacClaimsBridge.isClaimed(level, pos);
    }

    @Override
    public Optional<String> ownerKey(ServerLevel level, BlockPos pos) {
        return OpacClaimsBridge.ownerKey(level, pos);
    }

    @Override
    public boolean protectsExplosions(ServerLevel level, BlockPos pos) {
        return !ExternalClaimGrief.allowed() && isClaimed(level, pos);
    }
}
