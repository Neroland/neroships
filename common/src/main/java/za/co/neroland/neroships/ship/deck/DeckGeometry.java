package za.co.neroland.neroships.ship.deck;

import java.util.function.Consumer;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * The geometry of standing on a ship: its block shapes in world space and the rigid carry from one pose to the next.
 * Pure.
 *
 * <p>Entity collision in Minecraft is axis-aligned boxes. A ship block's box turned by the ship's yaw is axis-aligned
 * only at whole quarter turns; at any other yaw it is given to collision as the axis-aligned box that encloses the turned
 * box. Vertical faces are therefore exact at every yaw (a deck top is where it is, so nothing sinks or floats), while a
 * block's horizontal reach grows by up to {@code (sqrt(2) - 1) / 2}, about 0.21 of a block, on each side at 45 degrees
 * (see {@link #enclosingWidth}).
 */
public final class DeckGeometry {

    private DeckGeometry() {
    }

    /**
     * The side of the axis-aligned square that encloses a square of side {@code width} turned by {@code yawDegrees}:
     * {@code width * (|cos| + |sin|)}. Equal to {@code width} at whole quarter turns, {@code width * sqrt(2)} at 45.
     */
    public static double enclosingWidth(double width, double yawDegrees) {
        double r = Math.toRadians(yawDegrees);
        return width * (Math.abs(Math.cos(r)) + Math.abs(Math.sin(r)));
    }

    /** Where a world point that rode the ship at pose {@code from} is once the ship stands at pose {@code to}. */
    public static Point3 carry(ShipTransform from, ShipTransform to, Point3 world) {
        return to.toWorld(from.toShip(world));
    }

    /** How far the ship turned from {@code from} to {@code to}, in degrees clockwise, wrapped into [-180, 180). */
    public static double yawDelta(ShipPose from, ShipPose to) {
        return wrapDegrees(to.yaw() - from.yaw());
    }

    /** {@code degrees} wrapped into [-180, 180). */
    public static double wrapDegrees(double degrees) {
        double d = degrees % 360.0;
        if (d >= 180.0) {
            d -= 360.0;
        } else if (d < -180.0) {
            d += 360.0;
        }
        return d;
    }

    /** The world-space box that encloses the whole ship (all of {@code size}) at {@code transform}. */
    public static Box3 worldBounds(ShipTransform transform, Cell size) {
        return transform.boxToWorld(new Box3(0, 0, 0, size.x(), size.y(), size.z()));
    }

    /**
     * Hands {@code out} every ship collision box, in world space (enclosing, see the class comment), that overlaps the
     * world box {@code query} by more than a touch. Returns how many were handed out.
     */
    public static int forEachWorldBox(ShipTransform transform, Cell size, Box3 query, DeckShapes shapes,
            Consumer<Box3> out) {
        Box3 local = transform.boxToShip(query);
        // One cell more on each horizontal side: an enclosing world box can reach past the cells the query's own
        // enclosure covers. One cell lower: a fence or wall reaches up into the cell above it.
        int x0 = Math.max(0, (int) Math.floor(local.minX()) - 1);
        int x1 = Math.min(size.x() - 1, (int) Math.floor(local.maxX()) + 1);
        int y0 = Math.max(0, (int) Math.floor(local.minY()) - 1);
        int y1 = Math.min(size.y() - 1, (int) Math.floor(local.maxY()));
        int z0 = Math.max(0, (int) Math.floor(local.minZ()) - 1);
        int z1 = Math.min(size.z() - 1, (int) Math.floor(local.maxZ()) + 1);
        int found = 0;
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    for (Box3 box : shapes.collision(x, y, z)) {
                        Box3 world = transform.boxToWorld(box.move(x, y, z));
                        if (world.intersects(query)) {
                            out.accept(world);
                            found++;
                        }
                    }
                }
            }
        }
        return found;
    }

    /** Whether any ship collision box, in world space, overlaps {@code query} by more than a touch. */
    public static boolean touches(ShipTransform transform, Cell size, Box3 query, DeckShapes shapes) {
        Box3 local = transform.boxToShip(query);
        int x0 = Math.max(0, (int) Math.floor(local.minX()) - 1);
        int x1 = Math.min(size.x() - 1, (int) Math.floor(local.maxX()) + 1);
        int y0 = Math.max(0, (int) Math.floor(local.minY()) - 1);
        int y1 = Math.min(size.y() - 1, (int) Math.floor(local.maxY()));
        int z0 = Math.max(0, (int) Math.floor(local.minZ()) - 1);
        int z1 = Math.min(size.z() - 1, (int) Math.floor(local.maxZ()) + 1);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    for (Box3 box : shapes.collision(x, y, z)) {
                        if (transform.boxToWorld(box.move(x, y, z)).intersects(query)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }
}
