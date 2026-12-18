package net.unfamily.iskalib.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves NeoForge 26 capabilities for a face from {@link SideFaceConfig} + {@link MachineStorage}.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class MachineSideAccess {
    private final MachineStorage storage;
    private final SideConfigMap sides;
    /** Optional per-block slot lock: {@code (blockId, indexWithinBlock) -> locked}. */
    @Nullable
    private final BiPredicate<String, Integer> slotLocked;
    /**
     * Optional per-block insert filter: {@code (blockId, indexWithinBlock, resource) -> allowed}.
     * Empty resources are never passed (probes stay unrestricted at this layer).
     */
    @Nullable
    private final AutomationInsertFilter insertFilter;

    @FunctionalInterface
    public interface AutomationInsertFilter {
        boolean test(String blockId, int index, ItemResource resource);
    }

    public MachineSideAccess(MachineStorage storage, SideConfigMap sides) {
        this(storage, sides, null, null);
    }

    public MachineSideAccess(
            MachineStorage storage,
            SideConfigMap sides,
            @Nullable BiPredicate<String, Integer> slotLocked) {
        this(storage, sides, slotLocked, null);
    }

    public MachineSideAccess(
            MachineStorage storage,
            SideConfigMap sides,
            @Nullable BiPredicate<String, Integer> slotLocked,
            @Nullable AutomationInsertFilter insertFilter) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.sides = Objects.requireNonNull(sides, "sides");
        this.slotLocked = slotLocked;
        this.insertFilter = insertFilter;
    }

    @Nullable
    public ResourceHandler<ItemResource> items(@Nullable Direction side) {
        return items(side, Integer.MAX_VALUE);
    }

    /**
     * Item capability for a face, optionally limited to the first {@code maxSlotsPerBlock} indices
     * of each exposed slot-block (e.g. {@code 1} = lane 0 only on a multi-lane machine).
     */
    @Nullable
    public ResourceHandler<ItemResource> items(@Nullable Direction side, int maxSlotsPerBlock) {
        int limit = Math.max(0, maxSlotsPerBlock);
        return items(side, blockId -> limit);
    }

    /**
     * Item capability for a face with a per-slot-block index cap (e.g. active parallel lanes ×
     * slots-per-lane for {@code item_input} / {@code item_output}, unlimited for shared blocks).
     *
     * @param maxSlotsByBlockId returns max indices for that block id; {@code <= 0} skips the block;
     *     {@link Integer#MAX_VALUE} leaves it untrimmed
     */
    @Nullable
    public ResourceHandler<ItemResource> items(
            @Nullable Direction side, ToIntFunction<String> maxSlotsByBlockId) {
        Objects.requireNonNull(maxSlotsByBlockId, "maxSlotsByBlockId");
        if (side == null) {
            return combineItems(storage.layout().itemBlocksForAutomation(), maxSlotsByBlockId);
        }
        SideFaceConfig cfg = sides.get(side);
        if (cfg.isLocked()) {
            return null;
        }
        List<SlotBlock> blocks = filterBlocks(storage.layout().itemBlocksForAutomation(), cfg);
        if (blocks.isEmpty()) {
            return null;
        }
        return combineItems(blocks, maxSlotsByBlockId);
    }

    @Nullable
    public ResourceHandler<FluidResource> fluids(@Nullable Direction side) {
        // Liquid + gas tanks share NeoForge fluid transfer.
        if (side == null) {
            return combineFluids(storage.layout().fluidOrGasBlocks());
        }
        SideFaceConfig cfg = sides.get(side);
        if (cfg.isLocked()) {
            return null;
        }
        List<SlotBlock> blocks = filterBlocks(storage.layout().fluidOrGasBlocks(), cfg);
        if (blocks.isEmpty()) {
            return null;
        }
        return combineFluids(blocks);
    }

    @Nullable
    public EnergyHandler energy(@Nullable Direction side) {
        MachineLayout layout = storage.layout();
        if (layout.energyCapacity() <= 0L) {
            return null;
        }
        if (side != null) {
            SideFaceConfig cfg = sides.get(side);
            if (cfg.isLocked() && !layout.generatorFixedEnergyOutput()) {
                return null;
            }
            // Generators keep fixed energy exposure even when faces are locked for items/fluids.
            if (cfg.mode() == SideMode.GENERIC_IO && !layout.generatorFixedEnergyOutput()) {
                // Energy remains always-IO on non-generator machines for v1 unless locked.
            }
        }
        return storage.energy();
    }

    private List<SlotBlock> filterBlocks(List<SlotBlock> candidates, SideFaceConfig cfg) {
        List<SlotBlock> out = new ArrayList<>();
        for (SlotBlock block : candidates) {
            if (!cfg.allowsSlotBlock(block.id())) {
                continue;
            }
            if (cfg.mode() == SideMode.TYPED && cfg.slotBlockFilter().isEmpty()) {
                // Typed without filter: still allow all (filter expected when GUI sets it).
                out.add(block);
                continue;
            }
            if (cfg.mode() == SideMode.GENERIC_IO) {
                GenericIoMode io = cfg.genericIo();
                if (io == GenericIoMode.INPUT && !block.role().allowsInsert()) {
                    continue;
                }
                if (io == GenericIoMode.OUTPUT && !block.role().allowsExtract()) {
                    continue;
                }
            }
            out.add(block);
        }
        return out;
    }

    @Nullable
    private ResourceHandler<ItemResource> combineItems(
            List<SlotBlock> blocks, ToIntFunction<String> maxSlotsByBlockId) {
        List<ResourceHandler<ItemResource>> handlers = new ArrayList<>();
        for (SlotBlock block : blocks) {
            int limit = maxSlotsByBlockId.applyAsInt(block.id());
            // SHARED blocks (one set across all lanes, e.g. electrodes) are never lane-trimmed.
            if (block.laneScope() == LaneScope.SHARED) {
                limit = Integer.MAX_VALUE;
            }
            if (limit <= 0) {
                continue;
            }
            var handler = storage.itemHandler(block.id());
            if (handler == null || handler.size() <= 0) {
                continue;
            }
            // Role locks for automation only; BE process code uses MachineStorage raw handlers.
            ResourceHandler<ItemResource> locked = RoleLockedResourceHandler.forAutomation(handler, block.role());
            locked = applyIndexLocks(locked, block.id());
            locked = applyInsertFilter(locked, block.id());
            if (limit < locked.size()) {
                locked = RangedResourceHandler.of(locked, 0, limit);
            }
            handlers.add(locked);
        }
        if (handlers.isEmpty()) {
            return null;
        }
        if (handlers.size() == 1) {
            return handlers.get(0);
        }
        @SuppressWarnings("unchecked")
        ResourceHandler<ItemResource>[] array = handlers.toArray(ResourceHandler[]::new);
        return new CombinedResourceHandler<>(array);
    }

    @Nullable
    private ResourceHandler<FluidResource> combineFluids(List<SlotBlock> blocks) {
        List<ResourceHandler<FluidResource>> handlers = new ArrayList<>();
        for (SlotBlock block : blocks) {
            var handler = storage.fluidHandler(block.id());
            if (handler != null) {
                ResourceHandler<FluidResource> locked =
                        RoleLockedResourceHandler.forAutomation(handler, block.role());
                handlers.add(applyIndexLocks(locked, block.id()));
            }
        }
        if (handlers.isEmpty()) {
            return null;
        }
        if (handlers.size() == 1) {
            return handlers.get(0);
        }
        @SuppressWarnings("unchecked")
        ResourceHandler<FluidResource>[] array = handlers.toArray(ResourceHandler[]::new);
        return new CombinedResourceHandler<>(array);
    }

    private <T extends net.neoforged.neoforge.transfer.resource.Resource> ResourceHandler<T> applyIndexLocks(
            ResourceHandler<T> handler, String blockId) {
        if (slotLocked == null) {
            return handler;
        }
        return IndexLockedResourceHandler.wrap(handler, index -> slotLocked.test(blockId, index));
    }

    private ResourceHandler<ItemResource> applyInsertFilter(
            ResourceHandler<ItemResource> handler, String blockId) {
        if (insertFilter == null) {
            return handler;
        }
        return InsertFilterResourceHandler.wrap(
                handler, (index, resource) -> insertFilter.test(blockId, index, resource));
    }
}
