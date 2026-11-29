package net.unfamily.iskalib.machine;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.unfamily.iskalib.flux.IUnknownFluxStorage;
import net.unfamily.iskalib.flux.UnknownFluxStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Serializable FE / item / fluid (+ optional Unknown Flux) storage for a {@link MachineLayout}.
 */
public final class MachineStorage {
    private final MachineLayout layout;
    private final Map<String, ItemStacksResourceHandler> itemHandlers = new LinkedHashMap<>();
    private final Map<String, FluidStacksResourceHandler> fluidHandlers = new LinkedHashMap<>();
    private final SimpleEnergyHandler energy;
    @Nullable
    private final IUnknownFluxStorage unknownFlux;

    public MachineStorage(MachineLayout layout, Runnable onChanged) {
        this.layout = Objects.requireNonNull(layout, "layout");
        Objects.requireNonNull(onChanged, "onChanged");
        for (SlotBlock block : layout.slotBlocks()) {
            switch (block.kind()) {
                case ITEM -> itemHandlers.put(block.id(), new ItemStacksResourceHandler(block.size()) {
                    @Override
                    protected void onContentsChanged(int index, ItemStack previousContents) {
                        onChanged.run();
                    }
                });
                case FLUID -> {
                    int capacityMb = block.slots().isEmpty()
                            ? 8_000
                            : (int) Math.min(Integer.MAX_VALUE, block.slots().get(0).capacity());
                    fluidHandlers.put(block.id(), new FluidStacksResourceHandler(block.size(), capacityMb) {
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
        this.energy = new SimpleEnergyHandler(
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

    public SimpleEnergyHandler energy() {
        return energy;
    }

    @Nullable
    public IUnknownFluxStorage unknownFlux() {
        return unknownFlux;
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
        energy.deserialize(input.childOrEmpty("fe"));
        if (unknownFlux instanceof UnknownFluxStorage storage) {
            storage.deserialize(input.childOrEmpty("uf"));
        }
    }
}
