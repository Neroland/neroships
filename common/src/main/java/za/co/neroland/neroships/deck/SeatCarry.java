package za.co.neroland.neroships.deck;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.use.PlotSpace;

/** Seats aboard, on both sides: a place in a ship's plot carried to the ship. */
public final class SeatCarry {

    /** A seat may set its rider down just outside the ship's own cells: on her deck's edge, or on top of her. */
    private static final int MARGIN = 2;

    private SeatCarry() {
    }

    /** Puts {@code seat} at the place at the ship that matches plot point {@code plot}. */
    public static void place(Entity seat, ShipBodies.Body body, Point3 plot) {
        Point3 at = PlotSpace.toWorld(body.transform(), body.plotOrigin(), plot);
        seat.setPos(at.x(), at.y(), at.z());
    }

    /**
     * Where somebody getting off a seat ends up when the seat named {@code (x, y, z)}: null anywhere but in an afloat
     * ship's plot, and there the matching place at the ship.
     */
    public static Vec3 setDown(Level level, double x, double y, double z) {
        BlockPos at = BlockPos.containing(x, y, z);
        ShipBodies.Body body = ShipBodies.plotBodyAt(level, at.getX(), at.getY(), at.getZ(), MARGIN);
        if (body == null) {
            return null;
        }
        Point3 world = PlotSpace.toWorld(body.transform(), body.plotOrigin(), new Point3(x, y, z));
        return new Vec3(world.x(), world.y(), world.z());
    }
}
