package za.co.neroland.neroships.ship.pose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShipTransformTest {

    private static final double EPS = 1e-9;
    private static final Point3 PIVOT = new Point3(2.5, 1.5, 2.5);

    @Test
    void atYawZeroTheShipIsOnlyTranslated() {
        ShipTransform t = new ShipTransform(new ShipPose(100.5, 64.5, -20.5, 0), PIVOT);
        assertTrue(t.toWorld(PIVOT).near(new Point3(100.5, 64.5, -20.5), EPS));
        assertTrue(t.toWorld(new Point3(0, 0, 0)).near(new Point3(98, 63, -23), EPS));
    }

    @Test
    void aQuarterTurnIsClockwiseSeenFromAbove() {
        ShipTransform t = new ShipTransform(new ShipPose(0, 0, 0, 90), Point3.ZERO);
        // North (-Z) turns to east (+X); east turns to south (+Z).
        assertTrue(t.vectorToWorld(new Point3(0, 0, -1)).near(new Point3(1, 0, 0), EPS));
        assertTrue(t.vectorToWorld(new Point3(1, 0, 0)).near(new Point3(0, 0, 1), EPS));
        // Exact for whole quarter turns: no rounding drift.
        Point3 p = t.toWorld(new Point3(3, 2, -5));
        assertEquals(5.0, p.x());
        assertEquals(2.0, p.y());
        assertEquals(3.0, p.z());
    }

    @Test
    void worldAndShipSpaceAreInversesForPointsAndVectorsAtAnyYaw() {
        double[] yaws = {0, 13.5, 90, 135, 180, 222.2, 270, -45, 719};
        Point3[] samples = {new Point3(0, 0, 0), new Point3(3.25, -7, 11.5), new Point3(-16, 300.125, 0.001)};
        for (double yaw : yaws) {
            ShipTransform t = new ShipTransform(new ShipPose(-1234.5, 62.0, 987.25, yaw), PIVOT);
            for (Point3 s : samples) {
                assertTrue(t.toShip(t.toWorld(s)).near(s, 1e-7), "point round trip at yaw " + yaw);
                assertTrue(t.toWorld(t.toShip(s)).near(s, 1e-7), "inverse round trip at yaw " + yaw);
                assertTrue(t.vectorToShip(t.vectorToWorld(s)).near(s, 1e-7), "vector round trip at yaw " + yaw);
            }
        }
    }

    @Test
    void yawNeverTiltsVerticalDistances() {
        ShipTransform t = new ShipTransform(new ShipPose(5, 70, 5, 33), PIVOT);
        Point3 a = t.toWorld(new Point3(1, 0, 1));
        Point3 b = t.toWorld(new Point3(1, 4, 1));
        assertEquals(4.0, b.y() - a.y(), EPS);
        assertEquals(a.x(), b.x(), EPS);
        assertEquals(a.z(), b.z(), EPS);
    }

    @Test
    void vectorsAreTurnedButNotMoved() {
        ShipTransform t = new ShipTransform(new ShipPose(1000, 50, 1000, 180), PIVOT);
        assertTrue(t.vectorToWorld(new Point3(2, 1, 0)).near(new Point3(-2, 1, 0), EPS));
    }

    @Test
    void boxesAreExactForQuarterTurnsAndEncloseOtherwise() {
        Box3 hull = new Box3(0, 0, 0, 11, 2, 5);
        ShipTransform quarter = new ShipTransform(new ShipPose(0, 0, 0, 90), Point3.ZERO);
        assertTrue(quarter.boxToWorld(hull).near(new Box3(-5, 0, 0, 0, 2, 11), EPS));
        assertTrue(quarter.boxToShip(quarter.boxToWorld(hull)).near(hull, EPS));

        ShipTransform oblique = new ShipTransform(new ShipPose(10, 0, 10, 30), PIVOT);
        Box3 world = oblique.boxToWorld(hull);
        for (double x : new double[] {0, 11}) {
            for (double z : new double[] {0, 5}) {
                Point3 corner = oblique.toWorld(new Point3(x, 1, z));
                assertTrue(corner.x() >= world.minX() - EPS && corner.x() <= world.maxX() + EPS);
                assertTrue(corner.z() >= world.minZ() - EPS && corner.z() <= world.maxZ() + EPS);
            }
        }
        // Heights move with the pivot (ship y 1.5 sits at world y 0) and never tilt.
        assertEquals(-1.5, world.minY(), EPS);
        assertEquals(0.5, world.maxY(), EPS);
    }

    @Test
    void poseSnapsToTheNearestQuarterTurn() {
        assertEquals(0, new ShipPose(0, 0, 0, 44.9).nearestQuarterTurns());
        assertEquals(1, new ShipPose(0, 0, 0, 45).nearestQuarterTurns());
        assertEquals(2, new ShipPose(0, 0, 0, 181).nearestQuarterTurns());
        assertEquals(3, new ShipPose(0, 0, 0, -90).nearestQuarterTurns());
        assertEquals(0, new ShipPose(0, 0, 0, 359).nearestQuarterTurns());
        assertEquals(1, new ShipPose(0, 0, 0, 450).nearestQuarterTurns());
    }

    @Test
    void aPoseMustBeFinite() {
        assertThrows(IllegalArgumentException.class, () -> new ShipPose(Double.NaN, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ShipPose(0, 0, 0, Double.POSITIVE_INFINITY));
    }
}
