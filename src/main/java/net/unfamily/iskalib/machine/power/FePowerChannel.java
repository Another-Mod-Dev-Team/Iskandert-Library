package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * FE-backed power channel. UI label via {@link PowerDisplayNames}.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class FePowerChannel implements MachinePowerChannel {
    private final IEnergyStorage energy;
    private final boolean canInsert;
    private final boolean canExtract;
    @Nullable
    private final Component displayOverride;

    public FePowerChannel(IEnergyStorage energy, boolean canInsert, boolean canExtract) {
        this(energy, canInsert, canExtract, null);
    }

    public FePowerChannel(
            IEnergyStorage energy, boolean canInsert, boolean canExtract, @Nullable Component displayOverride) {
        this.energy = energy;
        this.canInsert = canInsert;
        this.canExtract = canExtract;
        this.displayOverride = displayOverride;
    }

    @Override
    public String id() {
        return PowerDisplayNames.FE_CHANNEL_ID;
    }

    @Override
    public PowerChannelKind kind() {
        return PowerChannelKind.FE;
    }

    @Override
    public long amount() {
        return energy == null ? 0L : energy.getEnergyStored();
    }

    @Override
    public long capacity() {
        return energy == null ? 0L : energy.getMaxEnergyStored();
    }

    @Override
    public boolean canInsert() {
        return canInsert;
    }

    @Override
    public boolean canExtract() {
        return canExtract;
    }

    @Override
    public Component displayName() {
        return displayOverride != null ? displayOverride : PowerDisplayNames.forChannel(id());
    }

    @Override
    public boolean tryConsume(long amount) {
        if (!canExtract || energy == null || amount <= 0L) {
            return amount <= 0L;
        }
        if (amount > Integer.MAX_VALUE) {
            return false;
        }
        int want = (int) amount;
        // Simulate first: legacy IEnergyStorage has no atomic transaction, so only execute when the
        // full amount is available.
        int simulated = energy.extractEnergy(want, true);
        if (simulated < want) {
            return false;
        }
        int extracted = energy.extractEnergy(want, false);
        return extracted >= want;
    }

    @Override
    public boolean tryProduce(long amount) {
        if (!canInsert || energy == null || amount <= 0L) {
            return amount <= 0L;
        }
        if (amount > Integer.MAX_VALUE) {
            return false;
        }
        int want = (int) amount;
        int simulated = energy.receiveEnergy(want, true);
        if (simulated < want) {
            return false;
        }
        int inserted = energy.receiveEnergy(want, false);
        return inserted >= want;
    }
}
