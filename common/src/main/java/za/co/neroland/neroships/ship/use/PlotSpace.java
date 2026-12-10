package za.co.neroland.neroships.ship.use;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * Plot space: where a ship's blocks really are. A ship's blocks live in its storage plot as ordinary blocks, at
 * {@code plotOrigin + ship cell}; the world sees them at the ship's pose. Using a block aboard means working in plot
 * space: a look ray, a reach measurement or a facing taken in the world is carried into the plot with the ship's
 * inverse pose, and the answer comes back out with the pose. Pure.
 *
 * <p>Plot space is ship space moved by the plot origin, so the transform is rigid: distances and angles are the same in
 * both, and a direction turns by the ship's yaw.
 */
public final class PlotSpace {

    private PlotSpace() {
    }

    /** A world point in the plot of a ship stored at {@code plotOrigin}, at {@code transform}. */
    public static Point3 toPlot(ShipTransform transform, Cell plotOrigin, Point3 world) {
        Point3 ship = transform.toShip(world);
        return new Point3(ship.x() + plotOrigin.x(), ship.y() + plotOrigin.y(), ship.z() + plotOrigin.z());
    }

    /** A plot point in the world (the inverse of {@link #toPlot}). */
    public static Point3 toWorld(ShipTransform transform, Cell plotOrigin, Point3 plot) {
        return transform.toWorld(new Point3(plot.x() - plotOrigin.x(), plot.y() - plotOrigin.y(),
                plot.z() - plotOrigin.z()));
    }

    /**
     * Whether plot block {@code (x, y, z)} is one of the ship's cells: inside the box of {@code size} from
     * {@code plotOrigin}. Only these cells are drawn, collided, used and moored with the ship.
     */
    public static boolean inHull(Cell plotOrigin, Cell size, int x, int y, int z) {
        int lx = x - plotOrigin.x();
        int ly = y - plotOrigin.y();
        int lz = z - plotOrigin.z();
        return lx >= 0 && ly >= 0 && lz >= 0 && lx < size.x() && ly < size.y() && lz < size.z();
    }

    /** Whether plot block {@code (x, y, z)} is within {@code margin} blocks of the ship's box (or in it). */
    public static boolean nearHull(Cell plotOrigin, Cell size, int x, int y, int z, int margin) {
        int lx = x - plotOrigin.x();
        int ly = y - plotOrigin.y();
        int lz = z - plotOrigin.z();
        return lx >= -margin && ly >= -margin && lz >= -margin && lx < size.x() + margin && ly < size.y() + margin
                && lz < size.z() + margin;
    }

    /**
     * A Minecraft entity yaw ({@code yRot}, degrees: 0 faces +Z, 90 faces -X) seen in plot space. Ship yaw and entity
     * yaw both turn clockwise as seen from above, so a look that is {@code worldYRot} in the world is
     * {@code worldYRot - shipYaw} in the plot.
     */
    public static float yawToPlot(float worldYRot, double shipYaw) {
        return (float) (worldYRot - shipYaw);
    }

    /** The inverse of {@link #yawToPlot}. */
    public static float yawToWorld(float plotYRot, double shipYaw) {
        return (float) (plotYRot + shipYaw);
    }
}
