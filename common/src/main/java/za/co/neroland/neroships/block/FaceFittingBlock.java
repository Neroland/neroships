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
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * A fitting that lies on a floor, hangs on a wall or under a ceiling, like a button: the Anchor, the Life Ring and the
 * Ship's Plaque. It needs the block it is attached to and has no collision.
 */
public class FaceFittingBlock extends FaceAttachedHorizontalDirectionalBlock implements SimpleWaterloggedBlock {

    private final ContentTable.Row row;
    private final Map<AttachFace, Map<Direction, VoxelShape>> shapes;

    public FaceFittingBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(Waterlog.prime(properties, row.waterloggable()));
        Waterlog.consume();
        this.row = row;
        this.shapes = ShipShapes.attached(row.shape());
        BlockState state = stateDefinition.any().setValue(FACE, AttachFace.FLOOR).setValue(FACING, Direction.NORTH);
        if (Waterlog.has(state)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        registerDefaultState(state);
    }

    // Up to 26.2 every block declares a codec (abstract on this supertype); 26.3 dropped block codecs. A content block
    // is built from its table row, so its codec only hands back this block.
    //? if >=1.20.3 <26.3 {
    /*@Override
    protected com.mojang.serialization.MapCodec<? extends FaceFittingBlock> codec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }
    *///?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING);
        if (Waterlog.pending()) {
            builder.add(BlockStateProperties.WATERLOGGED);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Waterlog.place(super.getStateForPlacement(context), context);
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
        return shapes.get(state.getValue(FACE)).get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return row.has("no_collision") ? Shapes.empty() : getShape(state, level, pos, context);
    }
}
