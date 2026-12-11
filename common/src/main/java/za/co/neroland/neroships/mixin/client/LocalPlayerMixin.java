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
//? if >=1.21.11 {
@Mixin(LocalPlayer.class)
//?} else {
/*// Before 1.21.11 the look pick is GameRenderer's private pick(Entity, double, double, float), for the local player.
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
*///?}
public abstract class LocalPlayerMixin {

    //? if >=1.21.11 {
    @Inject(method = "raycastHitResult(FLnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/HitResult;",
            at = @At("RETURN"), cancellable = true)
    private void neroships$pickShips(float partialTick, Entity camera, CallbackInfoReturnable<HitResult> cir) {
        HitResult ship = ShipPick.pick((LocalPlayer) (Object) this, camera, partialTick, cir.getReturnValue());
        if (ship != null) {
            cir.setReturnValue(ship);
        }
    }
    //?} else {
    /*@Inject(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
            at = @At("RETURN"), cancellable = true)
    private void neroships$pickShips(Entity camera, double blockRange, double entityRange, float partialTick,
            CallbackInfoReturnable<HitResult> cir) {
        LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        HitResult ship = ShipPick.pick(player, camera, partialTick, cir.getReturnValue());
        if (ship != null) {
            cir.setReturnValue(ship);
        }
    }
    *///?}
}
