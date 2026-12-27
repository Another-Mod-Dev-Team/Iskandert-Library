package net.unfamily.iskalib.claim;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Map overlay filter for admin claims hidden by Another Stages {@code visible: false}.
 */
public final class ClaimMapVisibility {
    private ClaimMapVisibility() {}

    public static boolean hiddenFromMaps(AdminClaim claim) {
        return claim != null && ClaimStageRuleHooks.isClaimMapHidden(claim.id());
    }

    public static List<AdminClaim> visibleTo(ServerPlayer player, Iterable<AdminClaim> claims) {
        List<AdminClaim> out = new ArrayList<>();
        if (claims == null) {
            return out;
        }
        boolean showHidden = ClaimShowHidden.canSeeHidden(player);
        for (AdminClaim claim : claims) {
            if (claim == null) {
                continue;
            }
            if (!hiddenFromMaps(claim) || showHidden) {
                out.add(claim);
            }
        }
        return out;
    }
}
