package net.unfamily.iskalib.machine.power;

/** Backend storage kind for a {@link MachinePowerChannel}. */
public enum PowerChannelKind {
    /** NeoForge EnergyHandler (FE); UI may display as RF. */
    FE,
    /** Unknown Flux storage. */
    UF,
    /** Millibuckets from an existing liquid SlotBlock tank. */
    FLUID_TANK,
    /** Millibuckets from an existing gas SlotBlock tank. */
    GAS_TANK
}
