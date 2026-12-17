package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Ship's Bell (and the Harbour Bell) rings when used or on a rising redstone edge, then rests
 * {@link #COOLDOWN_TICKS} before it rings again. The rest is the block's own scheduled tick, so nothing is stored.
 * Aboard a ship the ring is heard at the ship. The Fog Horn is the same block with its own sound and rest.
 */
public class ShipsBellBlock extends FittingBlock {

    public static final int COOLDOWN_TICKS = 10;

    public ShipsBellBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            ring(serverLevel, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Rings unless the bell is still resting; returns whether it rang. */
    public boolean ring(ServerLevel level, BlockPos pos) {
        if (level.getBlockTicks().hasScheduledTick(pos, this)) {
            return false;
        }
        sound(level, ShipBlockPlaces.seen(level, pos, 0));
        level.scheduleTick(pos, this, cooldownTicks());
        return true;
    }

    /** Ticks this block rests after it sounded. */
    protected int cooldownTicks() {
        return COOLDOWN_TICKS;
    }

    /** Plays this block's sound at world point {@code at}. */
    protected void sound(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 1.0F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // The rest is over; the next use rings again.
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, Orientation orientation,
            boolean movedByPiston) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(BlockStateProperties.POWERED)) {
            if (powered) {
                ring(serverLevel, pos);
            }
            level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, powered), Block.UPDATE_ALL);
        }
    }
}
