package za.co.neroland.neroships.ship.buoyancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FloodingTest {

    /** An open-topped box hull: a tight floor and walls {@code sy} high around an empty hold. */
    private static Flooding.Grid hull(int sx, int sy, int sz) {
        Flooding.Grid g = new Flooding.Grid(sx, sy, sz);
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                for (int y = 0; y < sy; y++) {
                    boolean wall = y == 0 || x == 0 || z == 0 || x == sx - 1 || z == sz - 1;
                    g.set(x, y, z, wall ? Flooding.TIGHT : Flooding.EMPTY);
                }
            }
        }
        return g;
    }

    private static byte classAt(Flooding.Grid g, byte[] classes, int x, int y, int z) {
        return classes[g.index(x, y, z)];
    }

    @Test
    void anIntactHullHoldsNoWaterBelowItsWaterline() {
        Flooding.Grid g = hull(5, 4, 5);
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 2.5));
        assertFalse(b.any());
        assertEquals(0.0, b.capacity(2.5));
        byte[] c = Flooding.classes(g, b, 0);
        assertEquals(Flooding.DRY, classAt(g, c, 2, 1, 2));
        assertEquals(Flooding.DRY, classAt(g, c, 2, 2, 2));
        assertEquals(Flooding.SOLID, classAt(g, c, 0, 1, 2));
    }

    @Test
    void anOpenDeckAboveTheWaterlineTakesNoWater() {
        Flooding.Grid g = hull(5, 3, 5);
        // The hold is open to the sky, but the rim stands above the water.
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 1.8));
        assertFalse(b.any());
        assertEquals(0.0, Flooding.next(0, b, 1.8, Flooding.DEFAULT_RATE, true));
    }

    @Test
    void aHoleBelowTheWaterlineBreachesTheHull() {
        Flooding.Grid g = hull(5, 4, 5);
        g.set(0, 1, 2, Flooding.EMPTY);
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 2.5));
        assertTrue(b.any());
        assertEquals(1, b.openings());
        // The hold (3 x 3) plus the hole itself, layers 1 and 2, the upper one half under at 2.5.
        assertEquals(10 + 9 * 0.5, b.capacity(2.5), 1.0e-9);
    }

    @Test
    void aHoleAboveTheWaterlineDoesNot() {
        Flooding.Grid g = hull(5, 4, 5);
        g.set(0, 3, 2, Flooding.EMPTY);
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 2.5));
        assertFalse(b.any());
    }

    @Test
    void anOpenBlockLetsWaterThroughButATightOneDoesNot() {
        Flooding.Grid g = hull(5, 4, 5);
        g.set(0, 1, 2, Flooding.OPEN);
        assertTrue(Flooding.breach(g, 3).any());
        g.set(0, 1, 2, Flooding.TIGHT);
        assertFalse(Flooding.breach(g, 3).any());
    }

    @Test
    void waterComesInAtTheRateUpToTheBreachedVolume() {
        Flooding.Grid g = hull(5, 4, 5);
        g.set(0, 1, 2, Flooding.EMPTY);
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 2.0));
        double cap = b.capacity(2.0);
        double v = Flooding.next(0, b, 2.0, 0.1, true);
        assertEquals(0.1, v, 1.0e-9);
        for (int i = 0; i < 1000; i++) {
            v = Flooding.next(v, b, 2.0, 0.1, true);
        }
        assertEquals(cap, v, 1.0e-9);
        // Flooding off: nothing comes in, what is aboard is pumped out.
        assertEquals(cap - Flooding.DRAIN_PER_TICK, Flooding.next(cap, b, 2.0, 0.1, false), 1.0e-9);
    }

    @Test
    void floodWaterStandsFromTheBottomUp() {
        Flooding.Grid g = hull(5, 4, 5);
        g.set(0, 1, 2, Flooding.EMPTY);
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 3.0));
        // Layer 1 holds 10 cells (the hold and the hole).
        assertEquals(1.5, b.level(5), 1.0e-9);
        assertEquals(2.0, b.level(10), 1.0e-9);
        byte[] c = Flooding.classes(g, b, b.level(8));
        assertEquals(Flooding.WET, classAt(g, c, 2, 1, 2));
        assertEquals(Flooding.DRY, classAt(g, c, 2, 2, 2));
    }

    @Test
    void floodingIsProgressiveAsTheHullSettles() {
        Flooding.Grid g = hull(5, 5, 5);
        g.set(0, 2, 2, Flooding.EMPTY);
        // Floating high, the hole is dry; once the ship settles a block deeper it is under water.
        assertFalse(Flooding.breach(g, Flooding.layers(g, 1.9)).any());
        assertTrue(Flooding.breach(g, Flooding.layers(g, 2.9)).any());
    }

    @Test
    void anIntactHullPumpsOutAndRises() {
        Flooding.Grid g = hull(5, 4, 5);
        Flooding.Breach b = Flooding.breach(g, 3);
        assertEquals(5 - Flooding.DRAIN_PER_TICK, Flooding.next(5, b, 2.5, 0.1, true), 1.0e-9);
        assertEquals(0.0, Flooding.next(0.001, b, 2.5, 0.1, true));
        assertEquals(1 - Flooding.SINK_PER_TICK, Flooding.sink(1, 0, false, false, true), 1.0e-9);
        // Water still aboard behind a closed breach is pumped out, and the ship rises meanwhile.
        assertEquals(1 - Flooding.SINK_PER_TICK, Flooding.sink(1, 3, false, false, true), 1.0e-9);
    }

    @Test
    void aFounderingShipSinksUntilItRestsOnTheBottom() {
        assertEquals(Flooding.SINK_PER_TICK, Flooding.sink(0, 4, true, true, true), 1.0e-9);
        assertEquals(0.5, Flooding.sink(0.5, 4, true, true, false), 1.0e-9);
        // Going down with no water aboard (overloaded by cargo alone): it never sinks.
        assertEquals(0.0, Flooding.sink(0, 0, true, false, true));
        // Still filling through an open breach: it stays where it lies.
        assertEquals(0.3, Flooding.sink(0.3, 4, false, true, true), 1.0e-9);
    }

    @Test
    void aHullIsSwampedOnceTheWaterAboardStandsAsHighAsOutside() {
        Flooding.Grid g = hull(5, 4, 5);
        g.set(0, 1, 2, Flooding.EMPTY);
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 2.5));
        double cap = b.capacity(2.5);
        assertTrue(cap > 1);
        assertFalse(Flooding.swamped(cap / 2, b, 2.5));
        assertTrue(Flooding.swamped(cap - Flooding.SWAMP_MARGIN / 2, b, 2.5));
        assertFalse(Flooding.swamped(0, b, 2.5));
        // A full pocket takes a small boat down, and leaves a big ship afloat.
        assertTrue(Flooding.founders(cap, b, 2.5, cap * 5));
        assertFalse(Flooding.founders(cap, b, 2.5, cap * 50));
        assertFalse(Flooding.swamped(5, Flooding.breach(hull(5, 4, 5), 3), 2.5), "no breach, no foundering");
    }

    @Test
    void aShipThatFloatsDeepEnoughFloodsOverItsRim() {
        Flooding.Grid g = hull(5, 3, 5);
        Flooding.Breach b = Flooding.breach(g, Flooding.layers(g, 3.0));
        assertTrue(b.any());
    }

    @Test
    void aRopeLadderOverTheSideIsNoBreach() {
        Flooding.Grid g = new Flooding.Grid(7, 4, 5);
        Flooding.Grid hull = hull(5, 4, 5);
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 4; y++) {
                for (int z = 0; z < 5; z++) {
                    g.set(x + 1, y, z, hull.code(x, y, z));
                }
            }
        }
        // A ladder hangs in the column beside the hull, its lowest block under water.
        g.set(0, 0, 2, Flooding.OPEN);
        g.set(0, 1, 2, Flooding.OPEN);
        g.set(0, 2, 2, Flooding.OPEN);
        assertFalse(Flooding.breach(g, Flooding.layers(g, 2.5)).any());
    }
}
