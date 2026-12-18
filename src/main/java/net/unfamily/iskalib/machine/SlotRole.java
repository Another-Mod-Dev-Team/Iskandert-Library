package net.unfamily.iskalib.machine;

/**
 * Thermal-style slot role for item/fluid handlers.
 *
 * <p>Capability exposure ({@link RoleLockedResourceHandler}):
 * INPUT — automation may insert but not extract (player GUI still extracts via raw storage);
 * OUTPUT — automation and GUI must not insert; extract allowed;
 * BOTH — unrestricted.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     provided on our side (machineDataVersion hook).
 */
public enum SlotRole {
    INPUT,
    OUTPUT,
    BOTH;

    public boolean allowsInsert() {
        return this == INPUT || this == BOTH;
    }

    public boolean allowsExtract() {
        return this == OUTPUT || this == BOTH;
    }
}
