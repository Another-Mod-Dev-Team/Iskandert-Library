package net.unfamily.iskalib.machine.power;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Display-name overrides for power channels. Technical storage stays FE ({@code "fe"} id);
 * AMDT-style UI defaults to "RF" for the FE channel and can be renamed or cleared per mod.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class PowerDisplayNames {
    public static final String FE_CHANNEL_ID = "fe";
    public static final String UF_CHANNEL_ID = "uf";

    /** Default FE UI label (stylistic RF). */
    public static final Component DEFAULT_FE_DISPLAY = Component.translatable("gui.iska_lib.power.rf");

    public static final Component DEFAULT_UF_DISPLAY = Component.translatable("gui.iska_lib.power.uf");

    public static final Component FE_TECHNICAL_DISPLAY = Component.translatable("gui.iska_lib.power.fe");

    @Nullable
    private static Component feOverride = DEFAULT_FE_DISPLAY;

    @Nullable
    private static Component ufOverride = DEFAULT_UF_DISPLAY;

    private PowerDisplayNames() {}

    /** Set FE channel UI name; null clears override and uses technical FE. */
    public static void setEnergyDisplayName(@Nullable Component name) {
        feOverride = name;
    }

    /** Restore default RF label for FE channel. */
    public static void resetEnergyDisplayName() {
        feOverride = DEFAULT_FE_DISPLAY;
    }

    /** Clear rename — UI shows technical FE. */
    public static void clearEnergyDisplayName() {
        feOverride = null;
    }

    public static void setUfDisplayName(@Nullable Component name) {
        ufOverride = name;
    }

    public static void resetUfDisplayName() {
        ufOverride = DEFAULT_UF_DISPLAY;
    }

    public static Component forChannel(String channelId) {
        if (FE_CHANNEL_ID.equals(channelId)) {
            return feOverride != null ? feOverride : FE_TECHNICAL_DISPLAY;
        }
        if (UF_CHANNEL_ID.equals(channelId)) {
            return ufOverride != null ? ufOverride : Component.literal("UF");
        }
        return Component.literal(channelId == null ? "?" : channelId);
    }
}
