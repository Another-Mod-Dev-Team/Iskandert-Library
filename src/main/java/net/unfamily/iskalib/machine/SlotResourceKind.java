package net.unfamily.iskalib.machine;

/**
 * Resource kind for a {@link SlotSpec}.
 * {@link #GAS} uses the same NeoForge fluid transfer backing as {@link #FLUID}
 * but is targeted separately by module capacity bonuses.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public enum SlotResourceKind {
    ITEM,
    FLUID,
    GAS,
    ENERGY
}
