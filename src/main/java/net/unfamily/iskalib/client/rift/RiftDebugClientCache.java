package net.unfamily.iskalib.client.rift;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.unfamily.iskalib.network.RiftDebugSyncS2CPayload;
import net.unfamily.iskalib.rift.RiftDebugPose;

/** Client snapshot of debug rifts received from the server. */
public final class RiftDebugClientCache {
    private static final List<RiftDebugPose> RIFTS = new CopyOnWriteArrayList<>();

    private RiftDebugClientCache() {}

    public static void apply(RiftDebugSyncS2CPayload payload) {
        RIFTS.clear();
        if (payload != null && payload.rifts() != null) {
            RIFTS.addAll(payload.rifts());
        }
    }

    public static List<RiftDebugPose> rifts() {
        return RIFTS;
    }
}
