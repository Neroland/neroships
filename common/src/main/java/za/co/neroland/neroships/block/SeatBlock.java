package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.server.ShipNotices;

/**
 * The Captain's Chair and the Deck Bench: a use sits the player down on an invisible {@link SeatEntity}. Seats work on
 * land and on moored ships; aboard an afloat ship the use is refused with a notice (a seated player is not yet carried
 * with the ship).
 */
public class SeatBlock extends FittingBlock {

    /** The seat's top, in blocks: where the rider's hips go. */
    public static final double SEAT_Y = 8.0 / 16.0;

    public SeatBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (ShipBlockPlaces.aboard(level, pos)) {
            if (player instanceof ServerPlayer serverPlayer) {
                ShipNotices.info(serverPlayer, Component.translatable("neroships.seat.title"),
                        Component.translatable("neroships.seat.afloat"));
            }
            return InteractionResult.SUCCESS;
        }
        return SeatEntity.sit(level, pos, player, SEAT_Y) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
