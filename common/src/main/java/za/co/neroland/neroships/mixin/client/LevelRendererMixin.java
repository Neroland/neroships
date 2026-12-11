package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
//? if <26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
*///?}

import za.co.neroland.neroships.client.ShipRenderer;

/**
 * Draws the tracked ships. {@code submitFeatures} is where the level's entities, block entities and moving blocks are
 * submitted each frame; the ships' blocks and block entities are submitted there too, at their interpolated poses. One
 * injection on all three loaders, no loader render event. The block outline of a ship block under the crosshair is
 * drawn at the ship ({@code submitBlockOutline}); vanilla's would be at the block's plot position, out of sight.
 * Before 26.2 the frame has no {@code submitFeatures}: the ships go in with the block entities
 * ({@code submitBlockEntities}), and the outline replaces {@code renderBlockOutline} (called once per pass).
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    //? if >=26.2 {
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
    //?} else {
    /*@Inject(method = "submitBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeStorage;)V", at = @At("HEAD"))
    private void neroships$submitShips(PoseStack poseStack, LevelRenderState levelRenderState,
            SubmitNodeStorage submitNodeStorage, CallbackInfo ci) {
        ShipRenderer.submit((LevelRenderer) (Object) this, levelRenderState, submitNodeStorage);
    }

    @Inject(method = "renderBlockOutline(Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;ZLnet/minecraft/client/renderer/state/level/LevelRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void neroships$outlineAtTheShip(MultiBufferSource.BufferSource bufferSource, PoseStack poseStack,
            boolean onlyTranslucentBlocks, LevelRenderState levelRenderState, CallbackInfo ci) {
        if (ShipRenderer.renderOutline(levelRenderState, bufferSource, onlyTranslucentBlocks)) {
            ci.cancel();
        }
    }
    *///?}
}
