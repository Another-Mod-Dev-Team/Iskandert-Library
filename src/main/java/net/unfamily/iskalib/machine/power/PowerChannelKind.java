package net.unfamily.iskalib.machine.power;

/** Backend storage kind for a {@link MachinePowerChannel}.  * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     provided on our side (machineDataVersion hook).
 */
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
