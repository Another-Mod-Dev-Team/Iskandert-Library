package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * One power channel on a machine: FE, UF, or mB bound to an existing tank SlotBlock.
 * Machines may expose an ordered list of channels (produce and/or consume).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public interface MachinePowerChannel {
    /** Stable id: {@code "fe"}, {@code "uf"}, or a slot-block id for tank-backed channels. */
    String id();

    PowerChannelKind kind();

    /** Current stored amount (FE long, or mB). */
    long amount();

    /** Capacity (FE long, or mB). */
    long capacity();

    boolean canInsert();

    boolean canExtract();

    /**
     * For {@link PowerChannelKind#FLUID_TANK} / {@link PowerChannelKind#GAS_TANK}: bound slot-block id.
     * Otherwise null.
     */
    @Nullable
    default String boundSlotBlockId() {
        return null;
    }

    /** UI label; FE defaults to RF unless overridden / cleared. */
    Component displayName();

    /**
     * Try to consume {@code amount} from this channel. Returns true when fully consumed.
     */
    boolean tryConsume(long amount);

    /**
     * Try to produce / insert {@code amount} into this channel. Returns true when fully inserted.
     */
    boolean tryProduce(long amount);

    /** Optional client bar style hint (consumer GUI may ignore). */
    default PowerBarStyle barStyle() {
        return switch (kind()) {
            case FE -> PowerBarStyle.RED_FLUX;
            case UF -> PowerBarStyle.UNKNOWN_FLUX;
            case FLUID_TANK, GAS_TANK -> PowerBarStyle.TANK_FILL;
        };
    }

    enum PowerBarStyle {
        RED_FLUX,
        UNKNOWN_FLUX,
        TANK_FILL,
        CUSTOM
    }
}
