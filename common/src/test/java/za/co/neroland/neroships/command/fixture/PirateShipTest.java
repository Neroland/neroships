package za.co.neroland.neroships.command.fixture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullProbe;
import za.co.neroland.neroships.ship.hull.HullScanner;

class PirateShipTest {

    @ParameterizedTest
    @EnumSource(PirateKind.class)
    void sheIsOneHullThatFloatsWithHerGuns(PirateKind kind) {
        ShipPlan plan = PirateShip.plan(kind);
        Set<Cell> cells = plan.cells().keySet();
        HullProbe probe = (x, y, z) -> cells.contains(new Cell(x, y, z)) ? HullProbe.Kind.HULL : HullProbe.Kind.OUTSIDE;
        HullScanner.Result r = HullScanner.scan(plan.helm(), probe, new HullScanner.Limits(64, 48, 16_384));
        assertTrue(r.ok(), "does not hold together: " + r.status());
        assertEquals(cells.size(), r.cells().size(), "blocks not joined to the hull");
        assertFalse(plan.floating(40).overloaded());
        double draft = plan.floating(40).draft();
        // Her hold floor lies under water, her deck well above it.
        assertTrue(draft > PirateShip.BILGE_TOP + 1.3, kind + " rides too high: " + draft);
        assertTrue(draft < PirateShip.deck(kind) - 2.5, kind + " rides too low: " + draft);
        long guns = plan.cells().values().stream().filter(p -> p.part() == ShipPlan.Part.CANNON).count();
        assertEquals(PirateShip.guns(kind).length * 2L, guns);
    }

    @ParameterizedTest
    @EnumSource(PirateKind.class)
    void thereIsRoomForTheWholeCrew(PirateKind kind) {
        List<Cell> stations = PirateShip.stations(kind);
        assertEquals(stations.size(), new HashSet<>(stations).size(), "two at one station");
        assertTrue(stations.size() >= kind.crew(), stations.size() + " stations");
        ShipPlan plan = PirateShip.plan(kind);
        for (Cell c : stations) {
            assertTrue(plan.filled(c.x(), c.y() - 1, c.z()) && !plan.filled(c.x(), c.y(), c.z())
                    && !plan.filled(c.x(), c.y() + 1, c.z()), "no place to stand at " + c);
        }
    }
}
