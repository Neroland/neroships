package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import za.co.neroland.neroships.use.ShipUse;

/**
 * Brings drops made aboard to the ship. Breaking a block aboard drops its items (and a container its contents, an ore
 * its experience) at the block's real position, in the ship's plot; an item or experience orb added there is moved to
 * the same place on the ship in the world before it joins the level ({@link ShipUse#relocateSpawn}). Every other entity
 * is untouched.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    @Inject(method = "addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"))
    private void neroships$dropsAtTheShip(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        ShipUse.relocateSpawn((ServerLevel) (Object) this, entity);
    }
}
