package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.server.LaunchPreviews;

/**
 * Tells NeroShips that a block changed, so a ship's weight is counted again (server) and its hull cache is rebuilt
 * (client) only when something aboard changed, never on a schedule. Every block change of a level ends in this
 * {@code setBlock}; {@link ShipBodies#blockChanged} returns at once for a position that is in no ship's plot.
 * <p>
 * Also keeps a ship's hold dry: where the world's water lies in a dry cell of an afloat ship
 * ({@link ShipBodies#dryAt}), the level answers no fluid, so an entity there does not swim, drown or slow down and the
 * camera sees no water fog. Entity and camera fluid checks all read the level's {@code getFluidState}; the ship's own
 * water tests and chunk meshing read chunks directly and are left alone.
 */
@Mixin(Level.class)
public abstract class LevelMixin {

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("RETURN"))
    private void neroships$blockChanged(BlockPos pos, BlockState state, int flags, int recursionLeft,
            CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            ShipBodies.blockChanged((Level) (Object) this, pos);
            LaunchPreviews.blockChanged((Level) (Object) this, pos);
        }
    }

    @Inject(method = "getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;",
            at = @At("RETURN"), cancellable = true)
    private void neroships$dryHold(BlockPos pos, CallbackInfoReturnable<FluidState> cir) {
        if (!cir.getReturnValue().isEmpty() && ShipBodies.dryAt((Level) (Object) this, pos)) {
            cir.setReturnValue(Fluids.EMPTY.defaultFluidState());
        }
    }
}
