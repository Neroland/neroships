package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import za.co.neroland.neroships.client.ShipSleepers;
//?}
//? if <1.21.2 {
/*import net.minecraft.client.renderer.entity.LivingEntityRenderer;
*///?}

/**
 * Carries the yaw of the ship an entity sleeps aboard from the entity to its drawing
 * ({@code LivingEntityRendererMixin}). Before 1.21.2 entities are drawn without a render state and this mixin is empty.
 */
//? if >=1.21.2 {
@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements ShipSleepers.State {

    @Unique
    private float neroships$shipYaw;

    @Override
    public float neroships$shipYaw() {
        return neroships$shipYaw;
    }

    @Override
    public void neroships$setShipYaw(float yaw) {
        neroships$shipYaw = yaw;
    }
}
//?}
//? if <1.21.2 {
/*@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRenderStateMixin {
}
*///?}
