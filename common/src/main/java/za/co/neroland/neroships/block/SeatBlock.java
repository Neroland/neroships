package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.ship.deck.SeatRules;

/**
 * The Captain's Chair, the Deck Bench and the Deck Chair: a use sits the player down on an invisible
 * {@link SeatEntity}, on land, on a moored ship and aboard an afloat one (where the seat is carried with the deck).
 * Sitting never takes the wheel.
 */
public class SeatBlock extends FittingBlock {

    /** The usual seat's top, in blocks: where the rider's hips go. */
    public static final double SEAT_Y = SeatRules.SEAT_Y;

    private final double seatY;

    public SeatBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
        this.seatY = SeatRules.seatHeight(row.id());
    }

    /** This seat's height, in blocks. */
    public double seatY() {
        return seatY;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return SeatEntity.sit(level, pos, player, seatY) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
}
