package za.co.neroland.neroships.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.multiplayer.ClientLevel;
//? if <1.21.9 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?}
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.LightLayer;

import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * The water at a ship. Where the water's surface meets a dry cell of the hull a water mask is drawn over that column
 * (as vanilla does under a boat), so the sea does not show inside a dry hold; where a breach has let water in, its
 * surface is drawn at the flood level. Both come from the same rules the server uses ({@link Flooding}), read from the
 * ship's plot and the waterline and flood water the server sends. Each is built as one model part per ship and kept
 * until the ship's cells, its waterline's layer or its flood level's layer change. Called with the pose stack at the
 * ship's pivot, turned with the ship.
 */
final class ShipWater {

    private static final Identifier WATER = Identifier.fromNamespaceAndPath("minecraft",
            "textures/block/water_still.png");
    /** The flood surface's tint: vanilla's default water colour, mostly opaque. */
    private static final int FLOOD_TINT = 0xC03F76E4;
    /** The mask's thickness in model units (1/16 block), centred on the surface. */
    private static final float MASK_THICKNESS = 0.2F;

    private ShipWater() {
    }

    /** The water mask for a ship, or null when no column needs one. */
    private static ModelPart mask(ClientShips.Ship ship, ShipPayloads.ShipBuoy b, byte[] classes) {
        double wl = b.waterline();
        int sx = ship.size.x();
        int sy = ship.size.y();
        int sz = ship.size.z();
        if (!(wl > 0) || wl >= sy) {
            return null;
        }
        int layer = (int) Math.floor(wl);
        long key = ((long) ship.waterVersion << 40) ^ ((long) ship.classesKey << 8) ^ layer;
        if (key == ship.maskKey) {
            return (ModelPart) ship.maskPart;
        }
        Point3 pivot = ship.pivot;
        CubeListBuilder cubes = CubeListBuilder.create();
        boolean any = false;
        for (int x = 0; x < sx; x++) {
            int z = 0;
            while (z < sz) {
                if (!masked(classes, (layer * sx + x) * sz + z)) {
                    z++;
                    continue;
                }
                int start = z;
                while (z < sz && masked(classes, (layer * sx + x) * sz + z)) {
                    z++;
                }
                cubes.addBox((float) ((x - pivot.x()) * 16), -MASK_THICKNESS / 2, (float) ((start - pivot.z()) * 16),
                        16, MASK_THICKNESS, (z - start) * 16);
                any = true;
            }
        }
        ship.maskKey = key;
        ship.maskPart = any ? bake(cubes, 16, 16) : null;
        return (ModelPart) ship.maskPart;
    }

    private static boolean masked(byte[] classes, int i) {
        return classes[i] == Flooding.DRY || classes[i] == Flooding.SOLID;
    }

    /** The flood surface for a ship, or null when there is none to draw. */
    private static ModelPart flood(ClientShips.Ship ship, ShipPayloads.ShipBuoy b) {
        Flooding.Breach breach = ship.breach;
        double level = ship.floodLevel;
        if (breach == null || !(b.flood() > 0) || !(level > 0) || level >= b.waterline() - 0.02) {
            return null;
        }
        int sx = ship.size.x();
        int sz = ship.size.z();
        int k = (int) Math.floor(level - 1.0e-4);
        if (k < 0 || k >= ship.size.y()) {
            return null;
        }
        long key = ((long) ship.waterVersion << 40) ^ ((long) ship.breachLayers << 20) ^ k;
        if (key == ship.floodKey) {
            return (ModelPart) ship.floodPart;
        }
        Point3 pivot = ship.pivot;
        // One square a cell, so the water texture's first frame (16 x 16 of its 16 x 512) tiles once a block.
        CubeListBuilder cubes = CubeListBuilder.create().texOffs(-16, 0);
        boolean any = false;
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                if (breach.breached()[(k * sx + x) * sz + z]) {
                    cubes.addBox((float) ((x - pivot.x()) * 16), 0, (float) ((z - pivot.z()) * 16), 16, 0, 16);
                    any = true;
                }
            }
        }
        ship.floodKey = key;
        ship.floodPart = any ? bake(cubes, 16, 512) : null;
        return (ModelPart) ship.floodPart;
    }

    private static ModelPart bake(CubeListBuilder cubes, int width, int height) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("water", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, width, height).bakeRoot();
    }

    /** Packed light at the ship's pivot in the world. */
    private static int light(ClientLevel level, ShipPose pose) {
        BlockPos at = BlockPos.containing(pose.x(), pose.y() + 1, pose.z());
        return level.getBrightness(LightLayer.BLOCK, at) << 4 | level.getBrightness(LightLayer.SKY, at) << 20;
    }

    /**
     * Submits (1.21.9 and newer) or draws (older) a ship's water mask and flood surface; {@code poseStack} stands at
     * the ship's pivot, turned with it.
     */
    //? if >=1.21.9 {
    static void submit(ClientLevel level, ClientShips.Ship ship, ShipPose pose, PoseStack poseStack,
            SubmitNodeCollector collector) {
        ShipPayloads.ShipBuoy b = ship.buoy;
        byte[] classes = ship.waterClasses;
        if (b == null || classes == null || Float.isNaN(b.surface())) {
            return;
        }
        int light = light(level, pose);
        ModelPart mask = mask(ship, b, classes);
        if (mask != null) {
            poseStack.pushPose();
            poseStack.translate(0, b.surface() - pose.y(), 0);
            collector.submitModelPart(mask, poseStack, RenderTypes.waterMask(), light, OverlayTexture.NO_OVERLAY, null);
            poseStack.popPose();
        }
        ModelPart flood = flood(ship, b);
        if (flood != null) {
            RenderType type = RenderTypes.entityTranslucent(WATER);
            poseStack.pushPose();
            poseStack.translate(0, ship.floodLevel - ship.pivot.y(), 0);
            submitFlood(collector, flood, poseStack, type, light);
            poseStack.popPose();
        }
    }
    //?} else {
    /*static void render(ClientLevel level, ClientShips.Ship ship, ShipPose pose, PoseStack poseStack,
            MultiBufferSource buffers) {
        ShipPayloads.ShipBuoy b = ship.buoy;
        byte[] classes = ship.waterClasses;
        if (b == null || classes == null || Float.isNaN(b.surface())) {
            return;
        }
        int light = light(level, pose);
        ModelPart mask = mask(ship, b, classes);
        if (mask != null) {
            poseStack.pushPose();
            poseStack.translate(0, b.surface() - pose.y(), 0);
            mask.render(poseStack, buffers.getBuffer(RenderType.waterMask()), light, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        ModelPart flood = flood(ship, b);
        if (flood != null) {
            poseStack.pushPose();
            poseStack.translate(0, ship.floodLevel - ship.pivot.y(), 0);
            renderFlood(flood, poseStack, buffers.getBuffer(RenderType.entityTranslucent(WATER)), light);
            poseStack.popPose();
        }
    }
    *///?}

    //? if >=26.3 {
    private static void submitFlood(SubmitNodeCollector collector, ModelPart flood, PoseStack poseStack,
            RenderType type, int light) {
        collector.submitModelPart(flood, poseStack, type, light, OverlayTexture.NO_OVERLAY, null, FLOOD_TINT);
    }
    //?} else if >=1.21.9 {
    /*private static void submitFlood(SubmitNodeCollector collector, ModelPart flood, PoseStack poseStack,
            RenderType type, int light) {
        collector.submitModelPart(flood, poseStack, type, light, OverlayTexture.NO_OVERLAY, null, FLOOD_TINT, null);
    }
    *///?}
    //? if >=1.21 <1.21.9 {
    /*private static void renderFlood(ModelPart flood, PoseStack poseStack,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, int light) {
        flood.render(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, FLOOD_TINT);
    }
    *///?}
    //? if <1.21 {
    /*private static void renderFlood(ModelPart flood, PoseStack poseStack,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, int light) {
        flood.render(poseStack, buffer, light, OverlayTexture.NO_OVERLAY, ((FLOOD_TINT >> 16) & 0xFF) / 255F,
                ((FLOOD_TINT >> 8) & 0xFF) / 255F, (FLOOD_TINT & 0xFF) / 255F, ((FLOOD_TINT >>> 24) & 0xFF) / 255F);
    }
    *///?}
}
