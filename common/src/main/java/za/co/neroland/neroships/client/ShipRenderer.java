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
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
//?}
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
//?}
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
//? if >=1.21.9 {
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
//? if >=26.2 {
import net.minecraft.util.ARGB;
//?}
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.PropellerBlock;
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
 * <p>
 * On 1.21.8 and older there is no submission stage: each ship's blocks are tessellated once through the block renderer
 * into a recorded mesh in ship space ({@code ShipMeshCache}, one vertex store per render type), and each frame that
 * mesh is replayed into the level's buffers through the frame's pose, so the per-frame cost is a transform per vertex,
 * not a block model per block. The mesh is rebuilt when the ship's drawable blocks are (a block aboard changed, a chunk
 * came or went, and every {@code ClientShips.RESCAN_TICKS} for light), at most one ship a frame. Block entities are
 * still drawn by their renderers every frame. The tint and light there are the plot's.
 */
public final class ShipRenderer {

    private ShipRenderer() {
    }

    /** Called from the level renderer each frame (see {@code LevelRendererMixin}). */
    //? if >=1.21.9 {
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
            if (ship.blockPositions.isEmpty() && ship.spinPositions.isEmpty()) {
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
            int drawable = positions.size();
            int total = drawable + ship.spinPositions.size();
            for (int i = 0; i < total; i++) {
                boolean spins = i >= drawable;
                BlockPos pos = spins ? ship.spinPositions.get(i - drawable) : positions.get(i);
                MovingBlockRenderState block = new MovingBlockRenderState();
                block.randomSeedPos = pos;
                block.blockPos = pos;
                block.blockState = spins ? spun(ship.spinStates.get(i - drawable), ship.spinFrame) : states.get(i);
                block.biome = biome;
                //? if >=26.1 {
                block.cardinalLighting = level.cardinalLighting();
                block.lightEngine = level.getLightEngine();
                //?} else {
                /*// Before 26.1 the moving block reads shade and light from a level.
                block.level = level;
                *///?}
                poseStack.pushPose();
                poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                        pos.getZ() - origin.z() - pivot.z());
                collector.submitMovingBlock(poseStack, block, 0);
                poseStack.popPose();
            }
            submitBlockEntities(level, ship, pose, camera, partialTick, blockEntities, poseStack, collector, state);
            ShipWater.submit(level, ship, pose, poseStack, collector);
            poseStack.popPose();
        }
    }
    //?} else {
    /*// poseStack is the frame's own pose: before 1.20.5 it holds the camera's rotation, from 1.20.5 the model view does.
    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffers,
            net.minecraft.client.Camera view, float partialTick) {
        if (ClientShips.ships().isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        Vec3 camera = view.getPosition();
        net.minecraft.client.renderer.block.BlockRenderDispatcher blocks = minecraft.getBlockRenderer();
        BlockEntityRenderDispatcher blockEntities = minecraft.getBlockEntityRenderDispatcher();
        ShipMeshCache.beginFrame();
        for (ClientShips.Ship ship : ClientShips.ships()) {
            if (ship.blockPositions.isEmpty() && ship.spinPositions.isEmpty()) {
                continue;
            }
            ShipPose pose = ship.pose(partialTick);
            poseStack.pushPose();
            poseStack.translate(pose.x() - camera.x, pose.y() - camera.y, pose.z() - camera.z);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) -pose.yaw()));
            ShipMeshCache.draw(ship, level, blocks, poseStack, buffers);
            // Propellers are never in the cached mesh: they are tessellated every frame with their spin frame.
            for (int i = 0; i < ship.spinPositions.size(); i++) {
                BlockPos pos = ship.spinPositions.get(i);
                BlockState spun = spun(ship.spinStates.get(i), ship.spinFrame);
                poseStack.pushPose();
                poseStack.translate(pos.getX() - ship.plotOrigin().x() - ship.pivot().x(),
                        pos.getY() - ship.plotOrigin().y() - ship.pivot().y(),
                        pos.getZ() - ship.plotOrigin().z() - ship.pivot().z());
                tesselate(blocks, level, spun, pos, poseStack,
                        buffers.getBuffer(net.minecraft.client.renderer.ItemBlockRenderTypes.getMovingBlockRenderType(spun)));
                poseStack.popPose();
            }
            renderBlockEntities(level, ship, pose, camera, partialTick, blockEntities, poseStack, buffers);
            ShipWater.render(level, ship, pose, poseStack, buffers);
            poseStack.popPose();
        }
    }
    *///?}

    /** A propeller's state drawn at spin frame {@code frame} (the world holds frame 0). */
    static BlockState spun(BlockState state, int frame) {
        if (frame == 0 || !state.hasProperty(PropellerBlock.FRAME)) {
            return state;
        }
        return state.setValue(PropellerBlock.FRAME, frame);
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
    //?} else if >=1.21.9 {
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
            drawShape(poseStack, buffers.getBuffer(RenderTypes.secondaryBlockOutline()), outline.shape(), -16777216,
                    7.0F);
        }
        // 0x66000000 is vanilla's black at alpha 102.
        int colour = outline.highContrast() ? -11010079 : 0x66000000;
        drawShape(poseStack, buffers.getBuffer(RenderTypes.lines()), outline.shape(), colour, lineWidth());
        buffers.endLastBatch();
        return true;
    }
    *///?} else {
    /*public static boolean renderOutline(PoseStack poseStack, net.minecraft.client.Camera view,
            MultiBufferSource.BufferSource buffers, boolean translucentPass) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || !(minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
                || hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        ClientShips.Ship ship = ShipPick.shipAt(pos);
        BlockState block = level.getBlockState(pos);
        if (ship == null || block.isAir()) {
            return false;
        }
        // Vanilla draws the outline in the pass of the block's layer; draw it there, and keep vanilla's out of both.
        if (net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(block).sortOnUpload()
                != translucentPass) {
            return true;
        }
        Vec3 camera = view.getPosition();
        ShipPose pose = ship.pose(minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        Point3 pivot = ship.pivot();
        Cell origin = ship.plotOrigin();
        poseStack.pushPose();
        poseStack.translate(pose.x() - camera.x, pose.y() - camera.y, pose.z() - camera.z);
        poseStack.mulPose(Axis.YP.rotationDegrees((float) -pose.yaw()));
        poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                pos.getZ() - origin.z() - pivot.z());
        net.minecraft.world.phys.shapes.VoxelShape shape = block.getShape(level, pos,
                net.minecraft.world.phys.shapes.CollisionContext.of(view.getEntity()));
        boolean highContrast = minecraft.options.highContrastBlockOutline().get();
        if (highContrast) {
            drawShape(poseStack, buffers.getBuffer(RenderTypes.secondaryBlockOutline()), shape, -16777216, 7.0F);
        }
        // 0x66000000 is vanilla's black at alpha 102.
        drawShape(poseStack, buffers.getBuffer(RenderTypes.lines()), shape, highContrast ? -11010079 : 0x66000000,
                lineWidth());
        poseStack.popPose();
        buffers.endLastBatch();
        return true;
    }
    *///?}

    //? if >=26.1 <26.2 {
    /*private static float lineWidth() {
        return Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    }
    *///?} else if >=1.21.11 <26.1 {
    /*private static float lineWidth() {
        return Minecraft.getInstance().getWindow().getAppropriateLineWidth();
    }
    *///?} else if <1.21.11 {
    /*// Before 1.21.11 the line width is render state, not a vertex attribute; drawShape ignores it.
    private static float lineWidth() {
        return 1.0F;
    }
    *///?}

    //? if >=1.21.11 <26.2 {
    /*private static void drawShape(PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer consumer,
            net.minecraft.world.phys.shapes.VoxelShape shape, int colour, float width) {
        net.minecraft.client.renderer.ShapeRenderer.renderShape(poseStack, consumer, shape, 0, 0, 0, colour, width);
    }
    *///?} else if >=1.21.2 <1.21.11 {
    /*private static void drawShape(PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer consumer,
            net.minecraft.world.phys.shapes.VoxelShape shape, int colour, float width) {
        net.minecraft.client.renderer.ShapeRenderer.renderShape(poseStack, consumer, shape, 0, 0, 0, colour);
    }
    *///?} else if <1.21.2 {
    /*// Before 1.21.2 vanilla's shape drawing is private to LevelRenderer: the same edge lines, drawn here.
    private static void drawShape(PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer consumer,
            net.minecraft.world.phys.shapes.VoxelShape shape, int colour, float width) {
        PoseStack.Pose last = poseStack.last();
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            float nx = (float) (x2 - x1);
            float ny = (float) (y2 - y1);
            float nz = (float) (z2 - z1);
            float length = net.minecraft.util.Mth.sqrt(nx * nx + ny * ny + nz * nz);
            nx /= length;
            ny /= length;
            nz /= length;
            edgeVertex(consumer, last, x1, y1, z1, colour, nx, ny, nz);
            edgeVertex(consumer, last, x2, y2, z2, colour, nx, ny, nz);
        });
    }
    *///?}

    // One end of an outline edge. Separate blocks rather than nested ones: Stonecutter does not open a branch that
    // holds a nested condition.
    //? if >=1.21 <1.21.2 {
    /*private static void edgeVertex(com.mojang.blaze3d.vertex.VertexConsumer consumer, PoseStack.Pose last,
            double x, double y, double z, int colour, float nx, float ny, float nz) {
        consumer.addVertex(last, (float) x, (float) y, (float) z).setColor(colour).setNormal(last, nx, ny, nz);
    }
    *///?} else if >=1.20.5 <1.21 {
    /*private static void edgeVertex(com.mojang.blaze3d.vertex.VertexConsumer consumer, PoseStack.Pose last,
            double x, double y, double z, int colour, float nx, float ny, float nz) {
        consumer.vertex(last, (float) x, (float) y, (float) z).color(colour).normal(last, nx, ny, nz).endVertex();
    }
    *///?} else if <1.20.5 {
    /*private static void edgeVertex(com.mojang.blaze3d.vertex.VertexConsumer consumer, PoseStack.Pose last,
            double x, double y, double z, int colour, float nx, float ny, float nz) {
        consumer.vertex(last.pose(), (float) x, (float) y, (float) z).color(colour)
                .normal(last.normal(), nx, ny, nz).endVertex();
    }
    *///?}

    /** The frame's partial tick for world interpolation (26.3 records it in the level render state). */
    //? if >=1.21.9 {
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

    // The block entity's render state as seen from plotCamera, or null when it draws nothing.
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
    //?} else {
    /*private static void renderBlockEntities(ClientLevel level, ClientShips.Ship ship, ShipPose pose, Vec3 camera,
            float partialTick, BlockEntityRenderDispatcher dispatcher, PoseStack poseStack,
            MultiBufferSource buffers) {
        Cell origin = ship.plotOrigin();
        Point3 pivot = ship.pivot();
        Point3 local = new ShipTransform(pose, pivot).toShip(new Point3(camera.x, camera.y, camera.z));
        Vec3 plotCamera = new Vec3(origin.x() + local.x(), origin.y() + local.y(), origin.z() + local.z());
        for (long key : ship.chunks) {
            LevelChunk chunk = level.getChunkSource().getChunk(ChunkPos.getX(key), ChunkPos.getZ(key), false);
            if (chunk == null) {
                continue;
            }
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                BlockPos pos = be.getBlockPos();
                int x = pos.getX() - origin.x();
                int y = pos.getY() - origin.y();
                int z = pos.getZ() - origin.z();
                if (x < 0 || y < 0 || z < 0 || x >= ship.size().x() || y >= ship.size().y() || z >= ship.size().z()) {
                    continue;
                }
                poseStack.pushPose();
                poseStack.translate(x - pivot.x(), y - pivot.y(), z - pivot.z());
                renderBlockEntity(dispatcher, be, partialTick, poseStack, buffers, plotCamera);
                poseStack.popPose();
            }
        }
    }

    // Draws one block entity as seen from plotCamera, lit by its plot position, as vanilla's dispatcher would.
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void renderBlockEntity(BlockEntityRenderDispatcher dispatcher, BlockEntity be, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers, Vec3 plotCamera) {
        BlockEntityRenderer renderer = dispatcher.getRenderer(be);
        if (renderer == null || !be.hasLevel() || !be.getType().isValid(be.getBlockState())
                || !renderer.shouldRender(be, plotCamera)) {
            return;
        }
        int light = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos());
        draw(renderer, be, partialTick, poseStack, buffers, light, plotCamera);
    }
    *///?}

    // Separate blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
    //? if >=1.21.5 <1.21.9 {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(BlockEntityRenderer renderer, BlockEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, Vec3 plotCamera) {
        renderer.render(be, partialTick, poseStack, buffers, light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, plotCamera);
    }

    // One block's model at the pose, lit and tinted from its plot position (what a falling block does); ShipMeshCache
    // records it once into its mesh.
    static void tesselate(net.minecraft.client.renderer.block.BlockRenderDispatcher blocks,
            ClientLevel level, BlockState block, BlockPos pos, PoseStack poseStack,
            com.mojang.blaze3d.vertex.VertexConsumer consumer) {
        blocks.getModelRenderer().tesselateBlock(level,
                blocks.getBlockModel(block).collectParts(net.minecraft.util.RandomSource.create(block.getSeed(pos))),
                block, pos, poseStack, consumer, false, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }
    *///?} else if <1.21.5 {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(BlockEntityRenderer renderer, BlockEntity be, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, Vec3 plotCamera) {
        renderer.render(be, partialTick, poseStack, buffers, light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }

    // One block's model at the pose, lit and tinted from its plot position (what a falling block does); ShipMeshCache
    // records it once into its mesh.
    static void tesselate(net.minecraft.client.renderer.block.BlockRenderDispatcher blocks,
            ClientLevel level, BlockState block, BlockPos pos, PoseStack poseStack,
            com.mojang.blaze3d.vertex.VertexConsumer consumer) {
        blocks.getModelRenderer().tesselateBlock(level, blocks.getBlockModel(block), block, pos, poseStack, consumer,
                false, net.minecraft.util.RandomSource.create(), block.getSeed(pos),
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }
    *///?}
}
