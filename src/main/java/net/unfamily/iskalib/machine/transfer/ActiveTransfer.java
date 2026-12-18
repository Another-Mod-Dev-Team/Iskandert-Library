package net.unfamily.iskalib.machine.transfer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;
import net.unfamily.iskalib.IskaLibConfig;
import net.unfamily.iskalib.machine.GenericIoMode;
import net.unfamily.iskalib.machine.MachineBlockEntity;
import net.unfamily.iskalib.machine.SideFaceConfig;
import net.unfamily.iskalib.machine.SideMode;
import net.unfamily.iskalib.machine.port.PortStyle;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Active push/pull toward neighbors based on face IO role + {@link SideFaceConfig} flags.
 * OUTPUT → push only; INPUT → pull only; BOTH → both (when their flags are on).
 *
 * <p><b>Pull:</b> every pull-capable port gets the full {@code itemBudget} each tick (source-first
 * {@link #pullItemsMarkFair}). <b>Push:</b> only one push-capable port per tick gets the full
 * budget ({@link #pushPortTurn}), so outputs rotate across pipes instead of the first port draining
 * everything. Electrodes use a separate cheap window.
 *
 * <p>All item moves use simulate→execute on the legacy 1.21.1 {@code IItemHandler} API so a failed
 * insert never voids the source. Callers must pass already-wrapped local handlers (slot locks +
 * mark filters).
 *
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class ActiveTransfer {
    private static final Logger LOGGER = LoggerFactory.getLogger(ActiveTransfer.class);
    /** Debug log cadence when {@link IskaLibConfig#TRANSFER_DEBUG_LOGGING} is on. */
    private static final int DEBUG_INTERVAL_TICKS = 20;

    private ActiveTransfer() {}

    /** @deprecated use {@link #tick(MachineBlockEntity, int, int, int, int, int)} */
    @Deprecated
    public static void tick(MachineBlockEntity machine, int budgetPerFace) {
        tick(machine, budgetPerFace, Math.max(1, budgetPerFace) * 1000, 0, 1, 1);
    }

    /**
     * Tick every face of a single machine. Pull ports get full {@code itemBudget}; push rotates via
     * {@link #pushPortTurn}.
     *
     * @param inputSlots   material (+ electrode) leading count fallback when the BE hook returns
     *     {@code < 0}; prefer {@link MachineBlockEntity#automationInputSlotCount}
     * @param inputStride  slots per lane in the material input section
     * @param outputStride slots per lane in the output section
     */
    public static void tick(
            MachineBlockEntity machine,
            int itemBudget,
            int fluidBudgetMb,
            int inputSlots,
            int inputStride,
            int outputStride) {
        Level level = machine.getLevel();
        if (!(level instanceof ServerLevel server) || machine.isRemoved()) {
            return;
        }
        if (!machine.pushEnabled() && !machine.pullEnabled()) {
            return;
        }
        if (itemBudget <= 0 && fluidBudgetMb <= 0) {
            return;
        }
        BlockPos pos = machine.getBlockPos();
        long gameTime = level.getGameTime();
        Direction[] faces = Direction.values();
        Direction[] active = new Direction[faces.length];
        boolean[] activePush = new boolean[faces.length];
        boolean[] activePull = new boolean[faces.length];
        int activeCount = 0;
        int pushCount = 0;
        int faceStart = (int) Math.floorMod(gameTime, faces.length);
        for (int i = 0; i < faces.length; i++) {
            Direction face = faces[Math.floorMod(faceStart + i, faces.length)];
            SideFaceConfig cfg = machine.sideConfigs().get(face);
            if (!isTransferCfg(cfg)) {
                continue;
            }
            GenericIoMode role = PortStyle.role(cfg, machine.machineLayout());
            if (role == null) {
                continue;
            }
            boolean wantPush = PortStyle.allowsPush(role) && machine.pushEnabled();
            boolean wantPull = PortStyle.allowsPull(role) && machine.pullEnabled();
            if (!wantPush && !wantPull) {
                continue;
            }
            active[activeCount] = face;
            activePush[activeCount] = wantPush;
            activePull[activeCount] = wantPull;
            if (wantPush) {
                pushCount++;
            }
            activeCount++;
        }
        if (activeCount == 0) {
            return;
        }
        int pushTurn = pushPortTurn(gameTime, pushCount);
        int pushOrdinal = 0;
        for (int i = 0; i < activeCount; i++) {
            Direction face = active[i];
            SideFaceConfig cfg = machine.sideConfigs().get(face);
            BlockPos target = pos.relative(face);
            if (!server.isLoaded(target)) {
                if (activePush[i]) {
                    pushOrdinal++;
                }
                continue;
            }
            IItemHandler neighborItems =
                    server.getCapability(Capabilities.ItemHandler.BLOCK, target, face.getOpposite());
            IFluidHandler neighborFluids =
                    server.getCapability(Capabilities.FluidHandler.BLOCK, target, face.getOpposite());
            if (neighborItems == null && neighborFluids == null) {
                if (activePush[i]) {
                    pushOrdinal++;
                }
                continue;
            }
            int pushBudget = 0;
            if (activePush[i]) {
                if (pushOrdinal == pushTurn) {
                    pushBudget = itemBudget;
                }
                pushOrdinal++;
            }
            int pullBudget = activePull[i] ? itemBudget : 0;
            if (pushBudget <= 0 && pullBudget <= 0 && fluidBudgetMb <= 0) {
                continue;
            }
            IItemHandler items =
                    neighborItems != null ? machine.itemCapability(face) : null;
            IFluidHandler fluids =
                    neighborFluids != null ? machine.fluidCapability(face) : null;
            int faceInputSlots = machine.automationInputSlotCount(face, items);
            if (faceInputSlots < 0) {
                faceInputSlots = inputSlots;
            }
            tickCell(
                    machine,
                    items,
                    fluids,
                    cfg,
                    target,
                    face,
                    pushBudget,
                    pullBudget,
                    fluidBudgetMb,
                    faceInputSlots,
                    0,
                    inputStride,
                    outputStride,
                    gameTime,
                    neighborItems,
                    neighborFluids);
        }
    }

    /**
     * Generic factory port sweep driven by {@link MachineBlockEntity} port hooks
     * ({@code factoryCell} / {@code factoryMemberPos} / {@code factoryTransferCells} / local
     * capability resolution). Mirrors the AI factory loop: rotating port start, full pull per
     * pull-port, one push port per tick (round-robin), neighbor early-out.
     *
     * @param materialSlots fallback leading material count when
     *     {@link MachineBlockEntity#automationInputSections} returns {@code -1}
     * @param electrodeSlots fallback electrode count (ignored when sections are provided)
     */
    public static void tickFactoryPorts(
            MachineBlockEntity machine,
            int itemBudget,
            int fluidBudgetMb,
            int inStride,
            int outStride,
            @Nullable Integer materialSlots,
            @Nullable Integer electrodeSlots) {
        Level level = machine.getLevel();
        if (!(level instanceof ServerLevel server) || machine.isRemoved()) {
            return;
        }
        if (!machine.pushEnabled() && !machine.pullEnabled()) {
            return;
        }
        if (itemBudget <= 0 && fluidBudgetMb <= 0) {
            return;
        }
        // Port sweep: rotate a linear index over all exterior cells of the shape.
        net.unfamily.iskalib.machine.factory.FactoryShape shape = machine.factoryShape();
        int portTotal = Math.max(1, shape.totalCells());
        long gameTime = level.getGameTime();
        int portStart = (int) Math.floorMod(gameTime, portTotal);

        int[] activeLinear = new int[portTotal];
        boolean[] activePush = new boolean[portTotal];
        boolean[] activePull = new boolean[portTotal];
        int activeCount = 0;
        int pushCount = 0;
        for (int i = 0; i < portTotal; i++) {
            int linear = Math.floorMod(portStart + i, portTotal);
            // Legacy layout: face-major, cells-per-face fixed → use flat decode for the 3×3×3
            // default (keeps old rotation order); parametric shapes decode via per-face counts.
            Direction face;
            int cell;
            if (shape.isLegacy()) {
                face = factoryPortFace(linear, machine.factoryTransferCells());
                cell = factoryPortCell(linear, machine.factoryTransferCells());
            } else {
                face = faceForLinearIndex(shape, linear);
                cell = linear - faceOffset(shape, face);
            }
            SideFaceConfig cfg = machine.factoryCell(face, cell);
            if (!isTransferCfg(cfg)) {
                continue;
            }
            var role = PortStyle.role(cfg, machine.machineLayout());
            if (role == null) {
                continue;
            }
            boolean wantPush = PortStyle.allowsPush(role) && machine.pushEnabled();
            boolean wantPull = PortStyle.allowsPull(role) && machine.pullEnabled();
            if (!wantPush && !wantPull) {
                continue;
            }
            activeLinear[activeCount] = linear;
            activePush[activeCount] = wantPush;
            activePull[activeCount] = wantPull;
            if (wantPush) {
                pushCount++;
            }
            activeCount++;
        }
        if (activeCount == 0) {
            return;
        }

        int pushTurn = pushPortTurn(gameTime, pushCount);
        int pushOrdinal = 0;
        for (int i = 0; i < activeCount; i++) {
            int linear = activeLinear[i];
            Direction face;
            int cell;
            if (shape.isLegacy()) {
                face = factoryPortFace(linear, machine.factoryTransferCells());
                cell = factoryPortCell(linear, machine.factoryTransferCells());
            } else {
                face = faceForLinearIndex(shape, linear);
                cell = linear - faceOffset(shape, face);
            }
            SideFaceConfig cfg = machine.factoryCell(face, cell);
            BlockPos member = machine.factoryMemberPos(face, cell);
            if (member == null) {
                if (activePush[i]) {
                    pushOrdinal++;
                }
                continue;
            }
            BlockPos target = member.relative(face);
            if (!server.isLoaded(target)) {
                if (activePush[i]) {
                    pushOrdinal++;
                }
                continue;
            }
            var neighborItems =
                    server.getCapability(Capabilities.ItemHandler.BLOCK, target, face.getOpposite());
            var neighborFluids =
                    server.getCapability(Capabilities.FluidHandler.BLOCK, target, face.getOpposite());
            if (neighborItems == null && neighborFluids == null) {
                if (activePush[i]) {
                    pushOrdinal++;
                }
                continue;
            }
            int pushBudget = 0;
            if (activePush[i]) {
                if (pushOrdinal == pushTurn) {
                    pushBudget = itemBudget;
                }
                pushOrdinal++;
            }
            int pullBudget = activePull[i] ? itemBudget : 0;
            if (pushBudget <= 0 && pullBudget <= 0 && fluidBudgetMb <= 0) {
                continue;
            }
            IItemHandler items =
                    neighborItems == null ? null : machine.factoryLocalItems(member, face);
            IFluidHandler fluids =
                    neighborFluids == null ? null : machine.factoryLocalFluids(member, face);
            int[] sections = inputSectionsFor(machine, face, cell, items, materialSlots, electrodeSlots);
            tickCell(
                    machine,
                    items,
                    fluids,
                    cfg,
                    target,
                    face,
                    pushBudget,
                    pullBudget,
                    fluidBudgetMb,
                    sections[0],
                    sections[1],
                    inStride,
                    outStride,
                    gameTime,
                    neighborItems,
                    neighborFluids);
        }
    }

    /**
     * Input sections for one port: prefer {@link MachineBlockEntity#automationInputSections};
     * fall back to caller-supplied counts when it reports {@code -1}.
     */
    public static int[] inputSectionsFor(
            MachineBlockEntity machine,
            @Nullable Direction face,
            int cell,
            @Nullable IItemHandler items,
            @Nullable Integer materialSlots,
            @Nullable Integer electrodeSlots) {
        int[] sections = machine.automationInputSections(face, cell, items);
        if (sections[0] >= 0) {
            return sections;
        }
        return new int[] {
            materialSlots != null ? materialSlots : 0,
            electrodeSlots != null ? electrodeSlots : 0
        };
    }

    /**
     * Round-robin index of which push-capable port receives the full push budget this tick.
     *
     * @return {@code 0 .. pushCount-1}, or {@code -1} when there are no push ports
     */
    public static int pushPortTurn(long gameTime, int pushCount) {
        if (pushCount <= 0) {
            return -1;
        }
        return (int) Math.floorMod(gameTime, pushCount);
    }

    /**
     * Rotating (face, cell) index for factory port fairness.
     *
     * @return {@code faceOrdinal * cellsPerFace + cell} start offset for this tick
     */
    public static int factoryPortStart(long gameTime, int cellsPerFace) {
        int cells = Math.max(1, cellsPerFace);
        return (int) Math.floorMod(gameTime, Direction.values().length * (long) cells);
    }

    /** Face owning {@code linearIndex} for a parametric shape (per-face cumulative offsets). */
    static Direction faceForLinearIndex(net.unfamily.iskalib.machine.factory.FactoryShape shape, int linearIndex) {
        int acc = 0;
        for (Direction f : Direction.values()) {
            int count = shape.cellsPerFace(f);
            if (linearIndex < acc + count) {
                return f;
            }
            acc += count;
        }
        return Direction.DOWN;
    }

    /** First linear index of {@code face} for a parametric shape. */
    static int faceOffset(net.unfamily.iskalib.machine.factory.FactoryShape shape, Direction face) {
        int acc = 0;
        for (Direction f : Direction.values()) {
            if (f == face) {
                return acc;
            }
            acc += shape.cellsPerFace(f);
        }
        return acc;
    }

    /** Decode {@link #factoryPortStart} linear index into face + cell. */
    public static Direction factoryPortFace(int linearIndex, int cellsPerFace) {
        int cells = Math.max(1, cellsPerFace);
        Direction[] faces = Direction.values();
        return faces[Math.floorMod(Math.floorDiv(linearIndex, cells), faces.length)];
    }

    /** Decode {@link #factoryPortStart} linear index into cell on that face. */
    public static int factoryPortCell(int linearIndex, int cellsPerFace) {
        int cells = Math.max(1, cellsPerFace);
        return Math.floorMod(linearIndex, cells);
    }

    public static boolean isTransferCfg(SideFaceConfig cfg) {
        return cfg != null
                && !cfg.isLocked()
                && cfg.mode() != SideMode.UNSET
                && cfg.mode() != SideMode.PORT_ONLY;
    }

    public static void tickCell(
            MachineBlockEntity machine,
            @Nullable IItemHandler localItems,
            SideFaceConfig cfg,
            BlockPos targetPos,
            Direction face,
            int budget) {
        tickCell(machine, localItems, null, cfg, targetPos, face, budget);
    }

    public static void tickCell(
            MachineBlockEntity machine,
            @Nullable IItemHandler localItems,
            @Nullable IFluidHandler localFluids,
            SideFaceConfig cfg,
            BlockPos targetPos,
            Direction face,
            int budget) {
        tickCell(
                machine,
                localItems,
                localFluids,
                cfg,
                targetPos,
                face,
                budget,
                Math.max(1, budget) * 1000,
                0,
                0,
                1,
                1);
    }

    /**
     * @param materialSlots  leading material-input indices (fair pull window)
     * @param electrodeSlots electrode indices after materials ({@code 0} when absent)
     */
    public static void tickCell(
            MachineBlockEntity machine,
            @Nullable IItemHandler localItems,
            @Nullable IFluidHandler localFluids,
            SideFaceConfig cfg,
            BlockPos targetPos,
            Direction face,
            int itemBudget,
            int fluidBudgetMb,
            int materialSlots,
            int electrodeSlots,
            int inputStride,
            int outputStride) {
        Level level = machine.getLevel();
        long gameTime = level != null ? level.getGameTime() : 0L;
        tickCell(
                machine,
                localItems,
                localFluids,
                cfg,
                targetPos,
                face,
                itemBudget,
                itemBudget,
                fluidBudgetMb,
                materialSlots,
                electrodeSlots,
                inputStride,
                outputStride,
                gameTime,
                null,
                null);
    }

    /**
     * Legacy overload: {@code inputSlots} treated as material+electrode leading count with no
     * separate electrode window (electrodes=0, materials={@code inputSlots}).
     */
    public static void tickCell(
            MachineBlockEntity machine,
            @Nullable IItemHandler localItems,
            @Nullable IFluidHandler localFluids,
            SideFaceConfig cfg,
            BlockPos targetPos,
            Direction face,
            int itemBudget,
            int fluidBudgetMb,
            int inputSlots,
            int inputStride,
            int outputStride) {
        tickCell(
                machine,
                localItems,
                localFluids,
                cfg,
                targetPos,
                face,
                itemBudget,
                fluidBudgetMb,
                inputSlots,
                0,
                inputStride,
                outputStride);
    }

    public static void tickCell(
            MachineBlockEntity machine,
            @Nullable IItemHandler localItems,
            @Nullable IFluidHandler localFluids,
            SideFaceConfig cfg,
            BlockPos targetPos,
            Direction face,
            int itemBudget,
            int fluidBudgetMb,
            int materialSlots,
            int electrodeSlots,
            int inputStride,
            int outputStride,
            long gameTime) {
        tickCell(
                machine,
                localItems,
                localFluids,
                cfg,
                targetPos,
                face,
                itemBudget,
                itemBudget,
                fluidBudgetMb,
                materialSlots,
                electrodeSlots,
                inputStride,
                outputStride,
                gameTime,
                null,
                null);
    }

    /**
     * Prefetch overload used by factory sweeps: same push/pull budget (caller applies RR).
     *
     * @param prefetchedNeighborItems  optional; when non-null skips a second capability lookup
     * @param prefetchedNeighborFluids optional; when non-null skips a second capability lookup
     */
    public static void tickCell(
            MachineBlockEntity machine,
            @Nullable IItemHandler localItems,
            @Nullable IFluidHandler localFluids,
            SideFaceConfig cfg,
            BlockPos targetPos,
            Direction face,
            int itemBudget,
            int fluidBudgetMb,
            int materialSlots,
            int electrodeSlots,
            int inputStride,
            int outputStride,
            long gameTime,
            @Nullable IItemHandler prefetchedNeighborItems,
            @Nullable IFluidHandler prefetchedNeighborFluids) {
        tickCell(
                machine,
                localItems,
                localFluids,
                cfg,
                targetPos,
                face,
                itemBudget,
                itemBudget,
                fluidBudgetMb,
                materialSlots,
                electrodeSlots,
                inputStride,
                outputStride,
                gameTime,
                prefetchedNeighborItems,
                prefetchedNeighborFluids);
    }

    /**
     * @param pushItemBudget budget for OUTPUT / BOTH push (0 skips push this tick)
     * @param pullItemBudget budget for INPUT / BOTH pull (0 skips pull this tick)
     * @param prefetchedNeighborItems  optional; when non-null skips a second capability lookup
     * @param prefetchedNeighborFluids optional; when non-null skips a second capability lookup
     */
    public static void tickCell(
            MachineBlockEntity machine,
            @Nullable IItemHandler localItems,
            @Nullable IFluidHandler localFluids,
            SideFaceConfig cfg,
            BlockPos targetPos,
            Direction face,
            int pushItemBudget,
            int pullItemBudget,
            int fluidBudgetMb,
            int materialSlots,
            int electrodeSlots,
            int inputStride,
            int outputStride,
            long gameTime,
            @Nullable IItemHandler prefetchedNeighborItems,
            @Nullable IFluidHandler prefetchedNeighborFluids) {
        Level level = machine.getLevel();
        if (!(level instanceof ServerLevel server) || machine.isRemoved()) {
            return;
        }
        if (!isTransferCfg(cfg)) {
            return;
        }
        GenericIoMode role = PortStyle.role(cfg, machine.machineLayout());
        if (role == null) {
            return;
        }
        if (!server.isLoaded(targetPos)) {
            return;
        }
        boolean wantPush = PortStyle.allowsPush(role) && machine.pushEnabled();
        boolean wantPull = PortStyle.allowsPull(role) && machine.pullEnabled();
        if (!wantPush && !wantPull) {
            return;
        }
        boolean any = false;
        if (localItems != null && (pushItemBudget > 0 || pullItemBudget > 0)) {
            IItemHandler neighborItems =
                    prefetchedNeighborItems != null
                            ? prefetchedNeighborItems
                            : server.getCapability(
                                    Capabilities.ItemHandler.BLOCK, targetPos, face.getOpposite());
            if (neighborItems != null) {
                int size = localItems.getSlots();
                int matSafe = Math.max(0, Math.min(materialSlots, size));
                int elSafe =
                        Math.max(0, Math.min(electrodeSlots, Math.max(0, size - matSafe)));
                int leading = matSafe + elSafe;
                if (wantPush && pushItemBudget > 0) {
                    // BOTH: push trailing outputs after materials (+ electrodes).
                    // OUTPUT-only: entire handler is outputs.
                    int outStart = role == GenericIoMode.BOTH ? leading : 0;
                    int outCount = Math.max(0, size - outStart);
                    if (outCount > 0) {
                        any |= moveItemsFair(
                                localItems,
                                neighborItems,
                                pushItemBudget,
                                outStart,
                                outCount,
                                Math.max(1, outputStride),
                                true,
                                gameTime);
                    }
                }
                if (wantPull && pullItemBudget > 0) {
                    int pullMats = role == GenericIoMode.BOTH ? matSafe : size;
                    // INPUT-only with explicit material trim still prefers matSafe when set.
                    if (role == GenericIoMode.INPUT && matSafe > 0) {
                        pullMats = matSafe;
                    }
                    int stride =
                            role == GenericIoMode.OUTPUT
                                    ? Math.max(1, outputStride)
                                    : Math.max(1, inputStride);
                    int pulled = 0;
                    if (pullMats > 0) {
                        pulled =
                                pullItemsMarkFair(
                                        neighborItems,
                                        localItems,
                                        pullItemBudget,
                                        0,
                                        pullMats,
                                        stride,
                                        gameTime);
                        any |= pulled > 0;
                    }
                    int elMoved = 0;
                    // Electrodes: cheap separate window (never mixed into material stride).
                    if (elSafe > 0 && role != GenericIoMode.OUTPUT) {
                        IItemHandler elWindow =
                                new RangedWrapper(asModifiable(localItems), matSafe, matSafe + elSafe);
                        elMoved = moveBounded(neighborItems, elWindow, elSafe);
                        any |= elMoved > 0;
                    }
                    debugPull(
                            machine,
                            face,
                            pullItemBudget,
                            pullMats,
                            stride,
                            pulled,
                            elMoved,
                            gameTime);
                }
            } else {
                debugSkip(
                        machine,
                        face,
                        "no_neighbor_items",
                        Math.max(pushItemBudget, pullItemBudget),
                        gameTime);
            }
        }
        if (localFluids != null && fluidBudgetMb > 0) {
            IFluidHandler neighborFluids =
                    prefetchedNeighborFluids != null
                            ? prefetchedNeighborFluids
                            : server.getCapability(
                                    Capabilities.FluidHandler.BLOCK, targetPos, face.getOpposite());
            if (neighborFluids != null) {
                // Fluid push follows the same RR gate as item push (pushItemBudget > 0).
                if (wantPush && pushItemBudget > 0) {
                    any |= moveFluids(localFluids, neighborFluids, fluidBudgetMb);
                }
                if (wantPull && pullItemBudget > 0) {
                    any |= moveFluids(neighborFluids, localFluids, fluidBudgetMb);
                }
            }
        }
        if (any) {
            machine.setChanged();
        }
    }

    /**
     * Push: fair-split {@code budget} across lane windows with rotating start. Unmoved share carries
     * to later lanes in the same sweep. Pull callers must use {@link #pullItemsMarkFair}.
     */
    static boolean moveItemsFair(
            IItemHandler from,
            IItemHandler to,
            int budget,
            int startIndex,
            int slotCount,
            int slotsPerLane,
            boolean rangeSource,
            long gameTime) {
        if (!rangeSource) {
            return pullItemsMarkFair(from, to, budget, startIndex, slotCount, slotsPerLane, gameTime)
                    > 0;
        }
        if (budget <= 0 || slotCount <= 0) {
            return false;
        }
        int stride = Math.max(1, slotsPerLane);
        int lanes = Math.max(1, (slotCount + stride - 1) / stride);
        int startLane = (int) Math.floorMod(gameTime, lanes);
        int baseShare = budget / lanes;
        int remainder = budget % lanes;
        int leftover = 0;
        boolean any = false;
        for (int i = 0; i < lanes; i++) {
            int share = baseShare + (i < remainder ? 1 : 0) + leftover;
            leftover = 0;
            if (share <= 0) {
                continue;
            }
            int lane = Math.floorMod(startLane + i, lanes);
            int laneStart = startIndex + lane * stride;
            int laneEnd = Math.min(startIndex + slotCount, laneStart + stride);
            if (laneStart >= laneEnd || laneEnd > from.getSlots()) {
                leftover += share;
                continue;
            }
            int moved = moveBounded(
                    new RangedWrapper(asModifiable(from), laneStart, laneEnd), to, share);
            if (moved > 0) {
                any = true;
            }
            leftover += share - moved;
        }
        return any;
    }

    /**
     * Source-first pull: one pass over non-empty neighbor slots, route into destination columns
     * (mark templates) × lanes with rotating starts. Stops at {@code budget}. Marks/locks reject via
     * {@code to.isItemValid(index, stack)}.
     *
     * @return items actually moved
     */
    static int pullItemsMarkFair(
            IItemHandler from,
            IItemHandler to,
            int budget,
            int startIndex,
            int slotCount,
            int slotsPerLane,
            long gameTime) {
        if (budget <= 0 || slotCount <= 0 || from == null || to == null) {
            return 0;
        }
        int stride = Math.max(1, slotsPerLane);
        int lanes = Math.max(1, (slotCount + stride - 1) / stride);
        int endExclusive = Math.min(to.getSlots(), startIndex + slotCount);
        if (startIndex >= endExclusive) {
            return 0;
        }
        int startCol = (int) Math.floorMod(gameTime, stride);
        int startLane = (int) Math.floorMod(gameTime, lanes);
        int left = budget;
        int movedTotal = 0;
        for (int src = 0; src < from.getSlots() && left > 0; src++) {
            ItemStack probe = from.getStackInSlot(src);
            if (probe.isEmpty()) {
                continue;
            }
            int stackCap = Math.max(1, Math.min(probe.getMaxStackSize(), 64));
            for (int ci = 0; ci < stride && left > 0; ci++) {
                int col = Math.floorMod(startCol + ci, stride);
                // Refresh probe if a prior column drained this source index.
                probe = from.getStackInSlot(src);
                if (probe.isEmpty()) {
                    break;
                }
                for (int li = 0; li < lanes && left > 0; li++) {
                    int lane = Math.floorMod(startLane + li, lanes);
                    int idx = startIndex + lane * stride + col;
                    if (idx >= endExclusive) {
                        continue;
                    }
                    ItemStack probe1 = probe.copyWithCount(1);
                    if (!to.isItemValid(idx, probe1)) {
                        continue;
                    }
                    int want = Math.min(left, stackCap);
                    int moved =
                            moveFromIndex(
                                    from,
                                    new RangedWrapper(asModifiable(to), idx, idx + 1),
                                    src,
                                    want);
                    if (moved > 0) {
                        left -= moved;
                        movedTotal += moved;
                        probe = from.getStackInSlot(src);
                        if (probe.isEmpty()) {
                            break;
                        }
                        stackCap = Math.max(1, Math.min(probe.getMaxStackSize(), 64));
                    }
                }
            }
        }
        return movedTotal;
    }

    private static boolean debugEnabled() {
        return IskaLibConfig.TRANSFER_DEBUG_LOGGING.get();
    }

    private static boolean debugTick(long gameTime) {
        return gameTime % DEBUG_INTERVAL_TICKS == 0L;
    }

    /** Consumer mod id for log attribution (namespace of the machine's block entity type). */
    private static String consumerModId(MachineBlockEntity machine) {
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(machine.getType());
        return key != null ? key.getNamespace() : "unknown";
    }

    private static void debugPull(
            MachineBlockEntity machine,
            Direction face,
            int itemShare,
            int pullMats,
            int stride,
            int pulled,
            int elMoved,
            long gameTime) {
        if (!debugEnabled() || !debugTick(gameTime)) {
            return;
        }
        int lanes = stride > 0 ? Math.max(1, (pullMats + stride - 1) / stride) : 0;
        LOGGER.debug(
                "[{}] ActiveTransfer pull pos={} face={} share={} pullMats={} stride={} lanes={} moved={} elMoved={}",
                consumerModId(machine),
                machine.getBlockPos(),
                face,
                itemShare,
                pullMats,
                stride,
                lanes,
                pulled,
                elMoved);
    }

    private static void debugSkip(
            MachineBlockEntity machine,
            Direction face,
            String reason,
            int itemShare,
            long gameTime) {
        if (!debugEnabled() || !debugTick(gameTime)) {
            return;
        }
        LOGGER.debug(
                "[{}] ActiveTransfer skip pos={} face={} reason={} share={}",
                consumerModId(machine),
                machine.getBlockPos(),
                face,
                reason,
                itemShare);
    }

    /**
     * Move up to {@code budget} items using stack-size caps. Simulate-then-extract keeps inserts
     * that reject (lock/mark/role) from voiding the source.
     */
    private static int moveBounded(IItemHandler from, IItemHandler to, int budget) {
        if (budget <= 0) {
            return 0;
        }
        int left = budget;
        int movedTotal = 0;
        for (int src = 0; src < from.getSlots() && left > 0; src++) {
            ItemStack probe = from.getStackInSlot(src);
            if (probe.isEmpty()) {
                continue;
            }
            int stackCap = Math.max(1, Math.min(probe.getMaxStackSize(), 64));
            int want = Math.min(left, stackCap);
            int moved = moveFromIndex(from, to, src, want);
            if (moved > 0) {
                left -= moved;
                movedTotal += moved;
            }
        }
        return movedTotal;
    }

    /**
     * Atomic single-source move: simulate the full insert chain, then execute extract + insert
     * only when the destination accepted everything (no partial voiding).
     */
    private static int moveFromIndex(
            IItemHandler from,
            IItemHandler to,
            int fromIndex,
            int amount) {
        ItemStack stack = from.getStackInSlot(fromIndex);
        if (stack.isEmpty() || amount <= 0) {
            return 0;
        }
        ItemStack toMove = stack.copyWithCount(Math.min(amount, stack.getCount()));
        // Simulate the insert first.
        int insertedTotal = 0;
        ItemStack remaining = toMove;
        int[] slots = new int[to.getSlots()];
        int slotCount = 0;
        for (int dst = 0; dst < to.getSlots() && !remaining.isEmpty(); dst++) {
            ItemStack simulated = to.insertItem(dst, remaining, true);
            int got = remaining.getCount() - simulated.getCount();
            if (got > 0) {
                slots[slotCount++] = dst;
                insertedTotal += got;
                remaining = simulated;
            }
        }
        if (insertedTotal <= 0) {
            return 0;
        }
        // Execute: extract exactly what will fit, insert for real.
        ItemStack extracted = from.extractItem(fromIndex, insertedTotal, true);
        if (extracted.isEmpty() || extracted.getCount() < insertedTotal) {
            return 0;
        }
        extracted = from.extractItem(fromIndex, insertedTotal, false);
        if (extracted.isEmpty()) {
            return 0;
        }
        int executed = 0;
        ItemStack rest = extracted;
        for (int i = 0; i < slotCount && !rest.isEmpty(); i++) {
            ItemStack leftover = to.insertItem(slots[i], rest, false);
            int got = rest.getCount() - leftover.getCount();
            executed += got;
            rest = leftover;
        }
        // Roll back any extract surplus the destination could not take (put it back).
        if (!rest.isEmpty()) {
            ItemStack back = from.insertItem(fromIndex, rest, false);
            if (!back.isEmpty()) {
                // Extremely defensive: should not happen (we extracted only what was accepted).
                LOGGER.warn(
                        "ActiveTransfer rollback lost {} items at {}",
                        back.getCount(),
                        from);
            }
        }
        return executed;
    }

    private static boolean moveFluids(IFluidHandler from, IFluidHandler to, int budgetMb) {
        if (budgetMb <= 0) {
            return false;
        }
        boolean any = false;
        for (int src = 0; src < from.getTanks(); src++) {
            FluidStack available = from.getFluidInTank(src);
            if (available == null || available.isEmpty()) {
                continue;
            }
            FluidStack request = available.copyWithAmount(Math.min(available.getAmount(), budgetMb));
            // Simulate: destination must accept at least 1 mB of this fluid.
            int simulated = to.fill(request, IFluidHandler.FluidAction.SIMULATE);
            if (simulated <= 0) {
                continue;
            }
            FluidStack drained = from.drain(
                    available.copyWithAmount(simulated), IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty() || drained.getAmount() <= 0) {
                continue;
            }
            int filled = to.fill(drained, IFluidHandler.FluidAction.EXECUTE);
            if (filled < drained.getAmount()) {
                // Extremely defensive: destination promised capacity in simulate.
                LOGGER.warn(
                        "ActiveTransfer fluid void {} mB (simulated {})",
                        drained.getAmount() - filled,
                        simulated);
            }
            any = true;
            budgetMb -= filled;
            if (budgetMb <= 0) {
                break;
            }
        }
        return any;
    }

    /** Best-effort view of an {@link IItemHandler} as modifiable (wrappers forward through). */
    static IItemHandlerModifiable asModifiable(IItemHandler handler) {
        if (handler instanceof IItemHandlerModifiable modifiable) {
            return modifiable;
        }
        return new IItemHandlerModifiable() {
            @Override
            public int getSlots() {
                return handler.getSlots();
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return handler.getStackInSlot(slot);
            }

            @Override
            public void setStackInSlot(int slot, ItemStack stack) {
                throw new UnsupportedOperationException("read-only item handler");
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return handler.insertItem(slot, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return handler.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return handler.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return handler.isItemValid(slot, stack);
            }
        };
    }
}
