package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Signal Cannon fires a blank: used with gunpowder in hand it takes one (outside creative), bangs and puffs smoke
 * at the muzzle, then rests {@link #COOLDOWN_TICKS}. No projectile, no damage, no block change. The rest is the
 * block's own scheduled tick, so nothing is stored. Aboard a ship the bang and smoke are at the ship.
 */
public class SignalCannonBlock extends FittingBlock {

    public static final int COOLDOWN_TICKS = 40;
    /** The muzzle: 3 pixels beyond the facing side, 7.5 pixels up. */
    private static final double MUZZLE_OUT = 0.5 + 3.0 / 16.0;
    private static final double MUZZLE_DY = 7.5 / 16.0 - 0.5;

    public SignalCannonBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    /** Fires unless the cannon is still resting; returns whether it fired. */
    public boolean fire(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockTicks().hasScheduledTick(pos, this)) {
            return false;
        }
        Direction facing = state.getValue(FACING);
        Vec3 muzzle = ShipBlockPlaces.seen(level, pos, facing.getStepX() * MUZZLE_OUT, MUZZLE_DY,
                facing.getStepZ() * MUZZLE_OUT);
        //? if >=1.20.5 <1.21 {
        /*level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS,
                1.5F, 1.4F);
        *///?} else {
        level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.5F, 1.4F);
        //?}
        level.sendParticles(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, 12, 0.15D, 0.1D, 0.15D, 0.02D);
        level.sendParticles(ParticleTypes.SMOKE, muzzle.x, muzzle.y, muzzle.z, 8, 0.1D, 0.1D, 0.1D, 0.01D);
        level.scheduleTick(pos, this, COOLDOWN_TICKS);
        return true;
    }

    /** Fires with the gunpowder {@code stack} the player holds, taking one outside creative. */
    private void fireWith(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        if (fire(level, pos, state) && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    private static void hint(Player player) {
        player.sendOverlayMessage(Component.translatable("neroships.cannon.needs_gunpowder"));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // The rest is over; the next use fires again.
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.GUNPOWDER)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel serverLevel) {
            fireWith(serverLevel, pos, state, player, stack);
        }
        return InteractionResult.SUCCESS;
    }
    //?} else if >=1.20.5 {
    /*// Before 1.21.2 a use with an item answers an ItemInteractionResult.
    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.GUNPOWDER)) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            fireWith(serverLevel, pos, state, player, stack);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*// Before 1.20.5 a block has one use method, with the item in the hand.
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            if (stack.is(Items.GUNPOWDER)) {
                fireWith(serverLevel, pos, state, player, stack);
            } else {
                hint(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide()) {
            hint(player);
        }
        return InteractionResult.SUCCESS;
    }
    //?}
}
