package za.co.neroland.neroships.client;

// The ship mesh cache of the legacy render path (1.21.8 and older, where there is no submission stage). A ship's
// blocks are tessellated once through the block renderer into a recording vertex consumer, in ship space (each block
// moved only to its place about the pivot: no camera, no yaw), one VertexStore per moving-block render type. Each frame
// the recorded vertices are replayed into the level's buffers through the frame's pose (camera and yaw), position by the
// pose matrix and normal by the normal matrix. Light and tint are baked from the plot as the blocks were tessellated;
// sky light stays a light level, so day and night still follow the lightmap. A mesh is rebuilt when the ship's drawable
// blocks are rebuilt (ClientShips bumps blocksVersion: a block aboard changed, a chunk came or went, and every
// RESCAN_TICKS, staggered by ship id, which also picks up light changes), at most one ship a frame and not within a few
// frames of its last build; a ship with no mesh yet builds at once. The mesh lives on the ship record, so it goes when
// the ship is untracked or the level changes. Only the version-specific vertex calls are in the separate blocks below.
//? if <1.21.9 {
/*import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;

final class ShipMeshCache {

    // Meshes refreshed in one frame (a ship without a mesh is built regardless).
    private static final int REBUILDS_PER_FRAME = 1;
    // A mesh is refreshed at most this often, in frames, so a ship that changes every tick cannot take every rebuild.
    private static final int MIN_FRAMES_BETWEEN = 5;
    // Vertices a render type's store holds before it first grows.
    private static final int INITIAL_VERTICES = 1024;

    private static int frame;
    private static int budget;

    private ShipMeshCache() {
    }

    // Called once at the start of each frame's ship drawing.
    static void beginFrame() {
        frame++;
        budget = REBUILDS_PER_FRAME;
    }

    // Draws the ship's blocks through poseStack (standing at the ship's pivot, turned with it, relative to the camera),
    // building or refreshing its mesh first when it is missing or out of date and the frame allows.
    static void draw(ClientShips.Ship ship, ClientLevel level, BlockRenderDispatcher blocks, PoseStack poseStack,
            MultiBufferSource buffers) {
        Mesh mesh = ship.mesh instanceof Mesh m ? m : null;
        if (mesh == null) {
            mesh = build(ship, level, blocks);
            ship.mesh = mesh;
        } else if (mesh.version != ship.blocksVersion && budget > 0 && frame - mesh.frame >= MIN_FRAMES_BETWEEN) {
            budget--;
            mesh = build(ship, level, blocks);
            ship.mesh = mesh;
        }
        PoseStack.Pose last = poseStack.last();
        Matrix4f pose = last.pose();
        Matrix3f normal = last.normal();
        for (int t = 0; t < mesh.types.length; t++) {
            VertexStore store = mesh.stores[t];
            if (store.count() > 0) {
                emit(buffers.getBuffer(mesh.types[t]), store, pose, normal);
            }
        }
    }

    // Tessellates every drawable block of the ship once, in ship space, into one store per render type.
    private static Mesh build(ClientShips.Ship ship, ClientLevel level, BlockRenderDispatcher blocks) {
        int version = ship.blocksVersion;
        Map<RenderType, Recorder> recorders = new LinkedHashMap<>();
        PoseStack poseStack = new PoseStack();
        Point3 pivot = ship.pivot();
        Cell origin = ship.plotOrigin();
        List<BlockPos> positions = ship.blockPositions;
        List<BlockState> states = ship.blockStates;
        for (int i = 0; i < positions.size(); i++) {
            BlockState block = states.get(i);
            if (block.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            BlockPos pos = positions.get(i);
            Recorder recorder = recorders.computeIfAbsent(ItemBlockRenderTypes.getMovingBlockRenderType(block),
                    type -> new Recorder(new VertexStore(INITIAL_VERTICES)));
            poseStack.pushPose();
            poseStack.translate(pos.getX() - origin.x() - pivot.x(), pos.getY() - origin.y() - pivot.y(),
                    pos.getZ() - origin.z() - pivot.z());
            ShipRenderer.tesselate(blocks, level, block, pos, poseStack, recorder);
            poseStack.popPose();
        }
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
        return new Mesh(version, frame, types, stores);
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

    // One ship's recorded blocks, and the blocksVersion and frame it was built at.
    private static final class Mesh {
        final int version;
        final int frame;
        final RenderType[] types;
        final VertexStore[] stores;

        Mesh(int version, int frame, RenderType[] types, VertexStore[] stores) {
            this.version = version;
            this.frame = frame;
            this.types = types;
            this.stores = stores;
        }
    }
*///?}

// The recording consumer and the replayed vertex, 1.21 to 1.21.8: a vertex is begun by addVertex and filled in by the
// setters (no end call). The overlay is always none for blocks, so it is not recorded.
//? if >=1.21 <1.21.9 {
/*    private static final class Recorder implements VertexConsumer {
        final VertexStore store;

        Recorder(VertexStore store) {
            this.store = store;
        }

        public VertexConsumer addVertex(float x, float y, float z) {
            store.begin(x, y, z);
            return this;
        }

        public VertexConsumer setColor(int r, int g, int b, int a) {
            store.colour(r, g, b, a);
            return this;
        }

        public VertexConsumer setColor(int argb) {
            store.colour(argb);
            return this;
        }

        public VertexConsumer setUv(float u, float v) {
            store.uv(u, v);
            return this;
        }

        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        public VertexConsumer setUv2(int u, int v) {
            store.light(u, v);
            return this;
        }

        public VertexConsumer setNormal(float x, float y, float z) {
            store.normal(x, y, z);
            return this;
        }
    }

    private static void put(VertexConsumer out, float x, float y, float z, int colour, float u, float v, int light,
            float nx, float ny, float nz) {
        out.addVertex(x, y, z, colour, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
    }
*///?}

// The recording consumer and the replayed vertex before 1.21: a vertex is begun by vertex(..), filled in by the
// setters and closed by endVertex; a default colour, when set, replaces the colour given.
//? if <1.21 {
/*    private static final class Recorder implements VertexConsumer {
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

//? if <1.21.9 {
/*}
*///?}
