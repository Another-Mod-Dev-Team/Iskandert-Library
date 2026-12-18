package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

/**
 * Power channel backed by an existing fluid/gas tank SlotBlock (mB as energy cost).
 * Does not allocate a second storage — binds the layout handler by id.
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class TankPowerChannel implements MachinePowerChannel {
    private final String slotBlockId;
    private final PowerChannelKind kind;
    private final ResourceHandler<FluidResource> tank;
    private final boolean canInsert;
    private final boolean canExtract;
    private final Component displayName;
    private final int index;

    public TankPowerChannel(
            String slotBlockId,
            PowerChannelKind kind,
            ResourceHandler<FluidResource> tank,
            boolean canInsert,
            boolean canExtract,
            Component displayName) {
        this(slotBlockId, kind, tank, canInsert, canExtract, displayName, 0);
    }

    public TankPowerChannel(
            String slotBlockId,
            PowerChannelKind kind,
            ResourceHandler<FluidResource> tank,
            boolean canInsert,
            boolean canExtract,
            Component displayName,
            int index) {
        if (kind != PowerChannelKind.FLUID_TANK && kind != PowerChannelKind.GAS_TANK) {
            throw new IllegalArgumentException("TankPowerChannel requires FLUID_TANK or GAS_TANK");
        }
        this.slotBlockId = slotBlockId;
        this.kind = kind;
        this.tank = tank;
        this.canInsert = canInsert;
        this.canExtract = canExtract;
        this.displayName = displayName;
        this.index = Math.max(0, index);
    }

    @Override
    public String id() {
        return slotBlockId;
    }

    @Override
    public PowerChannelKind kind() {
        return kind;
    }

    @Override
    public long amount() {
        if (tank == null || index >= tank.size()) {
            return 0L;
        }
        return tank.getAmountAsLong(index);
    }

    @Override
    public long capacity() {
        if (tank == null || index >= tank.size()) {
            return 0L;
        }
        return tank.getCapacityAsLong(index, tank.getResource(index));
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
    @Nullable
    public String boundSlotBlockId() {
        return slotBlockId;
    }

    @Override
    public Component displayName() {
        return displayName != null ? displayName : Component.literal(slotBlockId);
    }

    @Override
    public boolean tryConsume(long amount) {
        if (!canExtract || tank == null || amount <= 0L || index >= tank.size()) {
            return amount <= 0L;
        }
        if (amount > Integer.MAX_VALUE) {
            return false;
        }
        FluidResource resource = tank.getResource(index);
        if (resource.isEmpty()) {
            return false;
        }
        int want = (int) amount;
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = tank.extract(index, resource, want, tx);
            if (extracted < want) {
                return false;
            }
            tx.commit();
            return true;
        }
    }

    @Override
    public boolean tryProduce(long amount) {
        if (!canInsert || tank == null || amount <= 0L || index >= tank.size()) {
            return amount <= 0L;
        }
        if (amount > Integer.MAX_VALUE) {
            return false;
        }
        FluidResource resource = tank.getResource(index);
        if (resource.isEmpty()) {
            return false;
        }
        int want = (int) amount;
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = tank.insert(index, resource, want, tx);
            if (inserted < want) {
                return false;
            }
            tx.commit();
            return true;
        }
    }
}
