package net.unfamily.iskalib.machine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.unfamily.iskalib.flux.IUnknownFluxStorage;
import net.unfamily.iskalib.flux.UnknownFluxStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Serializable FE / item / fluid / gas (+ optional Unknown Flux) storage for a {@link MachineLayout}.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class MachineStorage {
    private final MachineLayout layout;
    private final Map<String, ItemStacksResourceHandler> itemHandlers = new LinkedHashMap<>();
    private final Map<String, ResizableFluidStacksResourceHandler> fluidHandlers = new LinkedHashMap<>();
    private final Map<String, Integer> baseFluidCapacities = new LinkedHashMap<>();
    private final Map<String, SlotResourceKind> fluidKinds = new LinkedHashMap<>();
    private final ResizableEnergyHandler energy;
    @Nullable
    private final IUnknownFluxStorage unknownFlux;
    @Nullable
    private final Runnable onModulesChanged;

    public MachineStorage(MachineLayout layout, Runnable onChanged) {
        this(layout, onChanged, null);
    }

    /**
     * @param onModulesChanged optional hook when the reserved modules item array changes
     *                         (in addition to {@code onChanged})
     */
    public MachineStorage(MachineLayout layout, Runnable onChanged, @Nullable Runnable onModulesChanged) {
        this.layout = Objects.requireNonNull(layout, "layout");
        Objects.requireNonNull(onChanged, "onChanged");
        this.onModulesChanged = onModulesChanged;
        for (SlotBlock block : layout.slotBlocks()) {
            switch (block.kind()) {
                case ITEM -> {
                    boolean modules = MachineLayout.isModulesBlockId(block.id());
                    itemHandlers.put(block.id(), new ResizableItemStacksResourceHandler(block.size()) {
                        @Override
                        protected int getCapacity(int index, ItemResource resource) {
                            // Layout SlotSpec stack size is 1 for module slots; the default handler
                            // capacity follows the item max stack (usually 64) and would let identical
                            // modules merge into one index.
                            return modules ? 1 : super.getCapacity(index, resource);
                        }

                        @Override
                        protected void onContentsChanged(int index, ItemStack previousContents) {
                            onChanged.run();
                            if (modules && MachineStorage.this.onModulesChanged != null) {
                                MachineStorage.this.onModulesChanged.run();
                            }
                        }
                    });
                }
                case FLUID, GAS -> {
                    int capacityMb = block.slots().isEmpty()
                            ? 8_000
                            : (int) Math.min(Integer.MAX_VALUE, block.slots().get(0).capacity());
                    baseFluidCapacities.put(block.id(), capacityMb);
                    fluidKinds.put(block.id(), block.kind());
                    fluidHandlers.put(block.id(), new ResizableFluidStacksResourceHandler(block.size(), capacityMb) {
                        @Override
                        protected void onContentsChanged(int index, FluidStack previousContents) {
                            onChanged.run();
                        }
                    });
                }
                case ENERGY -> {
                    // Energy uses the shared FE buffer from layout.
                }
            }
        }
        this.energy = new ResizableEnergyHandler(
                (int) Math.min(Integer.MAX_VALUE, layout.energyCapacity()),
                (int) Math.min(Integer.MAX_VALUE, layout.energyMaxInsert()),
                (int) Math.min(Integer.MAX_VALUE, layout.energyMaxExtract())) {
            @Override
            protected void onEnergyChanged(int previousAmount) {
                onChanged.run();
            }
        };
        if (layout.unknownFluxEnabled()) {
            this.unknownFlux = new UnknownFluxStorage(
                    layout.unknownFluxCapacity(),
                    layout.unknownFluxCapacity(),
                    layout.unknownFluxCapacity(),
                    0L,
                    onChanged);
        } else {
            this.unknownFlux = null;
        }
    }

    public MachineLayout layout() {
        return layout;
    }

    public Map<String, ItemStacksResourceHandler> itemHandlers() {
        return Map.copyOf(itemHandlers);
    }

    public Map<String, FluidStacksResourceHandler> fluidHandlers() {
        return Map.copyOf(fluidHandlers);
    }

    @Nullable
    public ItemStacksResourceHandler itemHandler(String slotBlockId) {
        return itemHandlers.get(slotBlockId);
    }

    /** Persisted modules / upgrade item array ({@link MachineLayout#MODULES_BLOCK_ID}). */
    @Nullable
    public ItemStacksResourceHandler moduleHandler() {
        return itemHandlers.get(MachineLayout.MODULES_BLOCK_ID);
    }

    @Nullable
    public FluidStacksResourceHandler fluidHandler(String slotBlockId) {
        return fluidHandlers.get(slotBlockId);
    }

    public ResizableEnergyHandler energy() {
        return energy;
    }

    @Nullable
    public IUnknownFluxStorage unknownFlux() {
        return unknownFlux;
    }

    /**
     * Sets live capacities from layout base with additive then multiplicative module bonuses:
     * {@code (base + inc) * mult}. Shrinking below current fill destroys excess fluid / energy
     * (see {@link ResizableFluidStacksResourceHandler#setCapacity} /
     * {@link ResizableEnergyHandler#setCapacity}).
     */
    public void applyCapacityBonuses(long energyBonus, int fluidBonusMb, int gasBonusMb, long ufBonus) {
        applyCapacityBonuses(energyBonus, fluidBonusMb, gasBonusMb, ufBonus, 1.0, 1.0, 1.0, 1.0);
    }

    /**
     * Like {@link #applyCapacityBonuses(long, int, int, long)} with per-kind multipliers
     * (product across modules; {@code 1.0} = unchanged). Formula: {@code (base + inc) * mult}.
     */
    public void applyCapacityBonuses(
            long energyInc,
            int fluidIncMb,
            int gasIncMb,
            long ufInc,
            double energyMult,
            double fluidMult,
            double gasMult,
            double ufMult) {
        long energyCap = scaleCap(layout.energyCapacity() + Math.max(0L, energyInc), energyMult);
        energy.setCapacity((int) Math.min(Integer.MAX_VALUE, energyCap));

        for (var entry : fluidHandlers.entrySet()) {
            String id = entry.getKey();
            int base = baseFluidCapacities.getOrDefault(id, 0);
            SlotResourceKind kind = fluidKinds.getOrDefault(id, SlotResourceKind.FLUID);
            boolean gas = kind == SlotResourceKind.GAS;
            int inc = gas ? Math.max(0, gasIncMb) : Math.max(0, fluidIncMb);
            double mult = gas ? gasMult : fluidMult;
            long cap = scaleCap((long) base + inc, mult);
            entry.getValue().setCapacity((int) Math.min(Integer.MAX_VALUE, cap));
        }

        if (unknownFlux instanceof UnknownFluxStorage storage) {
            long base = layout.unknownFluxCapacity();
            long cap = scaleCap(base + Math.max(0L, ufInc), ufMult);
            storage.resize(cap, cap, cap);
        }
    }

    private static long scaleCap(long afterInc, double mult) {
        double m = (!(mult > 0.0) || Double.isNaN(mult)) ? 1.0 : mult;
        long scaled = Math.round(Math.max(0L, afterInc) * m);
        return Math.max(0L, scaled);
    }

    public void save(ValueOutput output) {
        for (var entry : itemHandlers.entrySet()) {
            entry.getValue().serialize(output.child("item_" + entry.getKey()));
        }
        for (var entry : fluidHandlers.entrySet()) {
            entry.getValue().serialize(output.child("fluid_" + entry.getKey()));
        }
        energy.serialize(output.child("fe"));
        if (unknownFlux instanceof UnknownFluxStorage storage) {
            storage.serialize(output.child("uf"));
        }
    }

    public void load(ValueInput input) {
        for (var entry : itemHandlers.entrySet()) {
            entry.getValue().deserialize(input.childOrEmpty("item_" + entry.getKey()));
        }
        for (var entry : fluidHandlers.entrySet()) {
            entry.getValue().deserialize(input.childOrEmpty("fluid_" + entry.getKey()));
        }
        // Deserialize replaces stacks with NBT length — re-align to the constructor layout size.
        alignHandlersToLayout();
        energy.deserialize(input.childOrEmpty("fe"));
        if (unknownFlux instanceof UnknownFluxStorage storage) {
            storage.deserialize(input.childOrEmpty("uf"));
        }
    }

    /**
     * Ensures every item/fluid/gas handler size matches its {@link SlotBlock} after NBT load or
     * layout bumps (parallel lanes, extra tanks). Without this, truncated saves drop higher lanes.
     */
    public void alignHandlersToLayout() {
        for (SlotBlock block : layout.slotBlocks()) {
            switch (block.kind()) {
                case ITEM -> {
                    ItemStacksResourceHandler handler = itemHandlers.get(block.id());
                    if (handler instanceof ResizableItemStacksResourceHandler resizable) {
                        resizable.alignToSize(block.size());
                    }
                }
                case FLUID, GAS -> {
                    ResizableFluidStacksResourceHandler handler = fluidHandlers.get(block.id());
                    if (handler != null) {
                        handler.alignToSize(block.size());
                    }
                }
                default -> {}
            }
        }
    }
}
