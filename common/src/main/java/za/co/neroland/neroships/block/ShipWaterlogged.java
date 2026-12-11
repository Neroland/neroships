package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * {@link SimpleWaterloggedBlock} for NeroShips' block classes, where only some rows have the {@code waterlogged}
 * property ({@link Waterlog}). Vanilla's defaults read that property, so flowing water or a bucket next to a block
 * without it would throw; such a block holds no water and gives none.
 */
public interface ShipWaterlogged extends SimpleWaterloggedBlock {

    //? if >=26.4 {
    @Override
    default boolean canPlaceLiquid(net.minecraft.world.entity.LivingEntity entity,
            BlockGetter level, BlockPos pos, BlockState state, FluidState fluid) {
        return Waterlog.has(state) && SimpleWaterloggedBlock.super.canPlaceLiquid(entity, level, pos, state, fluid);
    }
    //?} else if >=1.21.5 {
    /*@Override
    default boolean canPlaceLiquid(net.minecraft.world.entity.LivingEntity entity,
            BlockGetter level, BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return Waterlog.has(state) && SimpleWaterloggedBlock.super.canPlaceLiquid(entity, level, pos, state, fluid);
    }
    *///?} else if >=1.20.2 {
    /*@Override
    default boolean canPlaceLiquid(net.minecraft.world.entity.player.Player player,
            BlockGetter level, BlockPos pos, BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return Waterlog.has(state) && SimpleWaterloggedBlock.super.canPlaceLiquid(player, level, pos, state, fluid);
    }
    *///?} else {
    /*@Override
    default boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state,
            net.minecraft.world.level.material.Fluid fluid) {
        return Waterlog.has(state) && SimpleWaterloggedBlock.super.canPlaceLiquid(level, pos, state, fluid);
    }
    *///?}

    @Override
    default boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return Waterlog.has(state) && SimpleWaterloggedBlock.super.placeLiquid(level, pos, state, fluid);
    }

    //? if >=1.21.5 {
    @Override
    default ItemStack pickupBlock(net.minecraft.world.entity.LivingEntity entity,
            LevelAccessor level, BlockPos pos, BlockState state) {
        return Waterlog.has(state) ? SimpleWaterloggedBlock.super.pickupBlock(entity, level, pos, state) : ItemStack.EMPTY;
    }
    //?} else if >=1.20.2 {
    /*@Override
    default ItemStack pickupBlock(net.minecraft.world.entity.player.Player player,
            LevelAccessor level, BlockPos pos, BlockState state) {
        return Waterlog.has(state) ? SimpleWaterloggedBlock.super.pickupBlock(player, level, pos, state) : ItemStack.EMPTY;
    }
    *///?} else {
    /*@Override
    default ItemStack pickupBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        return Waterlog.has(state) ? SimpleWaterloggedBlock.super.pickupBlock(level, pos, state) : ItemStack.EMPTY;
    }
    *///?}
}
