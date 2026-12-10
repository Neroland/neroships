package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.ship.motion.MoveProbe;
import za.co.neroland.neroships.ship.pose.Box3;

/**
 * {@link MoveProbe} over a server level. Reads only chunks that are already loaded ({@code getChunkNow}), so testing
 * a move never loads or generates one; a block outside the build height is empty and dry.
 */
final class LevelMoveProbe implements MoveProbe {

    private final ServerLevel level;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private long lastKey = Long.MIN_VALUE;
    private LevelChunk lastChunk;

    LevelMoveProbe(ServerLevel level) {
        this.level = level;
    }

    private LevelChunk chunk(int x, int z) {
        int cx = x >> 4;
        int cz = z >> 4;
        long key = ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
        if (key != lastKey) {
            lastKey = key;
            lastChunk = level.getChunkSource().getChunkNow(cx, cz);
        }
        return lastChunk;
    }

    private BlockState state(int x, int y, int z) {
        LevelChunk chunk = chunk(x, z);
        if (chunk == null || level.isOutsideBuildHeight(y)) {
            return null;
        }
        return chunk.getBlockState(cursor.set(x, y, z));
    }

    @Override
    public boolean loaded(int x, int z) {
        return chunk(x, z) != null;
    }

    @Override
    public List<Box3> collision(int x, int y, int z) {
        BlockState state = state(x, y, z);
        if (state == null || state.isAir()) {
            return List.of();
        }
        VoxelShape shape = state.getCollisionShape(level, cursor.set(x, y, z));
        if (shape.isEmpty()) {
            return List.of();
        }
        List<Box3> boxes = new ArrayList<>();
        for (AABB box : shape.toAabbs()) {
            boxes.add(new Box3(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ));
        }
        return boxes;
    }

    @Override
    public boolean water(int x, int y, int z) {
        BlockState state = state(x, y, z);
        return state != null && state.getFluidState().is(FluidTags.WATER);
    }
}
