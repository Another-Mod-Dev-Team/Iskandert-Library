package net.unfamily.iskalib.client.gui;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.unfamily.iskalib.liquid.IskaLibOwnedLiquidRegisters;

/**
 * Shared GUI-only icons used by machine screens in consumer mods.
 * Not shown in the creative tab.
 */
public final class MachineGuiIcons {
    /**
     * Hidden block/item for the 50% machine-sound GUI state (note-block style icon).
     */
    public static final DeferredBlock<Block> HALF_SOUND = IskaLibOwnedLiquidRegisters.BLOCKS.register(
            "half_sound",
            key -> new Block(BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, key))
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .noLootTable()));

    public static final DeferredItem<BlockItem> HALF_SOUND_ITEM =
            IskaLibOwnedLiquidRegisters.ITEMS.registerSimpleBlockItem("half_sound", HALF_SOUND);

    private MachineGuiIcons() {}

    /** Force class load so Deferred holders bind before registry freeze. */
    public static void init() {}
}
