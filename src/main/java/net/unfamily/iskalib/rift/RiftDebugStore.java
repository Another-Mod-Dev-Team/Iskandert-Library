package net.unfamily.iskalib.rift;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.unfamily.iskalib.network.IskaLibNetworking;

/**
 * In-memory debug rifts for {@code /iska_lib_rift}. Cleared on server stop.
 */
public final class RiftDebugStore {
    private static final List<RiftDebugPose> RIFTS = new ArrayList<>();

    private RiftDebugStore() {}

    public static synchronized List<RiftDebugPose> snapshot() {
        return List.copyOf(RIFTS);
    }

    public static synchronized RiftDebugPose spawnInFrontOf(ServerPlayer player, float corruption) {
        Vec3 look = player.getLookAngle();
        Vec3 at = player.getEyePosition().add(look.x * 2.5D, -0.4D, look.z * 2.5D);
        RiftDebugPose pose = new RiftDebugPose(
                player.level().dimension().identifier().toString(),
                at.x,
                at.y,
                at.z,
                yawFromPosition(at.x, at.y, at.z),
                corruption);
        RIFTS.add(pose);
        syncAll(player.level().getServer());
        return pose;
    }

    public static synchronized int setCorruption(MinecraftServer server, float corruption) {
        for (int i = 0; i < RIFTS.size(); i++) {
            RIFTS.set(i, RIFTS.get(i).withCorruption(corruption));
        }
        int updated = RIFTS.size();
        syncAll(server);
        return updated;
    }

    public static synchronized int clear(MinecraftServer server) {
        int removed = RIFTS.size();
        RIFTS.clear();
        syncAll(server);
        return removed;
    }

    public static synchronized void syncAll(MinecraftServer server) {
        IskaLibNetworking.syncRifts(server);
    }

    /** Stable yaw derived from world position so nearby rifts do not share one facing. */
    public static float yawFromPosition(double x, double y, double z) {
        long bits = Double.doubleToLongBits(x) * 31L
                + Double.doubleToLongBits(y) * 17L
                + Double.doubleToLongBits(z);
        bits ^= bits >>> 33;
        bits *= 0xff51afd7ed558ccdL;
        bits ^= bits >>> 33;
        return (bits & 0xFFFFL) * (360.0f / 65536.0f);
    }
}
