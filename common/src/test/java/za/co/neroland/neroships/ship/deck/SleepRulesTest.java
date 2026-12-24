package za.co.neroland.neroships.ship.deck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.pose.Point3;

class SleepRulesTest {

    @Test
    void aSleeperLiesOverTheMiddleOfTheBed() {
        Point3 p = SleepRules.lie(3, 70, -4, 0.625);
        assertEquals(3.5, p.x(), 1e-9);
        assertEquals(70.75, p.y(), 1e-9);
        assertEquals(-3.5, p.z(), 1e-9);
    }

    @Test
    void onlyADistantBedIsStray() {
        assertFalse(SleepRules.stray(0.5, 64, 0.5, 0, 64, 0));
        assertFalse(SleepRules.stray(0.5, 64.5, 0.5, 63, 64, 0));
        assertTrue(SleepRules.stray(0.5, 64.5, 0.5, 65, 64, 0));
        assertTrue(SleepRules.stray(0.5, 64.5, 0.5, 3_000_000, 64, 3_000_000));
    }

    @Test
    void theWokenPlayerLooksAtTheBed() {
        Point3 here = new Point3(0, 0, 0);
        assertEquals(0, SleepRules.lookYaw(here, new Point3(0, 0, 2)), 1e-4);
        assertEquals(-90, SleepRules.lookYaw(here, new Point3(2, 0, 0)), 1e-4);
        assertEquals(90, SleepRules.lookYaw(here, new Point3(-2, 5, 0)), 1e-4);
        assertEquals(180, Math.abs(SleepRules.lookYaw(here, new Point3(0, 0, -2))), 1e-4);
        assertEquals(0, SleepRules.lookYaw(here, here), 1e-9);
    }
}
