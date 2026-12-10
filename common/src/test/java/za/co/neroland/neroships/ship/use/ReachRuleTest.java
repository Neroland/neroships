package za.co.neroland.neroships.ship.use;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

class ReachRuleTest {

    private static final Cell ORIGIN = new Cell(20_000_000, 200, 20_000_000);
    private static final Point3 PIVOT = new Point3(2.5, 1.5, 2.5);

    @Test
    void distanceIsToTheNearestPointOfTheCell() {
        assertEquals(0, ReachRule.distanceSqToCell(new Point3(3.5, 4.5, 5.5), 3, 4, 5), 1e-12);
        assertEquals(4, ReachRule.distanceSqToCell(new Point3(6, 4.5, 5.5), 3, 4, 5), 1e-12);
        assertEquals(1 + 1, ReachRule.distanceSqToCell(new Point3(2, 3, 5.5), 3, 4, 5), 1e-12);
    }

    @Test
    void withinIsStrictlyInsideTheRange() {
        assertTrue(ReachRule.withinCell(new Point3(8.9, 0.5, 0.5), 0, 0, 0, 7.95));
        assertFalse(ReachRule.withinCell(new Point3(9, 0.5, 0.5), 0, 0, 0, 8));
    }

    @Test
    void aPlayerBesideATurnedShipBlockReachesIt() {
        ShipTransform t = new ShipTransform(new ShipPose(100.5, 64.5, 200.5, 60), PIVOT);
        // The chest at ship cell (5, 1, 1): its centre in the world.
        Point3 chestWorld = t.toWorld(new Point3(5.5, 1.5, 1.5));
        Point3 eye = chestWorld.plus(new Point3(1.5, 0.6, 0));
        int px = ORIGIN.x() + 5, py = ORIGIN.y() + 1, pz = ORIGIN.z() + 1;
        assertTrue(ReachRule.withinShipBlock(t, ORIGIN, eye, px, py, pz, 4.5));
        assertFalse(ReachRule.withinShipBlock(t, ORIGIN, chestWorld.plus(new Point3(12, 0, 0)), px, py, pz, 4.5));
        // Measured in the world, the plot block is twenty million blocks away.
        assertFalse(ReachRule.withinCell(eye, px, py, pz, 4.5));
    }

    @Test
    void theShipMovingAwayTakesTheBlockOutOfReach() {
        Point3 eye = new Point3(105, 66, 199);
        ShipTransform near = new ShipTransform(new ShipPose(100.5, 64.5, 200.5, 0), PIVOT);
        ShipTransform gone = new ShipTransform(new ShipPose(140.5, 64.5, 200.5, 0), PIVOT);
        int px = ORIGIN.x() + 5, py = ORIGIN.y() + 1, pz = ORIGIN.z() + 1;
        assertTrue(ReachRule.withinShipBlock(near, ORIGIN, eye, px, py, pz, 4.5));
        assertFalse(ReachRule.withinShipBlock(gone, ORIGIN, eye, px, py, pz, 4.5));
    }
}
