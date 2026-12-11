package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.registry.ContentTable;

/** The Pennant: a narrow flag hung on the side of a block, walked through; a dye recolours it. */
public class PennantBlock extends FittingBlock {

    public PennantBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    protected BlockState defaults(BlockState state) {
        return state.setValue(Dyes.COLOR, DyeColor.WHITE);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(Dyes.COLOR);
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = Dyes.of(stack);
        if (colour == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            Dyes.apply(state, level, pos, player, stack, colour);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DyeColor colour = Dyes.of(stack);
        if (colour == null) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            Dyes.apply(state, level, pos, player, stack, colour);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        DyeColor colour = Dyes.of(stack);
        if (colour == null) {
            return super.use(state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            Dyes.apply(state, level, pos, player, stack, colour);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}
}
