package net.unfamily.iskalib.machine.power;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Helper for recipe ticks: drain/fill a named power channel the same way whether it is FE or tank mB.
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
