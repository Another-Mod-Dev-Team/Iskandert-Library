package net.unfamily.iskalib.machine.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Parametric factory geometry: an axis-aligned {@code sizeX × sizeY × sizeZ} volume whose exterior
 * cells follow the same controller-relative layout as {@link FactoryGrid} (3×3×3), generalized to
 * arbitrary sizes.
 *
 * <p>Cell index on a face = {@code row * cols + col}, row 0 = top of the GUI, col 0 = left of the
 * GUI. Orientation is <strong>controller-relative</strong> (controller = front-center of the middle
 * layer) and matches {@link FactoryGrid} for the 3×3×3 default:
 * <ul>
 *   <li>DOWN — top row = closest to the controller (toward factory front)</li>
 *   <li>UP — bottom row = closest to the controller (toward factory front)</li>
 *   <li>FRONT / BACK — same world left/right (BACK is not mirrored vs FRONT)</li>
 *   <li>LEFT / RIGHT — col 0 = world-leftmost</li>
 * </ul>
 *
 * <p>The controller block sits on the FRONT face center of the middle layer. For even sizes the
 * center is rounded toward the origin corner (floor semantics, matching {@link FactoryGrid#center}).
 *
 * @param sizeX    volume size along the controller-right axis (≥ 1)
 * @param sizeY    volume size along Y (≥ 1)
 * @param sizeZ    volume size along the controller-back axis (≥ 1)
 * @param minCorner front-left-bottom grid origin (FactoryGrid/FactoryAutoAssemble convention, NOT
 *                  the world-minimum corner)
 * @param facing   factory front direction (controller-relative FRONT)
  * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public record FactoryShape(int sizeX, int sizeY, int sizeZ, BlockPos minCorner, Direction facing) {
    public FactoryShape {
        if (sizeX < 1 || sizeY < 1 || sizeZ < 1) {
            throw new IllegalArgumentException("Factory sizes must be >= 1: " + sizeX + "x" + sizeY + "x" + sizeZ);
        }
        if (minCorner == null) {
            minCorner = BlockPos.ZERO;
        }
        if (facing == null) {
            facing = Direction.NORTH;
        }
    }

    /** The legacy 3×3×3 shape: {@code factoryShape(minCorner, facing)} with sizes 3/3/3. */
    public static FactoryShape legacy(BlockPos minCorner, Direction facing) {
        return new FactoryShape(3, 3, 3, minCorner, facing);
    }

    public int sizeAlong(Direction.Axis axis) {
        return switch (axis) {
            case X -> sizeX;
            case Y -> sizeY;
            case Z -> sizeZ;
        };
    }

    /**
     * Exterior cells of one face: {@code rows × cols}, where rows come from the axis shared with
     * {@link #facing} (or Y for horizontal faces) and cols from the perpendicular axis. For the
     * 3×3×3 shape this always equals {@link FactoryGrid#CELLS_PER_FACE}.
     */
    public int cellsPerFace(Direction face) {
        return switch (face.getAxis()) {
            case X -> sizeY * sizeZ; // LEFT / RIGHT
            case Y -> sizeX * sizeZ; // UP / DOWN
            case Z -> sizeX * sizeY; // FRONT / BACK
        };
    }

    /** Total exterior cells across all six faces. */
    public int totalCells() {
        return 2 * (sizeX * sizeY + sizeY * sizeZ + sizeX * sizeZ);
    }

    /** Center block of the volume (floor semantics for even sizes). */
    public BlockPos center() {
        Direction right = facing.getClockWise();
        return minCorner
                .relative(right, (sizeAlong(right.getAxis()) - 1) / 2)
                .relative(facing.getOpposite(), (sizeAlong(facing.getAxis()) - 1) / 2)
                .above((sizeY - 1) / 2);
    }

    /**
     * Member block that owns cell {@code cell} on {@code face}.
     *
     * <p>Grid axes relative to the controller: {@code rx} steps along {@code facing.getClockWise()}
     * (right), {@code bz} steps along {@code facing.getOpposite()} (back), {@code uy} steps up.
     * {@code minCorner} is the <strong>front-left-bottom</strong> corner in this grid
     * ({@code FactoryGrid} / {@code FactoryAutoAssemble} convention), i.e. the cell origin, not the
     * world-minimum corner. Cell mappings (generalized from {@link FactoryGrid}, odd and even sizes):
     * <ul>
     *   <li>DOWN — row walks toward back (row 0 = front), col walks from right extreme to left</li>
     *   <li>UP — row walks toward front (row 0 = back), col as DOWN</li>
     *   <li>FRONT — col as DOWN, row walks downward from top</li>
     *   <li>BACK — same col orientation as FRONT (not mirrored), row as FRONT</li>
     *   <li>LEFT (minCorner-side face) — col walks toward back; RIGHT — col walks toward front</li>
     * </ul>
     *
     * @throws IllegalArgumentException when {@code cell} is outside {@code 0..cellsPerFace(face)-1}
     */
    public BlockPos cellPos(Direction face, int cell) {
        int cols = colsOf(face);
        int rows = rowsOf(face);
        if (cell < 0 || cell >= rows * cols) {
            throw new IllegalArgumentException(
                    "cell " + cell + " out of range 0.." + (rows * cols - 1) + " for " + face);
        }
        int row = cell / cols;
        int col = cell % cols;

        Direction right = facing.getClockWise();
        Direction back = facing.getOpposite();
        int sizeRight = sizeAlong(right.getAxis());
        int sizeBack = sizeAlong(back.getAxis());

        int rx;
        int bz;
        int uy;
        switch (face) {
            case DOWN -> {
                rx = sizeRight - 1 - col;
                bz = row;
                uy = 0;
            }
            case UP -> {
                rx = sizeRight - 1 - col;
                bz = sizeBack - 1 - row;
                uy = sizeY - 1;
            }
            default -> {
                if (face == facing) { // FRONT
                    rx = sizeRight - 1 - col;
                    bz = 0;
                } else if (face == back) { // BACK
                    rx = sizeRight - 1 - col;
                    bz = sizeBack - 1;
                } else if (face == right.getOpposite()) { // LEFT = minCorner side
                    rx = 0;
                    bz = col;
                } else { // RIGHT
                    rx = sizeRight - 1;
                    bz = sizeBack - 1 - col;
                }
                uy = sizeY - 1 - row;
            }
        }
        return minCorner.relative(right, rx).relative(back, bz).above(uy);
    }

    private int rowsOf(Direction face) {
        // Rows = vertical extent for horizontal faces; for UP/DOWN rows walk the facing axis.
        return switch (face.getAxis()) {
            case X -> sizeY; // LEFT / RIGHT rows are vertical
            case Y -> sizeAlong(facing.getAxis()); // UP / DOWN rows along the facing axis
            case Z -> sizeY; // FRONT / BACK rows are vertical
        };
    }

    private int colsOf(Direction face) {
        // Cols = the remaining horizontal axis of that face.
        return switch (face.getAxis()) {
            case X -> sizeZ; // LEFT / RIGHT cols along depth
            case Y -> sizeAlong(facing.getCounterClockWise().getAxis()); // UP / DOWN cols along guiRight
            case Z -> sizeX; // FRONT / BACK cols along width
        };
    }

    private int rowsHalf(Direction face) {
        return (rowsOf(face) - 1) / 2;
    }

    private int colHalf(Direction face) {
        return (colsOf(face) - 1) / 2;
    }

    /**
     * Cell index of {@code member} on {@code face}, or {@code -1} when the member is not on that
     * face's cell rectangle.
     */
    public int cellIndex(Direction face, BlockPos member) {
        int rows = rowsOf(face);
        int cols = colsOf(face);
        for (int cell = 0; cell < rows * cols; cell++) {
            if (cellPos(face, cell).equals(member)) {
                return cell;
            }
        }
        return -1;
    }

    /** Whether {@code pos} lies inside the volume. */
    public boolean contains(BlockPos pos) {
        Direction right = facing.getClockWise();
        Direction back = facing.getOpposite();
        int rx = offsetAlong(pos, right);
        int bz = offsetAlong(pos, back);
        int uy = pos.getY() - minCorner.getY();
        return rx >= 0 && rx < sizeAlong(right.getAxis())
                && bz >= 0 && bz < sizeAlong(back.getAxis())
                && uy >= 0 && uy < sizeY;
    }

    /** Signed step count from {@code minCorner} to {@code pos} along {@code dir}'s axis. */
    private int offsetAlong(BlockPos pos, Direction dir) {
        BlockPos delta = pos.subtract(minCorner);
        return switch (dir) {
            case EAST -> delta.getX();
            case WEST -> -delta.getX();
            case SOUTH -> delta.getZ();
            case NORTH -> -delta.getZ();
            case UP -> delta.getY();
            case DOWN -> -delta.getY();
        };
    }

    /**
     * Config array index for port {@code (face, cell)}: per-face offsets sized by
     * {@link #cellsPerFace}. Sum over the faces with smaller ordinal — stable regardless of shape.
     */
    public int configIndex(Direction face, int cell) {
        int offset = 0;
        for (Direction f : Direction.values()) {
            if (f == face) {
                return offset + cell;
            }
            offset += cellsPerFace(f);
        }
        throw new IllegalArgumentException("Unknown face: " + face);
    }

    /** Whether the shape is exactly the legacy 3×3×3 grid. */
    public boolean isLegacy() {
        return sizeX == 3 && sizeY == 3 && sizeZ == 3;
    }

    /** Clamp helper for GUI cell editors. */
    public int clampCell(Direction face, int cell) {
        return Mth.clamp(cell, 0, cellsPerFace(face) - 1);
    }

    /**
     * Redstone scan over the volume: standalone (controller outside/without shape) falls back to
     * controller-only signal; formed factories scan every block of the volume.
     */
    public boolean hasRedstoneSignal(Level level, BlockPos controllerPos, boolean formed) {
        if (level == null || controllerPos == null) {
            return false;
        }
        if (!formed) {
            return level.hasNeighborSignal(controllerPos);
        }
        Direction right = facing.getClockWise();
        Direction back = facing.getOpposite();
        for (int uy = 0; uy < sizeY; uy++) {
            for (int rx = 0; rx < sizeAlong(right.getAxis()); rx++) {
                for (int bz = 0; bz < sizeAlong(back.getAxis()); bz++) {
                    BlockPos p = minCorner.relative(right, rx).relative(back, bz).above(uy);
                    if (level.hasNeighborSignal(p)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
