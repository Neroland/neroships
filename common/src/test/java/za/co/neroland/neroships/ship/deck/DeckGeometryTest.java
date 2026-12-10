package za.co.neroland.neroships.ship.deck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

class DeckGeometryTest {

    private static final double EPS = 1e-9;
    /** The helm cell (1, 1, 1)'s centre: the pivot. */
    private static final Point3 PIVOT = new Point3(1.5, 1.5, 1.5);
    private static final Cell SIZE = new Cell(3, 2, 3);

    private static ShipTransform at(double x, double y, double z, double yaw) {
        return new ShipTransform(new ShipPose(x, y, z, yaw), PIVOT);
    }

    @Test
    void theEnclosingSquareGrowsOnlyOffTheQuarterTurns() {
        assertEquals(0.6, DeckGeometry.enclosingWidth(0.6, 0), EPS);
        assertEquals(0.6, DeckGeometry.enclosingWidth(0.6, 90), EPS);
        assertEquals(0.6, DeckGeometry.enclosingWidth(0.6, -180), EPS);
        assertEquals(0.6 * Math.sqrt(2), DeckGeometry.enclosingWidth(0.6, 45), EPS);
        assertEquals(1.0 * (Math.cos(Math.toRadians(30)) + 0.5), DeckGeometry.enclosingWidth(1.0, 30), EPS);
        assertEquals(1.0 * (Math.cos(Math.toRadians(30)) + 0.5), DeckGeometry.enclosingWidth(1.0, -30), EPS);
    }

    @Test
    void aForwardMoveCarriesAPointByTheSameDistance() {
        ShipTransform from = at(100.5, 64.5, 200.5, 0);
        ShipTransform to = at(100.65, 64.5, 200.5, 0);
        Point3 carried = DeckGeometry.carry(from, to, new Point3(102.25, 64.0, 199.75));
        assertTrue(carried.near(new Point3(102.40, 64.0, 199.75), EPS), carried.toString());
    }

    @Test
    void aTurnCarriesAPointRoundThePivot() {
        ShipTransform from = at(0.5, 64.5, 0.5, 0);
        ShipTransform to = at(0.5, 64.5, 0.5, 90);
        // One block east of the pivot turns to one block south of it (clockwise seen from above); height is kept.
        Point3 carried = DeckGeometry.carry(from, to, new Point3(1.5, 64.0, 0.5));
        assertTrue(carried.near(new Point3(0.5, 64.0, 1.5), EPS), carried.toString());
    }

    @Test
    void aCarriedPointKeepsItsShipLocalPlaceThroughAWholeVoyage() {
        ShipPose pose = new ShipPose(-300.5, 63.5, 41.5, 0);
        Point3 local = new Point3(2.25, 1.0, 0.75);
        Point3 world = new ShipTransform(pose, PIVOT).toWorld(local);
        double y0 = world.y();
        for (int tick = 0; tick < 400; tick++) {
            double turn = tick < 100 ? 0 : tick < 250 ? 1.5 : -0.75;
            double rad = Math.toRadians(pose.yaw());
            ShipPose next = new ShipPose(pose.x() + 0.15 * Math.cos(rad), pose.y(), pose.z() + 0.15 * Math.sin(rad),
                    pose.yaw() + turn);
            world = DeckGeometry.carry(new ShipTransform(pose, PIVOT), new ShipTransform(next, PIVOT), world);
            pose = next;
        }
        assertTrue(new ShipTransform(pose, PIVOT).toShip(world).near(local, 1e-9), "drifted off its place on deck");
        // Height never changes: yaw-only.
        assertEquals(y0, world.y());
    }

    @Test
    void yawDeltaWrapsTheShortWayRound() {
        assertEquals(20, DeckGeometry.yawDelta(new ShipPose(0, 0, 0, 350), new ShipPose(0, 0, 0, 370)), EPS);
        assertEquals(20, DeckGeometry.yawDelta(new ShipPose(0, 0, 0, 350), new ShipPose(0, 0, 0, 10)), EPS);
        assertEquals(-20, DeckGeometry.yawDelta(new ShipPose(0, 0, 0, 10), new ShipPose(0, 0, 0, -10)), EPS);
        assertEquals(-180, DeckGeometry.wrapDegrees(180), EPS);
        assertEquals(1.5, DeckGeometry.wrapDegrees(721.5), EPS);
    }

    @Test
    void aQuarterTurnedDeckIsExactInWorldSpace() {
        FakeDeck deck = new FakeDeck().deck(3, 3);
        List<Box3> found = new ArrayList<>();
        // A query over the centre cell's top: only that block, and exactly where the transform puts it.
        DeckGeometry.forEachWorldBox(at(100.5, 64.5, 200.5, 90), SIZE, new Box3(100.2, 63.9, 200.2, 100.8, 64.5, 200.8),
                deck, found::add);
        assertEquals(1, found.size());
        assertTrue(found.get(0).near(new Box3(100, 63, 200, 101, 64, 201), EPS), found.get(0).toString());
    }

    @Test
    void aDeckTopStaysAtItsHeightAtEveryYaw() {
        FakeDeck deck = new FakeDeck().deck(3, 3);
        for (double yaw : new double[] {0, 12.5, 45, 90, 133, 200, 315}) {
            List<Box3> found = new ArrayList<>();
            DeckGeometry.forEachWorldBox(at(100.5, 64.5, 200.5, yaw), SIZE,
                    new Box3(100.2, 63.9, 200.2, 100.8, 64.5, 200.8), deck, found::add);
            assertTrue(!found.isEmpty(), "no deck under the pivot at yaw " + yaw);
            for (Box3 b : found) {
                assertEquals(64.0, b.maxY(), EPS);
                assertEquals(63.0, b.minY(), EPS);
                double side = DeckGeometry.enclosingWidth(1, yaw);
                assertEquals(side, b.maxX() - b.minX(), 1e-7);
                assertEquals(side, b.maxZ() - b.minZ(), 1e-7);
            }
        }
    }

    @Test
    void onlyCellsNearTheQueryAreAsked() {
        FakeDeck deck = new FakeDeck().deck(3, 3);
        Cell big = new Cell(16, 16, 16);
        DeckGeometry.forEachWorldBox(at(0.5, 64.5, 0.5, 30), big, new Box3(0.2, 64, 0.2, 0.8, 65.8, 0.8), deck,
                b -> { });
        assertTrue(deck.asked < 100, "asked " + deck.asked + " cells for a player-sized query");
        assertTrue(!DeckGeometry.touches(at(0.5, 64.5, 0.5, 30), big, new Box3(50, 64, 50, 51, 65, 51), deck));
    }

    @Test
    void worldBoundsEncloseTheShip() {
        Box3 b = DeckGeometry.worldBounds(at(100.5, 64.5, 200.5, 0), SIZE);
        assertTrue(b.near(new Box3(99, 63, 199, 102, 65, 202), EPS), b.toString());
    }
}
