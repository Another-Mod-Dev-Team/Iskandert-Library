package net.unfamily.iskalib.machine.power;

import org.jetbrains.annotations.Nullable;

/**
 * Declares a power channel on a {@link net.unfamily.iskalib.machine.MachineLayout}.
 * FE/UF use layout energy/UF storage; tank kinds bind an existing SlotBlock id.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public record PowerChannelSpec(
        String id,
        PowerChannelKind kind,
        boolean canInsert,
        boolean canExtract,
        @Nullable String boundSlotBlockId) {

    public static PowerChannelSpec fe(boolean canInsert, boolean canExtract) {
        return new PowerChannelSpec(PowerDisplayNames.FE_CHANNEL_ID, PowerChannelKind.FE, canInsert, canExtract, null);
    }

    public static PowerChannelSpec uf(boolean canInsert, boolean canExtract) {
        return new PowerChannelSpec(PowerDisplayNames.UF_CHANNEL_ID, PowerChannelKind.UF, canInsert, canExtract, null);
    }

    public static PowerChannelSpec fluidTank(String slotBlockId, boolean canInsert, boolean canExtract) {
        return new PowerChannelSpec(slotBlockId, PowerChannelKind.FLUID_TANK, canInsert, canExtract, slotBlockId);
    }

    public static PowerChannelSpec gasTank(String slotBlockId, boolean canInsert, boolean canExtract) {
        return new PowerChannelSpec(slotBlockId, PowerChannelKind.GAS_TANK, canInsert, canExtract, slotBlockId);
    }
}
