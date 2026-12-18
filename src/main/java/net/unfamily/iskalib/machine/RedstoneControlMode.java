package net.unfamily.iskalib.machine;

import net.minecraft.util.StringRepresentable;

/**
 * Redstone gate for machine work / ActiveTransfer.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public enum RedstoneControlMode implements StringRepresentable {
    IGNORED("ignored"),
    HIGH("high"),
    LOW("low"),
    PULSE("pulse"),
    DISABLED("disabled");

    private final String name;

    RedstoneControlMode(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public RedstoneControlMode next() {
        RedstoneControlMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public RedstoneControlMode previous() {
        RedstoneControlMode[] values = values();
        return values[Math.floorMod(ordinal() - 1, values.length)];
    }

    public static RedstoneControlMode byName(String raw) {
        for (RedstoneControlMode mode : values()) {
            if (mode.name.equals(raw) || mode.name().equalsIgnoreCase(raw)) {
                return mode;
            }
        }
        return IGNORED;
    }
}
