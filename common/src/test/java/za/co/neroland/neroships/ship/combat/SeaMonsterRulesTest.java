package za.co.neroland.neroships.ship.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.pose.Point3;

/** The sea monsters' rules: keeping to the water, the Grasper's arms, the Tidewyrm's moves and its brine. */
class SeaMonsterRulesTest {

    /** Water from y 0 to 8, west of x 10. */
    private static final Swim.Water SEA = (x, y, z) -> x < 10 && y >= 0 && y < 8;

    @Test
    void aSwimmerNeverLeavesTheWater() {
        Point3 at = new Point3(0, 4, 0);
        for (int t = 0; t < 400; t++) {
            // Always wants up and ashore.
            Point3 step = Swim.step(SEA, at, new Point3(0.5, 0.2, 0.1), 0.8);
            at = at.plus(step);
            assertTrue(Swim.covered(SEA, at, 0.8), "tick " + t + ": " + at);
        }
        assertTrue(at.z() > 20, "it goes along the shore instead");
        assertEquals(new Point3(0, 0, 0), Swim.step(SEA, new Point3(30, 4, 0), new Point3(0.5, 0, 0), 0.8));
    }

    @Test
    void circlingSettlesAtItsDistance() {
        Point3 centre = new Point3(100, 0, -50);
        for (int way : new int[] {-1, 1}) {
            Point3 at = new Point3(130, 0, -50);
            for (int t = 0; t < 600; t++) {
                Point3 d = Swim.round(at, centre, 12, way);
                assertEquals(1, Math.hypot(d.x(), d.z()), 1.0e-9);
                at = at.plus(new Point3(d.x() * 0.3, 0, d.z() * 0.3));
            }
            assertEquals(12, Math.hypot(at.x() - 100, at.z() + 50), 0.5);
        }
    }

    @Test
    void turnsGoTheShortWay() {
        assertEquals(175, Swim.turn(170, -170, 5), 1.0e-9);
        assertEquals(-180, Swim.turn(-175, 170, 5), 1.0e-9);
        assertEquals(20, Swim.turn(10, 20, 30), 1.0e-9);
        Point3 a = Swim.ahead(Swim.yaw(0.6, -0.8));
        assertEquals(0.6, a.x(), 1.0e-9);
        assertEquals(-0.8, a.z(), 1.0e-9);
    }

    @Test
    void armsStandClearOfTheHullOnBothSides() {
        for (int[] size : new int[][] {{13, 7}, {7, 13}, {57, 13}, {9, 9}}) {
            int of = GrasperRules.arms(size[0], size[1]);
            assertTrue(of >= 4 && of <= 8);
            int sides = 0;
            for (int n = 0; n < of; n++) {
                GrasperRules.Foot f = GrasperRules.foot(n, of, size[0], size[1]);
                boolean outX = f.x() < 0 || f.x() > size[0];
                boolean outZ = f.z() < 0 || f.z() > size[1];
                assertTrue(outX ^ outZ, "beside the hull, not past its ends: " + f);
                // Two blocks inward it is over the hull's box.
                double x = f.x() + f.inX() * 2;
                double z = f.z() + f.inZ() * 2;
                assertTrue(x > 0 && x < size[0] && z > 0 && z < size[1], "it faces the hull: " + f);
                sides += f.inX() + f.inZ();
                for (int m = 0; m < n; m++) {
                    GrasperRules.Foot o = GrasperRules.foot(m, of, size[0], size[1]);
                    assertTrue(Math.hypot(f.x() - o.x(), f.z() - o.z()) > 2, "no two in one place");
                }
            }
            assertTrue(Math.abs(sides) <= 1, "shared between the sides");
        }
    }

    @Test
    void twoArmsHoldAndHalfLostIsAngry() {
        assertFalse(GrasperRules.held(1));
        assertTrue(GrasperRules.held(2));
        assertFalse(GrasperRules.angry(5, 3));
        assertTrue(GrasperRules.angry(5, 2));
        assertTrue(GrasperRules.angry(4, 0));
        assertEquals(GrasperRules.Next.HOLD, GrasperRules.next(0, 5, 0.1));
        assertEquals(GrasperRules.Next.SLAM, GrasperRules.next(0, 5, 0.9));
        assertEquals(GrasperRules.Next.SLAM, GrasperRules.next(2, 5, 0.0));
        assertEquals(GrasperRules.Next.HOLD, GrasperRules.next(2, 8, 0.1));
    }

    @Test
    void anArmRunsFromItsFootToItsReach() {
        Point3 reach = new Point3(4, 3, -2);
        Point3 foot = GrasperRules.bend(reach, 0);
        assertEquals(0, Math.abs(foot.x()) + Math.abs(foot.y()) + Math.abs(foot.z()), 1.0e-9);
        assertEquals(0, GrasperRules.bend(reach, 1).minus(reach).y(), 1.0e-9);
        assertTrue(GrasperRules.bend(reach, 0.5).y() > 1.5, "it rises before it bends over");
        assertEquals(5.5, GrasperRules.bend(new Point3(0, 11, 0), 0.5).y(), 1.0e-9);
    }

    @Test
    void brineLandsWhereItIsAimed() {
        Point3 from = new Point3(3, 70, 4);
        for (Point3 to : new Point3[] {new Point3(20, 66, -9), new Point3(3, 75, 5), new Point3(-30, 80, 4)}) {
            Point3 v = WyrmRules.lob(from, to);
            Point3 at = from;
            double closest = Double.MAX_VALUE;
            for (int t = 0; t < 80; t++) {
                at = at.plus(v);
                v = new Point3(v.x(), v.y() - WyrmRules.BRINE_GRAVITY, v.z());
                Point3 miss = at.minus(to);
                closest = Math.min(closest, Math.sqrt(miss.x() * miss.x() + miss.y() * miss.y() + miss.z() * miss.z()));
            }
            assertEquals(0, closest, 1.0e-6);
        }
    }

    @Test
    void theWyrmNeverRepeatsAMove() {
        for (WyrmRules.Move last : WyrmRules.Move.values()) {
            for (double roll = 0; roll < 1; roll += 0.1) {
                assertNotEquals(last, WyrmRules.next(last, roll));
            }
        }
        assertEquals(WyrmRules.Move.DIVE, WyrmRules.next(null, 0.99));
        assertTrue(WyrmRules.circleTicks(0.1, 0.5) < WyrmRules.circleTicks(1, 0.5), "a hurt one gives less rest");
        assertEquals(1, WyrmRules.brine(0.9));
        assertEquals(3, WyrmRules.brine(0.5));
    }

    @Test
    void theLeapClearsTheWaterAndComesBack() {
        double y = -6;
        double v = WyrmRules.LEAP;
        double top = y;
        int ticks = 0;
        do {
            y += v;
            v -= WyrmRules.LEAP_GRAVITY;
            top = Math.max(top, y);
            ticks++;
        } while (v > 0 || y > -1.8);
        assertTrue(top > 4, "it comes right out: " + top);
        assertTrue(ticks < 60, "and is soon back: " + ticks);
    }

    @Test
    void aShotMeetsABodyOnItsWay() {
        Point3 from = new Point3(0, 0, 0);
        Point3 to = new Point3(10, 0, 0);
        assertEquals(0.4, WyrmRules.meets(from, to, new Point3(5, 0, 0), 1), 1.0e-9);
        assertEquals(0, WyrmRules.meets(from, to, new Point3(0.5, 0, 0), 1), 1.0e-9);
        assertTrue(Double.isNaN(WyrmRules.meets(from, to, new Point3(5, 2, 0), 1)));
        assertTrue(Double.isNaN(WyrmRules.meets(from, to, new Point3(12, 0, 0), 1)));
        assertTrue(Double.isNaN(WyrmRules.meets(from, to, new Point3(-5, 0, 0), 1)));
        assertTrue(WyrmRules.girth(0, 16) > WyrmRules.girth(8, 16) && WyrmRules.girth(16, 16) > 0.5);
    }
}
