package za.co.neroland.neroships.ship.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThrottleTest {

    @Test
    void stepsRunFromFullAsternToFullAheadAndStopAtTheEnds() {
        assertEquals(Throttle.SLOW_AHEAD, Throttle.STOP.ahead());
        assertEquals(Throttle.FULL_AHEAD, Throttle.FULL_AHEAD.ahead());
        assertEquals(Throttle.FULL_ASTERN, Throttle.FULL_ASTERN.astern());
        assertEquals(Throttle.SLOW_ASTERN, Throttle.STOP.astern());
        assertEquals(Throttle.STOP, Throttle.SLOW_ASTERN.ahead());
    }

    @Test
    void fractionsRiseStepByStep() {
        Throttle[] all = Throttle.values();
        for (int i = 1; i < all.length; i++) {
            assertTrue(all[i].fraction() > all[i - 1].fraction());
        }
        assertEquals(0.0, Throttle.STOP.fraction());
        assertEquals(1.0, Throttle.FULL_AHEAD.fraction());
        assertEquals(-0.5, Throttle.FULL_ASTERN.fraction());
    }

    @Test
    void anUnknownOrdinalIsStop() {
        assertEquals(Throttle.STOP, Throttle.byOrdinal(-1));
        assertEquals(Throttle.STOP, Throttle.byOrdinal(99));
        assertEquals(Throttle.HALF_AHEAD, Throttle.byOrdinal(Throttle.HALF_AHEAD.ordinal()));
        assertEquals("neroships.throttle.half_ahead", Throttle.HALF_AHEAD.langKey());
    }
}
