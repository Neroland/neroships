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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * A shaped block with a horizontal facing, placed by its row's facing rule: {@code bow} (the way the placer looks),
 * {@code player} (its front toward the placer) or {@code wall} (out from the clicked side, held up by the block
 * behind it). Waterlogged when its row says so. Subclasses add a use.
 */
public class FittingBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {

    private final ContentTable.Row row;
    private final Map<Direction, VoxelShape> shapes;

    public FittingBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(Waterlog.prime(properties, row.waterloggable()));
        Waterlog.consume();
        this.row = row;
        this.shapes = ShipShapes.horizontal(row.shape());
        BlockState state = stateDefinition.any().setValue(FACING, Direction.NORTH);
        if (Waterlog.has(state)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        registerDefaultState(defaults(state));
    }

    // From 1.20.3 up to 26.2 every block declares a codec (abstract on this supertype); 26.3 dropped block codecs. A
    // content block is built from its table row, so its codec only hands back this block.
    //? if >=1.20.3 <26.3 {
    /*@Override
    protected com.mojang.serialization.MapCodec<? extends FittingBlock> codec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }
    *///?}

    /** The row this block was registered from. */
    public ContentTable.Row row() {
        return row;
    }

    /** Subclasses set their own properties' defaults. */
    protected BlockState defaults(BlockState state) {
        return state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        if (Waterlog.pending()) {
            builder.add(BlockStateProperties.WATERLOGGED);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing;
        String rule = row.facingRule();
        if ("wall".equals(rule)) {
            Direction clicked = context.getClickedFace();
            if (clicked.getAxis().isVertical()) {
                return null;
            }
            facing = clicked;
        } else if ("player".equals(rule)) {
            facing = context.getHorizontalDirection().getOpposite();
        } else {
            facing = context.getHorizontalDirection();
        }
        BlockState state = defaultBlockState().setValue(FACING, facing);
        if (needsSupport() && !state.canSurvive(context.getLevel(), context.getClickedPos())) {
            return null;
        }
        return Waterlog.place(state, context);
    }

    /** Wall fittings hang on the block behind them (the model's south side). */
    protected boolean needsSupport() {
        return row.has("needs_support");
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!needsSupport()) {
            return true;
        }
        Direction behind = state.getValue(FACING).getOpposite();
        return level.getBlockState(pos.relative(behind)).isFaceSturdy(level, pos.relative(behind), behind.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        Waterlog.tick(state, level, ticks, pos);
        if (needsSupport() && direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        FluidState water = Waterlog.fluid(state);
        return water != null ? water : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return row.has("no_collision") ? Shapes.empty() : shapes.get(state.getValue(FACING));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
