package net.unfamily.iskalib.machine.port;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Maps slot-block ids to typed port colors and optional display names.
 * Consumers register their sector ids at mod init; unknown ids return 0 / null.
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class PortColorRegistry {
    private static final Map<String, Integer> COLORS = new ConcurrentHashMap<>();
    private static final Map<String, Component> NAMES = new ConcurrentHashMap<>();

    private PortColorRegistry() {}

    public static void register(String blockId, int rgb) {
        if (blockId == null || blockId.isEmpty()) {
            return;
        }
        COLORS.put(blockId, rgb);
    }

    public static void register(String blockId, int rgb, Component displayName) {
        register(blockId, rgb);
        if (displayName != null) {
            NAMES.put(blockId, displayName);
        }
    }

    public static void unregister(String blockId) {
        if (blockId == null) {
            return;
        }
        COLORS.remove(blockId);
        NAMES.remove(blockId);
    }

    public static int colorOf(String blockId) {
        if (blockId == null) {
            return 0;
        }
        return COLORS.getOrDefault(blockId, 0);
    }

    @Nullable
    public static Component nameOf(String blockId) {
        if (blockId == null) {
            return null;
        }
        return NAMES.get(blockId);
    }

    /**
     * Default palette for common slot-block ids (item/fluid IO). Colors only — display names
     * belong to consumer mods (machine / sector lang), registered via
     * {@link #register(String, int, Component)}.
     */
    public static void registerDefaults() {
        register("item_input", PortStyle.TYPED_INPUT_GENERIC_0);
        register("fluid_input", PortStyle.TYPED_INPUT_GENERIC_1);
        register("fluid_tank", PortStyle.TYPED_INPUT_GENERIC_1);
        register("electrodes", PortStyle.TYPED_INPUT_SPECIAL_0);
        register("item_output", PortStyle.TYPED_OUTPUT_GENERIC_0);
        register("fluid_output", PortStyle.TYPED_OUTPUT_GENERIC_1);
    }
}
