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
import za.co.neroland.neroships.server.Ferries;
import za.co.neroland.neroships.server.Fittings;

/**
 * A deck instrument read with an empty hand: the Binnacle, the Depth Sounder or the Chart Table ({@link Fittings}), and
 * the Ticket Box of a ferry ({@link Ferries}).
 */
public class InstrumentBlock extends FittingBlock {

    public enum Instrument { BINNACLE, DEPTH_SOUNDER, CHART_TABLE, TICKET_BOX }

    private final Instrument instrument;

    public InstrumentBlock(BlockBehaviour.Properties properties, ContentTable.Row row, Instrument instrument) {
        super(properties, row);
        this.instrument = instrument;
    }

    public Instrument instrument() {
        return instrument;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            switch (instrument) {
                case BINNACLE -> Fittings.binnacle(serverLevel, pos, serverPlayer);
                case DEPTH_SOUNDER -> Fittings.depth(serverLevel, pos, serverPlayer);
                case CHART_TABLE -> Fittings.chart(serverLevel, pos, serverPlayer);
                case TICKET_BOX -> Ferries.ticketBox(serverLevel, pos, serverPlayer);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }
}
