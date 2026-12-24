package za.co.neroland.neroships.ship.buoyancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;

class WaterlineTest {

    /** Still water whose top block is y = 9 (surface 9 + 8/9) everywhere, except column x = 5 which holds none. */
    private static final Waterline.Probe SEA = (x, y, z) -> x != 5 && y <= 9 && y >= 0 ? y + 8.0 / 9.0 : Double.NaN;

    @Test
    void theSurfaceIsFoundAboveAndBelowTheKeel() {
        double surface = 9 + 8.0 / 9.0;
        assertEquals(surface, Waterline.find(new int[] {0, 0, 1, 0}, 6, SEA), 1.0e-9, "keel under water");
        assertEquals(surface, Waterline.find(new int[] {0, 0}, 12, SEA), 1.0e-9, "keel above the water");
    }

    @Test
    void columnsWithoutWaterAreSkippedAndTheMedianTaken() {
        Waterline.Probe uneven = (x, y, z) -> y <= x ? y + 1.0 : Double.NaN;
        // Surfaces 2, 4 and 9 (from x = 1, 3, 8): the median is 4.
        assertEquals(4.0, Waterline.find(new int[] {1, 0, 3, 0, 8, 0}, 0, uneven), 1.0e-9);
        assertEquals(9 + 8.0 / 9.0, Waterline.find(new int[] {5, 0, 0, 0}, 6, SEA), 1.0e-9);
    }

    @Test
    void theWaterUnderAnOverhangingSideIsNotTheWaterline() {
        // A keel one block wide at y = 7 under a hull three wide from y = 8 up: the water beside the keel stops at
        // the hull's underside, while the sea around the ship stands at y = 9.
        List<Cell> hull = new ArrayList<>();
        for (int z = 0; z < 6; z++) {
            hull.add(new Cell(10, 7, z));
            for (int x = 9; x <= 11; x++) {
                hull.add(new Cell(x, 8, z));
                hull.add(new Cell(x, 9, z));
            }
        }
        Waterline.Probe world = (x, y, z) -> hull.contains(new Cell(x, y, z)) ? Double.NaN : SEA.surface(x, y, z);
        List<Integer> xz = Waterline.around(hull);
        for (int i = 0; i < xz.size(); i += 2) {
            int x = xz.get(i);
            int z = xz.get(i + 1);
            assertTrue(hull.stream().noneMatch(c -> c.x() == x && c.z() == z), "a column of the hull was read");
        }
        assertEquals(9 + 8.0 / 9.0, Waterline.find(xz.stream().mapToInt(Integer::intValue).toArray(), 7, world),
                1.0e-9);
    }

    @Test
    void noWaterMeansNoWaterline() {
        assertTrue(Double.isNaN(Waterline.find(new int[] {5, 0}, 6, SEA)));
        assertTrue(Double.isNaN(Waterline.find(new int[0], 6, SEA)));
        // Further than the search reaches below the keel.
        assertTrue(Double.isNaN(Waterline.find(new int[] {0, 0}, 9 + Waterline.BELOW + 2, SEA)));
    }
}
