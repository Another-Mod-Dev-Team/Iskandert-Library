package net.unfamily.iskalib.machine.power;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Helper for recipe ticks: drain/fill a named power channel the same way whether it is FE or tank mB.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class RecipePowerCost {
    private RecipePowerCost() {}

    public static boolean tryConsume(@Nullable List<? extends MachinePowerChannel> channels, String channelId, long amount) {
        MachinePowerChannel channel = find(channels, channelId);
        return channel != null && channel.tryConsume(amount);
    }

    public static boolean tryProduce(@Nullable List<? extends MachinePowerChannel> channels, String channelId, long amount) {
        MachinePowerChannel channel = find(channels, channelId);
        return channel != null && channel.tryProduce(amount);
    }

    @Nullable
    public static MachinePowerChannel find(@Nullable List<? extends MachinePowerChannel> channels, String channelId) {
        if (channels == null || channelId == null) {
            return null;
        }
        for (MachinePowerChannel channel : channels) {
            if (channel != null && channelId.equals(channel.id())) {
                return channel;
            }
        }
        return null;
    }
}
