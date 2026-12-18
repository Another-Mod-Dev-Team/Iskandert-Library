package net.unfamily.iskalib.machine;

/**
 * Whether a {@link SlotBlock} stores one copy per parallel lane or a single shared set.
 *
 * <ul>
 *   <li>{@link #PER_LANE} — slot indices follow {@code lane * perLane + template}; eligible for
 *       auto-split balancing and lane-trimmed automation exposure.
 *   <li>{@link #SHARED} — one independent set for every lane (e.g. foundry electrodes); never
 *       balanced, never trimmed by active lane count.
 * </ul>
  * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public enum LaneScope {
    PER_LANE,
    SHARED;

    /** Default scope for blocks built without an explicit choice. */
    public static final LaneScope DEFAULT = PER_LANE;
}
