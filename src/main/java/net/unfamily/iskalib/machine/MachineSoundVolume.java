package net.unfamily.iskalib.machine;

/**
 * Per-machine work-sound level. Cycle: {@link #HALF} → {@link #MUTE} → {@link #FULL} → {@link #HALF}.
 * Default for new machines is {@link #HALF}.
 *
 * <p>GUI labels say 50% / 100%, but playback is quieter than a legacy unmuted base:
 * {@link #FULL} (GUI 100%) → 50% of that base, {@link #HALF} (GUI 50%) → 25% of that base.
  * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public enum MachineSoundVolume {
    /** GUI "50%" — plays at 25% of the old unmuted absolute volume. */
    HALF(0.25F),
    /** No work sounds. */
    MUTE(0.0F),
    /** GUI "100%" — plays at 50% of the old unmuted absolute volume. */
    FULL(0.5F);

    /** Multiplier on the legacy absolute base (old unmuted = 1.0). */
    private final float multiplier;

    MachineSoundVolume(float multiplier) {
        this.multiplier = multiplier;
    }

    public float multiplier() {
        return multiplier;
    }

    public boolean plays() {
        return multiplier > 0.0F;
    }

    public MachineSoundVolume next() {
        return switch (this) {
            case HALF -> MUTE;
            case MUTE -> FULL;
            case FULL -> HALF;
        };
    }

    public MachineSoundVolume previous() {
        return switch (this) {
            case HALF -> FULL;
            case MUTE -> HALF;
            case FULL -> MUTE;
        };
    }

    public static MachineSoundVolume byOrdinal(int ordinal) {
        MachineSoundVolume[] values = values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    /** Pre-cycle {@code soundEnabled}: on → FULL (GUI 100% = half the old absolute), off → MUTE. */
    public static MachineSoundVolume fromLegacyEnabled(boolean enabled) {
        return enabled ? FULL : MUTE;
    }
}
