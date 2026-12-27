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
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.client.tether.TetherRenderer;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * The cracks and holes in a ship's hull, drawn over the damaged blocks, and the grapple line to another ship. The marks are one model part a ship, a slightly larger cube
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

    /** The rope's brown. */
    private static final int ROPE = 0xFF9A7446;

    /**
     * Where a grapple line runs, in this ship's space round her pivot: from her side to the nearest side of the ship she
     * is tied to. Drawn once, with the ship of the lower number; null for none.
     */
    private static Vec3[] line(ClientLevel level, ClientShips.Ship ship) {
        if (ship.tied <= ship.id) {
            return null;
        }
        ShipBodies.Body mine = null;
        ShipBodies.Body theirs = null;
        for (ShipBodies.Body b : ShipBodies.bodies(level)) {
            mine = b.shipId() == ship.id ? b : mine;
            theirs = b.shipId() == ship.tied ? b : theirs;
        }
        if (mine == null || theirs == null) {
            return null;
        }
        Point3 from = side(mine, theirs);
        Point3 to = mine.transform().toShip(theirs.transform().toWorld(side(theirs, mine)));
        Point3 p = ship.pivot;
        return new Vec3[] {new Vec3(from.x() - p.x(), from.y() - p.y(), from.z() - p.z()),
                new Vec3(to.x() - from.x(), to.y() - from.y(), to.z() - from.z())};
    }

    /** The point of {@code of}'s size box nearest to the middle of {@code other}, at the height of her pivot's deck. */
    private static Point3 side(ShipBodies.Body of, ShipBodies.Body other) {
        Vec3 middle = other.bounds().getCenter();
        Point3 at = of.transform().toShip(new Point3(middle.x, middle.y, middle.z));
        return new Point3(Math.max(0.5, Math.min(of.size().x() - 0.5, at.x())), of.transform().pivot().y() - 1.5,
                Math.max(0.5, Math.min(of.size().z() - 0.5, at.z())));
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
        Vec3[] line = line(level, ship);
        if (line != null) {
            poseStack.pushPose();
            poseStack.translate(line[0].x, line[0].y, line[0].z);
            TetherRenderer.submit(TetherRenderer.line(line[1], line[1].length() * 1.02, TetherRenderer.WIDTH * 2), ROPE,
                    ShipWater.light(level, pose), poseStack, collector);
            poseStack.popPose();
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
        Vec3[] line = line(level, ship);
        if (line != null) {
            poseStack.pushPose();
            poseStack.translate(line[0].x, line[0].y, line[0].z);
            TetherRenderer.submit(TetherRenderer.line(line[1], line[1].length() * 1.02, TetherRenderer.WIDTH * 2), ROPE,
                    ShipWater.light(level, pose), poseStack, buffers);
            poseStack.popPose();
        }
    }
    *///?}
}
