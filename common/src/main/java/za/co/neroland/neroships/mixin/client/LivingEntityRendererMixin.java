package za.co.neroland.neroships.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if <1.21.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?}
import net.minecraft.world.entity.LivingEntity;

import za.co.neroland.neroships.client.ShipSleepers;

/**
 * A sleeper aboard a ship is drawn turned with it: vanilla lays the body along the bed as its block faces, which is the
 * way it faces in the ship's plot, so the whole body is first turned by the ship's yaw. Awake entities, and sleepers on
 * land, have no yaw to add.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    //? if >=1.21.2 {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void neroships$shipYaw(LivingEntity entity, LivingEntityRenderState state, float partialTick,
            CallbackInfo ci) {
        ((ShipSleepers.State) state).neroships$setShipYaw(ShipSleepers.yaw(entity, partialTick));
    }
    //?}

    //? if >=1.21.9 {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0,
                    shift = At.Shift.AFTER))
    private void neroships$turnWithShip(LivingEntityRenderState state, PoseStack poseStack,
            SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        neroships$turn(poseStack, ((ShipSleepers.State) state).neroships$shipYaw());
    }
    //?} else if >=1.21.2 {
    /*@Inject(method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0,
                    shift = At.Shift.AFTER))
    private void neroships$turnWithShip(LivingEntityRenderState state, PoseStack poseStack, MultiBufferSource buffers,
            int light, CallbackInfo ci) {
        neroships$turn(poseStack, ((ShipSleepers.State) state).neroships$shipYaw());
    }
    *///?} else {
    /*@Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0,
                    shift = At.Shift.AFTER))
    private void neroships$turnWithShip(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        neroships$turn(poseStack, ShipSleepers.yaw(entity, partialTick));
    }
    *///?}

    // Ship yaw is clockwise from above, so the model turns by -yaw about Y, as ShipRenderer turns the ship.
    private static void neroships$turn(PoseStack poseStack, float shipYaw) {
        if (shipYaw != 0) {
            poseStack.rotateDegrees(Axis.YP, -shipYaw);
        }
    }
}
