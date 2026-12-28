package za.co.neroland.neroships.command.fixture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.buoyancy.Hydrostatics;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullProbe;
import za.co.neroland.neroships.ship.hull.HullScanner;

/**
 * The launch against the flooding rules, as the server would run them tick by tick: whole, it stays dry and afloat;
 * holed, its hole lies below its waterline, water comes in, it settles deeper and, within a minute or two, holds more
 * than its hull carries, so it goes down.
 */
class LaunchTest {

    /** The flooding grid the server would read from the plan: every part a full block but the helm. */
    private static Flooding.Grid grid(ShipPlan plan) {
        Flooding.Grid g = new Flooding.Grid(plan.length(), plan.height(), plan.beam());
        for (Map.Entry<Cell, ShipPlan.Piece> e : plan.cells().entrySet()) {
            Cell c = e.getKey();
            g.set(c.x(), c.y(), c.z(), e.getValue().part() == ShipPlan.Part.HELM ? Flooding.OPEN : Flooding.TIGHT);
        }
        return g;
    }

    /**
     * Runs the flood and the sinking for {@code ticks} ticks in open water as the server does, drafts unsmoothed;
     * returns {flood, draft, sunk, the tick the launch started down or -1}.
     */
    private static double[] run(ShipPlan plan, int ticks) {
        Flooding.Grid g = grid(plan);
        Hydrostatics.Profile profile = Hydrostatics.Profile.of(plan.cellList());
        double tonnes = plan.tonnes(0, 1.0);
        Hydrostatics.Floating f = Hydrostatics.solve(profile, tonnes);
        double flood = 0;
        double sunk = 0;
        double downAt = -1;
        for (int t = 0; t < ticks; t++) {
            double wl = f.draft() + sunk;
            Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, wl));
            flood = Flooding.next(flood, b, wl, Flooding.DEFAULT_RATE, true);
            f = Hydrostatics.solve(profile, tonnes + flood);
            boolean down = flood > 1.0e-6 && (f.overloaded() || Flooding.founders(flood, b, f.draft() + sunk, tonnes));
            if (down && downAt < 0) {
                downAt = t;
            }
            sunk = Flooding.sink(sunk, flood, down, b.any(), true);
        }
        return new double[] {flood, f.draft(), sunk, downAt};
    }

    @Test
    void theWholeLaunchFloatsDry() {
        ShipPlan plan = Launch.plan(false);
        Hydrostatics.Floating f = plan.floating(0);
        assertFalse(f.overloaded());
        assertTrue(f.draft() > Launch.HOLE_Y + 1, "the planks above the ballast sit below the water: " + f.draft());
        double[] r = run(plan, 2400);
        assertEquals(0.0, r[0], "an intact hull takes no water");
        assertEquals(0.0, r[2], "an intact hull never sinks");
        assertEquals(-1.0, r[3]);
    }

    @Test
    void theHoledLaunchFillsAndGoesDown() {
        ShipPlan plan = Launch.plan(true);
        assertFalse(plan.filled(Launch.HOLE_X, Launch.HOLE_Y, Launch.holeZ(plan)), "the hole is open");
        assertFalse(plan.filled(Launch.HOLE_X, Launch.HOLE_Y, Launch.holeZ(plan) + 1), "the hole opens into the hold");
        Flooding.Grid g = grid(plan);
        double draft = plan.floating(0).draft();
        assertTrue(Flooding.breach(g, Flooding.layers(g, draft)).any(), "the hole lies below the waterline");
        double[] early = run(plan, 100);
        assertTrue(early[0] > 0 && early[1] > draft, "water comes in and the launch settles deeper");
        double[] r = run(plan, 2400);
        assertTrue(r[3] > 100, "the launch fills for a while before it goes down, " + r[3] + " ticks");
        assertTrue(r[2] > Launch.TOP_Y, "two minutes later it has gone under, " + r[2] + " blocks down");
    }

    @Test
    void bothLaunchesAreOneHullFromTheirHelm() {
        for (boolean holed : new boolean[] {false, true}) {
            ShipPlan plan = Launch.plan(holed);
            Set<Cell> cells = plan.cells().keySet();
            HullProbe probe = (x, y, z) -> cells.contains(new Cell(x, y, z)) ? HullProbe.Kind.HULL
                    : HullProbe.Kind.OUTSIDE;
            HullScanner.Result r = HullScanner.scan(plan.helm(), probe, new HullScanner.Limits(64, 48, 16_384));
            assertTrue(r.ok(), plan.key() + " does not launch: " + r.status());
            assertEquals(cells.size(), r.cells().size(), plan.key() + " has blocks not joined to its hull");
        }
    }
}