package za.co.neroland.neroships.ship.berth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

class DockingTest {

    private static final Cell SIZE = new Cell(21, 6, 7);
    private static final Cell HELM = new Cell(3, 1, 3);
    /** A marker on the south side of the water: the pier's edge is at Z 200. */
    private static final Berth BERTH =
            new Berth(new Cell(100, 64, 200), Heading.NORTH, new BerthPlan(Lie.BOW_RIGHT, 24, 8, 0));
    private static final Berth.Place PLACE = BERTH.place(SIZE, HELM, Heading.EAST);

    @Test
    void aShipComesToRestExactlyInItsPlaceWithoutSweepingThePier() {
        for (double turn : new double[] {-30, -4, 0, 12, 30, 360 + 20}) {
            ShipPose pose = new ShipPose(PLACE.x() - 3, 63.2, PLACE.z() - 13, turn);
            int ticks = 0;
            while (!(pose.x() == PLACE.x() && pose.z() == PLACE.z() && pose.yaw() % 90 == 0)) {
                ShipPose next = Docking.next(pose, PLACE);
                assertTrue(Math.hypot(next.x() - pose.x(), next.z() - pose.z()) <= Docking.SPEED + 1e-9);
                assertTrue(Math.abs(Math.IEEEremainder(next.yaw() - pose.yaw(), 360)) <= Docking.TURN + 1e-9);
                assertEquals(63.2, next.y());
                Box3 box = new ShipTransform(next, new Point3(3.5, 1.5, 3.5))
                        .boxToWorld(new Box3(0, 0, 0, SIZE.x(), SIZE.y(), SIZE.z()));
                assertTrue(box.maxZ() <= 200.6, "swept the pier at " + box.maxZ() + " from " + turn);
                pose = next;
                assertTrue(++ticks < 1200, "never arrived from " + turn);
            }
            assertEquals(0, Math.floorMod((int) pose.yaw(), 360));
            assertTrue(Docking.offsets(pose, Heading.EAST, PLACE).there());
            assertEquals(pose, Docking.next(pose, PLACE));
        }
    }

    @Test
    void offsetsAreGivenAsThePilotSeesThem() {
        ShipPose pose = new ShipPose(PLACE.x() - 3, 63, PLACE.z() - 2, 0);
        Docking.Offsets o = Docking.offsets(pose, Heading.EAST, PLACE);
        assertEquals(3, o.ahead(), 1e-9);
        assertEquals(2, o.side(), 1e-9);
        assertEquals(0, o.turn(), 1e-9);
        Docking.Offsets back = Docking.offsets(new ShipPose(pose.x(), 63, pose.z(), 180), Heading.EAST, PLACE);
        assertEquals(-3, back.ahead(), 1e-9);
        assertEquals(-2, back.side(), 1e-9);
        assertEquals(180, back.turn(), 1e-9);
        assertEquals(-10, Docking.offsets(new ShipPose(0, 63, 0, 730), Heading.EAST, PLACE).turn(), 1e-9);
    }

    @Test
    void onlyASlowCloseAndNearlySquareShipIsTakenIn() {
        assertTrue(new Docking.Offsets(4, -3, 20).inReach(0.01));
        assertFalse(new Docking.Offsets(4, -3, 20).inReach(0.2));
        assertFalse(new Docking.Offsets(8, 3, 0).inReach(0));
        assertFalse(new Docking.Offsets(0, 0, -40).inReach(0));
        assertSame(Heading.NORTH, PLACE.out());
    }

    @Test
    void anAirshipComesToTheTowersHeightBeforeItEasesIn() {
        BerthPlan plan = BERTH.plan().withTower(true);
        Berth.Place place = new Berth(BERTH.marker(), BERTH.facing(), plan).place(SIZE, HELM, Heading.EAST);
        assertTrue(place.tower());
        assertFalse(PLACE.tower());
        assertEquals(64.5, place.y());
        for (double height : new double[] {61.2, 64.5, 67.9}) {
            ShipPose pose = new ShipPose(place.x() - 3, height, place.z() - 5, 12);
            Docking.Offsets o = Docking.offsets(pose, Heading.EAST, place);
            assertEquals(64.5 - height, o.up(), 1e-9);
            assertTrue(o.inReach(0));
            int ticks = 0;
            while (!Docking.offsets(pose, Heading.EAST, place).arrived()) {
                ShipPose next = Docking.next(pose, place);
                assertTrue(Math.abs(next.y() - pose.y()) <= Docking.SPEED + 1e-9);
                if (pose.y() != place.y()) {
                    assertEquals(new ShipPose(pose.x(), next.y(), pose.z(), pose.yaw()), next);
                }
                pose = next;
                assertTrue(++ticks < 1200, "never arrived from " + height);
            }
            assertEquals(place.y(), pose.y());
        }
        assertFalse(new Docking.Offsets(0, 0, 0, 4.5).inReach(0));
        assertFalse(new Docking.Offsets(0, 0, 0, -0.5).there());
    }
}
