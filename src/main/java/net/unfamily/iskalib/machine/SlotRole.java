package net.unfamily.iskalib.machine;

/**
 * Thermal-style slot role for item/fluid handlers.
 *
 * <p>Capability exposure ({@link RoleLockedResourceHandler}):
 * INPUT — automation may insert but not extract (player GUI still extracts via raw storage);
 * OUTPUT — automation and GUI must not insert; extract allowed;
 * BOTH — unrestricted.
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
