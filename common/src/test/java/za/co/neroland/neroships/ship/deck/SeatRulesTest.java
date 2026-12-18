package za.co.neroland.neroships.ship.deck;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.pose.Point3;

class SeatRulesTest {

    @Test
    void seatHeights() {
        assertEquals(6.0 / 16.0, SeatRules.seatHeight("deck_chair"), 1e-9);
        assertEquals(8.0 / 16.0, SeatRules.seatHeight("captains_chair"), 1e-9);
        assertEquals(8.0 / 16.0, SeatRules.seatHeight("deck_bench"), 1e-9);
    }

    @Test
    void theSeatPointLiesOnItsBlock() {
        Point3 p = SeatRules.seatPoint(10, 64, -3, SeatRules.LOW_SEAT_Y);
        assertEquals(10.5, p.x(), 1e-9);
        assertEquals(64.375, p.y(), 1e-9);
        assertEquals(-2.5, p.z(), 1e-9);
        assertArrayEquals(new int[] {10, 64, -3}, SeatRules.cellOf(p));
        assertArrayEquals(new int[] {-1, 0, -1}, SeatRules.cellOf(new Point3(-0.5, 0.5, -0.01)));
    }

    @Test
    void candidatesAreTheCubeNearestFirst() {
        int[] cell = {4, 5, 6};
        int[][] c = SeatRules.candidates(cell);
        assertEquals(27, c.length);
        assertArrayEquals(cell, c[0]);
        Set<String> seen = new HashSet<>();
        int last = 0;
        for (int[] x : c) {
            int d = Math.abs(x[0] - 4) + Math.abs(x[1] - 5) + Math.abs(x[2] - 6);
            assertEquals(true, d >= last && Math.abs(x[0] - 4) <= 1 && Math.abs(x[1] - 5) <= 1
                    && Math.abs(x[2] - 6) <= 1);
            last = d;
            seen.add(x[0] + "," + x[1] + "," + x[2]);
        }
        assertEquals(27, seen.size());
    }
}
