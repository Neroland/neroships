package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.server.ShipBuoyancy;

/**
 * A block entity aboard a ship changed (a chest filled or emptied, a furnace took fuel): its ship's cargo is counted
 * again on the next count. Both {@code setChanged()} and the furnace's direct call end in this static method.
 */
@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin {

    @Inject(method = "setChanged(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;)V", at = @At("HEAD"))
    private static void neroships$cargoChanged(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        ShipBuoyancy.blockEntityChanged(level, pos);
    }
}
