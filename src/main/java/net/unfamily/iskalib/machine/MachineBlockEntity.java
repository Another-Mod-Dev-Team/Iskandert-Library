package net.unfamily.iskalib.machine;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.unfamily.iskalib.flux.IUnknownFluxStorage;
import net.unfamily.iskalib.machine.power.MachinePowerChannel;
import net.unfamily.iskalib.machine.power.PowerChannelFactory;
import org.jetbrains.annotations.Nullable;

/**
 * Base machine block entity: {@code ownerPlayer}, layout-backed storage, side-config stub, capability
 * resolution. No GUI.
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public abstract class MachineBlockEntity extends BlockEntity {
    private final MachineLayout layout;
    private final MachineStorage storage;
    private final SideConfigMap sideConfigs = new SideConfigMap();
    private final MachineSideAccess sideAccess;

    /** First claiming player; required parameter for AMDT block entities. */
    @Nullable
    private UUID ownerPlayer;

    /**
     * Machine-wide active transfer flags (Seedes/Sides config push/pull). Apply to every face / cell
     * that allows that direction; not stored per-face.
     */
    private boolean pushEnabled = false;
    private boolean pullEnabled = false;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, MachineLayout layout) {
        super(type, pos, state);
        this.layout = Objects.requireNonNull(layout, "layout");
        this.storage = new MachineStorage(layout, this::onMachineStorageChanged, this::refreshModuleDerivedState);
        this.sideAccess = new MachineSideAccess(
                storage, sideConfigs, this::isAutomationSlotLocked, this::isAutomationInsertAllowed);
    }

    /**
     * Called after module-slot contents change and after {@link #loadAdditional}.
     * Mods override to re-apply module bonuses (energy / fluid / gas / UF capacity, etc.).
     */
    protected void refreshModuleDerivedState() {}

    /**
     * Item / fluid / energy storage mutated (insert, extract, or {@code set}). Always marks the BE
     * dirty; override {@link #onMachineInventoryChanged()} for open-menu cache invalidation, etc.
     */
    protected void onMachineStorageChanged() {
        setChanged();
        onMachineInventoryChanged();
    }

    /**
     * Hook after {@link #onMachineStorageChanged()}. Default no-op. AI machines clear open
     * slot-copy caches here so pipe inserts cannot be wiped by a stale slot writeback.
     */
    protected void onMachineInventoryChanged() {}

    /**
     * Optional per-index slot lock for automation capabilities ({@code blockId}, absolute index
     * inside that slot-block). Default: never locked. Advanced machines override for slot-lock UI.
     */
    protected boolean isAutomationSlotLocked(String blockId, int index) {
        return false;
    }

    /**
     * Optional per-index insert filter for automation ({@code blockId}, index within that block,
     * non-empty {@link ItemStack}). Default: allow all. Used for Mark Input / electrode-only
     * slots so hoppers see capacity 0 when rejected.
     */
    protected boolean isAutomationInsertAllowed(String blockId, int index, ItemStack stack) {
        return true;
    }

    /**
     * Leading input indices on {@code face}'s exposed item capability for active push/pull.
     * Default {@code -1}: callers supply the count. Override for per-face layout (INPUT / BOTH /
     * OUTPUT views differ in size).
     *
     * @deprecated override {@link #automationInputSections} instead; kept as fallback when sections
     *     are not overridden
     */
    @Deprecated(forRemoval = false)
    public int automationInputSlotCount(
            @Nullable Direction face, @Nullable IItemHandler items) {
        return -1;
    }

    /**
     * Leading input sections on port {@code (face, cell)}'s exposed item capability for active
     * push/pull: {@code {materialSlots, electrodeSlots}} (electrodes are a separate cheap pull
     * window). Default: single material section derived from {@link #automationInputSlotCount}
     * (legacy fallback). Multi-section machines (e.g. foundry electrodes) override this.
     *
     * @param cell port cell on the face ({@code 0} for standalone machines); the sections may
     *     differ per cell because each factory port has its own {@link SideFaceConfig}
     */
    public int[] automationInputSections(
            @Nullable Direction face, int cell, @Nullable IItemHandler items) {
        int total = automationInputSlotCount(face, items);
        return total >= 0 ? new int[] {total, 0} : new int[] {-1, 0};
    }

    public MachineLayout machineLayout() {
        return layout;
    }

    public MachineStorage machineStorage() {
        return storage;
    }

    public SideConfigMap sideConfigs() {
        return sideConfigs;
    }

    public MachineSideAccess sideAccess() {
        return sideAccess;
    }

    /** Global active push (all faces / factory cells that allow OUTPUT). Off by default. */
    public boolean pushEnabled() {
        return pushEnabled;
    }

    public void setPushEnabled(boolean pushEnabled) {
        this.pushEnabled = pushEnabled;
        setChanged();
    }

    public void togglePush() {
        pushEnabled = !pushEnabled;
        setChanged();
    }

    /** Global active pull (all faces / factory cells that allow INPUT). Off by default. */
    public boolean pullEnabled() {
        return pullEnabled;
    }

    public void setPullEnabled(boolean pullEnabled) {
        this.pullEnabled = pullEnabled;
        setChanged();
    }

    public void togglePull() {
        pullEnabled = !pullEnabled;
        setChanged();
    }

    /**
     * Reserved modules/upgrade item slots (saved with the BE). Not exposed on side capabilities;
     * GUI wiring is a later layer.
     */
    @Nullable
    public IItemHandlerModifiable moduleHandler() {
        return storage.moduleHandler();
    }

    public int moduleSlotCount() {
        return layout.moduleSlotCount();
    }

    @Nullable
    public UUID getOwnerPlayer() {
        return ownerPlayer;
    }

    /** Claims ownership once; subsequent calls are ignored if already set. */
    public void claimOwnerPlayer(@Nullable UUID uuid) {
        if (uuid == null || ownerPlayer != null) {
            return;
        }
        ownerPlayer = uuid;
        setChanged();
    }

    /** Force-set owner (datapacks / commands). Prefer {@link #claimOwnerPlayer(UUID)} in gameplay. */
    public void setOwnerPlayer(@Nullable UUID uuid) {
        this.ownerPlayer = uuid;
        setChanged();
    }

    @Nullable
    public IItemHandler itemCapability(@Nullable Direction side) {
        return sideAccess.items(side);
    }

    @Nullable
    public IFluidHandler fluidCapability(@Nullable Direction side) {
        return sideAccess.fluids(side);
    }

    @Nullable
    public IEnergyStorage energyCapability(@Nullable Direction side) {
        return sideAccess.energy(side);
    }

    @Nullable
    public IUnknownFluxStorage unknownFluxStorage() {
        return storage.unknownFlux();
    }

    /**
     * Live power channels from layout specs (FE / UF / tank mB). Empty when the layout declares none.
     */
    public List<MachinePowerChannel> powerChannels() {
        return PowerChannelFactory.create(storage, layout.powerChannels());
    }

    /** Logical front for vertical models ({@link Direction#UP}). */
    public Direction logicalFront() {
        return MachineFacing.logicalFront();
    }

    /**
     * Optional active push/pull tick hook (standalone machines). Override or call
     * {@link net.unfamily.iskalib.machine.transfer.ActiveTransfer#tick}.
     */
    protected void tickActiveTransfer(int budget) {
        if (level == null || level.isClientSide()) {
            return;
        }
        net.unfamily.iskalib.machine.transfer.ActiveTransfer.tick(this, budget, Math.max(1, budget) * 1000, 0, 1, 1);
    }

    /**
     * Convenience overload: separate item / fluid budgets, legacy per-face sweep
     * ({@link net.unfamily.iskalib.machine.transfer.ActiveTransfer#tick}).
     */
    protected void tickActiveTransfer(int itemBudget, int fluidBudgetMb) {
        if (level == null || level.isClientSide()) {
            return;
        }
        net.unfamily.iskalib.machine.transfer.ActiveTransfer.tick(
                this, itemBudget, fluidBudgetMb, 0, 1, 1);
    }

    /**
     * Active push/pull over factory ports (sweep of {@link #factoryShape()}{@code .totalCells()}
     * exterior cells). Override with empty body to disable; the default mirrors the AI factory
     * sweep (rotating port start, full pull per pull-port, one push port per tick via round-robin,
     * neighbor early-out).
     *
     * @param itemBudget    full item budget (one push port gets it per tick; every pull port does)
     * @param fluidBudgetMb fluid budget applied to every transfer-capable port
     * @param inStride      slots per lane in the input section
     * @param outStride     slots per lane in the output section
     */
    protected void tickFactoryTransfer(int itemBudget, int fluidBudgetMb, int inStride, int outStride) {
        net.unfamily.iskalib.machine.transfer.ActiveTransfer.tickFactoryPorts(
                this, itemBudget, fluidBudgetMb, inStride, outStride, null, null);
    }

    /** Port cell config for the factory sweep (default: standalone face config). */
    public SideFaceConfig factoryCell(@Nullable Direction face, int cell) {
        return sideConfigs().get(face);
    }

    /** Ports per face used by the factory sweep (default: legacy 3×3×3 = 9 per face). */
    public int factoryTransferCells() {
        return 9;
    }

    /**
     * Parametric factory geometry for the transfer sweep (default: legacy 3×3×3 grid). Consumers
     * with custom shapes override this; {@link #tickFactoryTransfer} uses
     * {@code factoryShape().totalCells()} ports.
     */
    public net.unfamily.iskalib.machine.factory.FactoryShape factoryShape() {
        return net.unfamily.iskalib.machine.factory.FactoryShape.legacy(
                BlockPos.ZERO, Direction.NORTH);
    }

    /**
     * Member position owning port {@code (face, cell)} for the factory sweep, or {@code null} to
     * skip the port (default: this machine's own position, cell-independent).
     */
    @Nullable
    public BlockPos factoryMemberPos(@Nullable Direction face, int cell) {
        return worldPosition;
    }

    /**
     * Local (member-side, already wrapped) item capability the sweep uses for port {@code (face,
     * cell)} on {@code member}. Default: this machine's face capability (standalone shape).
     */
    @Nullable
    public IItemHandler factoryLocalItems(BlockPos member, @Nullable Direction face) {
        return itemCapability(face);
    }

    /** Local fluid capability for the factory sweep; default: this machine's face capability. */
    @Nullable
    public IFluidHandler factoryLocalFluids(
            BlockPos member, @Nullable Direction face) {
        return fluidCapability(face);
    }

    /** Current persisted machine data schema version (see {@link #migrateMachineData}). */
    public static final int CURRENT_MACHINE_DATA_VERSION = 1;

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("machineDataVersion", CURRENT_MACHINE_DATA_VERSION);
        CompoundTag storageTag = new CompoundTag();
        storage.save(storageTag);
        tag.put("machineStorage", storageTag);
        CompoundTag sideTag = new CompoundTag();
        sideConfigs.saveStub(sideTag);
        tag.put("sideConfig", sideTag);
        tag.putBoolean("pushEnabled", pushEnabled);
        tag.putBoolean("pullEnabled", pullEnabled);
        if (ownerPlayer != null) {
            tag.putUUID("ownerPlayer", ownerPlayer);
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // Absent version = legacy 0 (pre-versioning schema).
        int savedVersion = tag.contains("machineDataVersion") ? tag.getInt("machineDataVersion") : 0;
        if (savedVersion < CURRENT_MACHINE_DATA_VERSION) {
            migrateMachineData(savedVersion, tag);
        }
        storage.load(tag.getCompound("machineStorage"));
        sideConfigs.loadStub(tag.getCompound("sideConfig"));
        ownerPlayer = tag.hasUUID("ownerPlayer") ? tag.getUUID("ownerPlayer") : null;
        // Prefer machine-level flags; migrate from any face that still has legacy per-face flags.
        boolean anyFacePush = false;
        boolean anyFacePull = false;
        for (Direction face : Direction.values()) {
            SideFaceConfig cfg = sideConfigs.get(face);
            anyFacePush |= cfg.pushEnabled();
            anyFacePull |= cfg.pullEnabled();
        }
        pushEnabled = tag.contains("pushEnabled") ? tag.getBoolean("pushEnabled") : anyFacePush;
        pullEnabled = tag.contains("pullEnabled") ? tag.getBoolean("pullEnabled") : anyFacePull;
        // Recompute module-derived capacities after NBT load (UF may have serialized a stale capacity).
        refreshModuleDerivedState();
    }

    /**
     * Schema migration hook: called during {@link #loadAdditional} when the saved
     * {@code machineDataVersion} is older than {@link #CURRENT_MACHINE_DATA_VERSION}.
     *
     * <p>Read-only: this runs <em>before</em> the storage / side-config load so migrations can
     * rewrite NBT keys in {@code tag} where supported, or stash derived values into
     * fields consumed by later overrides. Storage size drift is separately handled by
     * {@code MachineStorage.alignHandlersToLayout()} (first line of defense).
     *
     * @param fromVersion saved version ({@code 0} = legacy pre-versioning data)
     * @param tag         the full BE compound tag (not yet consumed)
     */
    protected void migrateMachineData(int fromVersion, CompoundTag tag) {}
}
