/**
 * Reusable machine engine: slot/side contracts, FE/item/fluid storage, and {@link MachineBlockEntity}.
 *
 * <p><strong>DO NOT USE from public / released mods yet.</strong> This package is
 * <strong>incomplete</strong> and <strong>may still change in breaking ways</strong> (layout, NBT,
 * side-config, factory keyspace, push/pull, chemical Mek, UF wiring). Private WIP consumers only
 * until a Library release marks the engine ready.
 *
 * <p>Side-config serialization and active push/pull tick mapping remain <strong>OPEN</strong>;
 * Phase 0 provides data-compatible stubs only. Shared machine GUI chrome (textures, icon button,
 * {@code half_sound}) lives in {@code net.unfamily.iskalib.client.gui}; shared work sounds in
 * {@code net.unfamily.iskalib.sound} (also WIP).
 */
package net.unfamily.iskalib.machine;
