package za.co.neroland.neroships.ship.buoyancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;

class HydrostaticsTest {

    /** A solid box of cells, keel at y = 0. */
    private static List<Cell> box(int sx, int sy, int sz) {
        List<Cell> cells = new ArrayList<>();
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    cells.add(new Cell(x, y, z));
                }
            }
        }
        return cells;
    }

    @Test
    void aBoxDisplacesItsFootprintPerBlockOfDraft() {
        Hydrostatics.Profile p = Hydrostatics.Profile.of(box(10, 4, 5));
        assertEquals(4, p.height());
        assertEquals(50, p.columns());
        assertEquals(0.0, p.displaced(0));
        assertEquals(25.0, p.displaced(0.5), 1.0e-9);
        assertEquals(100.0, p.displaced(2), 1.0e-9);
        assertEquals(3.5, p.maxDraft(), 1.0e-9);
    }

    @Test
    void theDraftIsWhereTheDisplacementEqualsTheMass() {
        Hydrostatics.Profile p = Hydrostatics.Profile.of(box(10, 4, 5));
        Hydrostatics.Floating f = Hydrostatics.solve(p, 60);
        assertEquals(1.2, f.draft(), 1.0e-9);
        assertFalse(f.overloaded());
        assertEquals(175.0, f.capacity(), 1.0e-9);
    }

    @Test
    void aHeavierShipFloatsDeeper() {
        Hydrostatics.Profile p = Hydrostatics.Profile.of(box(10, 4, 5));
        double last = 0;
        for (double t = 20; t <= 170; t += 10) {
            double d = Hydrostatics.solve(p, t).draft();
            assertTrue(d > last, t + " t should float deeper than the mass before");
            last = d;
        }
    }

    @Test
    void aLightShipShowsTheShallowestDraft() {
        Hydrostatics.Profile p = Hydrostatics.Profile.of(box(10, 4, 5));
        assertEquals(Hydrostatics.MIN_DRAFT, Hydrostatics.solve(p, 1).draft(), 1.0e-9);
        assertEquals(Hydrostatics.MIN_DRAFT, Hydrostatics.solve(p, 0).draft(), 1.0e-9);
    }

    @Test
    void anOverloadedShipFloatsAtItsLimitAndSaysSo() {
        Hydrostatics.Profile p = Hydrostatics.Profile.of(box(10, 4, 5));
        Hydrostatics.Floating f = Hydrostatics.solve(p, 500);
        assertTrue(f.overloaded());
        assertEquals(p.maxDraft(), f.draft(), 1.0e-9);
    }

    @Test
    void aTaperedHullGainsAreaAsItSinks() {
        // A keel one column wide, then a deck five columns wide one layer up: the first layer holds 1, then 5 a block.
        List<Cell> cells = new ArrayList<>();
        cells.add(new Cell(2, 0, 0));
        for (int x = 0; x < 5; x++) {
            cells.add(new Cell(x, 1, 0));
            cells.add(new Cell(x, 2, 0));
        }
        Hydrostatics.Profile p = Hydrostatics.Profile.of(cells);
        assertEquals(3, p.height());
        assertEquals(1, p.bottomsAt()[0]);
        assertEquals(4, p.bottomsAt()[1]);
        assertEquals(1.0, p.displaced(1), 1.0e-9);
        assertEquals(6.0, p.displaced(2), 1.0e-9);
        // 3.5 t: the first layer carries 1, the second carries the rest at 5 a block.
        assertEquals(1.5, Hydrostatics.solve(p, 3.5).draft(), 1.0e-9);
    }

    @Test
    void theShownDraftEasesTowardsTheTarget() {
        assertEquals(2.0, Hydrostatics.ease(Double.NaN, 2.0), "the first value is taken as it is");
        assertEquals(1.02, Hydrostatics.ease(1.0, 2.0), 1.0e-9);
        assertEquals(0.98, Hydrostatics.ease(1.0, 0.0), 1.0e-9);
        assertEquals(1.01, Hydrostatics.ease(1.0, 1.01), 1.0e-12);
    }
}
