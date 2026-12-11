package za.co.neroland.neroships.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.registry.ContentTable;

/** The Gangway: a thin cleated walkway, laid along the way the placer looks. */
public class GangwayBlock extends Block implements SimpleWaterloggedBlock {

    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS =
            BlockStateProperties.HORIZONTAL_AXIS;

    private final Map<Direction.Axis, VoxelShape> shapes;

    public GangwayBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(Waterlog.prime(properties, row.waterloggable()));
        Waterlog.consume();
        this.shapes = ShipShapes.horizontalAxis(row.shape());
        BlockState state = stateDefinition.any().setValue(AXIS, Direction.Axis.Z);
        if (Waterlog.has(state)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
        if (Waterlog.pending()) {
            builder.add(BlockStateProperties.WATERLOGGED);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Waterlog.place(defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis()), context);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS,
                    state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            default -> state;
        };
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
        return shapes.get(state.getValue(AXIS));
    }
}
