package net.unfamily.iskalib.rift;

/**
 * Debug-only rift placement used by the test renderer. Not persisted.
 *
 * @param corruption 0 = clean, 1 = fully corrupted
 */
public record RiftDebugPose(String dimension, double x, double y, double z, float yaw, float corruption) {
    public RiftDebugPose {
        corruption = Math.max(0.0f, Math.min(1.0f, corruption));
    }

    public RiftDebugPose withCorruption(float value) {
        return new RiftDebugPose(dimension, x, y, z, yaw, value);
    }
}
