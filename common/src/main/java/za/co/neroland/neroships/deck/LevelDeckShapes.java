package za.co.neroland.neroships.deck;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.ship.deck.DeckShapes;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;

/**
 * {@link DeckShapes} over a ship's plot in a level: the plot is a real chunk on the server (held loaded) and on every
 * client that tracks the ship. Reads only a chunk that is already there and never loads one; a missing chunk reads as
 * an empty ship. Collision shapes come from the given context, as vanilla's block collisions do.
 */
public final class LevelDeckShapes implements DeckShapes {

    private static final List<Box3> FULL = List.of(new Box3(0, 0, 0, 1, 1, 1));

    private final Level level;
    private final Cell plotOrigin;
    private final CollisionContext context;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private long lastKey = Long.MIN_VALUE;
    private LevelChunk lastChunk;

    public LevelDeckShapes(Level level, Cell plotOrigin, CollisionContext context) {
        this.level = level;
        this.plotOrigin = plotOrigin;
        this.context = context;
    }

    @Override
    public List<Box3> collision(int x, int y, int z) {
        int wx = plotOrigin.x() + x;
        int wy = plotOrigin.y() + y;
        int wz = plotOrigin.z() + z;
        LevelChunk chunk = chunk(wx >> 4, wz >> 4);
        if (chunk == null || level.isOutsideBuildHeight(wy)) {
            return List.of();
        }
        cursor.set(wx, wy, wz);
        BlockState state = chunk.getBlockState(cursor);
        if (state.isAir()) {
            return List.of();
        }
        //? if >=1.21.2 {
        VoxelShape shape = context.getCollisionShape(state, level, cursor);
        //?} else {
        /*VoxelShape shape = state.getCollisionShape(level, cursor, context);
        *///?}
        if (shape.isEmpty()) {
            return List.of();
        }
        if (shape == Shapes.block()) {
            return FULL;
        }
        List<AABB> boxes = shape.toAabbs();
        List<Box3> out = new ArrayList<>(boxes.size());
        for (AABB b : boxes) {
            out.add(new Box3(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ));
        }
        return out;
    }

    private LevelChunk chunk(int cx, int cz) {
        long key = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        if (key != lastKey) {
            lastKey = key;
            lastChunk = level.getChunkSource().getChunk(cx, cz, false);
        }
        return lastChunk;
    }
}
