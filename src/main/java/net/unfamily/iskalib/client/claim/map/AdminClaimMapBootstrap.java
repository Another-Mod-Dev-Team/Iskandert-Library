package net.unfamily.iskalib.client.claim.map;

import net.neoforged.fml.ModList;
import net.unfamily.iskalib.IskaLib;
import net.unfamily.iskalib.IskaLibConfig;

/**
 * Hooks client map overlays for Library admin claims only.
 */
public final class AdminClaimMapBootstrap {
    private static boolean hooked;

    private AdminClaimMapBootstrap() {}

    public static void hookOnce() {
        if (hooked || !IskaLib.isPhysicalClient()) {
            return;
        }
        hooked = true;
        if (!overlaysEnabled()) {
            return;
        }
        if (ModList.get().isLoaded("journeymap")) {
            try {
                Class.forName("net.unfamily.iskalib.client.claim.map.JourneyMapAdminClaimOverlays")
                        .getMethod("install")
                        .invoke(null);
            } catch (Throwable t) {
                IskaLib.LOGGER.debug("JourneyMap admin claim overlays unavailable: {}", t.getMessage());
            }
        }
        if (ModList.get().isLoaded("ftbchunks")) {
            try {
                Class.forName("net.unfamily.iskalib.client.claim.map.FtbChunksAdminClaimLayer")
                        .getMethod("install")
                        .invoke(null);
            } catch (Throwable t) {
                IskaLib.LOGGER.debug("FTB Chunks admin claim layer unavailable: {}", t.getMessage());
            }
        }
        if (ModList.get().isLoaded("xaeroworldmap") || ModList.get().isLoaded("xaerominimap")) {
            try {
                Class.forName("net.unfamily.iskalib.client.claim.map.XaeroAdminClaimRefresh")
                        .getMethod("install")
                        .invoke(null);
            } catch (Throwable t) {
                IskaLib.LOGGER.debug("Xaero admin claim refresh unavailable: {}", t.getMessage());
            }
        }
    }

    public static boolean overlaysEnabled() {
        if (!IskaLibConfig.SPEC.isLoaded()) {
            return IskaLibConfig.MAP_OVERLAYS_ENABLED.getDefault();
        }
        return IskaLibConfig.MAP_OVERLAYS_ENABLED.get();
    }
}
