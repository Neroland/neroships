package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.server.Fittings;

/**
 * The Anchor: lies on a deck or hangs on a wall. Aboard an afloat ship a use lets go or weighs her anchor for anyone
 * who may pilot her, exactly like the capstan; on land it does nothing.
 */
public class AnchorBlock extends FaceFittingBlock {

    public AnchorBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            return Fittings.anchor(serverLevel, pos, serverPlayer) ? InteractionResult.SUCCESS_SERVER
                    : InteractionResult.PASS;
        }
        return ShipBlockPlaces.aboard(level, pos) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
