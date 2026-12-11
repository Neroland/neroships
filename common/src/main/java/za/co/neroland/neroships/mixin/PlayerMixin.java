package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.deck.PilotHold;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.use.ShipUse;

/**
 * Three player rules for ships.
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
 *
 * <p>At the wheel: {@code isImmobile} is what vanilla's {@code LivingEntity.aiStep} asks before it reads a player's
 * walk and jump input; while the client's own player steers a ship ({@link PilotHold}) it answers yes, so the movement
 * keys steer the ship and do not also walk the player away from the helm. The ship still carries the player.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {

    //? if >=1.21.5 {
    @Inject(method = "canFallAtLeast(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$shipUnderFeet(double deltaX, double deltaZ, double minHeight,
            CallbackInfoReturnable<Boolean> cir) {
    //?} else if >=1.20.5 {
    /*// Before 1.21.5 the height is a float.
    @Inject(method = "canFallAtLeast(DDF)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$shipUnderFeet(double deltaX, double deltaZ, float minHeight,
            CallbackInfoReturnable<Boolean> cir) {
    *///?}
    //? if >=1.20.5 {
        Player self = (Player) (Object) this;
        AABB b = self.getBoundingBox();
        // The same box vanilla tests.
        AABB below = new AABB(b.minX + 1.0E-7 + deltaX, b.minY - minHeight - 1.0E-7, b.minZ + 1.0E-7 + deltaZ,
                b.maxX - 1.0E-7 + deltaX, b.minY, b.maxZ - 1.0E-7 + deltaZ);
        if (ShipBodies.anyShipBlock(self, self.level(), below)) {
            cir.setReturnValue(false);
        }
    }
    //?} else {
    /*// Before 1.20.5 the edge test is the level's noCollision on the player's box stepped down, inside
    // maybeBackOffFromEdge; a ship block in that box is a collision too.
    @org.spongepowered.asm.mixin.injection.Redirect(method = "maybeBackOffFromEdge", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean neroships$shipUnderFeet(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity,
            AABB box) {
        return level.noCollision(entity, box) && !ShipBodies.anyShipBlock(entity, level, box);
    }
    *///?}

    //? if >=1.20.5 {
    @Inject(method = "isWithinBlockInteractionRange(Lnet/minecraft/core/BlockPos;D)Z", at = @At("RETURN"),
            cancellable = true)
    private void neroships$reachShipBlocks(BlockPos pos, double buffer, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ShipUse.reaches((Player) (Object) this, pos, buffer)) {
            cir.setReturnValue(true);
        }
    }
    //?}
    // Before 1.20.5 there is no such method: compat.LegacyReach is the rule, asked by the packet handlers
    // (ServerGamePacketListenerImplMixin, ServerPlayerGameModeMixin) and the containers (ContainerReachMixin,
    // MenuReachMixin).

    @Inject(method = "isImmobile()Z", at = @At("RETURN"), cancellable = true)
    private void neroships$heldAtTheWheel(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && PilotHold.holds((Player) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
