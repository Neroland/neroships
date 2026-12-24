package za.co.neroland.neroships.client;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

//? if >=1.21.11 {
import net.minecraft.client.Minecraft;
//?}
//? if <1.21.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
//? if <1.21.11 {
/*import net.minecraft.client.renderer.RenderType;
*///?}
import net.minecraft.client.renderer.rendertype.RenderTypes;
//? if >=1.21.9 {
import net.minecraft.client.renderer.state.level.LevelRenderState;
//?}
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.ship.hull.Cell;

/** Draws this player's open launch preview in the world as lines ({@link PreviewLines}), beside the ships. */
public final class PreviewRenderer {

    private PreviewRenderer() {
    }

    //? if >=1.21.9 {
    /** Called from the level renderer each frame, after the ships (see {@code LevelRendererMixin}). */
    public static void submit(LevelRenderState state, SubmitNodeCollector collector) {
        List<PreviewLines.Line> lines = ClientPreview.lines();
        if (lines.isEmpty() || state.cameraRenderState == null || state.cameraRenderState.pos == null) {
            return;
        }
        collector.submitCustomGeometry(at(new PoseStack(), state.cameraRenderState.pos), RenderTypes.lines(),
                (pose, consumer) -> draw(lines, pose, consumer));
    }
    //?} else {
    /*// Called from the level renderer each frame, after the ships (see {@code LevelRendererMixin}).
    public static void render(PoseStack frame, MultiBufferSource buffers,
            net.minecraft.client.Camera view) {
        List<PreviewLines.Line> lines = ClientPreview.lines();
        if (lines.isEmpty()) {
            return;
        }
        frame.pushPose();
        draw(lines, at(frame, view.getPosition()).last(), buffers.getBuffer(RenderTypes.lines()));
        frame.popPose();
    }
    *///?}

    private static PoseStack at(PoseStack poseStack, Vec3 camera) {
        Cell min = ClientPreview.view().min();
        poseStack.translate(min.x() - camera.x, min.y() - camera.y, min.z() - camera.z);
        return poseStack;
    }

    private static void draw(List<PreviewLines.Line> lines, PoseStack.Pose pose, VertexConsumer consumer) {
        float width = lineWidth();
        for (PreviewLines.Line l : lines) {
            float nx = l.x2() - l.x1();
            float ny = l.y2() - l.y1();
            float nz = l.z2() - l.z1();
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (length == 0) {
                continue;
            }
            float w = l.bold() ? width * 2 : width;
            vertex(consumer, pose, l.x1(), l.y1(), l.z1(), l.colour(), nx / length, ny / length, nz / length, w);
            vertex(consumer, pose, l.x2(), l.y2(), l.z2(), l.colour(), nx / length, ny / length, nz / length, w);
        }
    }

    //? if >=26.1 {
    private static float lineWidth() {
        return Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    }
    //?} else if >=1.21.11 {
    /*private static float lineWidth() {
        return Minecraft.getInstance().getWindow().getAppropriateLineWidth();
    }
    *///?} else {
    /*// Before 1.21.11 the line width is render state, not a vertex attribute: every line is as thick as the outline.
    private static float lineWidth() {
        return 1.0F;
    }
    *///?}

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int colour,
            float nx, float ny, float nz, float width) {
        //? if >=1.21.11 {
        consumer.addVertex(pose, x, y, z).setColor(colour).setNormal(pose, nx, ny, nz).setLineWidth(width);
        //?} else if >=1.21 {
        /*consumer.addVertex(pose, x, y, z).setColor(colour).setNormal(pose, nx, ny, nz);
        *///?} else if >=1.20.5 {
        /*consumer.vertex(pose, x, y, z).color(colour).normal(pose, nx, ny, nz).endVertex();
        *///?} else {
        /*consumer.vertex(pose.pose(), x, y, z).color(colour).normal(pose.normal(), nx, ny, nz).endVertex();
        *///?}
    }
}
