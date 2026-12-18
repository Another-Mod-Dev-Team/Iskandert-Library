package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Power channel backed by an existing fluid/gas tank SlotBlock (mB as energy cost).
 * Does not allocate a second storage — binds the layout handler by id.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class TankPowerChannel implements MachinePowerChannel {
    private final String slotBlockId;
    private final PowerChannelKind kind;
    private final IFluidHandler tank;
    private final boolean canInsert;
    private final boolean canExtract;
    private final Component displayName;
    private final int index;

    public TankPowerChannel(
            String slotBlockId,
            PowerChannelKind kind,
            IFluidHandler tank,
            boolean canInsert,
            boolean canExtract,
            Component displayName) {
        this(slotBlockId, kind, tank, canInsert, canExtract, displayName, 0);
    }

    public TankPowerChannel(
            String slotBlockId,
            PowerChannelKind kind,
            IFluidHandler tank,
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
        FluidStack stack = tank == null || index >= tank.getTanks() ? null : tank.getFluidInTank(index);
        return stack == null || stack.isEmpty() ? 0L : stack.getAmount();
    }

    @Override
    public long capacity() {
        return tank == null || index >= tank.getTanks() ? 0L : tank.getTankCapacity(index);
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
        if (!canExtract || tank == null || amount <= 0L || index >= tank.getTanks()) {
            return amount <= 0L;
        }
        if (amount > Integer.MAX_VALUE) {
            return false;
        }
        FluidStack current = tank.getFluidInTank(index);
        if (current == null || current.isEmpty()) {
            return false;
        }
        int want = (int) amount;
        FluidStack request = current.copyWithAmount(want);
        // Simulate first: only execute when the full amount can be drained.
        FluidStack simulated = tank.drain(request, IFluidHandler.FluidAction.SIMULATE);
        if (simulated.isEmpty() || simulated.getAmount() < want) {
            return false;
        }
        FluidStack drained = tank.drain(request, IFluidHandler.FluidAction.EXECUTE);
        return !drained.isEmpty() && drained.getAmount() >= want;
    }

    @Override
    public boolean tryProduce(long amount) {
        if (!canInsert || tank == null || amount <= 0L || index >= tank.getTanks()) {
            return amount <= 0L;
        }
        if (amount > Integer.MAX_VALUE) {
            return false;
        }
        FluidStack current = tank.getFluidInTank(index);
        if (current == null || current.isEmpty()) {
            return false;
        }
        int want = (int) amount;
        FluidStack request = current.copyWithAmount(want);
        int simulated = tank.fill(request, IFluidHandler.FluidAction.SIMULATE);
        if (simulated < want) {
            return false;
        }
        int filled = tank.fill(request, IFluidHandler.FluidAction.EXECUTE);
        return filled >= want;
    }
}
