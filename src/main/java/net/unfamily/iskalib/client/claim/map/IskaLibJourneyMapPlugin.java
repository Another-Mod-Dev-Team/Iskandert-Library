package net.unfamily.iskalib.client.claim.map;

import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.common.JourneyMapPlugin;
import net.unfamily.iskalib.IskaLib;

@JourneyMapPlugin(apiVersion = "2.0.0")
public final class IskaLibJourneyMapPlugin implements IClientPlugin {
    @Override
    public String getModId() {
        return IskaLib.MOD_ID;
    }

    @Override
    public void initialize(IClientAPI jmClientApi) {
        JourneyMapAdminClaimOverlays.bind(jmClientApi);
    }
}
