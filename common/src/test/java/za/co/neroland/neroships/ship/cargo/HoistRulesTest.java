package za.co.neroland.neroships.ship.cargo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.berth.Berth;

class HoistRulesTest {

    private static final Berth.Rect WATER = new Berth.Rect(0, 0, 16, 5);

    @Test
    void aHoistServesABerthWithinReach() {
        assertTrue(HoistRules.serves(WATER, 64, 5, 64, 2), "over the berth itself");
        assertTrue(HoistRules.serves(WATER, 64, 16 + HoistRules.REACH, 64, 5 + HoistRules.REACH));
        assertTrue(HoistRules.serves(WATER, 64, -HoistRules.REACH, 64 + HoistRules.REACH_UP, 0));
        assertFalse(HoistRules.serves(WATER, 64, 17 + HoistRules.REACH, 64, 0));
        assertFalse(HoistRules.serves(WATER, 64, 0, 64, -1 - HoistRules.REACH));
        assertFalse(HoistRules.serves(WATER, 64, 0, 63 - HoistRules.REACH_UP, 0));
    }

    @Test
    void aHandoffEndsWhenNothingMovesForAWhile() {
        int idle = 0;
        for (int i = 0; i < HoistRules.PATIENCE; i++) {
            assertFalse(HoistRules.done(idle));
            idle = HoistRules.idle(idle, 0, false);
        }
        assertTrue(HoistRules.done(idle));
        assertEquals(0, HoistRules.idle(4, 1, false), "goods that move start the wait again");
        assertEquals(4, HoistRules.idle(4, 0, true), "a hoist held by redstone waits");
    }
}
