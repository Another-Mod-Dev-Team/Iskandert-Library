package net.unfamily.iskalib.machine;

/**
 * Resource kind for a {@link SlotSpec}.
 * {@link #GAS} uses the same NeoForge fluid transfer backing as {@link #FLUID}
 * but is targeted separately by module capacity bonuses.
 */
public enum SlotResourceKind {
    ITEM,
    FLUID,
    GAS,
    ENERGY
}
