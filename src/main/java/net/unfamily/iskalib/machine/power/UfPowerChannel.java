package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import net.unfamily.iskalib.flux.IUnknownFluxStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Unknown Flux–backed power channel.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class UfPowerChannel implements MachinePowerChannel {
    private final IUnknownFluxStorage storage;
    private final boolean canInsert;
    private final boolean canExtract;
    @Nullable
    private final Component displayOverride;

    public UfPowerChannel(IUnknownFluxStorage storage, boolean canInsert, boolean canExtract) {
        this(storage, canInsert, canExtract, null);
    }

    public UfPowerChannel(
            IUnknownFluxStorage storage,
            boolean canInsert,
            boolean canExtract,
            @Nullable Component displayOverride) {
        this.storage = storage;
        this.canInsert = canInsert;
        this.canExtract = canExtract;
        this.displayOverride = displayOverride;
    }

    @Override
    public String id() {
        return PowerDisplayNames.UF_CHANNEL_ID;
    }

    @Override
    public PowerChannelKind kind() {
        return PowerChannelKind.UF;
    }

    @Override
    public long amount() {
        return storage == null ? 0L : storage.getUnknownFlux();
    }

    @Override
    public long capacity() {
        return storage == null ? 0L : storage.getUnknownFluxCapacity();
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
        if (!canExtract || storage == null || amount <= 0L) {
            return amount <= 0L;
        }
        long got = storage.extractUnknownFlux(amount, true);
        if (got < amount) {
            return false;
        }
        storage.extractUnknownFlux(amount, false);
        return true;
    }

    @Override
    public boolean tryProduce(long amount) {
        if (!canInsert || storage == null || amount <= 0L) {
            return amount <= 0L;
        }
        long put = storage.insertUnknownFlux(amount, true);
        if (put < amount) {
            return false;
        }
        storage.insertUnknownFlux(amount, false);
        return true;
    }
}
