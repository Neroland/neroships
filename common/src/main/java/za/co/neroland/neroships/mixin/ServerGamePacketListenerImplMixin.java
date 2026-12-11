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
}
