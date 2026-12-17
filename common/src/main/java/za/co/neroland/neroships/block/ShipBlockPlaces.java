package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Where a block is seen. A ship's blocks live in its storage plot, far from where players see the ship, so a sound or
 * particle of a block aboard is played at the matching place at the ship, not in the plot.
 */
public final class ShipBlockPlaces {

    private ShipBlockPlaces() {
    }

    /** The world point where the centre of block {@code pos} (plus {@code dy}) is seen. */
    public static Vec3 seen(Level level, BlockPos pos, double dy) {
        return seen(level, pos, 0, dy, 0);
    }

    /** The world point where the centre of block {@code pos} plus the block-space offset is seen. */
    public static Vec3 seen(Level level, BlockPos pos, double dx, double dy, double dz) {
        Point3 plot = new Point3(pos.getX() + 0.5 + dx, pos.getY() + 0.5 + dy, pos.getZ() + 0.5 + dz);
        ShipBodies.Body body = ShipBodies.hullAt(level, pos);
        if (body == null) {
            return new Vec3(plot.x(), plot.y(), plot.z());
        }
        Point3 world = PlotSpace.toWorld(body.transform(), body.plotOrigin(), plot);
        return new Vec3(world.x(), world.y(), world.z());
    }

    /** Whether {@code pos} is one of an afloat ship's cells (on this side). */
    public static boolean aboard(Level level, BlockPos pos) {
        return ShipBodies.hullAt(level, pos) != null;
    }
}
