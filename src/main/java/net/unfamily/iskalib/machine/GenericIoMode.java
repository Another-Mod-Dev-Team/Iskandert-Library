package net.unfamily.iskalib.machine;

/**
 * Generic face orientation when {@link SideMode#GENERIC_IO} is active.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     provided on our side (machineDataVersion hook).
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
