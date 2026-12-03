package net.unfamily.iskalib.machine;

/**
 * Resource kind for a {@link SlotSpec}.
 * {@link #GAS} uses the same NeoForge fluid transfer backing as {@link #FLUID}
 * but is targeted separately by module capacity bonuses.
 *
 * @apiNote <strong>DO NOT USE from public mods yet.</strong> Incomplete machine engine — contracts
 *     may still change (breaking). Private WIP consumers only until the Library marks this ready.
 */
public enum SlotResourceKind {
    ITEM,
    FLUID,
    GAS,
    ENERGY
}
