package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import net.minecraft.client.Camera;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;

import za.co.neroland.neroships.client.ShipSleepers;

/**
 * The view of a player asleep aboard a ship: vanilla looks along the bed as its block faces, which is the way it faces
 * in the ship's plot; the ship's own turn is added.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private Entity entity;

    //? if >=26.1 {
    @Redirect(method = "alignWithEntity(F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Direction;toYRot()F"))
    //?} else if >=1.21.11 {
    /*@Redirect(method = "setup(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Direction;toYRot()F"))
    *///?} else {
    /*@Redirect(method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Direction;toYRot()F"))
    *///?}
    private float neroships$bedYaw(Direction bed) {
        return bed.toYRot() + ShipSleepers.yaw(entity);
    }
}
