package net.unfamily.iskalib.machine.factory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Geometry helpers for the 3×3 grid of cells on each exterior face of a formed 3×3×3 factory.
 *
 * <p>Cell index = {@code row * 3 + col}, row 0 = top of GUI, col 0 = left of GUI. Orientation is
 * <strong>controller-relative</strong> (controller = front-center of the middle layer):
 * <ul>
 *   <li>DOWN — top row = closest to the controller (toward factory front)</li>
 *   <li>UP — bottom row = closest to the controller (toward factory front)</li>
 *   <li>FRONT / BACK — same world left/right (BACK is not mirrored vs FRONT)</li>
 *   <li>LEFT / RIGHT — col 0 = world-leftmost, col 2 = world-rightmost</li>
 * </ul>
 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class FactoryGrid {
    public static final int CELLS_PER_FACE = 9;
    public static final int FACE_COUNT = 6;
    public static final int TOTAL_CELLS = CELLS_PER_FACE * FACE_COUNT;

    private FactoryGrid() {}

    public static int configIndex(Direction face, int cell) {
        return face.ordinal() * CELLS_PER_FACE + cell;
    }

    /** Center block of the 3×3×3 volume. */
    public static BlockPos center(BlockPos minCorner, Direction factoryFacing) {
        Direction right = factoryFacing.getClockWise();
        return minCorner.relative(right, 1).relative(factoryFacing.getOpposite(), 1).above(1);
    }

    /** Member block that owns cell {@code cell} on {@code face}. */
    public static BlockPos cellPos(BlockPos minCorner, Direction factoryFacing, Direction face, int cell) {
        int row = cell / 3;
        int col = cell % 3;
        BlockPos base = center(minCorner, factoryFacing).relative(face);
        // Shared "GUI right" from the factory front so FRONT and BACK share world left/right.
        Direction guiRight = factoryFacing.getCounterClockWise();
        if (face.getAxis().isHorizontal()) {
            Direction alongRight = face.getAxis() == factoryFacing.getAxis()
                    ? guiRight // FRONT / BACK: not mirrored vs each other
                    : face.getCounterClockWise(); // LEFT / RIGHT: viewer-right from outside
            return base.relative(alongRight, col - 1).above(1 - row);
        }
        // UP / DOWN: row toward factoryFacing is closer to the controller.
        // DOWN: row0 (top GUI) = +factoryFacing; UP: row2 (bottom GUI) = +factoryFacing.
        int alongFront = face == Direction.DOWN ? (1 - row) : (row - 1);
        return base.relative(factoryFacing, alongFront).relative(guiRight, col - 1);
    }

    /** @return cell index of {@code member} on {@code face}, or -1 if the member is not on that face */
    public static int cellIndex(BlockPos minCorner, Direction factoryFacing, Direction face, BlockPos member) {
        for (int cell = 0; cell < CELLS_PER_FACE; cell++) {
            if (cellPos(minCorner, factoryFacing, face, cell).equals(member)) {
                return cell;
            }
        }
        return -1;
    }

    /** Whether {@code pos} lies inside the formed volume. */
    public static boolean contains(BlockPos minCorner, Direction factoryFacing, BlockPos pos) {
        BlockPos center = center(minCorner, factoryFacing);
        return Math.abs(pos.getX() - center.getX()) <= 1
                && Math.abs(pos.getY() - center.getY()) <= 1
                && Math.abs(pos.getZ() - center.getZ()) <= 1;
    }

    /**
     * Redstone for factory controllers: standalone uses the controller only; formed factories
     * accept a neighbor signal on any block of the 3×3×3 volume (frames / sides included).
     */
    public static boolean hasRedstoneSignal(
            Level level, boolean formed, BlockPos controllerPos, BlockPos minCorner, Direction facing) {
        if (level == null || controllerPos == null) {
            return false;
        }
        if (!formed || minCorner == null || facing == null) {
            return level.hasNeighborSignal(controllerPos);
        }
        BlockPos c = center(minCorner, facing);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (level.hasNeighborSignal(c.offset(dx, dy, dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
