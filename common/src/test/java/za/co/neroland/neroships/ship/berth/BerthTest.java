package za.co.neroland.neroships.ship.berth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

class BerthTest {

    private static final Cell MARKER = new Cell(100, 64, 200);

    @Test
    void theBerthLiesInFrontOfItsMarker() {
        BerthPlan plan = new BerthPlan(Lie.BOW_LEFT, 5, 3, 0);
        assertEquals(new Berth.Rect(98, 197, 102, 199), new Berth(MARKER, Heading.NORTH, plan).rect());
        assertEquals(new Berth.Rect(98, 201, 102, 203), new Berth(MARKER, Heading.SOUTH, plan).rect());
        assertEquals(new Berth.Rect(101, 198, 103, 202), new Berth(MARKER, Heading.EAST, plan).rect());
        assertEquals(new Berth.Rect(97, 198, 99, 202), new Berth(MARKER, Heading.WEST, plan).rect());
    }

    @Test
    void anOffsetAndAnEndOnLieMoveAndTurnTheBerth() {
        assertEquals(new Berth.Rect(99, 193, 101, 197),
                new Berth(MARKER, Heading.NORTH, new BerthPlan(Lie.BOW_IN, 5, 3, 2)).rect());
    }

    @Test
    void theBowPointsAsSeenFromTheMarker() {
        assertEquals(Heading.WEST, Lie.BOW_LEFT.bow(Heading.NORTH));
        assertEquals(Heading.EAST, Lie.BOW_RIGHT.bow(Heading.NORTH));
        assertEquals(Heading.SOUTH, Lie.BOW_IN.bow(Heading.NORTH));
        assertEquals(Heading.NORTH, Lie.STERN_IN.bow(Heading.NORTH));
        assertEquals(Lie.BOW_LEFT, Lie.byIndex(9));
    }

    /** Whatever way it was launched and wherever its helm is, a placed ship fills exactly the columns it is given. */
    @Test
    void aPlacedHullLiesInsideTheBerthAgainstThePier() {
        Cell size = new Cell(11, 6, 5);
        for (Heading facing : Heading.values()) {
            for (Lie lie : Lie.values()) {
                for (Heading launched : new Heading[] {Heading.EAST, Heading.WEST}) {
                    for (Cell helm : new Cell[] {new Cell(2, 1, 2), new Cell(10, 1, 0)}) {
                        Berth berth = new Berth(MARKER, facing, new BerthPlan(lie, 16, 8, 1));
                        Berth.Place place = berth.place(size, helm, launched);
                        assertNotNull(place);
                        ShipPose pose = new ShipPose(place.x(), 63, place.z(), place.turns() * 90.0);
                        Box3 box = new ShipTransform(pose, new Point3(helm.x() + 0.5, helm.y() + 0.5, helm.z() + 0.5))
                                .boxToWorld(new Box3(0, 0, 0, size.x(), size.y(), size.z()));
                        assertEquals(place.hull().minX(), box.minX(), 1e-6);
                        assertEquals(place.hull().minZ(), box.minZ(), 1e-6);
                        assertEquals(place.hull().maxX() + 1, box.maxX(), 1e-6);
                        assertEquals(place.hull().maxZ() + 1, box.maxZ(), 1e-6);
                        Berth.Rect all = berth.rect();
                        assertTrue(all.minX() <= place.hull().minX() && all.maxX() >= place.hull().maxX()
                                && all.minZ() <= place.hull().minZ() && all.maxZ() >= place.hull().maxZ());
                        assertEquals(berth.bow(), launched.rotate(place.turns()));
                    }
                }
            }
        }
    }

    @Test
    void aShipTooLongOrTooWideHasNoPlace() {
        Berth berth = new Berth(MARKER, Heading.NORTH, new BerthPlan(Lie.BOW_LEFT, 10, 5, 0));
        assertNull(berth.place(new Cell(11, 6, 5), new Cell(2, 1, 2), Heading.EAST));
        assertNull(berth.place(new Cell(10, 6, 6), new Cell(2, 1, 2), Heading.EAST));
        assertNotNull(berth.place(new Cell(10, 6, 5), new Cell(2, 1, 2), Heading.EAST));
        assertNotNull(berth.place(new Cell(5, 6, 10), new Cell(2, 1, 2), Heading.NORTH));
    }

    @Test
    void aPlanStaysWithinItsLimits() {
        BerthPlan plan = new BerthPlan(Lie.BOW_IN, 9000, -4, 99);
        assertEquals(new BerthPlan(Lie.BOW_IN, BerthPlan.MAX_LENGTH, BerthPlan.MIN_BEAM, BerthPlan.MAX_OFFSET), plan);
    }
}
