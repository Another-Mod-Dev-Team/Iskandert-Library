package net.unfamily.iskalib.machine;

/**
 * Generic face orientation when {@link SideMode#GENERIC_IO} is active.
 */
public enum GenericIoMode {
    INPUT,
    OUTPUT,
    BOTH;

    public boolean allowsInsert() {
        return this == INPUT || this == BOTH;
    }

    public boolean allowsExtract() {
        return this == OUTPUT || this == BOTH;
    }

    public static GenericIoMode fromRole(SlotRole role) {
        return switch (role) {
            case INPUT -> INPUT;
            case OUTPUT -> OUTPUT;
            case BOTH -> BOTH;
        };
    }
}
