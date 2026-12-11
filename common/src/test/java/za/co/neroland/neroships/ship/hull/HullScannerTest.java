package za.co.neroland.neroships.ship.hull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class HullScannerTest {

    /** A probe over a set of hull cells; everything else is outside, or unloaded beyond |x| > unloadedBeyond. */
    private static HullProbe probe(Set<Cell> hull, int unloadedBeyond) {
        return (x, y, z) -> {
            if (Math.abs(x) > unloadedBeyond) {
                return HullProbe.Kind.UNLOADED;
            }
            return hull.contains(new Cell(x, y, z)) ? HullProbe.Kind.HULL : HullProbe.Kind.OUTSIDE;
        };
    }

    private static Set<Cell> box(int sx, int sy, int sz) {
        Set<Cell> cells = new HashSet<>();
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
    void findsEveryFaceConnectedCellStartingWithTheHelm() {
        Set<Cell> hull = box(11, 1, 5);
        hull.add(new Cell(2, 1, 2));
        // Touches only along an edge, so it is not part of the hull.
        Set<Cell> world = new HashSet<>(hull);
        world.add(new Cell(11, 1, 5));
        HullScanner.Result r = HullScanner.scan(new Cell(2, 1, 2), probe(world, 1000), HullScanner.PROOF_LIMITS);
        assertTrue(r.ok());
        assertEquals(hull.size(), r.cells().size());
        assertEquals(new Cell(2, 1, 2), r.cells().get(0));
        assertEquals(new HashSet<>(r.cells()), hull);
        assertEquals(new Cell(0, 0, 0), r.min());
        assertEquals(new Cell(10, 1, 4), r.max());
        assertEquals(new Cell(11, 2, 5), r.size());
    }

    @Test
    void aSixteenBlockSpanIsAllowedAndSeventeenIsNot() {
        assertTrue(HullScanner.scan(Cell.ZERO, probe(box(16, 1, 1), 1000), HullScanner.PROOF_LIMITS).ok());
        assertEquals(HullScanner.Status.TOO_LARGE,
                HullScanner.scan(Cell.ZERO, probe(box(17, 1, 1), 1000), HullScanner.PROOF_LIMITS).status());
        assertEquals(HullScanner.Status.TOO_TALL,
                HullScanner.scan(Cell.ZERO, probe(box(1, 17, 1), 1000), HullScanner.PROOF_LIMITS).status());
        assertEquals(HullScanner.Status.TOO_LARGE,
                HullScanner.scan(Cell.ZERO, probe(box(1, 1, 17), 1000), HullScanner.PROOF_LIMITS).status());
    }

    @Test
    void fiveHundredAndTwelveBlocksAreAllowedAndOneMoreIsNot() {
        // 16 x 2 x 16 = 512 fits; 16 x 3 x 16 = 768 does not, though every span is within 16.
        assertTrue(HullScanner.scan(Cell.ZERO, probe(box(16, 2, 16), 1000), HullScanner.PROOF_LIMITS).ok());
        Set<Cell> over = box(16, 2, 16);
        over.add(new Cell(0, 2, 0));
        assertEquals(HullScanner.Status.TOO_MANY_BLOCKS,
                HullScanner.scan(Cell.ZERO, probe(over, 1000), HullScanner.PROOF_LIMITS).status());
    }

    @Test
    void startingOnNothingIsNotAHull() {
        assertEquals(HullScanner.Status.NOT_HULL,
                HullScanner.scan(new Cell(5, 5, 5), probe(box(2, 2, 2), 1000), HullScanner.PROOF_LIMITS).status());
    }

    @Test
    void anUnloadedNeighbourStopsTheScan() {
        // The hull runs up to x = 3; x = 4 is unloaded, so the scan cannot prove the hull ends there.
        assertEquals(HullScanner.Status.UNLOADED,
                HullScanner.scan(Cell.ZERO, probe(box(4, 1, 1), 3), HullScanner.PROOF_LIMITS).status());
        assertEquals(HullScanner.Status.UNLOADED,
                HullScanner.scan(new Cell(9, 0, 0), probe(box(4, 1, 1), 3), HullScanner.PROOF_LIMITS).status());
    }

    @Test
    void customLimitsApply() {
        HullScanner.Limits tiny = new HullScanner.Limits(3, 4);
        assertTrue(HullScanner.scan(Cell.ZERO, probe(box(2, 1, 2), 1000), tiny).ok());
        assertEquals(HullScanner.Status.TOO_MANY_BLOCKS,
                HullScanner.scan(Cell.ZERO, probe(box(3, 1, 2), 1000), tiny).status());
    }

    @Test
    void heightAndSpanAreLimitedApart() {
        HullScanner.Limits limits = new HullScanner.Limits(64, 4, 100_000);
        assertTrue(HullScanner.scan(Cell.ZERO, probe(box(64, 4, 3), 100_000), limits).ok());
        assertEquals(HullScanner.Status.TOO_TALL,
                HullScanner.scan(Cell.ZERO, probe(box(2, 5, 2), 100_000), limits).status());
        assertEquals(HullScanner.Status.TOO_LARGE,
                HullScanner.scan(Cell.ZERO, probe(box(65, 1, 1), 100_000), limits).status());
    }

    @Test
    void aLargeHullIsFoundWhole() {
        HullScanner.Limits limits = new HullScanner.Limits(64, 48, 16_384);
        HullScanner.Result r = HullScanner.scan(new Cell(3, 1, 7), probe(box(64, 4, 64), 100_000), limits);
        assertTrue(r.ok());
        assertEquals(64 * 4 * 64, r.cells().size());
        assertEquals(new Cell(64, 4, 64), r.size());
        assertEquals(HullScanner.Status.TOO_MANY_BLOCKS,
                HullScanner.scan(Cell.ZERO, probe(box(64, 5, 64), 100_000), limits).status());
    }
}
