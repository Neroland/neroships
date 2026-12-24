package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.deck.ShipBodies;

/**
 * Makes the server's checks on a player's movement count a ship's blocks as blocks. A player on a deck stands on blocks
 * the level does not hold (they are in the ship's plot), so without this the anti-flying check would see "no blocks
 * around" and kick a player standing still on a moving ship, and the "standing on air" path would resend air every ten
 * seconds. Nothing else in the movement handling changes.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    /** Ship blocks around an entity are blocks around it (same box as vanilla's). */
    @Inject(method = "noBlocksAround(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$shipBlocksAround(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        AABB box = entity.getBoundingBox().inflate(0.0625).expandTowards(0.0, -0.55, 0.0);
        if (ShipBodies.anyShipBlock(entity, entity.level(), box)) {
            cir.setReturnValue(false);
        }
    }

    // Vanilla's support-block resend (forceSendPlayerSupportBlocks) arrived in 26.3; before it there is nothing to stop.
    //? if >=26.3 {
    // A player standing on a deck stands on a ship's block, not on air: there is nothing to resend.
    @Inject(method = "forceSendPlayerSupportBlocks()V", at = @At("HEAD"), cancellable = true)
    private void neroships$standsOnShip(CallbackInfo ci) {
        if (ShipBodies.supported(player)) {
            ci.cancel();
        }
    }
    //?}

    //? if <1.20.5 {
    /*// Before 1.20.5 using a block measures the distance twice with fixed limits (eyes to the block's centre, and the
    // player's feet to it); for a ship block both pass when the 1.20.5 rule passes from the eyes carried into plot
    // space (ShipUse.reaches, buffer 1 like 1.20.5's handler). Every other block is measured as vanilla measures it.
    // Forge and NeoForge replace one or both measurements with their own Player.canReach(BlockPos, double padding), so
    // no single hook is required: the redirects serve the vanilla calls and neroships$shipBlockPadding the loaders'.
    @org.spongepowered.asm.mixin.injection.Redirect(method = "handleUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"), require = 0)
    private double neroships$eyesToShipBlock(net.minecraft.world.phys.Vec3 eyes, net.minecraft.world.phys.Vec3 centre) {
        if (za.co.neroland.neroships.use.ShipUse.reaches(player, net.minecraft.core.BlockPos.containing(centre), 1.0)) {
            return 0.0;
        }
        return eyes.distanceToSqr(centre);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(method = "handleUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(DDD)D"), require = 0)
    private double neroships$feetToShipBlock(ServerPlayer self, double x, double y, double z) {
        if (za.co.neroland.neroships.use.ShipUse.reaches(self, net.minecraft.core.BlockPos.containing(x, y, z), 1.0)) {
            return 0.0;
        }
        return self.distanceToSqr(x, y, z);
    }

    // The loaders' reach test: a ship block in reach gets a padding no distance exceeds.
    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "handleUseItemOn", index = 1, require = 0,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z"))
    private double neroships$shipBlockPadding(net.minecraft.core.BlockPos pos, double padding) {
        return za.co.neroland.neroships.use.ShipUse.reaches(player, pos, 1.0) ? 1.0E9 : padding;
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "handleUseItemOn", index = 1, require = 0,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/core/BlockPos;D)Z"))
    private double neroships$shipBlockPadding2(net.minecraft.core.BlockPos pos, double padding) {
        return za.co.neroland.neroships.use.ShipUse.reaches(player, pos, 1.0) ? 1.0E9 : padding;
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "testPlayerCanReach", index = 1, require = 0, remap = false,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z"))
    private double neroships$shipBlockPadding3(net.minecraft.core.BlockPos pos, double padding) {
        return za.co.neroland.neroships.use.ShipUse.reaches(player, pos, 1.0) ? 1.0E9 : padding;
    }
    *///?}
}
