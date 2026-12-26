package net.unfamily.iskalib.claim;

import net.unfamily.iskalib.IskaLibConfig;

/**
 * Shared grief switch for Library explosions vs external claim mods.
 *
 * <p>{@code explosionGriefExternalClaims} is the current key. The legacy
 * {@code explosionGriefFtbClaims} key is still honoured: grief is allowed when
 * <em>either</em> flag is true.
 */
public final class ExternalClaimGrief {
    private ExternalClaimGrief() {}

    public static boolean allowed() {
        return flag(IskaLibConfig.EXPLOSION_GRIEF_EXTERNAL_CLAIMS)
                || flag(IskaLibConfig.EXPLOSION_GRIEF_FTB_CLAIMS);
    }

    private static boolean flag(net.neoforged.neoforge.common.ModConfigSpec.BooleanValue value) {
        if (!IskaLibConfig.SPEC.isLoaded()) {
            return value.getDefault();
        }
        return value.get();
    }
}
