package net.unfamily.iskalib.claim;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

public final class AdminClaimQuery implements ClaimQuery {
    public static final String ID = "iska_lib_admin";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return AdminClaimApi.enforcementEnabled();
    }

    @Override
    public boolean isClaimed(ServerLevel level, BlockPos pos) {
        return AdminClaimApi.at(level, pos).isPresent();
    }

    @Override
    public Optional<String> ownerKey(ServerLevel level, BlockPos pos) {
        return AdminClaimApi.at(level, pos).map(AdminClaim::id);
    }

    @Override
    public boolean protectsExplosions(ServerLevel level, BlockPos pos) {
        return AdminClaimApi.protectsLibraryExplosion(level, pos);
    }
}
