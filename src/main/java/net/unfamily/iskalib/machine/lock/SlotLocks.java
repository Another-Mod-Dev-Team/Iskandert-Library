package net.unfamily.iskalib.machine.lock;

import net.minecraft.nbt.CompoundTag;

/**
 * Per-template-index slot locks for advanced machines.
 *
 * <p>In a factory, locking template index {@code i} of a slot block locks that same index on
 * <em>every</em> parallel lane ({@code lane * perLane + i}). Distinct from side-face lock mode.
 *
 * <p>Block id constants are shared conventions; consumers may use additional ids via
 * {@link #isTemplateLocked(String, int)} only when registered in the switch — prefer the standard
 * ids below for cross-mod GUI.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class SlotLocks {
    public static final String BLOCK_ITEM_INPUT = "item_input";
    public static final String BLOCK_ITEM_OUTPUT = "item_output";
    public static final String BLOCK_FLUID_INPUT = "fluid_input";
    public static final String BLOCK_FLUID_TANK = "fluid_tank";
    public static final String BLOCK_FLUID_OUTPUT = "fluid_output";

    private int itemInputMask;
    private int itemOutputMask;
    private int fluidInputMask;
    private int fluidOutputMask;

    public int itemInputMask() {
        return itemInputMask;
    }

    public int itemOutputMask() {
        return itemOutputMask;
    }

    public int fluidInputMask() {
        return fluidInputMask;
    }

    public int fluidOutputMask() {
        return fluidOutputMask;
    }

    public void setMasks(int itemInput, int itemOutput, int fluidOutput) {
        setMasks(itemInput, itemOutput, 0, fluidOutput);
    }

    public void setMasks(int itemInput, int itemOutput, int fluidInput, int fluidOutput) {
        this.itemInputMask = itemInput;
        this.itemOutputMask = itemOutput;
        this.fluidInputMask = fluidInput;
        this.fluidOutputMask = fluidOutput;
    }

    public boolean isTemplateLocked(String blockId, int templateIndex) {
        if (templateIndex < 0 || templateIndex >= 31) {
            return false;
        }
        int bit = 1 << templateIndex;
        return switch (blockId) {
            case BLOCK_ITEM_INPUT -> (itemInputMask & bit) != 0;
            case BLOCK_ITEM_OUTPUT -> (itemOutputMask & bit) != 0;
            case BLOCK_FLUID_INPUT, BLOCK_FLUID_TANK -> (fluidInputMask & bit) != 0;
            case BLOCK_FLUID_OUTPUT -> (fluidOutputMask & bit) != 0;
            default -> false;
        };
    }

    /**
     * Whether the absolute handler index is locked given slots-per-lane.
     * {@code perLane == 1} → index equals template (and lane).
     */
    public boolean isSlotLocked(String blockId, int absoluteIndex, int perLane) {
        if (perLane <= 0) {
            return false;
        }
        int template = absoluteIndex % perLane;
        return isTemplateLocked(blockId, template);
    }

    public void toggleTemplate(String blockId, int templateIndex) {
        if (templateIndex < 0 || templateIndex >= 31) {
            return;
        }
        int bit = 1 << templateIndex;
        switch (blockId) {
            case BLOCK_ITEM_INPUT -> itemInputMask ^= bit;
            case BLOCK_ITEM_OUTPUT -> itemOutputMask ^= bit;
            case BLOCK_FLUID_INPUT, BLOCK_FLUID_TANK -> fluidInputMask ^= bit;
            case BLOCK_FLUID_OUTPUT -> fluidOutputMask ^= bit;
            default -> {}
        }
    }

    public void save(CompoundTag tag) {
        tag.putInt("slotLockItemIn", itemInputMask);
        tag.putInt("slotLockItemOut", itemOutputMask);
        tag.putInt("slotLockFluidIn", fluidInputMask);
        tag.putInt("slotLockFluidOut", fluidOutputMask);
    }

    public void load(CompoundTag tag) {
        itemInputMask = tag.contains("slotLockItemIn") ? tag.getInt("slotLockItemIn") : 0;
        itemOutputMask = tag.contains("slotLockItemOut") ? tag.getInt("slotLockItemOut") : 0;
        fluidInputMask = tag.contains("slotLockFluidIn") ? tag.getInt("slotLockFluidIn") : 0;
        fluidOutputMask = tag.contains("slotLockFluidOut") ? tag.getInt("slotLockFluidOut") : 0;
    }
}
