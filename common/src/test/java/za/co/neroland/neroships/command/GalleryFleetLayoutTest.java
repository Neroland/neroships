package za.co.neroland.neroships.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.command.GalleryLayout.Kind;
import za.co.neroland.neroships.command.GalleryLayout.Offset;
import za.co.neroland.neroships.command.fixture.Coaster;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.command.fixture.Steamer;
import za.co.neroland.neroships.command.fixture.TallShip;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.berth.Berth;
import za.co.neroland.neroships.ship.buoyancy.Hydrostatics;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullProbe;
import za.co.neroland.neroships.ship.hull.HullScanner;

class GalleryFleetLayoutTest {

    /** The default launch limits (settings {@code maxShipSpan}, {@code maxShipHeight}, {@code maxShipBlocks}). */
    private static final HullScanner.Limits DEFAULTS = new HullScanner.Limits(64, 48, 16_384);

    @Test
    void theFleetLiesEastAndNorthOfTheHarbourOnly() {
        assertTrue(GalleryFleetLayout.MIN_X > GalleryLayout.MAX_X, "east of the harbour");
        assertTrue(GalleryFleetLayout.MIN_Z < GalleryLayout.MIN_Z, "reaching north of it");
        assertTrue(GalleryFleetLayout.MAX_Z <= GalleryLayout.MAX_Z, "never south of it");
        assertTrue(GalleryFleetLayout.BED_Y < GalleryLayout.BED_Y);
        assertTrue(GalleryFleetLayout.CLEAR_TOP_Y > GalleryLayout.CLEAR_TOP_Y);
        assertEquals(GalleryFleetLayout.MAX_X, GalleryLayout.WHOLE_MAX_X);
        assertEquals(GalleryFleetLayout.MIN_Z, GalleryLayout.WHOLE_MIN_Z);
        for (int dx = GalleryLayout.MIN_X; dx <= GalleryLayout.MAX_X; dx++) {
            for (int dz = GalleryLayout.MIN_Z; dz <= GalleryLayout.MAX_Z; dz++) {
                assertEquals(Kind.OUTSIDE, GalleryFleetLayout.shell(dx, 0, dz), "the fleet touches the harbour");
            }
        }
    }

    @Test
    void theBasinIsWaterOnAStoneBedInsideAQuay() {
        int x = (GalleryFleetLayout.BASIN_MIN_X + GalleryFleetLayout.BASIN_MAX_X) / 2;
        int z = (GalleryFleetLayout.BASIN_MIN_Z + GalleryFleetLayout.BASIN_MAX_Z) / 2;
        assertEquals(Kind.STONE, GalleryFleetLayout.shell(x, GalleryFleetLayout.BED_Y, z));
        for (int y = GalleryFleetLayout.BED_Y + 1; y <= GalleryLayout.FLOOR_Y; y++) {
            assertEquals(Kind.WATER, GalleryFleetLayout.shell(x, y, z));
        }
        assertEquals(Kind.AIR, GalleryFleetLayout.shell(x, GalleryLayout.FLOOR_Y + 1, z));
        Kind edge = GalleryFleetLayout.shell(GalleryFleetLayout.BASIN_MIN_X - 1, GalleryLayout.FLOOR_Y, z);
        assertTrue(edge == Kind.QUAY || edge == Kind.LANTERN);
        assertEquals(Kind.OUTSIDE, GalleryFleetLayout.shell(x, GalleryFleetLayout.BED_Y - 1, z));
        assertEquals(Kind.OUTSIDE, GalleryFleetLayout.shell(x, GalleryFleetLayout.CLEAR_TOP_Y + 1, z));
    }

    @Test
    void everyShipFloatsInTheBasinApartFromTheOthers() {
        List<GalleryFleetLayout.Slot> slots = GalleryFleetLayout.slots();
        assertEquals(5, slots.size());
        Set<Offset> taken = new HashSet<>();
        for (GalleryFleetLayout.Slot slot : slots) {
            List<Offset> cells = slot.cells();
            assertTrue(GalleryFleetLayout.afloatInBasin(cells, 1), slot.plan().key() + " must float clear of the bed");
            for (Offset c : cells) {
                assertTrue(c.dy() <= GalleryFleetLayout.CLEAR_TOP_Y, "a mast is above the cleared layers");
                // A gap of water all round: no other ship's cell next to this one.
                for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    assertFalse(taken.contains(c.plus(d[0], 0, d[1])), "ships touch at " + c);
                }
            }
            for (Offset c : cells) {
                taken.add(new Offset(c.dx(), 0, c.dz()));
                taken.add(c);
            }
            assertTrue(slot.label().dy() > GalleryLayout.FLOOR_Y, "the label stands on the quay");
        }
    }

    @Test
    void everyShipIsOneHullFromItsHelmWithinTheDefaultLimits() {
        for (ShipPlan plan : List.of(Coaster.plan(), TallShip.plan(), Steamer.plan())) {
            Set<Cell> cells = plan.cells().keySet();
            HullProbe probe = (x, y, z) -> cells.contains(new Cell(x, y, z)) ? HullProbe.Kind.HULL
                    : HullProbe.Kind.OUTSIDE;
            HullScanner.Result r = HullScanner.scan(plan.helm(), probe, DEFAULTS);
            assertTrue(r.ok(), plan.key() + " does not launch: " + r.status());
            assertEquals(cells.size(), r.cells().size(), plan.key() + " has blocks not joined to its hull");
            assertTrue(plan.height() >= 9, plan.key() + " should have more than one deck");
        }
    }

    @Test
    void heavierShipsDrawDeeperAndStayAboveTheirBilge() {
        double lastTonnes = 0;
        double lastDraft = 0;
        int[] bilgeTop = {Coaster.BILGE_TOP, TallShip.BILGE_TOP, Steamer.BILGE_TOP};
        List<ShipPlan> plans = List.of(Coaster.plan(), TallShip.plan(), Steamer.plan());
        for (int i = 0; i < plans.size(); i++) {
            ShipPlan plan = plans.get(i);
            double tonnes = plan.tonnes(0, 1.0);
            Hydrostatics.Floating f = plan.floating(0);
            assertFalse(f.overloaded(), plan.key() + " is overloaded");
            assertTrue(tonnes > lastTonnes && f.draft() > lastDraft, plan.key() + " should outweigh the one before");
            // The solid bilge reaches above the waterline, so no open hold sits below the water.
            assertTrue(f.draft() <= bilgeTop[i] + 0.5, plan.key() + " floats above its bilge (" + f.draft() + ")");
            // Its cargo makes a ship a little heavier, never sinks it.
            assertTrue(plan.floating(200).draft() > f.draft() && !plan.floating(200).overloaded());
            lastTonnes = tonnes;
            lastDraft = f.draft();
        }
    }

    @Test
    void theAirshipLiesAtItsTowerClearOfTheStoneAndTheOtherShips() {
        Offset at = GalleryFleetLayout.towerMarker();
        GalleryFleetLayout.Slot slot = GalleryFleetLayout.slots().get(4);
        Berth berth = new Berth(new Cell(at.dx(), at.dy(), at.dz()), Heading.NORTH, GalleryFleetLayout.TOWER_PLAN);
        ShipPlan plan = slot.plan();
        Berth.Place place = berth.place(new Cell(plan.length(), plan.height(), plan.beam()), plan.helm(), Heading.EAST);
        assertEquals(0, place.turns());
        int dx = (int) Math.floor(place.x()) - slot.helm().dx();
        int dy = (int) Math.floor(place.y()) - slot.helm().dy();
        int dz = (int) Math.floor(place.z()) - slot.helm().dz();
        assertEquals(0, dx, "the tower stands beside where she is launched");
        assertTrue(dy > 3, "she should lie well above the water");
        for (Offset c : slot.cells()) {
            Offset now = c.plus(dx, dy, dz);
            assertTrue(now.dy() <= GalleryFleetLayout.CLEAR_TOP_Y);
            assertEquals(Kind.AIR, GalleryFleetLayout.shell(now.dx(), now.dy(), now.dz()));
            assertEquals(Kind.AIR, GalleryFleetLayout.tower(at, now.dx(), now.dy(), now.dz()), "in the tower: " + now);
        }
        assertEquals(Kind.QUAY, GalleryFleetLayout.tower(at, at.dx(), at.dy() - 1, at.dz()), "a floor under the marker");
        for (Offset step : GalleryFleetLayout.towerLadder()) {
            assertTrue(GalleryFleetLayout.inFootprint(step.dx(), step.dz()));
            assertEquals(Kind.QUAY, GalleryFleetLayout.tower(at, step.dx(), step.dy(), step.dz() - 1));
        }
    }

    @Test
    void theKeelIsSetAtThePlannedDraft() {
        for (GalleryFleetLayout.Slot slot : GalleryFleetLayout.slots()) {
            double surface = GalleryLayout.FLOOR_Y + GalleryFleetLayout.WATER_SURFACE;
            double waterline = slot.corner().dy() + slot.plan().floating(0).draft();
            assertTrue(Math.abs(waterline - surface) <= 0.5, slot.plan().key() + " is built " + (waterline - surface)
                    + " off its waterline");
        }
    }

    @Test
    void theFixturesUseOnlyTheirOwnPartsAndHaveContainersAboard() {
        for (ShipPlan plan : List.of(Coaster.plan(), TallShip.plan(), Steamer.plan())) {
            long containers = plan.cells().values().stream().filter(p -> p.part().container()).count();
            assertTrue(containers > 0, plan.key() + " carries no cargo");
            long helms = plan.cells().values().stream().filter(p -> p.part() == ShipPlan.Part.HELM).count();
            assertEquals(1, helms, plan.key() + " needs exactly one helm");
            for (Map.Entry<Cell, ShipPlan.Piece> e : plan.cells().entrySet()) {
                Cell c = e.getKey();
                assertTrue(c.x() >= 0 && c.x() < plan.length() && c.z() >= 0 && c.z() < plan.beam() && c.y() >= 0,
                        plan.key() + " has a part outside its length and beam at " + c);
            }
        }
    }
}
