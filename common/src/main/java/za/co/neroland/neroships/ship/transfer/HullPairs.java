package za.co.neroland.neroships.ship.transfer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.hull.Cell;

/** Blocks made of two halves (doors, tall plants, beds): a hull takes both or neither. */
public final class HullPairs {

    private HullPairs() {
    }

    /** The cell of the other half of the block at {@code cell}, or null when it has none. */
    public static Cell partner(BlockGetter level, Cell cell) {
        BlockPos pos = ShipBlocks.pos(cell);
        BlockState state = level.getBlockState(pos);
        BlockPos other = null;
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            other = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above()
                    : pos.below();
        } else if (state.hasProperty(BlockStateProperties.BED_PART)
                && state.hasProperty(BedBlock.FACING)) {
            Direction facing = state.getValue(BedBlock.FACING);
            other = pos.relative(state.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT ? facing
                    : facing.getOpposite());
        }
        return other == null || !level.getBlockState(other).is(state.getBlock()) ? null : ShipBlocks.cell(other);
    }

    /** The cell and, when it is half of a pair, its other half. */
    public static Set<Cell> with(BlockGetter level, Cell cell) {
        Set<Cell> both = new LinkedHashSet<>();
        both.add(cell);
        Cell other = partner(level, cell);
        if (other != null) {
            both.add(other);
        }
        return both;
    }

    /** The cells of {@code hull} whose other half is not in it. */
    public static List<Cell> split(BlockGetter level, Collection<Cell> hull) {
        Set<Cell> all = new HashSet<>(hull);
        List<Cell> out = new ArrayList<>();
        for (Cell c : hull) {
            Cell other = partner(level, c);
            if (other != null && !all.contains(other)) {
                out.add(c);
            }
        }
        return out;
    }
}
