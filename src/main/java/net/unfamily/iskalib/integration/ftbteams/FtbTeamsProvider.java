package net.unfamily.iskalib.integration.ftbteams;

import net.minecraft.server.level.ServerPlayer;
import net.unfamily.iskalib.team.ExternalTeamSnapshot;
import net.unfamily.iskalib.team.TeamProvider;

import java.util.Optional;

/**
 * FTB Teams adapter for {@link TeamProvider}. Loaded only when FTB Teams is present.
 */
public final class FtbTeamsProvider implements TeamProvider {
    public static final String ID = "ftbteams";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return FtbTeamsBridge.isAvailable();
    }

    @Override
    public Optional<ExternalTeamSnapshot> snapshotFor(ServerPlayer player) {
        return FtbTeamsBridge.getEffectiveTeamSnapshot(player).map(FtbTeamsProvider::toExternal);
    }

    @Override
    public Optional<ExternalTeamSnapshot> snapshotByKey(String teamKey) {
        return FtbTeamsBridge.getSnapshotByTeamKey(teamKey).map(FtbTeamsProvider::toExternal);
    }

    @Override
    public void init() {
        FtbTeamsEvents.init();
    }

    private static ExternalTeamSnapshot toExternal(FtbTeamSnapshot snap) {
        return new ExternalTeamSnapshot(
                snap.teamKey(),
                snap.displayName(),
                snap.ownerId(),
                snap.members(),
                snap.assistants());
    }
}
