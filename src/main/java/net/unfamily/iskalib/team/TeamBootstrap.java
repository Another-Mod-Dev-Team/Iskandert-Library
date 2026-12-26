package net.unfamily.iskalib.team;

import net.unfamily.iskalib.integration.ember.EmberTeamsProvider;
import net.unfamily.iskalib.integration.ftbteams.FtbTeamsProvider;
import net.unfamily.iskalib.integration.opac.OpacTeamsProvider;

/**
 * Registers team providers. Additional adapters are added by later integrations.
 */
public final class TeamBootstrap {
    private static boolean installed;

    private TeamBootstrap() {}

    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        TeamProviderRegistry.register(new FtbTeamsProvider());
        TeamProviderRegistry.register(new OpacTeamsProvider());
        TeamProviderRegistry.register(new EmberTeamsProvider());
    }
}
