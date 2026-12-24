package za.co.neroland.neroships.ship.hull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.Heading;

/** The launch preview's cuts, trims and bow, and how its hull travels and is outlined. */
class HullOptionsTest {

    private static final Cell HELM = new Cell(-3, 1, 1);

    /** An 8 by 1 by 3 deck from x -5, with a 1-wide pier running on to x 40, and the helm above the deck. */
    private static Set<Cell> shipAtPier() {
        Set<Cell> cells = new HashSet<>();
        for (int x = -5; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                cells.add(new Cell(x, 0, z));
            }
        }
        for (int x = 3; x <= 40; x++) {
            cells.add(new Cell(x, 0, 1));
        }
        cells.add(HELM);
        return cells;
    }

    private static HullProbe probe(Set<Cell> cells) {
        return (x, y, z) -> cells.contains(new Cell(x, y, z)) ? HullProbe.Kind.HULL : HullProbe.Kind.OUTSIDE;
    }

    private static HullScanner.Result scan(HullOptions options) {
        return HullScanner.scan(HELM, options.over(probe(shipAtPier())), new HullScanner.Limits(16, 16, 1000));
    }

    @Test
    void aFailedScanTellsHowFarItCame() {
        HullScanner.Result r = scan(HullOptions.NONE);
        assertEquals(HullScanner.Status.TOO_LARGE, r.status());
        assertTrue(r.cells().isEmpty());
        assertTrue(r.reached().size() > 24);
        assertEquals(1, r.stoppedAt().z());
        assertTrue(r.stoppedAt().x() >= 10);
    }

    @Test
    void cuttingTheJoiningBlockLeavesThePier() {
        HullOptions cut = HullOptions.NONE.withCut(Set.of(new Cell(3, 0, 1)), true);
        HullScanner.Result r = scan(cut);
        assertTrue(r.ok());
        assertEquals(25, r.cells().size());
        assertFalse(cut.whole());
        assertEquals(HullOptions.NONE, cut.withCut(Set.of(new Cell(3, 0, 1)), false));
    }

    @Test
    void trimmingASideLeavesWhatIsBeyondIt() {
        Cell east = HullOptions.Side.FORE.outward(Heading.EAST);
        HullScanner.Result far = scan(HullOptions.NONE);
        int reach = far.reached().stream().mapToInt(Cell::x).max().orElseThrow();
        HullOptions trimmed = HullOptions.NONE.trimmed(east, reach - 2, HELM, new Cell(-5, 0, 0),
                new Cell(reach, 1, 2));
        assertEquals(2, trimmed.max().x());
        assertEquals(25, scan(trimmed).cells().size());
        // Letting it out by three takes three blocks of the pier back.
        HullOptions out = trimmed.trimmed(east, -3, HELM, new Cell(-5, 0, 0), new Cell(2, 1, 2));
        assertEquals(28, scan(out).cells().size());
    }

    @Test
    void theLowSideTrimsLikeTheHighSide() {
        Cell west = HullOptions.Side.AFT.outward(Heading.EAST);
        Cell min = new Cell(-5, 0, 0);
        Cell max = new Cell(2, 1, 2);
        HullOptions one = HullOptions.NONE.trimmed(west, 1, HELM, min, max);
        assertEquals(-4, one.min().x());
        assertEquals(Integer.MAX_VALUE, one.max().x());
        // The helm always stays aboard.
        assertEquals(HELM.x(), HullOptions.NONE.trimmed(west, 16, HELM, min, max).min().x());
        // Out again: first back to the old side, then no bound at all once the hull ends before it.
        HullOptions back = one.trimmed(west, -1, HELM, new Cell(-4, 0, 0), max);
        assertEquals(-5, back.min().x());
        HullOptions further = back.trimmed(west, -1, HELM, min, max);
        assertEquals(-6, further.min().x());
        assertTrue(further.trimmed(west, -1, HELM, min, max).whole());
        // A side without a bound stays without one.
        assertEquals(HullOptions.NONE, HullOptions.NONE.trimmed(west, -5, HELM, min, max));
    }

    @Test
    void sidesFollowTheBow() {
        assertEquals(new Cell(0, 0, -1), HullOptions.Side.FORE.outward(Heading.NORTH));
        assertEquals(new Cell(1, 0, 0), HullOptions.Side.STARBOARD.outward(Heading.NORTH));
        assertEquals(new Cell(-1, 0, 0), HullOptions.Side.PORT.outward(Heading.NORTH));
        assertEquals(new Cell(0, 0, 1), HullOptions.Side.AFT.outward(Heading.NORTH));
        assertEquals(HullOptions.NONE, HullOptions.NONE.withBowTurned().withBowTurned().withBowTurned()
                .withBowTurned());
        assertTrue(HullOptions.NONE.withBowTurned().whole());
    }

    @Test
    void runsBringEveryCellBack() {
        List<Cell> cells = List.copyOf(shipAtPier());
        Cell min = new Cell(-5, 0, 0);
        Cell size = new Cell(46, 2, 3);
        BitSet back = CellRuns.decode(CellRuns.encode(cells, min, size), size);
        assertEquals(cells.size(), back.cardinality());
        for (Cell c : cells) {
            assertTrue(back.get((c.y() * size.x() + c.x() + 5) * size.z() + c.z()));
        }
        // A packet that claims more than its box holds gets no more than the box.
        assertEquals(6, CellRuns.decode(new int[] {0, Integer.MAX_VALUE, 5, 5}, new Cell(1, 2, 3)).cardinality());
    }

    @Test
    void aFlatDeckIsOutlinedByItsTwelveEdges() {
        BitSet box = new BitSet();
        box.set(0, 5 * 3);
        assertEquals(12, HullEdges.of(box, new Cell(5, 1, 3), 1000).size());
        assertEquals(4, HullEdges.of(box, new Cell(5, 1, 3), 4).size());
    }
}
