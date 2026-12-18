package net.unfamily.iskalib.machine;

/**
 * Per-face side configuration mode.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public enum SideMode {
    /** Default smooth side: all slots / energy IO per machine v1 rules. */
    UNSET,
    /**
     * Cosmetic port only: same IO rules as {@link #UNSET}, but the world overlay draws an untinted
     * port (no role color layer).
     */
    PORT_ONLY,
    /** Thermal-style INPUT / OUTPUT / BOTH without binding a slot-block. */
    GENERIC_IO,
    /** Face bound to one or more slot-block ids (plus optional filter). */
    TYPED,
    /** Face locked: expose nothing. */
    LOCK
}
