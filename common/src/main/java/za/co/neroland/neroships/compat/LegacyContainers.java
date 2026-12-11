package za.co.neroland.neroships.compat;

// Before 1.20.3 Containers has no dropContentsOnDestroy; on those lines the build points its calls here (see the
// renames in stonecutter.gradle.kts). Same rule as 1.20.3's: when a container block is replaced by another block, its
// contents drop and comparators next to it update. Compiled only below 1.20.3.
//? if <1.20.3 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class LegacyContainers {

    private LegacyContainers() {
    }

    public static void dropContentsOnDestroy(BlockState state, BlockState newState, Level level, BlockPos pos) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof Container container) {
            Containers.dropContents(level, pos, container);
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }
}
*///?}
