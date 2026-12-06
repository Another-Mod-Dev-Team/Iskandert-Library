package net.unfamily.iskalib.machine;

import net.minecraft.util.StringRepresentable;

/** Redstone gate for machine work / ActiveTransfer. */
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
