package za.co.neroland.neroships.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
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
import net.minecraft.resources.Identifier;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * The cracks and holes in a ship's hull, drawn over the damaged blocks: one model part a ship, a slightly larger cube
 * round each marked block, kept until the marks change. Called with the pose stack at the ship's pivot, turned with it.
 */
final class ShipDamage {

    private static final Identifier SHEET = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID,
            "textures/entity/hull_damage.png");
    /** How far the drawn cube stands off the block, in model units. */
    private static final float OFF = 0.08F;

    private ShipDamage() {
    }

    /** The cracks and holes as one part, or null for a whole hull. The sheet holds the crack left, the hole right. */
    private static ModelPart part(ClientShips.Ship ship) {
        if (!ship.damage.any()) {
            return null;
        }
        if (ship.damagePart == null) {
            Point3 pivot = ship.pivot;
            CubeListBuilder cubes = CubeListBuilder.create();
            for (HullDamage.Mark m : ship.damage.marks().values()) {
                cubes.texOffs(m.hole() ? 64 : 0, 0).addBox((float) ((m.cell().x() - pivot.x()) * 16),
                        (float) ((m.cell().y() - pivot.y()) * 16), (float) ((m.cell().z() - pivot.z()) * 16), 16, 16,
                        16, new CubeDeformation(OFF));
            }
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("damage", cubes, PartPose.ZERO);
            ship.damagePart = LayerDefinition.create(mesh, 128, 32).bakeRoot();
        }
        return (ModelPart) ship.damagePart;
    }

    //? if >=1.21.9 {
    static void submit(ClientLevel level, ClientShips.Ship ship, ShipPose pose, PoseStack poseStack,
            SubmitNodeCollector collector) {
        ModelPart part = part(ship);
        if (part != null) {
            RenderType type = RenderTypes.entityCutout(SHEET);
            collector.submitModelPart(part, poseStack, type, ShipWater.light(level, pose), OverlayTexture.NO_OVERLAY,
                    null);
        }
    }
    //?} else {
    /*static void render(ClientLevel level, ClientShips.Ship ship, ShipPose pose, PoseStack poseStack,
            MultiBufferSource buffers) {
        ModelPart part = part(ship);
        if (part != null) {
            part.render(poseStack, buffers.getBuffer(RenderType.entityCutout(SHEET)), ShipWater.light(level, pose),
                    OverlayTexture.NO_OVERLAY);
        }
    }
    *///?}
}
