package za.co.neroland.neroships.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Sail: a canvas panel set across the way the placer looks. A dye recolours it; an empty hand or shears furl or
 * unfurl it, together with the sail blocks above and below it in the same plane (up to {@link #MAX_COLUMN}). Sails are
 * decoration: they do not drive the ship.
 */
public class SailBlock extends Block {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty FURLED = BooleanProperty.create("furled");
    public static final int MAX_COLUMN = 16;

    private final Map<Direction.Axis, VoxelShape> shapes;

    public SailBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties);
        this.shapes = ShipShapes.horizontalAxis(row.shape());
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(FURLED, false)
                .setValue(Dyes.COLOR, DyeColor.WHITE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, FURLED, Dyes.COLOR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS,
                    state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            default -> state;
        };
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = Dyes.of(stack);
        if (colour != null) {
            if (!level.isClientSide()) {
                Dyes.apply(state, level, pos, player, stack, colour);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.SHEARS)) {
            if (!level.isClientSide()) {
                furl(state, level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = Dyes.of(stack);
        if (colour != null) {
            if (!level.isClientSide()) {
                Dyes.apply(state, level, pos, player, stack, colour);
            }
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Items.SHEARS)) {
            if (!level.isClientSide()) {
                furl(state, level, pos);
            }
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand: a dye colours the sail, anything else
    // (shears included) furls or unfurls it.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        DyeColor colour = Dyes.of(stack);
        if (colour != null) {
            if (!level.isClientSide()) {
                Dyes.apply(state, level, pos, player, stack, colour);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            furl(state, level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide()) {
            furl(state, level, pos);
        }
        return InteractionResult.SUCCESS;
    }
    //?}

    /** Furls or unfurls the sail at {@code pos} and its column (server side). */
    public static void furl(BlockState state, Level level, BlockPos pos) {
        boolean furled = !state.getValue(FURLED);
        Direction.Axis axis = state.getValue(AXIS);
        set(level, pos, state, furled);
        for (Direction step : new Direction[] {Direction.UP, Direction.DOWN}) {
            BlockPos at = pos;
            for (int i = 0; i < MAX_COLUMN; i++) {
                at = at.relative(step);
                BlockState other = level.getBlockState(at);
                if (!(other.getBlock() instanceof SailBlock) || other.getValue(AXIS) != axis) {
                    break;
                }
                set(level, at, other, furled);
            }
        }
        level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 1.0F, furled ? 0.8F : 1.1F);
    }

    private static void set(Level level, BlockPos pos, BlockState state, boolean furled) {
        if (state.getValue(FURLED) != furled) {
            level.setBlock(pos, state.setValue(FURLED, furled), Block.UPDATE_ALL);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(AXIS));
    }
}
