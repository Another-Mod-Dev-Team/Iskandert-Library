package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Backend storage kind for a {@link MachinePowerChannel}.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public enum PowerChannelKind {
    /** NeoForge FE energy storage ({@code IEnergyStorage}); UI may display as RF. */
    FE,
    /** Unknown Flux storage. */
    UF,
    /** Fluid tank bound to a slot-block. */
    FLUID_TANK,
    /** Gas tank bound to a slot-block. */
    GAS_TANK
}
