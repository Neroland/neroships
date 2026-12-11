package za.co.neroland.neroships.ship.storage;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * Where ship plots are. Plots sit in a far band of the same dimension as the ship, on a grid of cells, {@link #COLUMNS}
 * cells to a row, filled row by row. Each cell is a ring of buffer chunks around the chunks a hull is stored in, from
 * {@code baseY} upwards, so nothing in one plot touches another or the generated land beside it. Pure.
 *
 * <p>Two layouts exist, and a ship keeps the one it was launched into:
 * <ul>
 *   <li>{@link #V1} (0.1.0-alpha.1): cells three chunks by three with one chunk of gap (a stride of four); the
 *       hull, at most 16 blocks wide and tall, in the centre chunk.</li>
 *   <li>{@link #V2} (since 0.1.0-alpha.2): cells ten chunks by ten with one chunk of gap (a stride of eleven); the hull,
 *       at most {@value #V2_PLOT_WIDTH} blocks wide and {@value #V2_PLOT_HEIGHT} tall, in the inner eight by eight
 *       chunks. Its rows start {@value #V2_REGION_OFFSET_CHUNKS} chunks south of the configured origin, so they never
 *       meet the first layout's plots.</li>
 * </ul>
 *
 * @param version      {@link #V1} or {@link #V2}
 * @param originChunkX chunk X of the first cell's corner (as configured)
 * @param originChunkZ chunk Z of the first cell's corner (as configured)
 * @param baseY        lowest Y of every stored hull
 */
public record PlotLayout(int version, int originChunkX, int originChunkZ, int baseY) {

    public static final int V1 = 1;
    public static final int V2 = 2;
    /** The layout new launches use. */
    public static final int CURRENT = V2;

    /** A first-layout plot cell is three chunks wide. */
    public static final int CELL_CHUNKS = 3;
    /** First layout: chunks from one cell's corner to the next one's: three for the cell and one of gap. */
    public static final int STRIDE_CHUNKS = 4;
    /** Cells per row (both layouts). */
    public static final int COLUMNS = 64;
    /** First layout: the tallest stored hull, in blocks. */
    public static final int PLOT_HEIGHT = 16;
    /** First layout: the widest stored hull, in blocks: one chunk. */
    public static final int PLOT_WIDTH = 16;

    /** Second layout: a cell is ten chunks wide (eight for the hull, one of buffer on each side). */
    public static final int V2_CELL_CHUNKS = 10;
    /** Second layout: chunks from one cell's corner to the next one's. */
    public static final int V2_STRIDE_CHUNKS = 11;
    /** Second layout: the widest stored hull, in blocks (the hard cap on a ship's span). */
    public static final int V2_PLOT_WIDTH = 128;
    /** Second layout: the tallest stored hull, in blocks (the hard cap on a ship's height). */
    public static final int V2_PLOT_HEIGHT = 96;
    /** Second layout: how far south of the configured origin its rows start, in chunks. */
    public static final int V2_REGION_OFFSET_CHUNKS = 4096;

    public PlotLayout {
        if (version != V1 && version != V2) {
            throw new IllegalArgumentException("unknown plot layout " + version);
        }
    }

    /** A first-layout plot grid (as every ship launched before 0.1.0-alpha.2). */
    public PlotLayout(int originChunkX, int originChunkZ, int baseY) {
        this(V1, originChunkX, originChunkZ, baseY);
    }

    /** A first-layout plot grid from block coordinates (as configured) rounded down to whole chunks. */
    public static PlotLayout fromBlocks(int originX, int originZ, int baseY) {
        return fromBlocks(V1, originX, originZ, baseY);
    }

    /** A plot grid of {@code version} from block coordinates (as configured) rounded down to whole chunks. */
    public static PlotLayout fromBlocks(int version, int originX, int originZ, int baseY) {
        return new PlotLayout(version, Math.floorDiv(originX, 16), Math.floorDiv(originZ, 16), baseY);
    }

    /** The widest hull a plot of {@code version} holds, in blocks. */
    public static int width(int version) {
        return version == V2 ? V2_PLOT_WIDTH : PLOT_WIDTH;
    }

    /** The tallest hull a plot of {@code version} holds, in blocks. */
    public static int height(int version) {
        return version == V2 ? V2_PLOT_HEIGHT : PLOT_HEIGHT;
    }

    private int stride() {
        return version == V2 ? V2_STRIDE_CHUNKS : STRIDE_CHUNKS;
    }

    private int regionOffset() {
        return version == V2 ? V2_REGION_OFFSET_CHUNKS : 0;
    }

    /** Chunk X of the first (north-west) chunk a hull in plot {@code index} is stored in. */
    public int hullChunkX(int index) {
        checkIndex(index);
        return originChunkX + (index % COLUMNS) * stride() + 1;
    }

    /** Chunk Z of the first (north-west) chunk a hull in plot {@code index} is stored in. */
    public int hullChunkZ(int index) {
        checkIndex(index);
        return originChunkZ + regionOffset() + (index / COLUMNS) * stride() + 1;
    }

    /** First layout: chunk X of the centre chunk of plot {@code index} (its hull chunk). */
    public int centreChunkX(int index) {
        return hullChunkX(index);
    }

    /** First layout: chunk Z of the centre chunk of plot {@code index} (its hull chunk). */
    public int centreChunkZ(int index) {
        return hullChunkZ(index);
    }

    /** The world cell of plot {@code index}'s origin: the north-west corner of its first hull chunk at {@code baseY}. */
    public Cell origin(int index) {
        return new Cell(hullChunkX(index) * 16, baseY, hullChunkZ(index) * 16);
    }

    /** Whether a plot at this layout's base Y fits inside a dimension's build height (with a one-block margin). */
    public boolean fitsHeight(int minY, int maxYInclusive) {
        return fitsHeight(minY, maxYInclusive, height(version));
    }

    /** Whether a hull {@code hullHeight} blocks tall fits at this layout's base Y (with a one-block margin). */
    public boolean fitsHeight(int minY, int maxYInclusive, int hullHeight) {
        return baseY - 1 >= minY && baseY + hullHeight <= maxYInclusive;
    }

    /**
     * The chunks a hull of {@code size} stored at {@code origin} occupies, as packed {@code (x, z)} pairs: every chunk
     * from the origin's to the far corner's.
     */
    public static int[] hullChunks(Cell origin, Cell size) {
        int x0 = Math.floorDiv(origin.x(), 16);
        int z0 = Math.floorDiv(origin.z(), 16);
        int x1 = Math.floorDiv(origin.x() + Math.max(1, size.x()) - 1, 16);
        int z1 = Math.floorDiv(origin.z() + Math.max(1, size.z()) - 1, 16);
        int[] out = new int[(x1 - x0 + 1) * (z1 - z0 + 1) * 2];
        int i = 0;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                out[i++] = cx;
                out[i++] = cz;
            }
        }
        return out;
    }

    private static void checkIndex(int index) {
        if (index < 0) {
            throw new IllegalArgumentException("plot index must not be negative");
        }
    }
}
