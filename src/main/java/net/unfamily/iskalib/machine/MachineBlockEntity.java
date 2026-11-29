package net.unfamily.iskalib.machine;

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
import org.jetbrains.annotations.Nullable;

/**
 * Base machine block entity: {@code ownerPlayer}, layout-backed storage, side-config stub, capability
 * resolution. No GUI.
 */
public abstract class MachineBlockEntity extends BlockEntity {
    private final MachineLayout layout;
    private final MachineStorage storage;
    private final SideConfigMap sideConfigs = new SideConfigMap();
    private final MachineSideAccess sideAccess;

    /** First claiming player; required parameter for AMDT block entities. */
    @Nullable
    private UUID ownerPlayer;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, MachineLayout layout) {
        super(type, pos, state);
        this.layout = Objects.requireNonNull(layout, "layout");
        this.storage = new MachineStorage(layout, this::setChanged);
        this.sideAccess = new MachineSideAccess(storage, sideConfigs);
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
    }
}
