package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

/** FE-backed power channel. UI label via {@link PowerDisplayNames}. 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class FePowerChannel implements MachinePowerChannel {
    private final EnergyHandler energy;
    private final boolean canInsert;
    private final boolean canExtract;
    @Nullable
    private final Component displayOverride;

    public FePowerChannel(EnergyHandler energy, boolean canInsert, boolean canExtract) {
        this(energy, canInsert, canExtract, null);
    }

    public FePowerChannel(
            EnergyHandler energy, boolean canInsert, boolean canExtract, @Nullable Component displayOverride) {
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
        return energy == null ? 0L : energy.getAmountAsLong();
    }

    @Override
    public long capacity() {
        return energy == null ? 0L : energy.getCapacityAsLong();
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
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = energy.extract(want, tx);
            if (extracted < want) {
                return false;
            }
            tx.commit();
            return true;
        }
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
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = energy.insert(want, tx);
            if (inserted < want) {
                return false;
            }
            tx.commit();
            return true;
        }
    }
}
