package net.unfamily.iskalib.claim;

import net.unfamily.iskalib.integration.ember.EmberClaimQuery;
import net.unfamily.iskalib.integration.ftbchunks.FtbChunksClaimQuery;
import net.unfamily.iskalib.integration.opac.OpacClaimQuery;
import net.unfamily.iskalib.integration.yawp.YawpClaimQuery;

/**
 * Registers claim sources. Adapters stay idle when their mod is absent.
 */
public final class ClaimBootstrap {
    private static boolean installed;

    private ClaimBootstrap() {}

    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        ClaimQueries.register(new AdminClaimQuery());
        ClaimQueries.register(new FtbChunksClaimQuery());
        ClaimQueries.register(new OpacClaimQuery());
        ClaimQueries.register(new EmberClaimQuery());
        ClaimQueries.register(new YawpClaimQuery());
    }
}
