package net.unfamily.iskalib.machine;

import java.util.List;
import java.util.Objects;

/**
 * Named group of slots (machine-dependent partition: item inputs, fluid1, fluid2, …).
 *
 * @param id        filterable id used by {@link SideFaceConfig} typed mode / filters
 * @param kind      shared resource kind for this block
 * @param role      dominant role for GenericIO matching
 * @param laneScope whether the block repeats per parallel lane ({@link LaneScope#PER_LANE}) or is
 *     one shared set for every lane ({@link LaneScope#SHARED}); drives auto-split eligibility and
 *     lane-trimmed automation exposure
 * @param slots     ordered specs (indices local to this block's handler)
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public record SlotBlock(String id, SlotResourceKind kind, SlotRole role, LaneScope laneScope, List<SlotSpec> slots) {
    public SlotBlock {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(laneScope, "laneScope");
        Objects.requireNonNull(slots, "slots");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        slots = List.copyOf(slots);
        for (SlotSpec slot : slots) {
            if (slot.kind() != kind) {
                throw new IllegalArgumentException(
                        "Slot " + slot.id() + " kind " + slot.kind() + " != block kind " + kind);
            }
        }
    }

    /** Legacy constructor: defaults to {@link LaneScope#DEFAULT} (per-lane). */
    public SlotBlock(String id, SlotResourceKind kind, SlotRole role, List<SlotSpec> slots) {
        this(id, kind, role, LaneScope.DEFAULT, slots);
    }

    public int size() {
        return slots.size();
    }

    /** Convenience factory: per-lane block. */
    public static SlotBlock perLane(String id, SlotResourceKind kind, SlotRole role, List<SlotSpec> slots) {
        return new SlotBlock(id, kind, role, LaneScope.PER_LANE, slots);
    }

    /** Convenience factory: single shared set across all lanes. */
    public static SlotBlock shared(String id, SlotResourceKind kind, SlotRole role, List<SlotSpec> slots) {
        return new SlotBlock(id, kind, role, LaneScope.SHARED, slots);
    }
}
