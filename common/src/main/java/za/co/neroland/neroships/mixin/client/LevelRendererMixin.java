package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;

import za.co.neroland.neroships.client.ShipRenderer;

/**
 * Draws the tracked ships. {@code submitFeatures} is where the level's entities, block entities and moving blocks are
 * submitted each frame; the ships' blocks and block entities are submitted there too, at their interpolated poses. One
 * injection on all three loaders, no loader render event.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "submitFeatures(Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V", at = @At("HEAD"))
    private void neroships$submitShips(LevelRenderState levelRenderState, SubmitNodeCollector submitNodeCollector,
            boolean renderOutline, CallbackInfo ci) {
        ShipRenderer.submit((LevelRenderer) (Object) this, levelRenderState, submitNodeCollector);
    }
}
