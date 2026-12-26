package net.unfamily.iskalib.claim;

import net.neoforged.fml.ModList;

/**
 * Cubic 16x16x16 claims are accepted only when a cubic-chunk engine is loaded.
 */
public final class CubicClaimSupport {
    private CubicClaimSupport() {}

    public static boolean isAvailable() {
        ModList mods = ModList.get();
        return mods.isLoaded("bettercubicchunks") || mods.isLoaded("chunks3");
    }
}
