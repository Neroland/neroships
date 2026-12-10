package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

import za.co.neroland.neroships.use.ShipUse;

/**
 * Keeps blocks placed aboard inside the ship. A block placed against a ship block lands in the ship's plot (where the
 * clicked block really is); one that would stand outside the ship's box is refused ({@code PlaceRule}), on the client
 * (no predicted block) and on the server (the player is told why; vanilla then sends the cells again). Every other
 * placement is vanilla's.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {

    @Shadow
    public abstract Block getBlock();

    @Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)"
            + "Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true)
    private void neroships$keepInsideTheHull(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (ShipUse.refusesPlacement(context, getBlock())) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
