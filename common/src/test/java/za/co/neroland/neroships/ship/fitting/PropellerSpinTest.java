package za.co.neroland.neroships.ship.fitting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PropellerSpinTest {

    @Test
    void restingPropellerShowsFrameZero() {
        for (long t = 0; t < 40; t++) {
            assertEquals(0, PropellerSpin.frame(t, false));
        }
    }

    @Test
    void underWayStepsThroughTheFourFrames() {
        int[] seen = new int[PropellerSpin.FRAMES];
        for (long t = 0; t < PropellerSpin.FRAMES * PropellerSpin.TICKS_PER_FRAME; t++) {
            int f = PropellerSpin.frame(t, true);
            assertEquals((int) (t / PropellerSpin.TICKS_PER_FRAME) % PropellerSpin.FRAMES, f);
            seen[f]++;
        }
        for (int count : seen) {
            assertEquals(PropellerSpin.TICKS_PER_FRAME, count);
        }
        // Wraps around and never goes negative.
        assertEquals(0, PropellerSpin.frame(PropellerSpin.FRAMES * PropellerSpin.TICKS_PER_FRAME, true));
        int negative = PropellerSpin.frame(-1, true);
        assertTrue(negative >= 0 && negative < PropellerSpin.FRAMES);
    }

    @Test
    void underWayNeedsSomeSpeed() {
        assertFalse(PropellerSpin.underWay(0));
        assertFalse(PropellerSpin.underWay(PropellerSpin.UNDER_WAY_SPEED / 2));
        assertTrue(PropellerSpin.underWay(0.2));
        assertTrue(PropellerSpin.underWay(-0.2));
    }
}
