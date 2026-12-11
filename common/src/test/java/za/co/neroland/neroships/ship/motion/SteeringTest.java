package za.co.neroland.neroships.ship.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.pose.ShipPose;

class SteeringTest {

    private static final double TOP = 0.15;
    private static final double TURN = 1.5;
    private static final double EPS = 1e-9;

    private static Steering.State run(Steering.State from, int flags, int ticks) {
        Steering.State s = from;
        for (int i = 0; i < ticks; i++) {
            s = Steering.step(s, flags, TOP, TURN);
        }
        return s;
    }

    @Test
    void acceleratesGentlyToTopSpeed() {
        Steering.State one = Steering.step(Steering.State.REST, Steering.FORWARD, TOP, TURN);
        assertEquals(TOP / Steering.ACCEL_TICKS, one.speed(), EPS);
        Steering.State half = run(Steering.State.REST, Steering.FORWARD, Steering.ACCEL_TICKS / 2);
        assertEquals(TOP / 2, half.speed(), EPS);
        Steering.State full = run(Steering.State.REST, Steering.FORWARD, Steering.ACCEL_TICKS);
        assertEquals(TOP, full.speed(), EPS);
    }

    @Test
    void neverExceedsTopSpeed() {
        Steering.State s = run(Steering.State.REST, Steering.FORWARD, 500);
        assertEquals(TOP, s.speed(), EPS);
    }

    @Test
    void asternIsHalfSpeed() {
        Steering.State s = run(Steering.State.REST, Steering.BACK, 500);
        assertEquals(-TOP / 2, s.speed(), EPS);
    }

    @Test
    void stopBrakesToRestQuickly() {
        Steering.State full = run(Steering.State.REST, Steering.FORWARD, 100);
        Steering.State braked = run(full, Steering.STOP | Steering.FORWARD, Steering.BRAKE_TICKS);
        assertTrue(braked.atRest());
    }

    @Test
    void coastsToRestWithNoKey() {
        Steering.State full = run(Steering.State.REST, Steering.FORWARD, 100);
        Steering.State almost = run(full, 0, Steering.COAST_TICKS - 1);
        assertTrue(almost.speed() > 0);
        assertTrue(run(full, 0, Steering.COAST_TICKS).atRest());
    }

    @Test
    void reversingBrakesFirst() {
        Steering.State full = run(Steering.State.REST, Steering.FORWARD, 100);
        Steering.State next = Steering.step(full, Steering.BACK, TOP, TURN);
        assertEquals(TOP - TOP / Steering.BRAKE_TICKS, next.speed(), EPS);
    }

    @Test
    void turnsRightClockwiseAndLeftAnticlockwise() {
        Steering.State right = run(Steering.State.REST, Steering.RIGHT, 50);
        assertEquals(TURN, right.turn(), EPS);
        Steering.State left = run(Steering.State.REST, Steering.LEFT, 50);
        assertEquals(-TURN, left.turn(), EPS);
        assertEquals(0, run(Steering.State.REST, Steering.LEFT | Steering.RIGHT, 50).turn(), EPS);
        assertEquals(TURN / Steering.TURN_TICKS,
                Steering.step(Steering.State.REST, Steering.RIGHT, TOP, TURN).turn(), EPS);
    }

    @Test
    void unknownBitsAreIgnored() {
        assertTrue(run(Steering.State.REST, 0xE0, 10).atRest());
    }

    @Test
    void advanceMovesAlongTheBow() {
        Steering.State s = new Steering.State(0.1, 0);
        // Launched facing east (+X): at yaw 0 the bow is +X.
        ShipPose p = Steering.advance(new ShipPose(0, 64, 0, 0), 1, 0, s);
        assertEquals(new ShipPose(0.1, 64, 0, 0), p);
        // A quarter turn clockwise points an east bow south (+Z), exactly.
        ShipPose south = Steering.advance(new ShipPose(0, 64, 0, 89), 1, 0, new Steering.State(0.1, 1));
        assertEquals(90, south.yaw(), EPS);
        assertEquals(0, south.x(), 0);
        assertEquals(0.1, south.z(), EPS);
        // Launched facing north (-Z): yaw 0 moves -Z.
        ShipPose north = Steering.advance(new ShipPose(5, 64, 5, 0), 0, -1, s);
        assertEquals(4.9, north.z(), EPS);
        assertEquals(5, north.x(), 0);
    }

    @Test
    void yawStaysInRange() {
        ShipPose p = Steering.advance(new ShipPose(0, 0, 0, 0.5), 1, 0, new Steering.State(0, -1.5));
        assertEquals(359, p.yaw(), EPS);
        ShipPose q = Steering.advance(new ShipPose(0, 0, 0, 359.5), 1, 0, new Steering.State(0, 1.5));
        assertEquals(1, q.yaw(), EPS);
    }

    @Test
    void stepTowardHoldsATelegraphSpeed() {
        Steering.State s = Steering.State.REST;
        for (int i = 0; i < Steering.ACCEL_TICKS; i++) {
            s = Steering.stepToward(s, 0.1, 0, 0.3, 2);
        }
        assertEquals(0.1, s.speed(), 1e-9);
        Steering.State eased = Steering.stepToward(s, 0.05, 0, 0.3, 2);
        assertEquals(0.1 - 0.3 / Steering.COAST_TICKS, eased.speed(), 1e-9);
        Steering.State reversed = Steering.stepToward(s, -0.1, 0, 0.3, 2);
        assertEquals(0.1 - 0.3 / Steering.BRAKE_TICKS, reversed.speed(), 1e-9);
        Steering.State braked = Steering.stepToward(s, 0.3, Steering.STOP, 0.3, 2);
        assertEquals(0.1 - 0.3 / Steering.BRAKE_TICKS, braked.speed(), 1e-9);
        Steering.State capped = Steering.stepToward(new Steering.State(0.3, 0), 5, 0, 0.3, 2);
        assertEquals(0.3, capped.speed(), 1e-9);
    }
}
