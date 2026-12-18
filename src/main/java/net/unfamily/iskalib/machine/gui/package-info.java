/**
 * Menu-side SPI for shared machine GUIs ({@link MachineGuiHost}, {@link MachineGuiDescriptor}).
 * {@code BaseMachineMenu} / lane viewport slots move here as consumer coupling drops.
 *
 * <p><strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta: new features
 * are still being added. Major breaking changes are unlikely but not guaranteed to never happen.
 * For persisted machine data, schema migrations from previous versions are handled on our side
 * where possible ({@code machineDataVersion} hook); data persisted by consumer code on top of
 * the block entity is not covered and stays the consumer's responsibility.
 */
package net.unfamily.iskalib.machine.gui;
