package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
//?}
//? if <26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 <26.2 {
/*import net.minecraft.client.renderer.SubmitNodeStorage;
*///?}

import za.co.neroland.neroships.client.PreviewRenderer;
import za.co.neroland.neroships.client.ShipRenderer;

/**
 * Draws the tracked ships. {@code submitFeatures} is where the level's entities, block entities and moving blocks are
 * submitted each frame; the ships' blocks and block entities are submitted there too, at their interpolated poses. One
 * injection on all three loaders, no loader render event. The block outline of a ship block under the crosshair is
 * drawn at the ship ({@code submitBlockOutline}); vanilla's would be at the block's plot position, out of sight.
 * Before 26.2 the frame has no {@code submitFeatures}: the ships go in with the block entities
 * ({@code submitBlockEntities}), and the outline replaces {@code renderBlockOutline} (called once per pass).
 * On 1.21.8 and older nothing is submitted: the ships are drawn into the level's buffers at the head of
 * {@code renderBlockEntities}, and the outline replaces that line's {@code renderBlockOutline}. On 1.21.1 the frame
 * is one {@code renderLevel}: the ships are drawn where its block entities start, and the outline replaces
 * {@code renderHitOutline}.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    //? if >=26.2 {
    @Inject(method = "submitFeatures(Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V", at = @At("HEAD"))
    private void neroships$submitShips(LevelRenderState levelRenderState, SubmitNodeCollector submitNodeCollector,
            boolean renderOutline, CallbackInfo ci) {
        ShipRenderer.submit((LevelRenderer) (Object) this, levelRenderState, submitNodeCollector);
        PreviewRenderer.submit(levelRenderState, submitNodeCollector);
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
    //?} else if >=1.21.9 {
    /*@Inject(method = "submitBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeStorage;)V", at = @At("HEAD"))
    private void neroships$submitShips(PoseStack poseStack, LevelRenderState levelRenderState,
            SubmitNodeStorage submitNodeStorage, CallbackInfo ci) {
        ShipRenderer.submit((LevelRenderer) (Object) this, levelRenderState, submitNodeStorage);
        PreviewRenderer.submit(levelRenderState, submitNodeStorage);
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
    *///?} else if >=1.21.2 {
    /*@Inject(method = "renderBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/Camera;F)V",
            at = @At("HEAD"))
    private void neroships$renderShips(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource,
            MultiBufferSource.BufferSource crumblingBufferSource, net.minecraft.client.Camera camera,
            float partialTick, CallbackInfo ci) {
        ShipRenderer.render(bufferSource, camera, partialTick);
        PreviewRenderer.render(bufferSource, camera);
    }

    @Inject(method = "renderBlockOutline(Lnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lcom/mojang/blaze3d/vertex/PoseStack;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void neroships$outlineAtTheShip(net.minecraft.client.Camera camera,
            MultiBufferSource.BufferSource bufferSource, PoseStack poseStack, boolean translucentPass,
            CallbackInfo ci) {
        if (ShipRenderer.renderOutline(camera, bufferSource, translucentPass)) {
            ci.cancel();
        }
    }
    *///?} else {
    /*@org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.client.renderer.RenderBuffers renderBuffers;

    // The one outline call of the frame, for the block under the crosshair.
    @Inject(method = "renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/entity/Entity;DDD"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), cancellable = true)
    private void neroships$outlineAtTheShip(PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer consumer,
            net.minecraft.world.entity.Entity entity, double cameraX, double cameraY, double cameraZ,
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
            CallbackInfo ci) {
        boolean translucent = net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(state)
                .sortOnUpload();
        if (ShipRenderer.renderOutline(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera(),
                this.renderBuffers.bufferSource(), translucent)) {
            ci.cancel();
        }
    }
    *///?}

    // Before 1.21.2 renderLevel draws everything inline: the ships go in where the block entities start. Separate
    // blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
    //? if >=1.21 <1.21.2 {
    /*@Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void neroships$renderShips(net.minecraft.client.DeltaTracker deltaTracker, boolean renderBlockOutline,
            net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f frustumMatrix,
            org.joml.Matrix4f projectionMatrix, CallbackInfo ci) {
        ShipRenderer.render(this.renderBuffers.bufferSource(), camera,
                deltaTracker.getGameTimeDeltaPartialTick(false));
        PreviewRenderer.render(this.renderBuffers.bufferSource(), camera);
    }
    *///?} else if >=1.20.5 <1.21 {
    /*// 1.20.5 and 1.20.6: the frame's partial tick is a float, the pose a matrix.
    @Inject(method = "renderLevel(FJZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void neroships$renderShips(float partialTick, long finishNanoTime, boolean renderBlockOutline,
            net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f frustumMatrix,
            org.joml.Matrix4f projectionMatrix, CallbackInfo ci) {
        ShipRenderer.render(this.renderBuffers.bufferSource(), camera, partialTick);
        PreviewRenderer.render(this.renderBuffers.bufferSource(), camera);
    }
    *///?} else if <1.20.5 {
    /*// 1.20.4 and older: the frame starts from a PoseStack.
    @Inject(method = "renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void neroships$renderShips(PoseStack poseStack, float partialTick, long finishNanoTime,
            boolean renderBlockOutline, net.minecraft.client.Camera camera,
            net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f projectionMatrix,
            CallbackInfo ci) {
        ShipRenderer.render(this.renderBuffers.bufferSource(), camera, partialTick);
        PreviewRenderer.render(this.renderBuffers.bufferSource(), camera);
    }
    *///?}
}
