package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.server.CargoHoists;

/**
 * The Cargo Hoist: a small derrick on a pier that loads and unloads the ship in the berth beside it. Everything it does
 * is in {@link CargoHoists}; a use tells what it is joined to.
 */
public class CargoHoistBlock extends FittingBlock implements EntityBlock {

    public CargoHoistBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CargoHoistBlockEntity(pos, state);
    }

    private static InteractionResult ask(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            CargoHoists.use(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return ask(level, pos, player);
    }
    //?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand; a held block is placed instead.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        return player.getItemInHand(hand).isEmpty() ? ask(level, pos, player) : InteractionResult.PASS;
    }
    *///?}
}
