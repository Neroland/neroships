package za.co.neroland.neroships.ship.use;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * How far a player is from a ship's block. Vanilla measures from the player's eyes to the block's cell, and the cell of
 * a ship block is in the ship's plot, far away; this rule measures from the eyes carried into the plot instead (the
 * ship's inverse pose), which is the distance to the block where the player sees it. Every reach and "still valid"
 * check that asks the player for a block position uses the same measure, so one rule covers opening, using, breaking,
 * placing, picking and keeping a menu open. Pure.
 */
public final class ReachRule {

    private ReachRule() {
    }

    /** The squared distance from {@code point} to the unit cell at {@code (x, y, z)} (0 inside it), as vanilla's. */
    public static double distanceSqToCell(Point3 point, int x, int y, int z) {
        double dx = Math.max(Math.max(x - point.x(), point.x() - (x + 1.0)), 0.0);
        double dy = Math.max(Math.max(y - point.y(), point.y() - (y + 1.0)), 0.0);
        double dz = Math.max(Math.max(z - point.z(), point.z() - (z + 1.0)), 0.0);
        return dx * dx + dy * dy + dz * dz;
    }

    /** Whether the unit cell at {@code (x, y, z)} is closer than {@code maxRange} to {@code eye} (vanilla's test). */
    public static boolean withinCell(Point3 eye, int x, int y, int z, double maxRange) {
        return distanceSqToCell(eye, x, y, z) < maxRange * maxRange;
    }

    /**
     * Whether plot block {@code (x, y, z)} of a ship stored at {@code plotOrigin}, standing at {@code transform}, is
     * closer than {@code maxRange} to a player whose eyes are at {@code worldEye}.
     */
    public static boolean withinShipBlock(ShipTransform transform, Cell plotOrigin, Point3 worldEye, int x, int y,
            int z, double maxRange) {
        return withinCell(PlotSpace.toPlot(transform, plotOrigin, worldEye), x, y, z, maxRange);
    }
}
