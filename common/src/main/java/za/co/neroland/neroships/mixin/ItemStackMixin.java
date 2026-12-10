package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

import za.co.neroland.neroships.use.ShipUse;

/**
 * Turns the player's yaw into the ship's plot for the length of an item use on a ship block. Vanilla reads a placed
 * block's facing (and a bed's head, a stair's or a door's direction) from the player's yaw; the block lands in the plot,
 * so the yaw it is read against must be the player's look as seen on board ({@code PlotSpace.yawToPlot}). The yaw is
 * put back as soon as the use returns. Both sides, so the client's predicted block matches the server's.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Inject(method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"))
    private void neroships$lookOnBoard(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        ShipUse.beforeUseOn(context);
    }

    @Inject(method = "useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;",
            at = @At("RETURN"))
    private void neroships$lookBack(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        ShipUse.afterUseOn(context);
    }
}
