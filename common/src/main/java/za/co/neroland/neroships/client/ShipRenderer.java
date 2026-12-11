package za.co.neroland.neroships.client;

import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
//? if <26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
*///?}
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * Submits each tracked ship's blocks and block entities at the ship's pose, turned about its pivot (the helm cell's
 * centre) and interpolated between client ticks. Blocks go through vanilla's moving-block path (the one falling blocks
 * use); block entities through their own renderers, asked as if the camera stood where it stands relative to the ship,
 * but in the plot. Lighting is the plot's own light (the ship's blocks lit as they stand in storage: sky light by day,
 * dark by night, their own light sources), and tints use the biome under the ship. The block outline of a ship block
 * under the crosshair is drawn the same way, at the ship.
 */
public final class ShipRenderer {

    private ShipRenderer() {
    }

    /** Called from the level renderer each frame (see {@code LevelRendererMixin}). */
    public static void submit(LevelRenderer levelRenderer, LevelRenderState state, SubmitNodeCollector collector) {
        if (ClientShips.ships().isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || state.cameraRenderState == null || state.cameraRenderState.pos == null) {
            return;
        }
        Vec3 camera = state.cameraRenderState.pos;
        float partialTick = partialTicks(state);
        BlockEntityRenderDispatcher blockEntities = levelRenderer.blockEntityRenderDispatcher();
        PoseStack poseStack = new PoseStack();
        for (ClientShips.Ship ship : ClientShips.ships()) {
            if (ship.blockPositions.isEmpty()) {
                continue;
            }
            ShipPose pose = ship.pose(partialTick);
            Point3 pivot = ship.pivot();
            Cell origin = ship.plotOrigin();
            poseStack.pushPose();
            poseStack.translate(pose.x() - camera.x, pose.y() - camera.y, pose.z() - camera.z);
            // Ship yaw is clockwise from above; a Y-axis rotation by -yaw maps +X towards +Z the same way.
            poseStack.rotateDegrees(Axis.YP, (float) -pose.yaw());
            Holder<Biome> biome = level.getBiome(BlockPos.containing(pose.x(), pose.y(), pose.z()));
            List<BlockPos> positions = ship.blockPositions;
            List<BlockState> states = ship.blockStates;
            for (int i = 0; i < positions.size(); i++) {
                BlockPos pos = positions.get(i);
                MovingBlockRenderState block = new MovingBlockRenderState();
                block.randomSeedPos = pos;
                block.blockPos = pos;
                block.blockState = states.get(i);
                block.biome = biome;
                block.cardinalLighting = level.cardinalLighting();
                block.lightEngine = level.getLightEngine();
                poseStack.pushPose();
                poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                        pos.getZ() - origin.z() - pivot.z());
                collector.submitMovingBlock(poseStack, block, 0);
                poseStack.popPose();
            }
            submitBlockEntities(level, ship, pose, camera, partialTick, blockEntities, poseStack, collector, state);
            poseStack.popPose();
        }
    }

    /**
     * Draws the block outline when the crosshair is on a ship block (see {@code ShipPick}): at the block where the ship
     * shows it, turned with the ship, in vanilla's colours and line width. Returns false (vanilla draws it) for any
     * other block.
     */
    //? if >=26.2 {
    public static boolean submitOutline(LevelRenderState state, SubmitNodeCollector collector) {
        BlockOutlineRenderState outline = state.blockOutlineRenderState;
        if (outline == null || state.cameraRenderState == null || state.cameraRenderState.pos == null) {
            return false;
        }
        BlockPos pos = outline.pos();
        ClientShips.Ship ship = ShipPick.shipAt(pos);
        if (ship == null) {
            return false;
        }
        Vec3 camera = state.cameraRenderState.pos;
        ShipPose pose = ship.pose(partialTicks(state));
        Point3 pivot = ship.pivot();
        Cell origin = ship.plotOrigin();
        PoseStack poseStack = new PoseStack();
        poseStack.translate(pose.x() - camera.x, pose.y() - camera.y, pose.z() - camera.z);
        poseStack.rotateDegrees(Axis.YP, (float) -pose.yaw());
        poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                pos.getZ() - origin.z() - pivot.z());
        GameRenderer gameRenderer = Minecraft.getInstance().gameRenderer;
        if (outline.highContrast()) {
            //? if >=26.3 {
            collector.submitShapeOutline(poseStack, outline.shape(), RenderTypes.lines(), -16777216, 7.0F,
                    outline.isTranslucent());
            //?} else {
            /*collector.submitShapeOutline(poseStack, outline.shape(), RenderTypes.secondaryBlockOutline(), -16777216,
                    7.0F, outline.isTranslucent());
            *///?}
        }
        int colour = outline.highContrast() ? -11010079 : ARGB.black(102);
        RenderType type;
        // 26.3 added the depth-biased and translucent outline types; before it vanilla draws plain lines.
        //? if >=26.3 {
        if (outline.highContrast()) {
            type = RenderTypes.linesDepthBias();
        } else if (gameRenderer.useImprovedTransparency()) {
            type = RenderTypes.linesTranslucentNoDepthWrite();
        } else {
            type = RenderTypes.linesTranslucent();
        }
        //?} else {
        /*type = RenderTypes.lines();
        *///?}
        collector.submitShapeOutline(poseStack, outline.shape(), type, colour,
                gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth, outline.isTranslucent());
        return true;
    }
    //?} else {
    /*public static boolean renderOutline(LevelRenderState state, MultiBufferSource.BufferSource buffers,
            boolean translucentPass) {
        BlockOutlineRenderState outline = state.blockOutlineRenderState;
        if (outline == null || state.cameraRenderState == null || state.cameraRenderState.pos == null) {
            return false;
        }
        BlockPos pos = outline.pos();
        ClientShips.Ship ship = ShipPick.shipAt(pos);
        if (ship == null) {
            return false;
        }
        // Before 26.2 vanilla draws the outline twice (solid, then translucent pass); draw it in the pass vanilla
        // would have used, and keep vanilla's own out of both.
        if (outline.isTranslucent() != translucentPass) {
            return true;
        }
        Vec3 camera = state.cameraRenderState.pos;
        ShipPose pose = ship.pose(partialTicks(state));
        Point3 pivot = ship.pivot();
        Cell origin = ship.plotOrigin();
        PoseStack poseStack = new PoseStack();
        poseStack.translate(pose.x() - camera.x, pose.y() - camera.y, pose.z() - camera.z);
        poseStack.rotateDegrees(Axis.YP, (float) -pose.yaw());
        poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                pos.getZ() - origin.z() - pivot.z());
        if (outline.highContrast()) {
            ShapeRenderer.renderShape(poseStack, buffers.getBuffer(RenderTypes.secondaryBlockOutline()),
                    outline.shape(), 0, 0, 0, -16777216, 7.0F);
        }
        int colour = outline.highContrast() ? -11010079 : ARGB.black(102);
        ShapeRenderer.renderShape(poseStack, buffers.getBuffer(RenderTypes.lines()), outline.shape(), 0, 0, 0, colour,
                Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth);
        buffers.endLastBatch();
        return true;
    }
    *///?}

    /** The frame's partial tick for world interpolation (26.3 records it in the level render state). */
    private static float partialTicks(LevelRenderState state) {
        //? if >=26.3 {
        return state.worldPartialTicks;
        //?} else {
        /*return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        *///?}
    }

    private static void submitBlockEntities(ClientLevel level, ClientShips.Ship ship, ShipPose pose, Vec3 camera,
            float partialTick, BlockEntityRenderDispatcher dispatcher, PoseStack poseStack,
            SubmitNodeCollector collector, LevelRenderState state) {
        for (long key : ship.chunks) {
            LevelChunk chunk = level.getChunkSource().getChunk(ChunkPos.getX(key), ChunkPos.getZ(key), false);
            if (chunk != null && !chunk.getBlockEntities().isEmpty()) {
                submitBlockEntities(ship, chunk.getBlockEntities(), pose, camera, partialTick, dispatcher, poseStack,
                        collector, state);
            }
        }
    }

    private static void submitBlockEntities(ClientShips.Ship ship, Map<BlockPos, BlockEntity> found, ShipPose pose,
            Vec3 camera, float partialTick, BlockEntityRenderDispatcher dispatcher, PoseStack poseStack,
            SubmitNodeCollector collector, LevelRenderState state) {
        Cell origin = ship.plotOrigin();
        Point3 pivot = ship.pivot();
        Point3 local = new ShipTransform(pose, pivot).toShip(new Point3(camera.x, camera.y, camera.z));
        Vec3 plotCamera = new Vec3(origin.x() + local.x(), origin.y() + local.y(), origin.z() + local.z());
        for (BlockEntity be : found.values()) {
            BlockPos pos = be.getBlockPos();
            int x = pos.getX() - origin.x();
            int y = pos.getY() - origin.y();
            int z = pos.getZ() - origin.z();
            if (x < 0 || y < 0 || z < 0 || x >= ship.size().x() || y >= ship.size().y() || z >= ship.size().z()) {
                continue;
            }
            BlockEntityRenderState renderState = extract(dispatcher, be, partialTick, plotCamera);
            if (renderState == null) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(x - pivot.x(), y - pivot.y(), z - pivot.z());
            dispatcher.submit(renderState, poseStack, collector, state.cameraRenderState);
            poseStack.popPose();
        }
    }

    /** The block entity's render state as seen from {@code plotCamera}, or null when it draws nothing. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockEntityRenderState extract(BlockEntityRenderDispatcher dispatcher, BlockEntity be,
            float partialTick, Vec3 plotCamera) {
        BlockEntityRenderer renderer = dispatcher.getRenderer(be);
        if (renderer == null || !be.hasLevel() || !be.getType().isValid(be.getBlockState())
                || !renderer.shouldRender(be, plotCamera)) {
            return null;
        }
        BlockEntityRenderState renderState = (BlockEntityRenderState) renderer.createRenderState();
        renderer.extractRenderState(be, renderState, partialTick, plotCamera, null);
        return renderState;
    }
}
