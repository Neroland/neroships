package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.use.ShipUse;

/**
 * Two player rules for ships.
 *
 * <p>Reach: {@code isWithinBlockInteractionRange} is the one distance check vanilla makes between a player and a block
 * (using a block, breaking it, picking it, and every container menu's "still valid" test through
 * {@code Container.stillValidBlockEntity} and {@code AbstractContainerMenu.stillValid}). A ship's blocks are in its
 * plot, far away; where vanilla answers no for a ship block, the distance is measured again from the player's eyes
 * carried into the plot by the ship's pose ({@link ShipUse#reaches}), on whichever side asks, with that side's pose.
 *
 * <p>Edges: lets a sneaking player keep to a deck's edge. {@code canFallAtLeast} asks whether nothing is under a
 * player's feet (it uses the level's block collisions, which do not hold ships); a ship block there answers "no fall",
 * so sneaking on a deck backs off from its edge like on the ground instead of refusing every step. Runs on the client
 * (the player's own movement) and on the server (its replay of that movement), so both agree.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {

    //? if >=1.21.5 {
    @Inject(method = "canFallAtLeast(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$shipUnderFeet(double deltaX, double deltaZ, double minHeight,
            CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*// Before 1.21.5 the height is a float.
    @Inject(method = "canFallAtLeast(DDF)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$shipUnderFeet(double deltaX, double deltaZ, float minHeight,
            CallbackInfoReturnable<Boolean> cir) {
    *///?}
        Player self = (Player) (Object) this;
        AABB b = self.getBoundingBox();
        // The same box vanilla tests.
        AABB below = new AABB(b.minX + 1.0E-7 + deltaX, b.minY - minHeight - 1.0E-7, b.minZ + 1.0E-7 + deltaZ,
                b.maxX - 1.0E-7 + deltaX, b.minY, b.maxZ - 1.0E-7 + deltaZ);
        if (ShipBodies.anyShipBlock(self, self.level(), below)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isWithinBlockInteractionRange(Lnet/minecraft/core/BlockPos;D)Z", at = @At("RETURN"),
            cancellable = true)
    private void neroships$reachShipBlocks(BlockPos pos, double buffer, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ShipUse.reaches((Player) (Object) this, pos, buffer)) {
            cir.setReturnValue(true);
        }
    }
}
