package za.co.neroland.neroships.ship.transfer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.ship.hull.HullProbe;

/**
 * The world side of {@link HullProbe}: air, liquids (water and lava without a solid block) and unbreakable blocks are
 * outside a hull; everything else is hull. A cell in an unloaded chunk or outside the build height stops the scan.
 */
public final class LevelHullProbe implements HullProbe {

    private final ServerLevel level;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    public LevelHullProbe(ServerLevel level) {
        this.level = level;
    }

    @Override
    public Kind at(int x, int y, int z) {
        cursor.set(x, y, z);
        if (level.isOutsideBuildHeight(y)) {
            return Kind.OUTSIDE;
        }
        if (!level.isLoaded(cursor)) {
            return Kind.UNLOADED;
        }
        BlockState state = level.getBlockState(cursor);
        return isOutside(state, state.getDestroySpeed(level, cursor)) ? Kind.OUTSIDE : Kind.HULL;
    }

    /** Whether a block state is outside every hull (air, a liquid, or unbreakable). */
    public static boolean isOutside(BlockState state, float destroySpeed) {
        return state.isAir() || state.liquid() || destroySpeed < 0;
    }
}
