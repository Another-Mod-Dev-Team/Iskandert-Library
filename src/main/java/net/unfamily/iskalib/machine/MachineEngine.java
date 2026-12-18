package net.unfamily.iskalib.machine;

/**
 * Version tag for the machine engine. Independent from the library's {@code mod_version}: the
 * machine engine is versioned on its own because consumers (AI on 26.1.2, Another Dynamics on
 * 1.21.1) target the same engine API on both Minecraft versions.
 *
 * <p><strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta: new features
 * are still being added. Major breaking changes are unlikely but not guaranteed to never happen.
 * For persisted machine data, schema migrations from previous versions are handled on our side
 * where possible ({@code machineDataVersion} hook); data persisted by consumer code on top of
 * the block entity is not covered and stays the consumer's responsibility.
 */
public final class MachineEngine {
    /** Current machine engine version (manual bump on each engine release). */
    public static final String VERSION = "0.3.0.0.0";

    private MachineEngine() {}
}
