package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.registry.ModTags;
import za.co.neroland.neroships.server.LiftDrives;

/**
 * The Lift Drive: holds a ship in the air while it has energy. Fuel in the hand is burned into it; any other use tells
 * its charge and what it lifts. How a ship flies on it is {@code server.ShipFlight}'s.
 */
public class LiftDriveBlock extends FittingBlock implements EntityBlock {

    public LiftDriveBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LiftDriveBlockEntity(pos, state);
    }

    private static void feed(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            LiftDrives.feed(serverLevel, pos, serverPlayer, stack);
        }
    }

    private static void read(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            LiftDrives.read(serverLevel, pos, serverPlayer);
        }
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModTags.LIFT_FUEL)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        feed(level, pos, player, stack);
        return InteractionResult.SUCCESS;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModTags.LIFT_FUEL)) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        feed(level, pos, player, stack);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand; a held block is placed instead.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModTags.LIFT_FUEL)) {
            feed(level, pos, player, stack);
        } else if (stack.isEmpty()) {
            read(level, pos, player);
        } else {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        read(level, pos, player);
        return InteractionResult.SUCCESS;
    }
    //?}
}
