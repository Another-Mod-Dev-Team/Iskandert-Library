package net.unfamily.iskalib.claim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Per-admin toggle: show Library admin claims that stage rules hide from maps.
 * Default off. Non-operators never see hidden claims.
 */
public final class ClaimShowHidden {
    private static final String ROOT = "iskautils";
    private static final String KEY = "claimShowHidden";

    private ClaimShowHidden() {}

    public static boolean isAdmin(ServerPlayer player) {
        return player != null && player.hasPermissions(2);
    }

    public static boolean isEnabled(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT)) {
            return false;
        }
        return persistent.getCompound(ROOT).getBoolean(KEY);
    }

    public static void setEnabled(ServerPlayer player, boolean enabled) {
        if (player == null) {
            return;
        }
        CompoundTag persistent = player.getPersistentData();
        CompoundTag iska = persistent.contains(ROOT) ? persistent.getCompound(ROOT) : new CompoundTag();
        iska.putBoolean(KEY, enabled);
        persistent.put(ROOT, iska);
    }

    public static boolean canSeeHidden(ServerPlayer player) {
        return isAdmin(player) && isEnabled(player);
    }
}
