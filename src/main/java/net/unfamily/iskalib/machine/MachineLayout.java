package net.unfamily.iskalib.machine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.unfamily.iskalib.machine.power.PowerChannelSpec;
import net.unfamily.iskalib.machine.power.PowerDisplayNames;

/**
 * Immutable description of a machine's slot-blocks and energy buffer.
 *
 * <p>Every layout includes a reserved {@link #MODULES_BLOCK_ID} item array for modules/upgrades
 * (persisted with the BE; GUI wiring is a later layer).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class MachineLayout {
    /** Reserved slot-block id for modules / upgrade items. Not exposed on side capabilities. */
    public static final String MODULES_BLOCK_ID = "modules";
    /** Default module slot count when {@link Builder#moduleSlots(int)} is omitted. */
    public static final int DEFAULT_MODULE_SLOTS = 4;

    private final Map<String, SlotBlock> slotBlocks;
    private final long energyCapacity;
    private final long energyMaxInsert;
    private final long energyMaxExtract;
    private final boolean generatorFixedEnergyOutput;
    private final boolean unknownFluxEnabled;
    private final long unknownFluxCapacity;
    private final List<PowerChannelSpec> powerChannels;

    private MachineLayout(Builder builder) {
        this.slotBlocks = Map.copyOf(builder.slotBlocks);
        this.energyCapacity = builder.energyCapacity;
        this.energyMaxInsert = builder.energyMaxInsert;
        this.energyMaxExtract = builder.energyMaxExtract;
        this.generatorFixedEnergyOutput = builder.generatorFixedEnergyOutput;
        this.unknownFluxEnabled = builder.unknownFluxEnabled;
        this.unknownFluxCapacity = builder.unknownFluxCapacity;
        this.powerChannels = List.copyOf(builder.powerChannels);
    }

    public List<SlotBlock> slotBlocks() {
        return List.copyOf(slotBlocks.values());
    }

    public Optional<SlotBlock> slotBlock(String id) {
        return Optional.ofNullable(slotBlocks.get(id));
    }

    public Optional<SlotBlock> modulesBlock() {
        return slotBlock(MODULES_BLOCK_ID);
    }

    public int moduleSlotCount() {
        return modulesBlock().map(SlotBlock::size).orElse(0);
    }

    public List<SlotBlock> itemBlocks() {
        return slotBlocks.values().stream().filter(b -> b.kind() == SlotResourceKind.ITEM).toList();
    }

    /**
     * Item slot-blocks exposed to side automation / capabilities (excludes {@link #MODULES_BLOCK_ID}).
     */
    public List<SlotBlock> itemBlocksForAutomation() {
        return slotBlocks.values().stream()
                .filter(b -> b.kind() == SlotResourceKind.ITEM)
                .filter(b -> !MODULES_BLOCK_ID.equals(b.id()))
                .toList();
    }

    public List<SlotBlock> fluidBlocks() {
        return slotBlocks.values().stream().filter(b -> b.kind() == SlotResourceKind.FLUID).toList();
    }

    public List<SlotBlock> gasBlocks() {
        return slotBlocks.values().stream().filter(b -> b.kind() == SlotResourceKind.GAS).toList();
    }

    /** Liquid + gas tanks (both use NeoForge fluid transfer). */
    public List<SlotBlock> fluidOrGasBlocks() {
        return slotBlocks.values().stream()
                .filter(b -> b.kind() == SlotResourceKind.FLUID || b.kind() == SlotResourceKind.GAS)
                .toList();
    }

    /**
     * Slots per active lane for the given slot-block: for {@link LaneScope#PER_LANE} blocks this
     * is the block size (each lane owns its own copy); for {@link LaneScope#SHARED} blocks the
     * single set is independent of lane count, so the "per lane" footprint is 0.
     *
     * <p>Useful for consumers that previously kept duplicated constants (e.g.
     * {@code FOUNDRY_INPUTS_PER_LANE}) to size per-lane views.
     */
    public int perLaneFootprint(String blockId) {
        return slotBlock(blockId)
                .filter(b -> b.laneScope() == LaneScope.PER_LANE)
                .map(SlotBlock::size)
                .orElse(0);
    }

    /**
     * Blocks eligible for factory auto-split balancing: INPUT/BOTH item or fluid blocks scoped
     * {@link LaneScope#PER_LANE}. OUTPUT-only and {@link LaneScope#SHARED} blocks are excluded by
     * design (outputs are drained, shared sets like electrodes must never be balanced).
     */
    public List<SlotBlock> autoSplitBlocks() {
        return slotBlocks.values().stream()
                .filter(b -> b.laneScope() == LaneScope.PER_LANE)
                .filter(b -> b.role() == SlotRole.INPUT || b.role() == SlotRole.BOTH)
                .toList();
    }

    public long energyCapacity() {
        return energyCapacity;
    }

    public long energyMaxInsert() {
        return energyMaxInsert;
    }

    public long energyMaxExtract() {
        return energyMaxExtract;
    }

    /** When true, energy sides stay fixed (generator exception). */
    public boolean generatorFixedEnergyOutput() {
        return generatorFixedEnergyOutput;
    }

    public boolean unknownFluxEnabled() {
        return unknownFluxEnabled;
    }

    public long unknownFluxCapacity() {
        return unknownFluxCapacity;
    }

    /** Ordered power channels (FE / UF / tank-as-power). May be empty. */
    public List<PowerChannelSpec> powerChannels() {
        return powerChannels;
    }

    public static boolean isModulesBlockId(String id) {
        return MODULES_BLOCK_ID.equals(id);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static SlotBlock createModulesBlock(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("module slot count must be >= 0");
        }
        List<SlotSpec> specs = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            // Stack size 1: one module item per slot.
            specs.add(SlotSpec.item("mod" + i, SlotRole.BOTH, 1, i));
        }
        return new SlotBlock(MODULES_BLOCK_ID, SlotResourceKind.ITEM, SlotRole.BOTH, specs);
    }

    public static final class Builder {
        private final LinkedHashMap<String, SlotBlock> slotBlocks = new LinkedHashMap<>();
        private long energyCapacity;
        private long energyMaxInsert;
        private long energyMaxExtract;
        private boolean generatorFixedEnergyOutput;
        private boolean unknownFluxEnabled;
        private long unknownFluxCapacity;
        private boolean modulesConfigured;
        private final List<PowerChannelSpec> powerChannels = new ArrayList<>();
        private boolean powerChannelsExplicit;

        public Builder addSlotBlock(SlotBlock block) {
            Objects.requireNonNull(block, "block");
            if (MODULES_BLOCK_ID.equals(block.id())) {
                modulesConfigured = true;
            }
            if (slotBlocks.put(block.id(), block) != null) {
                throw new IllegalArgumentException("Duplicate slot-block id: " + block.id());
            }
            return this;
        }

        /**
         * Reserves {@code count} item slots for modules/upgrades (persisted; not side-automatable).
         */
        public Builder moduleSlots(int count) {
            if (modulesConfigured) {
                slotBlocks.remove(MODULES_BLOCK_ID);
            }
            addSlotBlock(createModulesBlock(count));
            modulesConfigured = true;
            return this;
        }

        public Builder energy(long capacity, long maxInsert, long maxExtract) {
            this.energyCapacity = capacity;
            this.energyMaxInsert = maxInsert;
            this.energyMaxExtract = maxExtract;
            return this;
        }

        public Builder generatorFixedEnergyOutput(boolean value) {
            this.generatorFixedEnergyOutput = value;
            return this;
        }

        public Builder unknownFlux(long capacity) {
            this.unknownFluxEnabled = true;
            this.unknownFluxCapacity = capacity;
            return this;
        }

        /** Append a power channel (repeatable). FE/UF/tank-as-power. */
        public Builder power(PowerChannelSpec spec) {
            Objects.requireNonNull(spec, "spec");
            this.powerChannelsExplicit = true;
            this.powerChannels.add(spec);
            return this;
        }

        public MachineLayout build() {
            if (!modulesConfigured) {
                addSlotBlock(createModulesBlock(DEFAULT_MODULE_SLOTS));
            }
            if (!powerChannelsExplicit) {
                if (energyCapacity > 0L) {
                    boolean canIn = energyMaxInsert > 0L;
                    boolean canOut = energyMaxExtract > 0L;
                    powerChannels.add(PowerChannelSpec.fe(canIn, canOut));
                }
                if (unknownFluxEnabled && unknownFluxCapacity > 0L) {
                    powerChannels.add(PowerChannelSpec.uf(true, true));
                }
            } else {
                // Ensure FE/UF storage flags stay consistent with explicit channels.
                for (PowerChannelSpec spec : powerChannels) {
                    if (PowerDisplayNames.FE_CHANNEL_ID.equals(spec.id()) && energyCapacity <= 0L) {
                        // Keep zero capacity; channel factory will skip null energy.
                    }
                    if (PowerDisplayNames.UF_CHANNEL_ID.equals(spec.id()) && !unknownFluxEnabled) {
                        unknownFluxEnabled = true;
                        if (unknownFluxCapacity <= 0L) {
                            unknownFluxCapacity = 1L;
                        }
                    }
                }
            }
            return new MachineLayout(this);
        }
    }

    /** Smoke layout: 1 item in, 1 item out, 1 fluid, FE buffer, default module slots. */
    public static MachineLayout smokeWorkBench() {
        List<SlotSpec> inItems = List.of(SlotSpec.item("in0", SlotRole.INPUT, 64, 0));
        List<SlotSpec> outItems = List.of(SlotSpec.item("out0", SlotRole.OUTPUT, 64, 0));
        List<SlotSpec> fluid = List.of(SlotSpec.fluid("tank0", SlotRole.BOTH, 8_000, 0));
        return builder()
                .addSlotBlock(new SlotBlock("item_input", SlotResourceKind.ITEM, SlotRole.INPUT, inItems))
                .addSlotBlock(new SlotBlock("item_output", SlotResourceKind.ITEM, SlotRole.OUTPUT, outItems))
                .addSlotBlock(new SlotBlock("fluid_main", SlotResourceKind.FLUID, SlotRole.BOTH, fluid))
                .moduleSlots(DEFAULT_MODULE_SLOTS)
                .energy(100_000, 2_000, 2_000)
                .build();
    }
}
