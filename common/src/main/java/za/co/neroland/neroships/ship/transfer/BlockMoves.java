package za.co.neroland.neroships.ship.transfer;

import java.util.Collection;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block writes a transfer is made of. Every write uses {@link #MOVE_FLAGS}: clients are told, but no neighbour
 * is updated, no shape is recomputed, nothing drops, no block entity side effect runs (a container never spills) and
 * no {@code onPlace} reaction fires. Neighbours are updated once, by {@link #settle}, after the last block has moved.
 */
public final class BlockMoves {

    /** {@code UPDATE_CLIENTS} plus every "skip" flag: known shape, suppress drops, skip block-entity side effects, skip onPlace. */
    //? if >=1.21.5 {
    public static final int MOVE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
    //?} else {
    /*// Before 1.21.5 there are no skip-onPlace or skip-block-entity flags: the move is marked as a piston move, so
    // blocks that react to being placed or removed treat it as one; containers are already emptied.
    public static final int MOVE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
            | Block.UPDATE_MOVE_BY_PISTON;
    *///?}

    private BlockMoves() {
    }

    /** Empties a container at {@code pos}, if any, so nothing it holds can be dropped or duplicated by a removal. */
    public static void emptyContainer(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof Clearable clearable) {
            clearable.clearContent();
        }
    }

    /** Replaces whatever is at {@code pos} with {@code replacement} (air or a liquid), emptying any container first. */
    public static void remove(ServerLevel level, BlockPos pos, BlockState replacement) {
        emptyContainer(level, pos);
        level.removeBlockEntity(pos);
        level.setBlock(pos, replacement, MOVE_FLAGS);
    }

    /** Writes a block state and, when given, its block entity's full data at {@code pos}. */
    public static void place(ServerLevel level, BlockPos pos, BlockState state, CompoundTag blockEntity) {
        emptyContainer(level, pos);
        if (!level.getBlockState(pos).is(state.getBlock())) {
            level.removeBlockEntity(pos);
        }
        level.setBlock(pos, state, MOVE_FLAGS);
        if (blockEntity != null) {
            BlockEntity loaded = BlockEntity.loadStatic(pos, state, blockEntity.copy(), level.registryAccess());
            if (loaded != null) {
                level.setBlockEntity(loaded);
            }
        }
    }

    /** A saved block state read back against this level's block registry. */
    public static BlockState readState(ServerLevel level, CompoundTag tag) {
        return NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), tag);
    }

    /** A block entity's full data (id and contents), or {@code null} when the block has none. */
    public static CompoundTag saveBlockEntity(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be == null ? null : be.saveWithFullMetadata(level.registryAccess());
    }

    /**
     * Sends the neighbour updates the moves held back, once per changed cell: neighbours are told the cell changed,
     * neighbours' shapes are recomputed against it, and the cell itself re-checks its neighbours (so a liquid left
     * where a hull was starts to flow).
     */
    public static void settle(ServerLevel level, Collection<BlockPos> changed) {
        for (BlockPos pos : changed) {
            BlockState state = level.getBlockState(pos);
            level.updateNeighborsAt(pos, state.getBlock());
            state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
            //? if >=1.21.2 {
            level.neighborChanged(pos, state.getBlock(), null);
            //?} else {
            /*// Before 1.21.2 the update names the cell it came from; the cell itself is that source here.
            level.neighborChanged(pos, state.getBlock(), pos);
            *///?}
        }
    }
}
