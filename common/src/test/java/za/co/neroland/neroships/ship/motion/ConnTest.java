package za.co.neroland.neroships.ship.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConnTest {

    private static final double TOP = 0.3;
    private static final double RATE = 2.0;

    @Test
    void tapsStepTheTelegraphOncePerPress() {
        Conn c = new Conn(false);
        assertEquals(Conn.Effect.THROTTLE, c.input(Steering.FORWARD));
        assertEquals(Conn.Effect.NONE, c.input(Steering.FORWARD));
        assertEquals(Throttle.SLOW_AHEAD, c.throttle());
        c.input(0);
        c.input(Steering.FORWARD);
        c.input(0);
        assertEquals(Throttle.HALF_AHEAD, c.throttle());
        c.input(Steering.BACK);
        assertEquals(Throttle.SLOW_AHEAD, c.throttle());
        c.input(Steering.STOP);
        assertEquals(Throttle.STOP, c.throttle());
    }

    @Test
    void anAnchoredShipIgnoresInputAndStaysPut() {
        Conn c = new Conn(true);
        assertEquals(Conn.Effect.IGNORED_ANCHORED, c.input(Steering.FORWARD));
        assertEquals(Throttle.STOP, c.throttle());
        Steering.State s = c.step(new Steering.State(0.2, 1), TOP, RATE);
        assertEquals(Steering.State.REST, s);
    }

    @Test
    void theShipReachesTheTelegraphSpeedAndHoldsIt() {
        Conn c = new Conn(false);
        c.setThrottle(Throttle.HALF_AHEAD);
        Steering.State s = Steering.State.REST;
        for (int i = 0; i < 200; i++) {
            s = c.step(s, TOP, RATE);
        }
        assertEquals(TOP * 2 / 3, s.speed(), 1e-9);
        c.setThrottle(Throttle.FULL_ASTERN);
        for (int i = 0; i < 200; i++) {
            s = c.step(s, TOP, RATE);
        }
        assertEquals(-TOP / 2, s.speed(), 1e-9);
    }

    @Test
    void leavingTheWheelBrakesThenDropsAnchorAtRest() {
        Conn c = new Conn(false);
        c.setThrottle(Throttle.FULL_AHEAD);
        Steering.State s = new Steering.State(TOP, 0);
        c.release();
        assertTrue(c.anchoring());
        int ticks = 0;
        boolean dropped = false;
        while (!dropped && ticks < 100) {
            s = c.step(s, TOP, RATE);
            dropped = c.settle(s);
            ticks++;
        }
        assertTrue(dropped);
        assertTrue(ticks <= Steering.BRAKE_TICKS + 1, "brakes, not coasts: " + ticks);
        assertTrue(c.anchored());
        assertFalse(c.anchoring());
    }

    @Test
    void anchorAndWeighReportWhetherAnythingChanged() {
        Conn c = new Conn(false);
        assertTrue(c.anchor());
        assertTrue(c.settle(Steering.State.REST));
        assertFalse(c.anchor());
        assertTrue(c.weigh());
        assertFalse(c.weigh());
        assertFalse(c.anchored());
        assertEquals(Throttle.STOP, c.throttle());
    }

    @Test
    void aForwardTapCancelsAWaitingAnchor() {
        Conn c = new Conn(false);
        c.anchor();
        c.input(Steering.FORWARD);
        assertFalse(c.anchoring());
        assertEquals(Throttle.SLOW_AHEAD, c.throttle());
    }

    @Test
    void turnKeysTurnWhileUnderWay() {
        Conn c = new Conn(false);
        c.input(Steering.RIGHT);
        Steering.State s = Steering.State.REST;
        for (int i = 0; i < 20; i++) {
            s = c.step(s, TOP, RATE);
        }
        assertEquals(RATE, s.turn(), 1e-9);
    }
}
