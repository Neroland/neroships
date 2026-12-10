package za.co.neroland.neroships.ship.storage;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * Where ship plots are. Plots sit in a far band of the same dimension as the ship, on a grid of cells three chunks
 * by three chunks with one chunk of gap between cells (a stride of four chunks). A hull (at most 16 blocks wide) is
 * stored in the centre chunk of its cell, from {@code baseY} upwards; the ring of chunks around it is the cell's
 * buffer, so nothing in one plot touches another or the generated land beside it. Plots fill row by row,
 * {@link #COLUMNS} cells to a row. Pure.
 *
 * @param originChunkX chunk X of the first cell's corner
 * @param originChunkZ chunk Z of the first cell's corner
 * @param baseY        lowest Y of every stored hull
 */
public record PlotLayout(int originChunkX, int originChunkZ, int baseY) {

    /** A plot cell is three chunks wide. */
    public static final int CELL_CHUNKS = 3;
    /** Chunks from one cell's corner to the next one's: three for the cell and one of gap. */
    public static final int STRIDE_CHUNKS = 4;
    /** Cells per row. */
    public static final int COLUMNS = 64;
    /** The tallest stored hull, in blocks; the plot volume cleared before a launch is this plus a one-block margin. */
    public static final int PLOT_HEIGHT = 16;
    /** The widest stored hull, in blocks: one chunk. */
    public static final int PLOT_WIDTH = 16;

    /** A layout from block coordinates (as configured) rounded down to whole chunks. */
    public static PlotLayout fromBlocks(int originX, int originZ, int baseY) {
        return new PlotLayout(Math.floorDiv(originX, 16), Math.floorDiv(originZ, 16), baseY);
    }

    /** Chunk X of the centre chunk of plot {@code index}. */
    public int centreChunkX(int index) {
        checkIndex(index);
        return originChunkX + (index % COLUMNS) * STRIDE_CHUNKS + 1;
    }

    /** Chunk Z of the centre chunk of plot {@code index}. */
    public int centreChunkZ(int index) {
        checkIndex(index);
        return originChunkZ + (index / COLUMNS) * STRIDE_CHUNKS + 1;
    }

    /** The world cell of plot {@code index}'s origin: the north-west bottom corner of its centre chunk at {@code baseY}. */
    public Cell origin(int index) {
        return new Cell(centreChunkX(index) * 16, baseY, centreChunkZ(index) * 16);
    }

    /** Whether a plot at this layout's base Y fits inside a dimension's build height (with a one-block margin). */
    public boolean fitsHeight(int minY, int maxYInclusive) {
        return baseY - 1 >= minY && baseY + PLOT_HEIGHT <= maxYInclusive;
    }

    private static void checkIndex(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("plot index must not be negative");
        }
    }
}
