package za.co.neroland.neroships.ship.buoyancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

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
    void noWaterMeansNoWaterline() {
        assertTrue(Double.isNaN(Waterline.find(new int[] {5, 0}, 6, SEA)));
        assertTrue(Double.isNaN(Waterline.find(new int[0], 6, SEA)));
        // Further than the search reaches below the keel.
        assertTrue(Double.isNaN(Waterline.find(new int[] {0, 0}, 9 + Waterline.BELOW + 2, SEA)));
    }
}
