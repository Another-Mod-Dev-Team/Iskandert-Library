package net.unfamily.iskalib.integration.ember;

import net.minecraft.server.level.ServerPlayer;
import net.unfamily.iskalib.team.ExternalTeamSnapshot;
import net.unfamily.iskalib.team.TeamProvider;

import java.util.Optional;

public final class EmberTeamsProvider implements TeamProvider {
    public static final String ID = "embersteamsandclaims";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return EmberTeamsBridge.isAvailable();
    }

    @Override
    public Optional<ExternalTeamSnapshot> snapshotFor(ServerPlayer player) {
        return EmberTeamsBridge.snapshotFor(player);
    }

    @Override
    public Optional<ExternalTeamSnapshot> snapshotByKey(String teamKey) {
        return EmberTeamsBridge.snapshotByKey(teamKey);
    }
}
