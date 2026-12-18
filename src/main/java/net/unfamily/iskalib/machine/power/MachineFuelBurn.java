package net.unfamily.iskalib.machine.power;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

/**
 * Reusable fuel-burn state (kiln-style): fuel slot + litTime / litDuration + optional push into a
 * power channel (FE or tank mB) each tick while lit.
 *
 * <p>Consumers own the recipe type / fuel values; this class only tracks burn timers and optional
 * energy sink.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class MachineFuelBurn {
    private int litTime;
    private int litDuration;
    @Nullable
    private String sinkChannelId;
    private long sinkAmountPerTick;

    public int litTime() {
        return litTime;
    }

    public int litDuration() {
        return litDuration;
    }

    public boolean isLit() {
        return litTime > 0;
    }

    /** 0..1 burn progress for GUI (1 = full remaining). */
    public float burnProgress() {
        if (litDuration <= 0) {
            return 0.0F;
        }
        return (float) litTime / (float) litDuration;
    }

    /** Optional: while lit, push {@code amountPerTick} into {@code channelId} each {@link #tickDrain}. */
    public void setSink(@Nullable String channelId, long amountPerTick) {
        this.sinkChannelId = channelId;
        this.sinkAmountPerTick = Math.max(0L, amountPerTick);
    }

    @Nullable
    public String sinkChannelId() {
        return sinkChannelId;
    }

    public long sinkAmountPerTick() {
        return sinkAmountPerTick;
    }

    /** Decrement lit timer; returns true if state changed. */
    public boolean tickDrain() {
        if (litTime <= 0) {
            return false;
        }
        litTime--;
        return true;
    }

    /**
     * If not lit, try to consume one fuel item from {@code fuelHandler} index {@code fuelIndex} and
     * start burn.
     *
     * @return true if a new burn started
     */
    public boolean tryIgnite(
            IItemHandlerModifiable fuelHandler,
            int fuelIndex,
            Level level,
            @Nullable RecipeType<?> recipeType) {
        if (isLit()
                || fuelHandler == null
                || level == null
                || fuelIndex < 0
                || fuelIndex >= fuelHandler.getSlots()) {
            return false;
        }
        ItemStack stack = fuelHandler.getStackInSlot(fuelIndex);
        if (stack.isEmpty()) {
            return false;
        }
        int burn = recipeType == null ? stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING)
                : stack.getBurnTime(recipeType);
        if (burn <= 0) {
            return false;
        }
        ItemStack extracted = fuelHandler.getStackInSlot(fuelIndex).copy();
        extracted.setCount(1);
        fuelHandler.setStackInSlot(
                fuelIndex,
                stack.getCount() == 1 ? ItemStack.EMPTY
                        : stack.copyWithCount(stack.getCount() - 1));
        litDuration = burn;
        litTime = burn;
        return true;
    }

    /** After {@link #tickDrain}, optionally produce into the configured sink channel. */
    public boolean tryPushSink(@Nullable java.util.List<? extends MachinePowerChannel> channels) {
        if (!isLit() || sinkChannelId == null || sinkAmountPerTick <= 0L) {
            return false;
        }
        return RecipePowerCost.tryProduce(channels, sinkChannelId, sinkAmountPerTick);
    }

    public void save(CompoundTag tag) {
        tag.putInt("litTime", litTime);
        tag.putInt("litDuration", litDuration);
        if (sinkChannelId != null) {
            tag.putString("fuelSinkChannel", sinkChannelId);
            tag.putLong("fuelSinkPerTick", sinkAmountPerTick);
        }
    }

    public void load(CompoundTag tag) {
        litTime = tag.contains("litTime") ? tag.getInt("litTime") : 0;
        litDuration = tag.contains("litDuration") ? tag.getInt("litDuration") : 0;
        sinkChannelId = tag.getString("fuelSinkChannel").isEmpty()
                ? null : tag.getString("fuelSinkChannel");
        sinkAmountPerTick = tag.contains("fuelSinkPerTick") ? tag.getLong("fuelSinkPerTick") : 0L;
    }
}
