package za.co.neroland.neroships.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Propeller: a wall fitting whose {@link #FRAME} turns the blades in quarter steps of a quarter turn (0, 22.5, 45
 * and 67.5 degrees; four blades repeat every 90). The world only ever holds frame 0; the client draws a propeller
 * aboard a ship under way with the frame chosen by time ({@code ship.fitting.PropellerSpin}), so it spins without a
 * block update or a server timer.
 */
public class PropellerBlock extends FittingBlock {

    public static final IntegerProperty FRAME = IntegerProperty.create("frame", 0, 3);

    public PropellerBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    protected BlockState defaults(BlockState state) {
        return state.setValue(FRAME, 0);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FRAME);
    }
}
