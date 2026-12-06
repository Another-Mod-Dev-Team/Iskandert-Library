package net.unfamily.iskalib.machine;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.unfamily.iskalib.flux.IUnknownFluxStorage;
import net.unfamily.iskalib.machine.power.MachinePowerChannel;
import net.unfamily.iskalib.machine.power.PowerChannelFactory;
import org.jetbrains.annotations.Nullable;

/**
 * Base machine block entity: {@code ownerPlayer}, layout-backed storage, side-config stub, capability
 * resolution. No GUI.
 *
 * @apiNote <strong>DO NOT USE from public mods yet.</strong> Incomplete machine engine — contracts
 *     may still change (breaking). Private WIP consumers only until the Library marks this ready.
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
     * {@code StackCopySlot} caches here so pipe inserts cannot be wiped by a stale slot writeback.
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
     * non-empty {@link ItemResource}). Default: allow all. Used for Mark Input / electrode-only
     * slots so hoppers see capacity 0 when rejected.
     */
    protected boolean isAutomationInsertAllowed(String blockId, int index, ItemResource resource) {
        return true;
    }

    /**
     * Leading input indices on {@code face}'s exposed item capability for active push/pull.
     * Default {@code -1}: callers supply the count. Override for per-face layout (INPUT / BOTH /
     * OUTPUT views differ in size).
     */
    public int automationInputSlotCount(
            @Nullable Direction face, @Nullable ResourceHandler<ItemResource> items) {
        return -1;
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
    public ItemStacksResourceHandler moduleHandler() {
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
    public ResourceHandler<ItemResource> itemCapability(@Nullable Direction side) {
        return sideAccess.items(side);
    }

    @Nullable
    public ResourceHandler<FluidResource> fluidCapability(@Nullable Direction side) {
        return sideAccess.fluids(side);
    }

    @Nullable
    public EnergyHandler energyCapability(@Nullable Direction side) {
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
     * Optional active push/pull tick hook (stub). Override or call {@link ActiveTransferStub}.
     */
    protected void tickActiveTransfer(int budget) {
        if (level == null || level.isClientSide()) {
            return;
        }
        for (Direction face : Direction.values()) {
            ActiveTransferStub.pushPullTick(level, worldPosition, this, face, budget);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        storage.save(output.child("machineStorage"));
        sideConfigs.saveStub(output.child("sideConfig"));
        output.putBoolean("pushEnabled", pushEnabled);
        output.putBoolean("pullEnabled", pullEnabled);
        if (ownerPlayer != null) {
            output.store("ownerPlayer", UUIDUtil.CODEC, ownerPlayer);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storage.load(input.childOrEmpty("machineStorage"));
        sideConfigs.loadStub(input.childOrEmpty("sideConfig"));
        ownerPlayer = input.read("ownerPlayer", UUIDUtil.CODEC).orElse(null);
        // Prefer machine-level flags; migrate from any face that still has legacy per-face flags.
        boolean anyFacePush = false;
        boolean anyFacePull = false;
        for (Direction face : Direction.values()) {
            SideFaceConfig cfg = sideConfigs.get(face);
            anyFacePush |= cfg.pushEnabled();
            anyFacePull |= cfg.pullEnabled();
        }
        pushEnabled = input.getBooleanOr("pushEnabled", anyFacePush);
        pullEnabled = input.getBooleanOr("pullEnabled", anyFacePull);
        // Recompute module-derived capacities after NBT load (UF may have serialized a stale capacity).
        refreshModuleDerivedState();
    }
}
