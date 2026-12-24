package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.deck.SleepAboard;

/**
 * Climbing and sleeping aboard.
 *
 * <p>Climbing: {@code onClimbable} asks whether the block an entity is in can be climbed; a ship's blocks are in its
 * plot, so vanilla finds only the air (or water) of the place the ship is seen at. Where vanilla answers no and the
 * entity's feet are inside an afloat ship's box, the ship cell there answers instead: a ladder, a rope or any other
 * block in the climbable tag is climbed on board as on land. Runs on the client (the player's own movement) and on the
 * server (other entities, and the fall a climb breaks). Never loads a chunk.
 *
 * <p>Sleeping: a sleeper's bed position is the hammock's block in the ship's plot. Where vanilla would put the sleeper
 * at that block ({@code setPosToBed}, on both sides) or beside it on waking ({@code stopSleeping}), they are put at the
 * matching place at the ship ({@link SleepAboard}). Beds on land are left to vanilla.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "onClimbable()Z", at = @At("RETURN"), cancellable = true)
    private void neroships$climbAboard(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isSpectator()) {
            return;
        }
        Level level = self.level();
        BlockPos cell = ShipBodies.plotCellAt(level, self.getX(), self.getY(), self.getZ());
        if (cell == null) {
            return;
        }
        LevelChunk chunk = level.getChunkSource().getChunk(cell.getX() >> 4, cell.getZ() >> 4, false);
        if (chunk != null && chunk.getBlockState(cell).is(BlockTags.CLIMBABLE)) {
            cir.setReturnValue(true);
        }
    }

    // 26.3 split the method in two (one looks the bed's height up, one is given it); both are asked.
    //? if >=26.3 {
    @Inject(method = "setPosToBed(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$lieAboard(BlockPos bed, CallbackInfoReturnable<Boolean> cir) {
        if (SleepAboard.lie((LivingEntity) (Object) this, bed)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "setPosToBed(DLnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private void neroships$lieAboardAt(double height, BlockPos bed, CallbackInfo ci) {
        if (SleepAboard.lie((LivingEntity) (Object) this, bed)) {
            ci.cancel();
        }
    }
    //?} else {
    /*@Inject(method = "setPosToBed(Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private void neroships$lieAboard(BlockPos bed, CallbackInfo ci) {
        if (SleepAboard.lie((LivingEntity) (Object) this, bed)) {
            ci.cancel();
        }
    }
    *///?}

    @Inject(method = "stopSleeping()V", at = @At("HEAD"), cancellable = true)
    private void neroships$wakeAboard(CallbackInfo ci) {
        if (SleepAboard.wake((LivingEntity) (Object) this)) {
            ci.cancel();
        }
    }
}
