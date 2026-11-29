package net.unfamily.iskalib.machine;

/**
 * Per-face side configuration mode.
 */
public enum SideMode {
    /** Default smooth side: all slots / energy IO per machine v1 rules. */
    UNSET,
    /** Thermal-style INPUT / OUTPUT / BOTH without binding a slot-block. */
    GENERIC_IO,
    /** Face bound to one or more slot-block ids (plus optional filter). */
    TYPED,
    /** Face locked: expose nothing. */
    LOCK
}
