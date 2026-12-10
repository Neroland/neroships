package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;

import za.co.neroland.neroships.client.ShipRenderer;

/**
 * Draws the tracked ships. {@code submitFeatures} is where the level's entities, block entities and moving blocks are
 * submitted each frame; the ships' blocks and block entities are submitted there too, at their interpolated poses. One
 * injection on all three loaders, no loader render event. The block outline of a ship block under the crosshair is
 * drawn at the ship ({@code submitBlockOutline}); vanilla's would be at the block's plot position, out of sight.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "submitFeatures(Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V", at = @At("HEAD"))
    private void neroships$submitShips(LevelRenderState levelRenderState, SubmitNodeCollector submitNodeCollector,
            boolean renderOutline, CallbackInfo ci) {
        ShipRenderer.submit((LevelRenderer) (Object) this, levelRenderState, submitNodeCollector);
    }

    @Inject(method = "submitBlockOutline(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/LevelRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void neroships$outlineAtTheShip(PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
            LevelRenderState levelRenderState, CallbackInfo ci) {
        if (ShipRenderer.submitOutline(levelRenderState, submitNodeCollector)) {
            ci.cancel();
        }
    }
}
