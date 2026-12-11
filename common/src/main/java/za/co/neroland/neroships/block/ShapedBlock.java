package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.registry.ContentTable;

/** A shaped block with no facing (the {@code plain} archetype: bollard, post, flagpole, marker, ...). */
public class ShapedBlock extends Block implements SimpleWaterloggedBlock {

    private final ContentTable.Row row;
    private final VoxelShape shape;

    public ShapedBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(Waterlog.prime(properties, row.waterloggable()));
        Waterlog.consume();
        this.row = row;
        this.shape = ShipShapes.of(row.shape());
        BlockState state = stateDefinition.any();
        if (Waterlog.has(state)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        registerDefaultState(defaults(state));
    }

    public ContentTable.Row row() {
        return row;
    }

    protected BlockState defaults(BlockState state) {
        return state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        if (Waterlog.pending()) {
            builder.add(BlockStateProperties.WATERLOGGED);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Waterlog.place(defaultBlockState(), context);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        Waterlog.tick(state, level, ticks, pos);
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        FluidState water = Waterlog.fluid(state);
        return water != null ? water : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
