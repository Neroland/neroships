package za.co.neroland.neroships.ship.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.combat.DangerRules.Danger;

class DangerRulesTest {

    @Test
    void wayOverOpenSeaBringsDangerAndNightAndStormBringItSooner() {
        assertEquals(1, DangerRules.gain(DangerRules.BLOCKS, true, false, false, 1), 1e-9);
        double day = DangerRules.gain(100, true, false, false, 1);
        assertTrue(DangerRules.gain(100, true, true, false, 1) > day);
        assertTrue(DangerRules.gain(100, true, false, true, 1) > day);
        assertTrue(DangerRules.gain(100, false, false, false, 1) < day);
        assertEquals(day, DangerRules.gain(-100, true, false, false, 1), 1e-9, "astern counts too");
        assertEquals(0, DangerRules.gain(100, true, true, true, 0));
        assertTrue(DangerRules.afresh(0) < 0.5 && DangerRules.afresh(1) > -0.5);
    }

    @Test
    void smallBoatsMeetSmallDangers() {
        for (int n = 0; n < 1000; n++) {
            Danger d = DangerRules.choose(n / 1000.0, 90, true, true, true);
            assertTrue(d == Danger.RAZORFINS || d == Danger.PIRATES, "for a rowing boat: " + d);
            assertNotNull(DangerRules.choose(n / 1000.0, 5000, true, true, true));
            assertEquals(Danger.PIRATES, DangerRules.choose(n / 1000.0, 5000, true, false, true));
            assertTrue(DangerRules.choose(n / 1000.0, 5000, true, true, false) != Danger.PIRATES);
            assertNull(DangerRules.choose(n / 1000.0, 5000, true, false, false));
        }
    }

    @Test
    void theTidewyrmLikesAStorm() {
        assertTrue(count(true) > 2 * count(false));
    }

    private static int count(boolean storm) {
        int c = 0;
        for (int n = 0; n < 1000; n++) {
            c += DangerRules.choose(n / 1000.0, 2000, storm, true, true) == Danger.TIDEWYRM ? 1 : 0;
        }
        return c;
    }
}
