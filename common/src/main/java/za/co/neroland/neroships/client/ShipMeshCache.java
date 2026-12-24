package za.co.neroland.neroships.client;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

//? if >=26.1 {
import net.minecraft.client.Minecraft;
//?}
import net.minecraft.client.multiplayer.ClientLevel;
//? if <26.1 {
/*import net.minecraft.client.renderer.ItemBlockRenderTypes;
*///?}
//? if <1.21.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
//? if <26.1 {
/*import net.minecraft.client.renderer.block.BlockRenderDispatcher;
*///?}
//? if >=26.1 {
import net.minecraft.client.renderer.block.ModelBlockRenderer;
//?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.block.MovingBlockRenderState;
//?}
//? if >=26.1 {
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//?}
import net.minecraft.client.renderer.rendertype.RenderType;
//? if >=26.1 {
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?}
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * Each ship's drawable blocks as a recorded mesh, so a frame costs a transform per vertex and not a block model per
 * block. The blocks are tessellated once through vanilla's block renderer into a recording vertex consumer, in ship
 * space (each block moved only to its place about the pivot: no camera, no yaw), one {@link VertexStore} per
 * moving-block render type. Each frame the recorded vertices are replayed through the frame's pose (camera and yaw),
 * position by the pose matrix and normal by the normal matrix: on 1.21.9 and newer as custom geometry submitted with
 * the rest of the frame, before that straight into the level's buffers.
 *
 * <p>Light and tint are baked as the blocks are tessellated: light from the plot, tint from the biome under the ship
 * (from the plot on 1.21.8 and older). Sky light stays a light level, so day and night still follow the lightmap. A
 * mesh is rebuilt when the ship's drawable blocks are ({@code ClientShips} bumps {@code blocksVersion}: a block aboard
 * changed, a chunk came or went, and every {@code RESCAN_TICKS}, staggered by ship id, which also picks up light
 * changes) or when the ship enters another biome, at most one ship a frame and not within a few frames of its last
 * build; a ship with no mesh yet builds at once. The mesh lives on the ship record, so it goes when the ship is
 * untracked or the level changes. Render thread only.
 */
final class ShipMeshCache {

    /** Meshes refreshed in one frame (a ship without a mesh is built regardless). */
    private static final int REBUILDS_PER_FRAME = 1;
    /** A mesh is refreshed at most this often, in frames, so a ship that changes every tick cannot take every one. */
    private static final int MIN_FRAMES_BETWEEN = 5;
    /** Vertices a render type's store holds before it first grows. */
    private static final int INITIAL_VERTICES = 1024;

    private static int frame;
    private static int budget;

    private ShipMeshCache() {
    }

    /** Called once at the start of each frame's ship drawing. */
    static void beginFrame() {
        frame++;
        budget = REBUILDS_PER_FRAME;
    }

    /** Whether the ship's mesh must be built now: it has none, or it is out of date and the frame allows. */
    private static boolean mustBuild(Mesh mesh, ClientShips.Ship ship, Holder<Biome> biome) {
        if (mesh == null) {
            return true;
        }
        boolean stale = mesh.version != ship.blocksVersion || mesh.biome != biome;
        if (!stale || budget <= 0 || frame - mesh.frame < MIN_FRAMES_BETWEEN) {
            return false;
        }
        budget--;
        return true;
    }

    /**
     * Submits the ship's blocks through {@code poseStack} (standing at the ship's pivot, turned with it, relative to
     * the camera), one custom geometry per render type.
     */
    //? if >=1.21.9 {
    static void submit(ClientShips.Ship ship, ClientLevel level, Holder<Biome> biome, PoseStack poseStack,
            SubmitNodeCollector collector) {
        Mesh mesh = ship.mesh instanceof Mesh m ? m : null;
        if (mustBuild(mesh, ship, biome)) {
            mesh = build(ship, level, biome);
            ship.mesh = mesh;
        }
        for (int t = 0; t < mesh.types.length; t++) {
            VertexStore store = mesh.stores[t];
            if (store.count() > 0) {
                collector.submitCustomGeometry(poseStack, mesh.types[t],
                        (pose, out) -> emit(out, store, pose.pose(), pose.normal()));
            }
        }
    }
    //?} else {
    /*static void draw(ClientShips.Ship ship, ClientLevel level, BlockRenderDispatcher blocks, PoseStack poseStack,
            MultiBufferSource buffers) {
        Mesh mesh = ship.mesh instanceof Mesh m ? m : null;
        if (mustBuild(mesh, ship, null)) {
            mesh = build(ship, level, blocks);
            ship.mesh = mesh;
        }
        PoseStack.Pose last = poseStack.last();
        for (int t = 0; t < mesh.types.length; t++) {
            VertexStore store = mesh.stores[t];
            if (store.count() > 0) {
                emit(buffers.getBuffer(mesh.types[t]), store, last.pose(), last.normal());
            }
        }
    }
    *///?}

    // Tessellates every drawable block of the ship once, in ship space, into one store per render type. From 1.21.9 a
    // block is read through vanilla's moving-block view, as a block submitted on its own would be: alone, with the
    // plot's light at its place and the tint of the biome under the ship.
    //? if >=26.1 {
    private static Mesh build(ClientShips.Ship ship, ClientLevel level, Holder<Biome> biome) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean cutoutLeaves = minecraft.options.cutoutLeaves().get();
        ModelBlockRenderer renderer = new ModelBlockRenderer(minecraft.options.ambientOcclusion().get(), false,
                minecraft.getBlockColors());
        var models = minecraft.getModelManager().getBlockStateModelSet();
        Map<RenderType, Recorder> recorders = new LinkedHashMap<>();
        PoseStack poseStack = new PoseStack();
        Point3 pivot = ship.pivot();
        Cell origin = ship.plotOrigin();
        for (int i = 0; i < ship.blockPositions.size(); i++) {
            BlockState state = ship.blockStates.get(i);
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            BlockPos pos = ship.blockPositions.get(i);
            MovingBlockRenderState block = moving(level, biome, pos, state);
            boolean opaque = ModelBlockRenderer.forceOpaque(cutoutLeaves, state);
            renderer.tesselateBlock((x, y, z, quad, instance) -> {
                Recorder out = recorder(recorders, type(opaque ? ChunkSectionLayer.SOLID : quad.materialInfo().layer()));
                poseStack.pushPose();
                poseStack.translate(x, y, z);
                out.putBakedQuad(poseStack.last(), quad, instance);
                poseStack.popPose();
            }, (float) (pos.getX() - origin.x() - pivot.x()), (float) (pos.getY() - origin.y() - pivot.y()),
                    (float) (pos.getZ() - origin.z() - pivot.z()), block, pos, state, models.get(state),
                    state.getSeed(pos));
        }
        return mesh(ship, biome, recorders);
    }

    private static RenderType type(ChunkSectionLayer layer) {
        return switch (layer) {
            case SOLID -> RenderTypes.solidMovingBlock();
            case CUTOUT -> RenderTypes.cutoutMovingBlock();
            case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
        };
    }
    //?} else if >=1.21.9 {
    /*private static Mesh build(ClientShips.Ship ship, ClientLevel level, Holder<Biome> biome) {
        BlockRenderDispatcher blocks = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
        Map<RenderType, Recorder> recorders = new LinkedHashMap<>();
        PoseStack poseStack = new PoseStack();
        Point3 pivot = ship.pivot();
        Cell origin = ship.plotOrigin();
        for (int i = 0; i < ship.blockPositions.size(); i++) {
            BlockState state = ship.blockStates.get(i);
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            BlockPos pos = ship.blockPositions.get(i);
            poseStack.pushPose();
            poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                    pos.getZ() - origin.z() - pivot.z());
            blocks.getModelRenderer().tesselateBlock(moving(level, biome, pos, state),
                    blocks.getBlockModel(state).collectParts(
                            net.minecraft.util.RandomSource.create(state.getSeed(pos))),
                    state, pos, poseStack, recorder(recorders, ItemBlockRenderTypes.getMovingBlockRenderType(state)),
                    false, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        return mesh(ship, biome, recorders);
    }
    *///?} else {
    /*private static Mesh build(ClientShips.Ship ship, ClientLevel level, BlockRenderDispatcher blocks) {
        Map<RenderType, Recorder> recorders = new LinkedHashMap<>();
        PoseStack poseStack = new PoseStack();
        Point3 pivot = ship.pivot();
        Cell origin = ship.plotOrigin();
        for (int i = 0; i < ship.blockPositions.size(); i++) {
            BlockState state = ship.blockStates.get(i);
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            BlockPos pos = ship.blockPositions.get(i);
            poseStack.pushPose();
            poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                    pos.getZ() - origin.z() - pivot.z());
            ShipRenderer.tesselate(blocks, level, state, pos, poseStack,
                    recorder(recorders, ItemBlockRenderTypes.getMovingBlockRenderType(state)));
            poseStack.popPose();
        }
        return mesh(ship, null, recorders);
    }
    *///?}

    /** One block as vanilla's moving-block path reads it: alone, lit at its plot position, tinted by {@code biome}. */
    //? if >=26.1 {
    static MovingBlockRenderState moving(ClientLevel level, Holder<Biome> biome, BlockPos pos, BlockState state) {
        MovingBlockRenderState block = new MovingBlockRenderState();
        block.randomSeedPos = pos;
        block.blockPos = pos;
        block.blockState = state;
        block.biome = biome;
        block.cardinalLighting = level.cardinalLighting();
        block.lightEngine = level.getLightEngine();
        return block;
    }
    //?} else if >=1.21.9 {
    /*static MovingBlockRenderState moving(ClientLevel level, Holder<Biome> biome, BlockPos pos, BlockState state) {
        MovingBlockRenderState block = new MovingBlockRenderState();
        block.randomSeedPos = pos;
        block.blockPos = pos;
        block.blockState = state;
        block.biome = biome;
        block.level = level;
        return block;
    }
    *///?}

    private static Recorder recorder(Map<RenderType, Recorder> recorders, RenderType type) {
        return recorders.computeIfAbsent(type, t -> new Recorder(new VertexStore(INITIAL_VERTICES)));
    }

    private static Mesh mesh(ClientShips.Ship ship, Holder<Biome> biome, Map<RenderType, Recorder> recorders) {
        RenderType[] types = new RenderType[recorders.size()];
        VertexStore[] stores = new VertexStore[recorders.size()];
        int t = 0;
        for (Map.Entry<RenderType, Recorder> e : recorders.entrySet()) {
            VertexStore store = e.getValue().store;
            store.trim();
            types[t] = e.getKey();
            stores[t] = store;
            t++;
        }
        return new Mesh(ship.blocksVersion, biome, frame, types, stores);
    }

    // Replays a store through the frame's pose: the matrices are read once, each vertex transformed by hand.
    private static void emit(VertexConsumer out, VertexStore store, Matrix4f m, Matrix3f n) {
        float m00 = m.m00();
        float m01 = m.m01();
        float m02 = m.m02();
        float m10 = m.m10();
        float m11 = m.m11();
        float m12 = m.m12();
        float m20 = m.m20();
        float m21 = m.m21();
        float m22 = m.m22();
        float m30 = m.m30();
        float m31 = m.m31();
        float m32 = m.m32();
        float n00 = n.m00();
        float n01 = n.m01();
        float n02 = n.m02();
        float n10 = n.m10();
        float n11 = n.m11();
        float n12 = n.m12();
        float n20 = n.m20();
        float n21 = n.m21();
        float n22 = n.m22();
        float[] f = store.floats();
        int[] c = store.ints();
        int count = store.count();
        int fo = 0;
        int io = 0;
        for (int v = 0; v < count; v++) {
            float x = f[fo];
            float y = f[fo + 1];
            float z = f[fo + 2];
            float nx = f[fo + 5];
            float ny = f[fo + 6];
            float nz = f[fo + 7];
            put(out, m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31,
                    m02 * x + m12 * y + m22 * z + m32, c[io], f[fo + 3], f[fo + 4], c[io + 1],
                    n00 * nx + n10 * ny + n20 * nz, n01 * nx + n11 * ny + n21 * nz, n02 * nx + n12 * ny + n22 * nz);
            fo += VertexStore.FLOATS;
            io += VertexStore.INTS;
        }
    }

    /** One ship's recorded blocks, and the blocks version, biome and frame they were recorded at. */
    private static final class Mesh {
        final int version;
        final Holder<Biome> biome;
        final int frame;
        final RenderType[] types;
        final VertexStore[] stores;

        Mesh(int version, Holder<Biome> biome, int frame, RenderType[] types, VertexStore[] stores) {
            this.version = version;
            this.biome = biome;
            this.frame = frame;
            this.types = types;
            this.stores = stores;
        }
    }

    // The recording consumer and the replayed vertex, 1.21 and newer: a vertex is begun by addVertex and filled in by the
    // setters (no end call). The overlay is always none for blocks, so it is not recorded. The setters blocks never use,
    // which came later, are in the bases below.
    //? if >=1.21 {
    private static final class Recorder extends Unused {
        final VertexStore store;

        Recorder(VertexStore store) {
            this.store = store;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            store.begin(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            store.colour(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            store.colour(argb);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            store.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            store.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            store.normal(x, y, z);
            return this;
        }
    }

    private static void put(VertexConsumer out, float x, float y, float z, int colour, float u, float v, int light,
            float nx, float ny, float nz) {
        out.addVertex(x, y, z, colour, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
    }
    //?}

    //? if >=26.3 {
    private abstract static class Unused implements VertexConsumer {
        @Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
    //?} else if >=1.21.11 {
    /*private abstract static class Unused implements VertexConsumer {
        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
    *///?} else if >=1.21 {
    /*private abstract static class Unused implements VertexConsumer {
    }
    *///?}

    // The recording consumer and the replayed vertex before 1.21: a vertex is begun by vertex(..), filled in by the
    // setters and closed by endVertex; a default colour, when set, replaces the colour given.
    //? if <1.21 {
    /*private static final class Recorder implements VertexConsumer {
        final VertexStore store;
        private boolean defaulted;
        private int defaultArgb = -1;

        Recorder(VertexStore store) {
            this.store = store;
        }

        public VertexConsumer vertex(double x, double y, double z) {
            store.begin((float) x, (float) y, (float) z);
            return this;
        }

        public VertexConsumer color(int r, int g, int b, int a) {
            if (!defaulted) {
                store.colour(r, g, b, a);
            }
            return this;
        }

        public VertexConsumer uv(float u, float v) {
            store.uv(u, v);
            return this;
        }

        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        public VertexConsumer uv2(int u, int v) {
            store.light(u, v);
            return this;
        }

        public VertexConsumer normal(float x, float y, float z) {
            store.normal(x, y, z);
            return this;
        }

        public void endVertex() {
            if (defaulted) {
                store.colour(defaultArgb);
            }
        }

        public void defaultColor(int r, int g, int b, int a) {
            defaulted = true;
            defaultArgb = (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
        }

        public void unsetDefaultColor() {
            defaulted = false;
        }
    }

    // The half-step keeps the float colour from rounding down a level when the buffer turns it back into a byte.
    private static void put(VertexConsumer out, float x, float y, float z, int colour, float u, float v, int light,
            float nx, float ny, float nz) {
        out.vertex(x, y, z, ((colour >> 16 & 0xFF) + 0.5F) / 255.0F, ((colour >> 8 & 0xFF) + 0.5F) / 255.0F,
                ((colour & 0xFF) + 0.5F) / 255.0F, ((colour >>> 24) + 0.5F) / 255.0F, u, v,
                OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
    }
    *///?}
}
