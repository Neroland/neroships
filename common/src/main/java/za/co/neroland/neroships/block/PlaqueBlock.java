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

/**
 * The Ship Plaque: a brass name plate on a wall, deck or ceiling. Aboard an afloat ship it shows the ship's name;
 * elsewhere it carries its own line ({@link NameplateBlockEntity}, {@link Nameplates}).
 */
public class PlaqueBlock extends FaceFittingBlock implements EntityBlock {

    public PlaqueBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NameplateBlockEntity(pos, state);
    }

    private boolean answered(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            return stack.isEmpty() ? Nameplates.useEmpty(serverLevel, pos, serverPlayer, true)
                    : Nameplates.useWith(serverLevel, pos, serverPlayer, stack, true);
        }
        return Nameplates.answersOnClient(player, stack) || ShipBlockPlaces.aboard(level, pos);
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return answered(level, pos, player, stack) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return answered(level, pos, player, stack)
                ? net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide())
                : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        return answered(level, pos, player, player.getItemInHand(hand))
                ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return answered(level, pos, player, ItemStack.EMPTY) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    //?}
}
