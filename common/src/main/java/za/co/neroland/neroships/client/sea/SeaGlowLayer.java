package za.co.neroland.neroships.client.sea;

import com.mojang.blaze3d.vertex.PoseStack;
//? if <1.21.9 {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
*///?}

import java.util.function.Function;

//? if <1.21.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if <1.21.11 {
/*import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?}
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
//? if <1.21.2 {
/*import net.minecraft.world.entity.Mob;
*///?}

/** Draws the creature's glow sheet (eyes, lit fin tips, brine) at full brightness over it. */
//? if >=1.21.2 {
final class SeaGlowLayer extends RenderLayer<SeaRenderState, SeaModel> {
//?} else {
/*final class SeaGlowLayer extends RenderLayer<Mob, SeaModel> {
*///?}

    private static final int FULL_BRIGHT = 0xF000F0;

    private final Function<SeaPose, Identifier> sheet;

    //? if >=1.21.2 {
    SeaGlowLayer(RenderLayerParent<SeaRenderState, SeaModel> parent, Function<SeaPose, Identifier> sheet) {
    //?} else {
    /*SeaGlowLayer(RenderLayerParent<Mob, SeaModel> parent, Function<SeaPose, Identifier> sheet) {
    *///?}
        super(parent);
        this.sheet = sheet;
    }

    //? if >=26.3 {
    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SeaRenderState state, float yRot,
            float xRot) {
        if (!state.isInvisible && state.sea.death <= 0) {
            collector.submitModel(getParentModel(), state, poseStack, RenderTypes.eyes(sheet.apply(state.sea)),
                    FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
        }
    }
    //?} else if >=1.21.11 {
    /*@Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SeaRenderState state, float yRot,
            float xRot) {
        if (!state.isInvisible && state.sea.death <= 0) {
            collector.submitModel(getParentModel(), state, poseStack, RenderTypes.eyes(sheet.apply(state.sea)),
                    FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor, null);
        }
    }
    *///?} else if >=1.21.9 {
    /*@Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SeaRenderState state, float yRot,
            float xRot) {
        if (!state.isInvisible && state.sea.death <= 0) {
            collector.submitModel(getParentModel(), state, poseStack, RenderType.eyes(sheet.apply(state.sea)),
                    FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor, null);
        }
    }
    *///?} else if >=1.21.2 {
    /*@Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, SeaRenderState state, float yRot,
            float xRot) {
        if (!state.isInvisible && state.sea.death <= 0) {
            glow(poseStack, buffers, state.sea);
        }
    }
    *///?} else {
    /*@Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, Mob entity, float limbSwing,
            float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!entity.isInvisible() && getParentModel().sea.death <= 0) {
            glow(poseStack, buffers, getParentModel().sea);
        }
    }
    *///?}

    //? if >=1.21 && <1.21.9 {
    /*private void glow(PoseStack poseStack, MultiBufferSource buffers, SeaPose sea) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(sheet.apply(sea)));
        getParentModel().renderToBuffer(poseStack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
    }
    *///?}
    //? if <1.21 {
    /*private void glow(PoseStack poseStack, MultiBufferSource buffers, SeaPose sea) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(sheet.apply(sea)));
        getParentModel().renderToBuffer(poseStack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }
    *///?}
}
