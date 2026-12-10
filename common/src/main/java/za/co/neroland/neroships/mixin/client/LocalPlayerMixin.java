package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;

import za.co.neroland.neroships.client.ShipPick;

/**
 * Lets the crosshair land on ship blocks. {@code raycastHitResult} is the client's one look pick each frame (what
 * {@code Minecraft.hitResult} holds, and so what use, attack, break and pick-block act on); when a tracked ship's block
 * is nearer than vanilla's answer and within reach, the hit on that block in the ship's plot replaces it
 * ({@link ShipPick}).
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {

    @Inject(method = "raycastHitResult(FLnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/HitResult;",
            at = @At("RETURN"), cancellable = true)
    private void neroships$pickShips(float partialTick, Entity camera, CallbackInfoReturnable<HitResult> cir) {
        HitResult ship = ShipPick.pick((LocalPlayer) (Object) this, camera, partialTick, cir.getReturnValue());
        if (ship != null) {
            cir.setReturnValue(ship);
        }
    }
}
