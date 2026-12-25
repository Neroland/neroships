package za.co.neroland.neroships.ship.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlightTest {

    @Test
    void theKeysOrderClimbHoverAndDescend() {
        assertEquals(Flight.Order.CLIMB, Flight.order(Steering.STOP, true, false));
        assertEquals(Flight.Order.DESCEND, Flight.order(Steering.DESCEND, true, false));
        assertEquals(Flight.Order.HOVER, Flight.order(0, true, false));
        assertEquals(Flight.Order.HOVER, Flight.order(Steering.STOP | Steering.DESCEND, true, false));
        assertEquals(Flight.Order.HOVER, Flight.order(Steering.STOP, true, true));
    }

    @Test
    void aShipThatIsNotHeldSinksWhateverItsPilotDoes() {
        assertEquals(Flight.Order.SINK, Flight.order(Steering.STOP, false, false));
        assertEquals(Flight.Order.SINK, Flight.order(0, false, true));
        assertTrue(Flight.SINK_SPEED < Flight.DESCEND_SPEED);
    }

    @Test
    void theRiseEasesToItsSpeedAndBack() {
        double rise = 0;
        for (int i = 0; i < 100; i++) {
            rise = Flight.next(rise, Flight.Order.CLIMB);
        }
        assertEquals(Flight.CLIMB_SPEED, rise, 1e-9);
        assertEquals(Flight.CLIMB_SPEED - Flight.STEP, Flight.next(rise, Flight.Order.HOVER), 1e-9);
        for (int i = 0; i < 100; i++) {
            rise = Flight.next(rise, Flight.Order.SINK);
        }
        assertEquals(-Flight.SINK_SPEED, rise, 1e-9);
    }

    @Test
    void climbingBurnsMostAndSinkingNothing() {
        assertEquals(20, Flight.burn(40, 0.5, Flight.Order.HOVER));
        assertEquals(60, Flight.burn(40, 0.5, Flight.Order.CLIMB));
        assertEquals(10, Flight.burn(40, 0.5, Flight.Order.DESCEND));
        assertEquals(0, Flight.burn(40, 0.5, Flight.Order.SINK));
        assertEquals(1, Flight.burn(0.1, 0.5, Flight.Order.HOVER));
        assertEquals(0, Flight.burn(40, 0, Flight.Order.CLIMB));
    }

    @Test
    void halfTheKeelNeedsGroundUnderIt() {
        assertTrue(Flight.footprint(5, 10));
        assertFalse(Flight.footprint(4, 10));
        assertFalse(Flight.footprint(0, 0));
    }

    @Test
    void aShortStepStopsOnTheWholeBlock() {
        assertEquals(64, Flight.wholeBlockBelow(64.1, 0.15), 1e-9);
        assertEquals(64.3, Flight.wholeBlockBelow(64.3, 0.15), 1e-9);
        assertEquals(64, Flight.wholeBlockBelow(64, 0.15), 1e-9);
    }

    @Test
    void enoughLiftHoldsTheShip() {
        assertTrue(Flight.holds(100, 100));
        assertFalse(Flight.holds(100, 100.5));
        assertFalse(Flight.holds(0, 0));
    }
}
