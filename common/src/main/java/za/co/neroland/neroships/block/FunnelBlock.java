package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Funnel smokes while it is powered: a few client-side smoke puffs from the top, nothing on the server. A funnel
 * aboard an afloat ship that is under way smokes too ({@code client.ShipFunnels}).
 */
public class FunnelBlock extends ShapedBlock {

    public FunnelBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    protected BlockState defaults(BlockState state) {
        return state.setValue(BlockStateProperties.POWERED, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.POWERED);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, Orientation orientation,
            boolean movedByPiston) {
        if (!level.isClientSide()) {
            boolean powered = level.hasNeighborSignal(pos);
            if (powered != state.getValue(BlockStateProperties.POWERED)) {
                level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, powered), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BlockStateProperties.POWERED)) {
            puff(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, random);
        }
    }

    /** One puff of smoke at a funnel's mouth (client side). */
    public static void puff(Level level, double x, double y, double z, RandomSource random) {
        level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x + (random.nextDouble() - 0.5) * 0.3, y,
                z + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.05 + random.nextDouble() * 0.02, 0.0);
    }
}
