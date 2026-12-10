package za.co.neroland.neroships.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.use.PickRule;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * The crosshair over ships ({@link PickRule}). For each tracked ship the look ray is carried into the ship's plot at
 * the pose the ship is drawn with this frame, and vanilla's own block clip runs there against the plot's blocks. A ship
 * hit nearer than the world's answer replaces it, as a hit on the real block: plot position, plot face and plot hit
 * point. So the use, break and pick packets vanilla then sends name the real block and the server re-derives
 * everything from it.
 */
public final class ShipPick {

    private ShipPick() {
    }

    /** The hit to use instead of {@code vanilla}, or null to keep vanilla's. */
    public static HitResult pick(LocalPlayer player, Entity camera, float partialTick, HitResult vanilla) {
        if (ClientShips.ships().isEmpty() || camera == null || !(camera.level() instanceof ClientLevel level)) {
            return null;
        }
        Vec3 eye = camera.getEyePosition(partialTick);
        Vec3 look = camera.getViewVector(partialTick);
        double reach = player.blockInteractionRange();
        double best = vanilla == null || vanilla.getType() == HitResult.Type.MISS ? Double.POSITIVE_INFINITY
                : vanilla.getLocation().distanceTo(eye);
        BlockHitResult found = null;
        Point3 from = new Point3(eye.x, eye.y, eye.z);
        Point3 direction = new Point3(look.x, look.y, look.z);
        for (ClientShips.Ship ship : ClientShips.ships()) {
            ShipTransform transform = new ShipTransform(ship.pose(partialTick), ship.pivot());
            PickRule.Ray ray = PickRule.toPlot(transform, ship.plotOrigin(), from, direction, reach);
            Vec3 a = new Vec3(ray.from().x(), ray.from().y(), ray.from().z());
            Vec3 b = new Vec3(ray.to().x(), ray.to().y(), ray.to().z());
            BlockHitResult hit = level.clip(new ClipContext(a, b, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE,
                    camera));
            if (hit.getType() == HitResult.Type.MISS) {
                continue;
            }
            BlockPos pos = hit.getBlockPos();
            if (!PlotSpace.inHull(ship.plotOrigin(), ship.size(), pos.getX(), pos.getY(), pos.getZ())) {
                continue;
            }
            double distance = hit.getLocation().distanceTo(a);
            if (PickRule.shipWins(distance, best, reach)) {
                best = distance;
                found = hit;
            }
        }
        return found;
    }

    /** The tracked ship whose cells hold {@code pos}, or null. */
    static ClientShips.Ship shipAt(BlockPos pos) {
        for (ClientShips.Ship ship : ClientShips.ships()) {
            if (PlotSpace.inHull(ship.plotOrigin(), ship.size(), pos.getX(), pos.getY(), pos.getZ())) {
                return ship;
            }
        }
        return null;
    }
}
