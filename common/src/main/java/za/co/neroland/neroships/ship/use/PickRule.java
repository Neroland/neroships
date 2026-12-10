package za.co.neroland.neroships.ship.use;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * The crosshair over ships. The look ray is carried into each nearby ship's plot (the ship's inverse pose) and tested
 * against the plot's blocks there; the nearest ship hit is kept if it is nearer than what the ray hit in the world
 * (block or entity) and within reach. Pure: the clip against blocks itself is vanilla's, in the plot.
 */
public final class PickRule {

    private PickRule() {
    }

    /** A segment in plot space: from the eye to the end of reach. */
    public record Ray(Point3 from, Point3 to) {

        public double length() {
            double dx = to.x() - from.x();
            double dy = to.y() - from.y();
            double dz = to.z() - from.z();
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    /**
     * The look ray from {@code worldEye} along unit {@code worldDirection}, {@code reach} blocks long, carried into the
     * plot of a ship stored at {@code plotOrigin}, standing at {@code transform}.
     */
    public static Ray toPlot(ShipTransform transform, Cell plotOrigin, Point3 worldEye, Point3 worldDirection,
            double reach) {
        Point3 end = new Point3(worldEye.x() + worldDirection.x() * reach, worldEye.y() + worldDirection.y() * reach,
                worldEye.z() + worldDirection.z() * reach);
        return new Ray(PlotSpace.toPlot(transform, plotOrigin, worldEye), PlotSpace.toPlot(transform, plotOrigin, end));
    }

    /**
     * Whether a ship hit {@code shipDistance} from the eye replaces the world's answer: it is within {@code reach} and
     * nearer than the world's hit ({@code worldDistance}, {@link Double#POSITIVE_INFINITY} when the world ray hit
     * nothing). Ties go to the world.
     */
    public static boolean shipWins(double shipDistance, double worldDistance, double reach) {
        return shipDistance <= reach && shipDistance < worldDistance;
    }
}
