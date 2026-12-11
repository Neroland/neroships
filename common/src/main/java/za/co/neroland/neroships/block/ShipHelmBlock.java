package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.server.ShipHelm;

/**
 * The Ship Helm: the one block a ship needs. It faces the way it was placed (away from the player), and that facing is
 * the ship's bow. Using it with an empty hand launches the hull it belongs to: every block connected to it by faces,
 * within the size limits, moves into the ship's storage plot, and the launcher owns the ship. On an afloat ship, using
 * it takes (or leaves) the wheel, and sneaking and using it with empty hands opens the helm screen. Everything is
 * decided on the server ({@code server.ShipHelm}).
 */
public class ShipHelmBlock extends HorizontalDirectionalBlock {

    public ShipHelmBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ShipHelm.use(serverLevel, pos, serverPlayer, player.isSecondaryUseActive());
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
