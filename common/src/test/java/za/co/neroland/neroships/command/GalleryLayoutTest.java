package za.co.neroland.neroships.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.command.GalleryLayout.Kind;
import za.co.neroland.neroships.command.GalleryLayout.Offset;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.berth.Berth;
import za.co.neroland.neroships.ship.berth.Docking;
import za.co.neroland.neroships.ship.cargo.HoistRules;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.ShipPose;

class GalleryLayoutTest {

    @Test
    void theFootprintGrewWestOnlyForTheContentWall() {
        assertEquals(-39, GalleryLayout.MIN_X);
        assertEquals(15, GalleryLayout.MAX_X);
        assertEquals(-36, GalleryLayout.MIN_Z);
        assertEquals(1, GalleryLayout.MAX_Z);
        assertEquals(Kind.QUAY, GalleryLayout.shell(GalleryLayout.MIN_X, GalleryLayout.FLOOR_Y, -12));
        assertEquals(Kind.OUTSIDE, GalleryLayout.shell(GalleryLayout.MIN_X - 1, GalleryLayout.FLOOR_Y, -12));
    }

    @Test
    void thePlayerStandsOnTheQuayWithAirAbove() {
        assertEquals(Kind.QUAY, GalleryLayout.shell(0, GalleryLayout.FLOOR_Y, 0));
        assertEquals(Kind.AIR, GalleryLayout.shell(0, 0, 0));
        assertEquals(Kind.AIR, GalleryLayout.shell(0, GalleryLayout.CLEAR_TOP_Y, 0));
    }

    @Test
    void theBasinIsWaterThreeDeepOnStone() {
        for (int y = GalleryLayout.BED_Y + 1; y <= GalleryLayout.FLOOR_Y; y++) {
            assertEquals(Kind.WATER, GalleryLayout.shell(0, y, -12));
        }
        assertEquals(Kind.STONE, GalleryLayout.shell(0, GalleryLayout.BED_Y, -12));
        assertEquals(3, GalleryLayout.FLOOR_Y - GalleryLayout.BED_Y);
    }

    @Test
    void nothingOutsideTheFootprintOrItsLayersIsTouched() {
        assertEquals(Kind.OUTSIDE, GalleryLayout.shell(GalleryLayout.MAX_X + 1, 0, 0));
        assertEquals(Kind.OUTSIDE, GalleryLayout.shell(0, 0, GalleryLayout.MAX_Z + 1));
        assertEquals(Kind.OUTSIDE, GalleryLayout.shell(0, GalleryLayout.BED_Y - 1, -12));
        assertEquals(Kind.OUTSIDE, GalleryLayout.shell(0, GalleryLayout.CLEAR_TOP_Y + 1, 0));
    }

    @Test
    void lanternsLineTheBasinEdgeOnly() {
        int lanterns = 0;
        for (int dx = GalleryLayout.MIN_X; dx <= GalleryLayout.MAX_X; dx++) {
            for (int dz = GalleryLayout.MIN_Z; dz <= GalleryLayout.MAX_Z; dz++) {
                if (GalleryLayout.shell(dx, GalleryLayout.FLOOR_Y, dz) == Kind.LANTERN) {
                    lanterns++;
                    boolean nextToWater = GalleryLayout.inBasin(dx + 1, dz) || GalleryLayout.inBasin(dx - 1, dz)
                            || GalleryLayout.inBasin(dx, dz + 1) || GalleryLayout.inBasin(dx, dz - 1);
                    assertTrue(nextToWater, "lantern at " + dx + " " + dz + " is not on the basin's edge");
                }
            }
        }
        assertTrue(lanterns >= 8, "the basin should be lit on every side");
    }

    @Test
    void bothWorkboatsFloatClearOfTheQuayAndOfEachOther() {
        List<Offset> moored = GalleryLayout.boatCells(GalleryLayout.MOORED_BOAT, 0);
        List<Offset> builtAfloat = GalleryLayout.boatCells(GalleryLayout.AFLOAT_BOAT, 0);
        List<Offset> turnedAfloat = GalleryLayout.boatCells(GalleryLayout.AFLOAT_BOAT, GalleryLayout.AFLOAT_TURNS);
        assertTrue(GalleryLayout.afloatInBasin(moored));
        assertTrue(GalleryLayout.afloatInBasin(builtAfloat));
        assertTrue(GalleryLayout.afloatInBasin(turnedAfloat));
        assertTrue(GalleryLayout.apart(moored, builtAfloat));
        assertTrue(GalleryLayout.apart(moored, turnedAfloat));
    }

    @Test
    void aBoatTouchingTheQuayIsCaught() {
        Offset atTheEdge = new Offset(GalleryLayout.BASIN_MIN_X, 0, -9);
        assertFalse(GalleryLayout.afloatInBasin(GalleryLayout.boatCells(atTheEdge, 0)));
        List<Offset> a = GalleryLayout.boatCells(GalleryLayout.MOORED_BOAT, 0);
        assertFalse(GalleryLayout.apart(a, GalleryLayout.boatCells(GalleryLayout.MOORED_BOAT.plus(0, 0, 1), 0)));
    }

    @Test
    void aTurnKeepsTheHelmAndIsClockwise() {
        Offset helm = GalleryLayout.helmOf(GalleryLayout.AFLOAT_BOAT);
        assertEquals(helm, GalleryLayout.turned(helm, helm, 3));
        Offset ahead = helm.plus(1, 0, 0);
        assertEquals(helm.plus(0, 0, 1), GalleryLayout.turned(ahead, helm, 1));
        assertEquals(helm.plus(0, 0, -1), GalleryLayout.turned(ahead, helm, 3));
    }

    @Test
    void theAfloatShipFitsTheBerthAndIsInReachOfIt() {
        Offset at = GalleryLayout.BERTH;
        assertEquals(Kind.AIR, GalleryLayout.shell(at.dx(), at.dy(), at.dz()));
        assertFalse(GalleryLayout.inBasin(at.dx(), at.dz()));
        Berth berth = new Berth(new Cell(at.dx(), at.dy(), at.dz()), Heading.WEST, GalleryLayout.BERTH_PLAN);
        Berth.Place place = berth.place(new Cell(Workboat.LENGTH, 3, Workboat.WIDTH),
                new Cell(Workboat.HELM.getX(), 1, Workboat.HELM.getZ()), Heading.EAST);
        assertEquals(GalleryLayout.AFLOAT_TURNS, place.turns());
        Berth.Rect hull = place.hull();
        assertTrue(GalleryLayout.inBasin(hull.minX(), hull.minZ()) && GalleryLayout.inBasin(hull.maxX(), hull.maxZ()));
        for (Offset c : GalleryLayout.boatCells(GalleryLayout.AFLOAT_BOAT, GalleryLayout.AFLOAT_TURNS)) {
            assertTrue(c.dx() < hull.minX(), "the ship starts outside the berth");
        }
        Offset helm = GalleryLayout.helmOf(GalleryLayout.AFLOAT_BOAT);
        assertTrue(Docking.offsets(new ShipPose(helm.dx() + 0.5, 0, helm.dz() + 0.5, 270), Heading.EAST, place)
                .inReach(0));
    }

    @Test
    void theHoistServesTheBerthFromTheQuay() {
        Offset at = GalleryLayout.BERTH;
        Berth berth = new Berth(new Cell(at.dx(), at.dy(), at.dz()), Heading.WEST, GalleryLayout.BERTH_PLAN);
        for (Offset o : List.of(GalleryLayout.HOIST, GalleryLayout.HOIST_GOODS)) {
            assertEquals(Kind.AIR, GalleryLayout.shell(o.dx(), o.dy(), o.dz()));
            assertFalse(GalleryLayout.inBasin(o.dx(), o.dz()));
        }
        Offset h = GalleryLayout.HOIST;
        assertTrue(HoistRules.serves(berth.rect(), at.dy(), h.dx(), h.dy(), h.dz()));
    }

    @Test
    void everyLabelIsAboveTheQuayInsideTheFootprint() {
        for (GalleryLayout.Label l : GalleryLayout.LABELS) {
            assertTrue(GalleryLayout.inFootprint(l.at().dx(), l.at().dz()));
            assertTrue(l.at().dy() > GalleryLayout.FLOOR_Y && l.at().dy() <= GalleryLayout.CLEAR_TOP_Y);
        }
    }

    @Test
    void labelsSayHowToSailTheAfloatShipAndNoTwoShareAPlace() {
        java.util.Set<Offset> places = new java.util.HashSet<>();
        java.util.Set<String> keys = new java.util.HashSet<>();
        for (GalleryLayout.Label l : GalleryLayout.LABELS) {
            assertTrue(places.add(l.at()), "two labels at " + l.at());
            keys.add(l.key());
        }
        assertTrue(keys.contains("neroships.gallery.label.wheel"));
        assertTrue(keys.contains("neroships.gallery.label.screen"));
    }

    @Test
    void thePierJoinsItsBoatToTheQuayAndNothingElse() {
        List<Offset> boat = GalleryLayout.boatCells(GalleryLayout.PIER_BOAT, 0);
        assertTrue(GalleryLayout.afloatInBasin(boat));
        assertTrue(GalleryLayout.apart(boat, GalleryLayout.boatCells(GalleryLayout.MOORED_BOAT, 0)));
        assertTrue(GalleryLayout.apart(boat, GalleryLayout.boatCells(GalleryLayout.AFLOAT_BOAT,
                GalleryLayout.AFLOAT_TURNS)));
        assertTrue(boat.contains(new Offset(GalleryLayout.PIER_X, 0, GalleryLayout.PIER_FROM_Z + 1)));
        assertFalse(GalleryLayout.inBasin(GalleryLayout.PIER_X, GalleryLayout.PIER_TO_Z));
        assertTrue(GalleryLayout.inBasin(GalleryLayout.PIER_X, GalleryLayout.PIER_TO_Z + 1));
    }
}
