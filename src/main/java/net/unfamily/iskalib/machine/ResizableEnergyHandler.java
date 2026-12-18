package net.unfamily.iskalib.machine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.unfamily.iskalib.flux.IUnknownFluxStorage;

/**
 * FE energy buffer with runtime capacity / transfer limit updates (e.g. module bonuses on top of a
 * fixed {@link MachineLayout} base). Persists to/from a {@code CompoundTag} child.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public class ResizableEnergyHandler implements IEnergyStorage {
    protected int capacity;
    protected int maxInsert;
    protected int maxExtract;
    protected int energy;
    private final Runnable onChanged;
    private int previousAmount;

    public ResizableEnergyHandler(int capacity, int maxInsert, int maxExtract) {
        this(capacity, maxInsert, maxExtract, null);
    }

    public ResizableEnergyHandler(int capacity, int maxInsert, int maxExtract, Runnable onChanged) {
        this.capacity = Math.max(0, capacity);
        this.maxInsert = Math.max(0, maxInsert);
        this.maxExtract = Math.max(0, maxExtract);
        this.onChanged = onChanged;
    }

    /** Invoked after any successful mutation (receive / extract / setCapacity trim). */
    protected void onEnergyChanged(int previousAmount) {
        if (onChanged != null) {
            onChanged.run();
        }
    }

    public void setCapacity(int newCapacity) {
        if (newCapacity < 0) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        int prev = this.energy;
        this.capacity = newCapacity;
        if (this.energy > this.capacity) {
            this.energy = this.capacity;
        }
        if (this.energy != prev) {
            onEnergyChanged(prev);
        }
    }

    public void setTransferLimits(int newMaxInsert, int newMaxExtract) {
        if (newMaxInsert < 0 || newMaxExtract < 0) {
            throw new IllegalArgumentException("transfer limits must be >= 0");
        }
        this.maxInsert = newMaxInsert;
        this.maxExtract = newMaxExtract;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int accepted = Math.min(Math.min(toReceive, maxInsert), capacity - energy);
        if (accepted <= 0) {
            return 0;
        }
        if (!simulate) {
            int prev = energy;
            energy += accepted;
            onEnergyChanged(prev);
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        int extracted = Math.min(Math.min(toExtract, maxExtract), energy);
        if (extracted <= 0) {
            return 0;
        }
        if (!simulate) {
            int prev = energy;
            energy -= extracted;
            onEnergyChanged(prev);
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        return energy;
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity;
    }

    @Override
    public boolean canExtract() {
        return maxExtract > 0;
    }

    @Override
    public boolean canReceive() {
        return maxInsert > 0;
    }

    public void save(net.minecraft.nbt.CompoundTag tag) {
        tag.putInt("energy", energy);
        tag.putInt("capacity", capacity);
        tag.putInt("maxInsert", maxInsert);
        tag.putInt("maxExtract", maxExtract);
    }

    public void load(net.minecraft.nbt.CompoundTag tag) {
        this.energy = tag.contains("energy") ? tag.getInt("energy") : 0;
        this.capacity = tag.contains("capacity") ? tag.getInt("capacity") : this.capacity;
        this.maxInsert = tag.contains("maxInsert") ? tag.getInt("maxInsert") : this.maxInsert;
        this.maxExtract = tag.contains("maxExtract") ? tag.getInt("maxExtract") : this.maxExtract;
        if (this.energy > this.capacity) {
            this.energy = this.capacity;
        }
    }
}
