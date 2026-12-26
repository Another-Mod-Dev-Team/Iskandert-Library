package net.unfamily.iskalib.integration.opac;

import net.minecraft.server.level.ServerPlayer;
import net.unfamily.iskalib.team.ExternalTeamSnapshot;
import net.unfamily.iskalib.team.TeamProvider;

import java.util.Optional;

public final class OpacTeamsProvider implements TeamProvider {
    public static final String ID = "openpartiesandclaims";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean isAvailable() {
        return OpacTeamsBridge.isAvailable();
    }

    @Override
    public Optional<ExternalTeamSnapshot> snapshotFor(ServerPlayer player) {
        return OpacTeamsBridge.snapshotFor(player);
    }

    @Override
    public Optional<ExternalTeamSnapshot> snapshotByKey(String teamKey) {
        return OpacTeamsBridge.snapshotByKey(teamKey);
    }
}
