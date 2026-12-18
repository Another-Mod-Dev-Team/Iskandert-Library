/**
 * Reusable machine engine: slot/side contracts, FE/item/fluid storage, and {@link MachineBlockEntity}.
 *
 * <p><strong>BETA — machine engine 0.3.0.0.0</strong> (see {@link MachineEngine#VERSION}). The
 * machine engine is in beta: new features are still being added. Major breaking changes are
 * unlikely but not guaranteed to never happen. For persisted machine data, schema migrations from
 * previous versions are handled on our side where possible ({@code machineDataVersion} hook); data
 * persisted by consumer code on top of the block entity is not covered and stays the consumer's
 * responsibility.
 */
package net.unfamily.iskalib.machine;
