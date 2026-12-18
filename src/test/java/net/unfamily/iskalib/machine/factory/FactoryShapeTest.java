package net.unfamily.iskalib.machine.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * Geometry smoke tests for {@link FactoryShape}: legacy 3×3×3 must match {@link FactoryGrid} cell
 * mapping exactly (all facings); parametric sizes must stay inside their volume.
 */
class FactoryShapeTest {
    private static final BlockPos ORIGIN = new BlockPos(100, 64, -50);
    private static final Direction FACING = Direction.NORTH;

    @Test
    void legacyShapeMatchesFactoryGrid() {
        FactoryShape shape = FactoryShape.legacy(ORIGIN, FACING);
        assertTrue(shape.isLegacy());
        assertEquals(FactoryGrid.TOTAL_CELLS, shape.totalCells());
        for (Direction face : Direction.values()) {
            assertEquals(FactoryGrid.CELLS_PER_FACE, shape.cellsPerFace(face));
            for (int cell = 0; cell < FactoryGrid.CELLS_PER_FACE; cell++) {
                BlockPos expected = FactoryGrid.cellPos(ORIGIN, FACING, face, cell);
                BlockPos actual = shape.cellPos(face, cell);
                assertEquals(expected, actual, face + " cell " + cell);
            }
        }
    }

    /** Equivalence with FactoryGrid across all four horizontal factory facings. */
    @Test
    void legacyShapeMatchesFactoryGridAllFacings() {
        for (Direction facing : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)) {
            FactoryShape shape = FactoryShape.legacy(ORIGIN, facing);
            for (Direction face : Direction.values()) {
                for (int cell = 0; cell < FactoryGrid.CELLS_PER_FACE; cell++) {
                    BlockPos expected = FactoryGrid.cellPos(ORIGIN, facing, face, cell);
                    BlockPos actual = shape.cellPos(face, cell);
                    assertEquals(expected, actual, "facing " + facing + " " + face + " cell " + cell);
                }
            }
        }
    }

    @Test
    void legacyCellIndexRoundTrip() {
        FactoryShape shape = FactoryShape.legacy(ORIGIN, FACING);
        for (Direction face : Direction.values()) {
            for (int cell = 0; cell < FactoryGrid.CELLS_PER_FACE; cell++) {
                assertEquals(cell, shape.cellIndex(face, shape.cellPos(face, cell)));
            }
        }
    }

    @Test
    void parametricSizesAndCounts() {
        FactoryShape shape = new FactoryShape(5, 3, 4, ORIGIN, FACING);
        assertEquals(5, shape.sizeX());
        assertEquals(3, shape.sizeY());
        assertEquals(4, shape.sizeZ());
        // LEFT/RIGHT: 3*4 = 12; UP/DOWN: 5*4 = 20; FRONT/BACK: 5*3 = 15.
        assertEquals(12, shape.cellsPerFace(Direction.EAST));
        assertEquals(12, shape.cellsPerFace(Direction.WEST));
        assertEquals(20, shape.cellsPerFace(Direction.UP));
        assertEquals(20, shape.cellsPerFace(Direction.DOWN));
        assertEquals(15, shape.cellsPerFace(Direction.NORTH));
        assertEquals(15, shape.cellsPerFace(Direction.SOUTH));
        assertEquals(2 * (20 + 15 + 12), shape.totalCells());
    }

    @Test
    void parametricCellsStayInVolume() {
        FactoryShape shape = new FactoryShape(5, 3, 4, ORIGIN, FACING);
        for (Direction face : Direction.values()) {
            int count = shape.cellsPerFace(face);
            for (int cell = 0; cell < count; cell++) {
                BlockPos pos = shape.cellPos(face, cell);
                assertTrue(shape.contains(pos), face + " cell " + cell + " → " + pos + " outside volume");
            }
        }
    }

    @Test
    void parametricCellIndexRoundTrip() {
        FactoryShape shape = new FactoryShape(5, 3, 4, ORIGIN, FACING);
        for (Direction face : Direction.values()) {
            int count = shape.cellsPerFace(face);
            for (int cell = 0; cell < count; cell++) {
                assertEquals(cell, shape.cellIndex(face, shape.cellPos(face, cell)),
                        face + " cell " + cell);
            }
        }
    }

    @Test
    void configIndexDistinct() {
        FactoryShape shape = FactoryShape.legacy(ORIGIN, FACING);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (Direction face : Direction.values()) {
            for (int cell = 0; cell < shape.cellsPerFace(face); cell++) {
                assertTrue(seen.add(shape.configIndex(face, cell)));
            }
        }
        assertEquals(shape.totalCells(), seen.size());
    }
}
