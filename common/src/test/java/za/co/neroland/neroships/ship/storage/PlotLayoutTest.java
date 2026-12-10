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
}
