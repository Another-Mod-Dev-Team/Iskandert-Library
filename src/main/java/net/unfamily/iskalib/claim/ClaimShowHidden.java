package net.unfamily.iskalib.claim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;

/**
 * Per-admin toggle: show Library admin claims that stage rules hide from maps.
 * Default off. Non-operators never see hidden claims.
 */
public final class ClaimShowHidden {
    private static final String ROOT = "iskautils";
    private static final String KEY = "claimShowHidden";

    private ClaimShowHidden() {}

    public static boolean isAdmin(ServerPlayer player) {
        return player != null && player.permissions().hasPermission(
                new Permission.HasCommandLevel(PermissionLevel.byId(2)));
    }

    public static boolean isEnabled(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        CompoundTag persistent = player.getPersistentData();
        if (!persistent.contains(ROOT)) {
            return false;
        }
        CompoundTag iska = persistent.getCompoundOrEmpty(ROOT);
        return iska.getBoolean(KEY).orElse(false);
    }

    public static void setEnabled(ServerPlayer player, boolean enabled) {
        if (player == null) {
            return;
        }
        CompoundTag persistent = player.getPersistentData();
        CompoundTag iska = persistent.getCompoundOrEmpty(ROOT);
        iska.putBoolean(KEY, enabled);
        persistent.put(ROOT, iska);
    }

    public static boolean canSeeHidden(ServerPlayer player) {
        return isAdmin(player) && isEnabled(player);
    }
}
