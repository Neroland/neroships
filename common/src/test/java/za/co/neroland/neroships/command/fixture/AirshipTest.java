package za.co.neroland.neroships.command.fixture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullProbe;
import za.co.neroland.neroships.ship.hull.HullScanner;

class AirshipTest {

    private static final double DEFAULT_LIFT = 100;

    @Test
    void itIsOneHullFromItsHelm() {
        ShipPlan plan = Airship.plan();
        Set<Cell> cells = plan.cells().keySet();
        HullProbe probe = (x, y, z) -> cells.contains(new Cell(x, y, z)) ? HullProbe.Kind.HULL : HullProbe.Kind.OUTSIDE;
        HullScanner.Result r = HullScanner.scan(plan.helm(), probe, new HullScanner.Limits(64, 48, 16_384));
        assertTrue(r.ok(), "does not launch: " + r.status());
        assertEquals(cells.size(), r.cells().size(), "blocks not joined to the hull");
    }

    @Test
    void itFloatsAboveItsBilgeAndItsDrivesLiftIt() {
        ShipPlan plan = Airship.plan();
        assertFalse(plan.floating(20).overloaded());
        assertTrue(plan.floating(20).draft() < Airship.BILGE_TOP + 1, "draft " + plan.floating(20).draft());
        long drives = plan.cells().values().stream().filter(p -> p.part() == ShipPlan.Part.DRIVE).count();
        assertEquals(Airship.DRIVES, drives);
        assertTrue(plan.tonnes(20, 1.0) < DEFAULT_LIFT * drives, "weighs " + plan.tonnes(20, 1.0));
    }
}
