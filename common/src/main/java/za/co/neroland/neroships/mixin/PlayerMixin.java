package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.deck.ShipBodies;

/**
 * Lets a sneaking player keep to a deck's edge. {@code canFallAtLeast} asks whether nothing is under a player's feet (it
 * uses the level's block collisions, which do not hold ships); a ship block there answers "no fall", so sneaking on a
 * deck backs off from its edge like on the ground instead of refusing every step. Runs on the client (the player's own
 * movement) and on the server (its replay of that movement), so both agree.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "canFallAtLeast(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$shipUnderFeet(double deltaX, double deltaZ, double minHeight,
            CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        AABB b = self.getBoundingBox();
        // The same box vanilla tests.
        AABB below = new AABB(b.minX + 1.0E-7 + deltaX, b.minY - minHeight - 1.0E-7, b.minZ + 1.0E-7 + deltaZ,
                b.maxX - 1.0E-7 + deltaX, b.minY, b.maxZ - 1.0E-7 + deltaZ);
        if (ShipBodies.anyShipBlock(self, self.level(), below)) {
            cir.setReturnValue(false);
        }
    }
}
