package net.unfamily.iskalib.machine;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/**
 * {@link SimpleEnergyHandler} with runtime capacity / transfer limit updates
 * (e.g. module bonuses on top of a fixed {@link MachineLayout} base).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public class ResizableEnergyHandler extends SimpleEnergyHandler {
    public ResizableEnergyHandler(int capacity, int maxInsert, int maxExtract) {
        super(capacity, maxInsert, maxExtract);
    }

    public void setCapacity(int newCapacity) {
        TransferPreconditions.checkNonNegative(newCapacity);
        this.capacity = newCapacity;
        if (this.energy > this.capacity) {
            set(this.capacity);
        }
    }

    public void setTransferLimits(int newMaxInsert, int newMaxExtract) {
        TransferPreconditions.checkNonNegative(newMaxInsert);
        TransferPreconditions.checkNonNegative(newMaxExtract);
        this.maxInsert = newMaxInsert;
        this.maxExtract = newMaxExtract;
    }
}
