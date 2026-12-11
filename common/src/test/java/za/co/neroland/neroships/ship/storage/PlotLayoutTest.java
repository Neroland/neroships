package za.co.neroland.neroships.ship.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;

class PlotLayoutTest {

    private final PlotLayout layout = PlotLayout.fromBlocks(20_000_000, 20_000_000, 200);

    @Test
    void theFirstPlotSitsInTheMiddleOfItsThreeByThreeCell() {
        assertEquals(1_250_000, layout.originChunkX());
        assertEquals(1_250_001, layout.centreChunkX(0));
        assertEquals(1_250_001, layout.centreChunkZ(0));
        assertEquals(new Cell(20_000_016, 200, 20_000_016), layout.origin(0));
    }

    @Test
    void neighbouringPlotsKeepAChunkOfGapBetweenTheirCells() {
        assertEquals(layout.centreChunkX(0) + PlotLayout.STRIDE_CHUNKS, layout.centreChunkX(1));
        assertEquals(layout.centreChunkZ(0), layout.centreChunkZ(1));
        assertEquals(layout.centreChunkZ(0) + PlotLayout.STRIDE_CHUNKS, layout.centreChunkZ(PlotLayout.COLUMNS));
        assertEquals(layout.centreChunkX(0), layout.centreChunkX(PlotLayout.COLUMNS));
        // A cell spans centre +-1; the next cell starts two chunks after this one ends.
        assertEquals(PlotLayout.CELL_CHUNKS + 1, PlotLayout.STRIDE_CHUNKS);
    }

    @Test
    void plotsNeverShareAChunk() {
        Set<Long> chunks = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    long key = ((long) (layout.centreChunkX(i) + dx) << 32) ^ (layout.centreChunkZ(i) + dz);
                    assertTrue(chunks.add(key), "plot " + i + " overlaps another");
                }
            }
        }
    }

    @Test
    void negativeOriginsRoundDownToWholeChunks() {
        PlotLayout west = PlotLayout.fromBlocks(-20_000_001, -17, 64);
        assertEquals(Math.floorDiv(-20_000_001, 16), west.originChunkX());
        assertEquals(-2, west.originChunkZ());
    }

    @Test
    void thePlotMustFitTheBuildHeight() {
        assertTrue(layout.fitsHeight(-64, 319));
        assertFalse(PlotLayout.fromBlocks(0, 0, 310).fitsHeight(-64, 319));
        assertFalse(PlotLayout.fromBlocks(0, 0, -64).fitsHeight(-64, 319));
        assertTrue(PlotLayout.fromBlocks(0, 0, -63).fitsHeight(-64, 319));
    }

    @Test
    void aNegativeIndexIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> layout.origin(-1));
    }
    // ---- layout version 2 (0.1.0-alpha.2) ---------------------------------------------------------------------

    private final PlotLayout v2 = PlotLayout.fromBlocks(PlotLayout.V2, 20_000_000, 20_000_000, 200);

    @Test
    void secondLayoutPlotsHoldTheHardCaps() {
        assertEquals(128, PlotLayout.width(PlotLayout.V2));
        assertEquals(96, PlotLayout.height(PlotLayout.V2));
        assertEquals(16, PlotLayout.width(PlotLayout.V1));
        assertEquals(16, PlotLayout.height(PlotLayout.V1));
        // A 128-block plot fits its 10-chunk cell with a chunk of margin on each side, and cells keep a gap.
        assertTrue(PlotLayout.V2_CELL_CHUNKS * 16 >= PlotLayout.V2_PLOT_WIDTH + 2 * 16);
        assertTrue(PlotLayout.V2_STRIDE_CHUNKS > PlotLayout.V2_CELL_CHUNKS);
    }

    @Test
    void secondLayoutPlotsNeverShareAChunkWithEachOtherOrTheFirstLayout() {
        Set<Long> used = new HashSet<>();
        for (int index : new int[] {0, 1, 2, 63, 64, 65, 200}) {
            Cell o = v2.origin(index);
            int[] chunks = PlotLayout.hullChunks(o, new Cell(PlotLayout.V2_PLOT_WIDTH, 1, PlotLayout.V2_PLOT_WIDTH));
            assertEquals(2 * 8 * 8, chunks.length, "a full plot is eight chunks square");
            for (int i = 0; i < chunks.length; i += 2) {
                assertTrue(used.add(((long) chunks[i] << 32) ^ (chunks[i + 1] & 0xffffffffL)),
                        "plot " + index + " shares a chunk");
            }
        }
        for (int index = 0; index < 64 * 8; index++) {
            int cx = layout.centreChunkX(index);
            int cz = layout.centreChunkZ(index);
            assertFalse(used.contains(((long) cx << 32) ^ (cz & 0xffffffffL)), "a first-layout plot is reused");
        }
    }

    @Test
    void theHullChunksCoverExactlyTheHull() {
        assertEquals(2, PlotLayout.hullChunks(new Cell(0, 0, 0), new Cell(16, 1, 16)).length);
        assertEquals(2 * 2, PlotLayout.hullChunks(new Cell(0, 0, 0), new Cell(17, 1, 16)).length);
        assertEquals(2 * 2 * 2, PlotLayout.hullChunks(new Cell(-1, 0, -1), new Cell(2, 1, 2)).length);
        int[] coaster = PlotLayout.hullChunks(new Cell(32, 0, 48), new Cell(21, 9, 7));
        assertEquals(4, coaster.length);
        assertEquals(2, coaster[0]);
        assertEquals(3, coaster[1]);
        assertEquals(3, coaster[2]);
    }

    @Test
    void anUnknownLayoutIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> PlotLayout.fromBlocks(3, 0, 0, 0));
    }

    @Test
    void aTallHullMustFitTheBuildHeight() {
        assertTrue(v2.fitsHeight(-64, 319, 96));
        assertFalse(PlotLayout.fromBlocks(PlotLayout.V2, 0, 0, 250).fitsHeight(-64, 319, 96));
    }
}
