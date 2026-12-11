package za.co.neroland.neroships.ship.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.transfer.BlockMoves;

/**
 * Loading and preparing a ship's plot. Every chunk a ship's hull is stored in carries a vanilla forced ticket while the
 * ship is afloat (saved with the world, so it survives a restart); the chunks around them are loaded through those
 * tickets as border chunks. Nothing here logs a position.
 */
public final class PlotChunks {

    /** A launch needing at most this many chunks loads them at once; a larger one waits for its tickets. */
    public static final int LOAD_NOW_CHUNKS = 4;

    private PlotChunks() {
    }

    /**
     * Forces every chunk of {@code chunks} (packed {@code (x, z)} pairs, see {@link PlotLayout#hullChunks}); with
     * {@code now}, loads (generating if needed) each of them and the ring around them before returning.
     */
    public static void force(ServerLevel level, int[] chunks, boolean now) {
        for (int i = 0; i + 1 < chunks.length; i += 2) {
            level.setChunkForced(chunks[i], chunks[i + 1], true);
        }
        if (now) {
            for (int i = 0; i + 1 < chunks.length; i += 2) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        level.getChunk(chunks[i] + dx, chunks[i + 1] + dz);
                    }
                }
            }
        }
    }

    /** Whether every chunk of {@code chunks} is loaded (never loads one). */
    public static boolean loaded(ServerLevel level, int[] chunks) {
        for (int i = 0; i + 1 < chunks.length; i += 2) {
            if (level.getChunkSource().getChunkNow(chunks[i], chunks[i + 1]) == null) {
                return false;
            }
        }
        return true;
    }

    /** Drops the forced tickets on {@code chunks}. */
    public static void unforce(ServerLevel level, int[] chunks) {
        for (int i = 0; i + 1 < chunks.length; i += 2) {
            level.setChunkForced(chunks[i], chunks[i + 1], false);
        }
    }

    /** The chunks of a ship's plot. */
    public static int[] chunksOf(ShipRecord ship) {
        return PlotLayout.hullChunks(ship.plotOrigin(), ship.size());
    }

    /** Loads a ship's plot chunks now and forces them. */
    public static void claim(ServerLevel level, ShipRecord ship) {
        force(level, chunksOf(ship), true);
    }

    /** Forces a ship's plot chunks without loading them now (they load over the next ticks). */
    public static void hold(ServerLevel level, ShipRecord ship) {
        force(level, chunksOf(ship), false);
    }

    /** Drops the forced tickets on a ship's plot. */
    public static void release(ServerLevel level, ShipRecord ship) {
        unforce(level, chunksOf(ship));
    }

    /**
     * Clears a plot's volume to air before a hull of {@code size} is written there: the hull's box plus a one-block
     * margin. Generated land or trees in the band are removed without drops and without neighbour updates (the band
     * is reserved for ships; nothing there is anyone's build). Returns how many blocks were cleared.
     */
    public static int clear(ServerLevel level, Cell origin, Cell size) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int cleared = 0;
        for (int x = -1; x <= size.x(); x++) {
            for (int z = -1; z <= size.z(); z++) {
                for (int y = -1; y <= size.y(); y++) {
                    p.set(origin.x() + x, origin.y() + y, origin.z() + z);
                    if (!level.getBlockState(p).isAir()) {
                        BlockMoves.remove(level, p.immutable(), air);
                        cleared++;
                    }
                }
            }
        }
        return cleared;
    }
}
