package net.unfamily.iskalib.machine;

import java.util.Objects;

/**
 * Fixed (code-declared) description of one storage unit inside a {@link SlotBlock}.
 *
 * @param id       stable id within the machine layout
 * @param kind     item / fluid / gas / energy
 * @param role     INPUT / OUTPUT / BOTH
 * @param capacity stack size, fluid/gas mB, or FE capacity depending on {@code kind}
 * @param index    index within the parent block's handler (0-based)
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public record SlotSpec(String id, SlotResourceKind kind, SlotRole role, long capacity, int index) {
    public SlotSpec {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(role, "role");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        if (capacity < 0L) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        if (index < 0) {
            throw new IllegalArgumentException("index must be >= 0");
        }
    }

    public static SlotSpec item(String id, SlotRole role, int stackLimit, int index) {
        return new SlotSpec(id, SlotResourceKind.ITEM, role, stackLimit, index);
    }

    public static SlotSpec fluid(String id, SlotRole role, int capacityMb, int index) {
        return new SlotSpec(id, SlotResourceKind.FLUID, role, capacityMb, index);
    }

    /** Gas tank (fluid transfer API; separate kind for module {@code inc_gas_cap}). */
    public static SlotSpec gas(String id, SlotRole role, int capacityMb, int index) {
        return new SlotSpec(id, SlotResourceKind.GAS, role, capacityMb, index);
    }

    public static SlotSpec energy(String id, SlotRole role, int capacityFe, int index) {
        return new SlotSpec(id, SlotResourceKind.ENERGY, role, capacityFe, index);
    }
}
