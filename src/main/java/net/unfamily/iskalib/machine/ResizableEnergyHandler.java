package net.unfamily.iskalib.machine;

import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/**
 * {@link SimpleEnergyHandler} with runtime capacity / transfer limit updates
 * (e.g. module bonuses on top of a fixed {@link MachineLayout} base).
 *
 * @apiNote <strong>DO NOT USE from public mods yet.</strong> Incomplete machine engine — contracts
 *     may still change (breaking). Private WIP consumers only until the Library marks this ready.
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
