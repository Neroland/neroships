package za.co.neroland.neroships.ship.buoyancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HandlingAndHeaveTest {

    @Test
    void aShipUpToTheReferenceMassHandlesAtFullRates() {
        assertEquals(Handling.Scales.UNIT, Handling.scales(0, false));
        assertEquals(Handling.Scales.UNIT, Handling.scales(Handling.REFERENCE_TONNES, false));
        assertEquals(1.0, Handling.factor(Double.NaN), "an unknown mass handles as a light ship");
    }

    @Test
    void heavierShipsAreSlowerToSpeedUpAndToTurn() {
        Handling.Scales light = Handling.scales(80, false);
        Handling.Scales heavy = Handling.scales(800, false);
        assertTrue(heavy.speed() < light.speed() && heavy.accel() < light.accel() && heavy.turn() < light.turn());
        // f = 0.5: speed f^(1/4), accel f^(1/2), turn f^(1/3).
        assertEquals(Math.pow(0.5, 0.25), light.speed(), 1.0e-9);
        assertEquals(Math.sqrt(0.5), light.accel(), 1.0e-9);
        assertEquals(Math.cbrt(0.5), light.turn(), 1.0e-9);
    }

    @Test
    void theScalesNeverFallBelowTheirFloors() {
        Handling.Scales s = Handling.scales(1.0e9, false);
        assertEquals(Handling.MIN_SPEED, s.speed(), 1.0e-9);
        assertEquals(Handling.MIN_ACCEL, s.accel(), 1.0e-9);
        assertEquals(Handling.MIN_TURN, s.turn(), 1.0e-9);
    }

    @Test
    void anOverloadedShipIsHalvedInSpeedOnly() {
        Handling.Scales ok = Handling.scales(200, false);
        Handling.Scales over = Handling.scales(200, true);
        assertEquals(ok.speed() * Handling.OVERLOADED_SPEED, over.speed(), 1.0e-9);
        assertEquals(ok.accel(), over.accel(), 1.0e-9);
        assertEquals(ok.turn(), over.turn(), 1.0e-9);
    }

    @Test
    void aLightShipBobsHigherAndQuicker() {
        Heave.Swell light = Heave.swell(1, 10);
        Heave.Swell heavy = Heave.swell(1, 10_000);
        assertEquals(Heave.MAX_AMPLITUDE, light.amplitude(), 1.0e-9);
        assertEquals(Heave.MIN_PERIOD_TICKS, light.period(), 1.0e-9);
        assertTrue(heavy.amplitude() < light.amplitude() && heavy.amplitude() >= Heave.MIN_AMPLITUDE);
        assertTrue(heavy.period() > light.period() && heavy.period() <= Heave.MAX_PERIOD_TICKS);
    }

    @Test
    void theBobStaysWithinItsAmplitudeAndScalesWithTheSetting() {
        Heave.Swell s = Heave.swell(42, 300);
        double max = 0;
        for (int t = 0; t < 2000; t++) {
            double full = s.offset(t, 1.0);
            assertTrue(Math.abs(full) <= s.amplitude() + 1.0e-12);
            assertEquals(full * 0.5, s.offset(t, 0.5), 1.0e-12);
            assertEquals(0.0, s.offset(t, 0.0));
            max = Math.max(max, Math.abs(full));
        }
        assertTrue(max > s.amplitude() * 0.5, "the bob should be visible");
        assertEquals(s.offset(17, 1.0), s.offset(17, 3.0), 1.0e-12, "the setting is capped at 1");
    }

    @Test
    void theBobIsTheSameEverywhereAndDiffersBetweenShips() {
        assertEquals(Heave.swell(5, 120).offset(1234.5, 1), Heave.swell(5, 120).offset(1234.5, 1));
        assertNotEquals(Heave.phase(1), Heave.phase(2));
        for (int id = 0; id < 1000; id++) {
            double p = Heave.phase(id);
            assertTrue(p >= 0 && p < 1);
        }
    }
}
