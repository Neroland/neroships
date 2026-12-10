package za.co.neroland.neroships.ship.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.transfer.BlockMoves;

/**
 * Loading and preparing a ship's plot. The plot's centre chunk, where the hull is stored, carries a vanilla forced
 * ticket while the ship is afloat (saved with the world, so it survives a restart); the ring of chunks around it is
 * loaded through that ticket as border chunks. Nothing here logs a position.
 */
public final class PlotChunks {

    private PlotChunks() {
    }

    /** Loads (generating if needed) the plot's three-by-three chunk cell now and forces its centre chunk. */
    public static void claim(ServerLevel level, int centreChunkX, int centreChunkZ) {
        level.setChunkForced(centreChunkX, centreChunkZ, true);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(centreChunkX + dx, centreChunkZ + dz);
            }
        }
    }

    /** {@link #claim} for a ship's own plot. */
    public static void claim(ServerLevel level, ShipRecord ship) {
        claim(level, Math.floorDiv(ship.plotOrigin().x(), 16), Math.floorDiv(ship.plotOrigin().z(), 16));
    }

    /** Drops the forced ticket on a ship's plot. */
    public static void release(ServerLevel level, ShipRecord ship) {
        level.setChunkForced(Math.floorDiv(ship.plotOrigin().x(), 16), Math.floorDiv(ship.plotOrigin().z(), 16),
                false);
    }

    /**
     * Clears a plot's volume to air before a hull is written there: the full 16 by 16 by 16 hull box plus a one-block
     * margin. Generated land or trees in the band are removed without drops and without neighbour updates (the band
     * is reserved for ships; nothing there is anyone's build).
     */
    public static void clear(ServerLevel level, Cell origin) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -1; x <= PlotLayout.PLOT_WIDTH; x++) {
            for (int y = -1; y <= PlotLayout.PLOT_HEIGHT; y++) {
                for (int z = -1; z <= PlotLayout.PLOT_WIDTH; z++) {
                    p.set(origin.x() + x, origin.y() + y, origin.z() + z);
                    if (!level.getBlockState(p).isAir()) {
                        BlockMoves.remove(level, p.immutable(), air);
                    }
                }
            }
        }
    }
}
